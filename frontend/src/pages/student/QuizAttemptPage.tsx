import { useCallback, useEffect, useMemo, useRef, useState, type FormEvent } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import Breadcrumbs from "../../components/student/Breadcrumbs";
import { Button } from "../../components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "../../components/ui/card";
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from "../../components/ui/dialog";
import { Textarea } from "../../components/ui/textarea";
import {
  Questionnaire,
  QuestionnaireActions,
  QuestionnaireChoice,
  QuestionnaireChoices,
  QuestionnaireDescription,
  QuestionnaireError,
  QuestionnaireInput,
  QuestionnaireItem,
  QuestionnaireNext,
  QuestionnairePrevious,
  QuestionnaireProgress,
  QuestionnaireSubmit,
  QuestionnaireTitle,
} from "../../components/ui/questionnaire";
import {
  getQuizAttempt,
  getStudentQuizzes,
  isWrittenQuestion,
  QUIZ_SCORES_MESSAGE,
  saveQuizAttempt,
  studentQuizApi,
  type StudentAssessment,
  type StudentAssessmentAttempt,
  type StudentAssessmentOption,
  type StudentAssessmentQuestion,
  type QuizAnswerValue,
} from "../../api";
import { studentApi } from "../../api/student";
import { availabilityStatus } from "../../mock/student";

function BackendQuizAttemptPage({ assessmentId }: { assessmentId: number }) {
  const navigate = useNavigate();
  const [assessment, setAssessment] = useState<StudentAssessment>();
  const [questions, setQuestions] = useState<StudentAssessmentQuestion[]>([]);
  const [options, setOptions] = useState<Record<number, StudentAssessmentOption[]>>({});
  const [attempt, setAttempt] = useState<StudentAssessmentAttempt>();
  const [answers, setAnswers] = useState<Record<number, QuizAnswerValue>>({});
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string>();
  const [activeIndex, setActiveIndex] = useState(0);
  const [saveState, setSaveState] = useState<"saved" | "saving" | "error">("saved");
  const answersRef = useRef<Record<number, QuizAnswerValue>>({});
  const savedAnswers = useRef<Record<number, QuizAnswerValue>>({});
  const saveTimers = useRef<Record<number, number>>({});
  const saveQueues = useRef<Record<number, Promise<void>>>({});

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    void Promise.all([
      studentQuizApi.getAssessment(assessmentId),
      studentQuizApi.listQuestions(assessmentId),
      studentQuizApi.getMyAttempt(assessmentId),
    ]).then(async ([loadedAssessment, loadedQuestions, loadedAttempt]) => {
      const optionEntries = await Promise.all(loadedQuestions.map(async (question) => [
        question.assessmentQuestionId,
        await studentQuizApi.listOptions(question.assessmentQuestionId),
      ] as const));
      if (cancelled) return;
      setAssessment(loadedAssessment);
      setQuestions(loadedQuestions);
      setOptions(Object.fromEntries(optionEntries));
      if (loadedAttempt?.submittedAt) {
        setError("This assessment attempt has already been submitted.");
        return;
      }
      const activeAttempt = loadedAttempt ?? await studentQuizApi.createAttempt(assessmentId);
      const storedAnswers = await studentApi.listAnswers(activeAttempt.assessmentAttemptId) as Array<{
        assessmentQuestionId: number;
        assessmentOptionId?: number | null;
        textAnswer?: string | null;
      }>;
      const restored: Record<number, QuizAnswerValue> = {};
      for (const answer of storedAnswers) {
        if (answer.assessmentOptionId != null) restored[answer.assessmentQuestionId] = answer.assessmentOptionId;
        else if (answer.textAnswer != null) restored[answer.assessmentQuestionId] = answer.textAnswer;
      }
      if (!cancelled) {
        answersRef.current = restored;
        savedAnswers.current = restored;
        setAnswers(restored);
        setAttempt(activeAttempt);
      }
    }).catch((reason: unknown) => {
      if (!cancelled) setError(reason instanceof Error ? reason.message : "Unable to load the assessment attempt.");
    }).finally(() => {
      if (!cancelled) setLoading(false);
    });
    return () => { cancelled = true; };
  }, [assessmentId]);

  const setAnswer = useCallback((questionId: number, value: QuizAnswerValue) => {
    answersRef.current = { ...answersRef.current, [questionId]: value };
    setAnswers((previous) => ({ ...previous, [questionId]: value }));
  }, []);

  useEffect(() => {
    if (!attempt || attempt.submittedAt) return;
    for (const [questionIdText, value] of Object.entries(answers)) {
      const questionId = Number(questionIdText);
      if (savedAnswers.current[questionId] === value) continue;
      window.clearTimeout(saveTimers.current[questionId]);
      setSaveState("saving");
      saveTimers.current[questionId] = window.setTimeout(() => {
        delete saveTimers.current[questionId];
        const previousSave = saveQueues.current[questionId] ?? Promise.resolve();
        saveQueues.current[questionId] = previousSave.then(async () => {
          const latestValue = answersRef.current[questionId];
          const questionOptions = options[questionId] ?? [];
          const answer = questionOptions.length > 0
            ? { assessmentOptionId: Number(latestValue) }
            : { textAnswer: String(latestValue ?? "") };
          await studentQuizApi.saveAnswer(attempt.assessmentAttemptId, questionId, answer);
          savedAnswers.current[questionId] = latestValue;
          setError(undefined);
        }).then(() => {
          const allCurrentAnswersSaved = Object.entries(answersRef.current).every(
            ([id, currentValue]) => savedAnswers.current[Number(id)] === currentValue,
          );
          if (Object.keys(saveTimers.current).length === 0 && allCurrentAnswersSaved) setSaveState("saved");
        }).catch((reason: unknown) => {
          setSaveState("error");
          setError(reason instanceof Error ? `Answer could not be saved: ${reason.message}` : "Answer could not be saved.");
        });
      }, 500);
    }
    return () => {
      Object.values(saveTimers.current).forEach(window.clearTimeout);
      saveTimers.current = {};
    };
  }, [answers, attempt, options]);

  const submitAttempt = async () => {
    if (!attempt || submitting) return;
    setSubmitting(true);
    setError(undefined);
    try {
      Object.values(saveTimers.current).forEach(window.clearTimeout);
      saveTimers.current = {};
      await Promise.all(Object.values(saveQueues.current));
      for (const question of questions) {
        const value = answers[question.assessmentQuestionId];
        if (value === undefined) continue;
        const questionOptions = options[question.assessmentQuestionId] ?? [];
        const answer = questionOptions.length > 0
          ? { assessmentOptionId: Number(value) }
          : { textAnswer: String(value) };
        await studentQuizApi.saveAnswer(attempt.assessmentAttemptId, question.assessmentQuestionId, answer);
        savedAnswers.current[question.assessmentQuestionId] = value;
      }
      await studentQuizApi.submitAttempt(attempt.assessmentAttemptId);
      navigate(`/student/quizzes/${assessmentId}`, { replace: true });
    } catch (reason: unknown) {
      setError(reason instanceof Error ? reason.message : "Unable to submit the attempt.");
      setSubmitting(false);
    }
  };

  if (loading) return <div className="mx-auto max-w-5xl px-4 py-8">Loading assessment attempt…</div>;
  if (error && !attempt) return <div className="mx-auto max-w-5xl px-4 py-8 text-destructive">{error}</div>;
  if (!assessment || !attempt) return <div className="mx-auto max-w-5xl px-4 py-8 text-destructive">Unable to start this assessment attempt.</div>;

  const question = questions[activeIndex];
  const questionOptions = question ? options[question.assessmentQuestionId] ?? [] : [];
  const answeredCount = questions.filter((item) => {
    const value = answers[item.assessmentQuestionId];
    return value !== undefined && value !== "";
  }).length;

  return (
    <div className="mx-auto max-w-5xl space-y-6 px-4 py-8 sm:px-6">
      <Breadcrumbs items={[{ label: "My courses", to: "/student/courses" }, { label: assessment.title }, { label: "Attempt" }]} />
      <div>
        <h1 className="text-2xl font-bold">{assessment.title} - Attempt</h1>
        <p className="text-sm text-muted-foreground">{assessment.kind} · {assessment.mode}</p>
      </div>
      {error && <div className="rounded-lg border border-red-200 bg-red-500/10 px-4 py-3 text-sm text-red-700">{error}</div>}
      <Card>
        <CardHeader className="flex-row items-center justify-between space-y-0">
          <CardTitle>Assessment questions</CardTitle>
          <span className="text-sm text-muted-foreground">
            {saveState === "saving" ? "Saving answers…" : saveState === "error" ? "Some answers are not saved" : "Answers saved"}
            {" · "}Answered {answeredCount} of {questions.length}
          </span>
        </CardHeader>
        <CardContent className="space-y-4">
          {question ? (
            <div className="space-y-4">
              <div>
                <p className="font-medium">{activeIndex + 1}. {question.prompt}</p>
                <p className="mt-1 text-sm text-muted-foreground">
                  {questionOptions.length > 0 ? "Choose one answer." : "Written answers are graded by your teacher."}
                </p>
              </div>
              {questionOptions.length > 0 ? (
                <div className="space-y-2">
                  {questionOptions.map((option) => (
                    <label key={option.assessmentOptionId} className="flex cursor-pointer items-center gap-2 rounded-lg border p-3">
                      <input
                        type="radio"
                        name={`question-${question.assessmentQuestionId}`}
                        checked={answers[question.assessmentQuestionId] === option.assessmentOptionId}
                        onChange={() => setAnswer(question.assessmentQuestionId, option.assessmentOptionId)}
                      />
                      {option.label}
                    </label>
                  ))}
                </div>
              ) : (
                <Textarea
                  rows={6}
                  value={typeof answers[question.assessmentQuestionId] === "string" ? answers[question.assessmentQuestionId] : ""}
                  onChange={(event) => setAnswer(question.assessmentQuestionId, event.target.value)}
                  placeholder="Write your answer here..."
                />
              )}
            </div>
          ) : <p className="text-sm text-muted-foreground">No questions were found for this assessment.</p>}
          <div className="flex flex-wrap justify-between gap-2">
            <Button variant="outline" onClick={() => setActiveIndex((index) => Math.max(0, index - 1))} disabled={activeIndex === 0}>Previous</Button>
            {activeIndex < questions.length - 1 ? (
              <Button onClick={() => setActiveIndex((index) => Math.min(questions.length - 1, index + 1))}>Next</Button>
            ) : (
              <Button onClick={() => void submitAttempt()} disabled={submitting || questions.length === 0}>
                {submitting ? "Submitting…" : "Submit attempt"}
              </Button>
            )}
          </div>
        </CardContent>
      </Card>
    </div>
  );
}

function LegacyQuizAttemptPage() {
  const { quizId } = useParams();
  const navigate = useNavigate();
  const quiz = getStudentQuizzes().find((q) => q.id === quizId);
  const existingAttempt = quiz ? getQuizAttempt(quiz) : undefined;
  const availability = quiz ? availabilityStatus(quiz.opened, quiz.closed) : "open";
  const blocked = !quiz || availability !== "open" || existingAttempt != null;
  const totalSeconds = (parseInt(quiz?.timeLimit ?? "30", 10) || 30) * 60;
  const [answers, setAnswers] = useState<Record<string, QuizAnswerValue>>({});
  const [activeItem, setActiveItem] = useState(quiz?.questions[0]?.id ?? "");
  const [remaining, setRemaining] = useState(totalSeconds);
  const [confirm, setConfirm] = useState(false);
  const expired = remaining === 0;
  const submittedQuizRef = useRef<string | null>(null);

  const items = useMemo(
    () => quiz?.questions.map((question) => ({
      name: question.id,
      required: true,
      choices: isWrittenQuestion(question)
        ? []
        : question.options.map((_, index) => ({ value: String(index) })),
    })) ?? [],
    [quiz],
  );

  const submitAttempt = useCallback(() => {
    if (!quiz || existingAttempt || submittedQuizRef.current === quiz.id) return;
    submittedQuizRef.current = quiz.id;
    saveQuizAttempt(quiz, answers, totalSeconds - remaining);
    navigate(`/student/quizzes/${quiz.id}/review`, { replace: true });
  }, [answers, existingAttempt, navigate, quiz, remaining, totalSeconds]);

  useEffect(() => {
    if (blocked || expired) return;
    const timer = window.setInterval(() => {
      setRemaining((s) => Math.max(0, s - 1));
    }, 1000);
    return () => window.clearInterval(timer);
  }, [blocked, expired]);

  useEffect(() => {
    if (!blocked && expired) submitAttempt();
  }, [blocked, expired, submitAttempt]);

  if (!quiz) return <div className="mx-auto max-w-5xl px-4 py-8">Quiz not found.</div>;

  if (blocked) {
    const reason = existingAttempt
      ? "You have already submitted the single attempt allowed for this assessment."
      : availability === "upcoming"
        ? `This assessment opens on ${quiz.opened}. You cannot start an attempt yet.`
        : `The attempt window closed on ${quiz.closed}. You cannot start a new attempt.`;
    return (
      <div className="mx-auto max-w-5xl space-y-6 px-4 py-8 sm:px-6">
        <Breadcrumbs items={[{ label: "My courses", to: "/student/courses" }, { label: quiz.title, to: `/student/quizzes/${quiz.id}` }, { label: "Attempt" }]} />
        <Card>
          <CardHeader><CardTitle>Attempt not available</CardTitle></CardHeader>
          <CardContent className="space-y-3 text-sm text-muted-foreground">
            <p>{reason}</p>
            <Link to={`/student/quizzes/${quiz.id}`}><Button variant="outline" size="sm">Back to assessment</Button></Link>
          </CardContent>
        </Card>
      </div>
    );
  }

  const answeredCount = quiz.questions.filter((q) => {
    const value = answers[q.id];
    return typeof value === "number" || (typeof value === "string" && value.trim().length > 0);
  }).length;
  const minutes = Math.floor(remaining / 60);
  const seconds = String(remaining % 60).padStart(2, "0");
  const timerTone = remaining === 0 ? "bg-red-500/10 text-red-600" : remaining <= 60 ? "bg-red-500/10 text-red-600" : remaining <= 300 ? "bg-amber-500/10 text-amber-600" : "bg-blue-500/10 text-blue-600";
  const activeIndex = Math.max(0, quiz.questions.findIndex((q) => q.id === activeItem));

  function setAnswer(questionId: string, value: QuizAnswerValue) {
    setAnswers((prev) => ({ ...prev, [questionId]: value }));
  }

  const handleSubmit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    // Read the native controls so keyboard-selected answers are captured too.
    const formData = new FormData(event.currentTarget);
    const submitted: Record<string, QuizAnswerValue> = {};
    quiz.questions.forEach((question) => {
      const raw = formData.get(question.id);
      if (typeof raw !== "string" || raw.length === 0) return;
      submitted[question.id] = isWrittenQuestion(question) ? raw : Number(raw);
    });
    setAnswers(submitted);
    setConfirm(true);
  };

  return (
    <div className="mx-auto max-w-5xl space-y-6 px-4 py-8 sm:px-6">
      <Breadcrumbs items={[{ label: "My courses", to: "/student/courses" }, { label: quiz.title, to: `/student/quizzes/${quiz.id}` }, { label: "Attempt" }]} />
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">{quiz.title} - Attempt</h1>
          <p className="text-sm text-muted-foreground">Time limit: {quiz.timeLimit}</p>
        </div>
        <span className={`rounded-lg px-3 py-2 font-mono text-lg font-bold tabular-nums ${timerTone}`}>
          {minutes}:{seconds}
        </span>
      </div>
      {expired && (
        <div className="rounded-lg border border-red-200 bg-red-500/10 px-4 py-3 text-sm text-red-700">
          Time expired. Answers are locked. Submit your attempt. {QUIZ_SCORES_MESSAGE}
        </div>
      )}

      <Questionnaire
        items={items}
        item={activeItem}
        onItemChange={setActiveItem}
        onSubmit={handleSubmit}
        shortcuts="letters"
      >
        <Card>
          <CardHeader className="flex-row items-center justify-between space-y-0">
            <CardTitle>Assessment questions</CardTitle>
            <QuestionnaireProgress />
          </CardHeader>
          <CardContent>
            {quiz.questions.map((question, index) => (
              <QuestionnaireItem key={question.id} name={question.id} required>
                <QuestionnaireTitle>{question.text}</QuestionnaireTitle>
                <QuestionnaireDescription>
                  {isWrittenQuestion(question)
                    ? "Written answers are graded by your teacher."
                    : `Choose one answer. ${question.points} ${question.points === 1 ? "mark" : "marks"}.`}
                </QuestionnaireDescription>
                <QuestionnaireChoices>
                  {isWrittenQuestion(question) ? (
                    <QuestionnaireInput
                      render={<Textarea rows={6} className="min-h-24 rounded-2xl" />}
                      aria-label={`Answer for question ${index + 1}`}
                      placeholder="Write your answer here..."
                      disabled={expired}
                      onChange={(event) => setAnswer(question.id, event.target.value)}
                    />
                  ) : question.options.map((option, i) => (
                    <QuestionnaireChoice
                      key={option}
                      value={String(i)}
                      disabled={expired}
                      onChange={() => setAnswer(question.id, i)}
                    >
                      {String.fromCharCode(65 + i)}. {option}
                    </QuestionnaireChoice>
                  ))}
                </QuestionnaireChoices>
                <QuestionnaireError>Please answer this question before continuing.</QuestionnaireError>
              </QuestionnaireItem>
            ))}
          </CardContent>
        </Card>
        <QuestionnaireActions>
          <QuestionnairePrevious />
          <QuestionnaireNext />
          <QuestionnaireSubmit>Submit quiz</QuestionnaireSubmit>
        </QuestionnaireActions>
      </Questionnaire>

      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex flex-wrap gap-1">
          {quiz.questions.map((q, i) => (
            <Button
              key={q.id}
              size="icon-sm"
              variant={i === activeIndex ? "default" : answers[q.id] !== undefined ? "secondary" : "outline"}
              onClick={() => setActiveItem(q.id)}
              aria-label={`Go to question ${i + 1}`}
            >
              {i + 1}
            </Button>
          ))}
        </div>
        <p className="text-xs text-muted-foreground">Answered {answeredCount} of {quiz.questions.length}</p>
      </div>

      <Dialog open={confirm} onOpenChange={setConfirm}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Submit this attempt?</DialogTitle>
            <DialogDescription>
              You answered {answeredCount} of {quiz.questions.length} questions. {QUIZ_SCORES_MESSAGE}
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button variant="outline" onClick={() => setConfirm(false)}>Keep working</Button>
            <Button onClick={submitAttempt}>Submit</Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}

function QuizAttemptPage() {
  const { quizId } = useParams();
  const backendAssessmentId = quizId && /^\d+$/.test(quizId) ? Number(quizId) : undefined;
  return backendAssessmentId !== undefined
    ? <BackendQuizAttemptPage assessmentId={backendAssessmentId} />
    : <LegacyQuizAttemptPage />;
}

export default QuizAttemptPage;
