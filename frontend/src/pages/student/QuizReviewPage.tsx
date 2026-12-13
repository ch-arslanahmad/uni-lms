import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import Breadcrumbs from "../../components/student/Breadcrumbs";
import { Button } from "../../components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "../../components/ui/card";
import { Empty, EmptyDescription, EmptyHeader, EmptyTitle } from "../../components/ui/empty";
import {
  getQuizAttempt,
  getStudentQuizzes,
  isWrittenQuestion,
  QUIZ_SCORES_MESSAGE,
  studentQuizApi,
  type StudentAssessment,
  type StudentAssessmentAnswer,
  type StudentAssessmentOption,
  type StudentAssessmentQuestion,
} from "../../api";
import { studentApi } from "../../api/student";

function BackendQuizReviewPage({ assessmentId }: { assessmentId: number }) {
  const [assessment, setAssessment] = useState<StudentAssessment>();
  const [questions, setQuestions] = useState<StudentAssessmentQuestion[]>([]);
  const [options, setOptions] = useState<Record<number, StudentAssessmentOption[]>>({});
  const [answers, setAnswers] = useState<StudentAssessmentAnswer[]>([]);
  const [submitted, setSubmitted] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string>();

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setError(undefined);
    void Promise.all([
      studentQuizApi.getAssessment(assessmentId),
      studentQuizApi.listQuestions(assessmentId),
      studentQuizApi.getMyAttempt(assessmentId),
    ]).then(async ([loadedAssessment, loadedQuestions, attempt]) => {
      if (!attempt) {
        if (!cancelled) {
          setAssessment(loadedAssessment);
          setQuestions(loadedQuestions);
          setAnswers([]);
          setSubmitted(false);
        }
        return;
      }
      const [loadedAnswers, optionEntries] = await Promise.all([
        studentApi.listAnswers(attempt.assessmentAttemptId),
        Promise.all(loadedQuestions.map(async (question) => [
          question.assessmentQuestionId,
          await studentQuizApi.listOptions(question.assessmentQuestionId),
        ] as const)),
      ]);
      if (!cancelled) {
        setAssessment(loadedAssessment);
        setQuestions(loadedQuestions);
        setOptions(Object.fromEntries(optionEntries));
        setAnswers(loadedAnswers as StudentAssessmentAnswer[]);
        setSubmitted(Boolean(attempt.submittedAt));
      }
    }).catch((reason: unknown) => {
      if (!cancelled) setError(reason instanceof Error ? reason.message : "Unable to load assessment results.");
    }).finally(() => {
      if (!cancelled) setLoading(false);
    });
    return () => { cancelled = true; };
  }, [assessmentId]);

  if (loading) return <div className="mx-auto max-w-5xl px-4 py-8">Loading assessment results…</div>;
  if (error) return <div role="alert" className="mx-auto max-w-5xl px-4 py-8 text-destructive">Unable to load results: {error}</div>;
  if (!assessment) return <div className="mx-auto max-w-5xl px-4 py-8">Assessment not found.</div>;

  const answerByQuestion = new Map(answers.map((answer) => [answer.assessmentQuestionId, answer]));
  const score = answers.reduce((total, answer) => total + (answer.marksAwarded ?? 0), 0);

  return (
    <div className="mx-auto max-w-5xl space-y-6 px-4 py-8 sm:px-6">
      <Breadcrumbs items={[{ label: "My subjects", to: "/student/courses" }, { label: assessment.title, to: `/student/quizzes/${assessmentId}` }, { label: "Review" }]} />
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">{assessment.title} - Results</h1>
          <p className="text-sm text-muted-foreground">
            {submitted ? `Marks awarded: ${score.toFixed(2)} / ${assessment.maxMarks.toFixed(2)}` : "Attempt is not submitted yet."}
          </p>
        </div>
        <Link to={`/student/quizzes/${assessmentId}`}><Button variant="outline" size="sm">Back to summary</Button></Link>
      </div>

      {!submitted ? (
        <Empty>
          <EmptyHeader>
            <EmptyTitle>{answers.length === 0 ? "No attempt to review" : "Attempt not submitted"}</EmptyTitle>
            <EmptyDescription>
              {answers.length === 0 ? "No saved answers were found for this assessment." : "Submit your attempt before viewing its results."}
            </EmptyDescription>
          </EmptyHeader>
        </Empty>
      ) : questions.map((question, index) => {
        const answer = answerByQuestion.get(question.assessmentQuestionId);
        const selectedOption = (options[question.assessmentQuestionId] ?? []).find(
          (option) => option.assessmentOptionId === answer?.assessmentOptionId,
        );
        const isWritten = (options[question.assessmentQuestionId] ?? []).length === 0;
        return (
          <Card key={question.assessmentQuestionId}>
            <CardHeader><CardTitle className="text-base">{index + 1}. {question.prompt}</CardTitle></CardHeader>
            <CardContent className="space-y-2 text-sm">
              {isWritten ? (
                <>
                  <p>Your answer: <span className="whitespace-pre-wrap">{answer?.textAnswer || "No answer"}</span></p>
                  <p className="text-muted-foreground">
                    {(answer?.marksAwarded ?? 0) > 0 ? `Marks awarded: ${answer?.marksAwarded}` : "Written answer grading may still be pending."}
                  </p>
                </>
              ) : (
                <>
                  <p>Selected answer: {selectedOption?.label ?? "No answer"}</p>
                  <p className="text-muted-foreground">Marks awarded: {answer?.marksAwarded ?? 0}</p>
                </>
              )}
            </CardContent>
          </Card>
        );
      })}
      {submitted && <p className="text-xs text-muted-foreground">{QUIZ_SCORES_MESSAGE}</p>}
    </div>
  );
}

function LegacyQuizReviewPage() {
  const { quizId } = useParams();
  const quiz = getStudentQuizzes().find((q) => q.id === quizId);
  if (!quiz) return <div className="mx-auto max-w-5xl px-4 py-8">Quiz not found.</div>;

  const hasWritten = quiz.questions.some(isWrittenQuestion);
  const attempt = getQuizAttempt(quiz);
  const answers = attempt?.answers ?? {};
  const score = attempt?.score ?? quiz.grade;

  return (
    <div className="mx-auto max-w-5xl space-y-6 px-4 py-8 sm:px-6">
      <Breadcrumbs items={[{ label: "My subjects", to: "/student/courses" }, { label: quiz.title, to: `/student/quizzes/${quiz.id}` }, { label: "Review" }]} />
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">{quiz.title} - Results</h1>
          <p className="text-sm text-muted-foreground">
            {attempt
              ? hasWritten
                ? `Auto-graded score: ${score.toFixed(2)} / ${quiz.max.toFixed(2)} (written answers graded by teacher)`
                : `Score: ${score.toFixed(2)} / ${quiz.max.toFixed(2)}`
              : QUIZ_SCORES_MESSAGE}
          </p>
        </div>
        <Link to={`/student/quizzes/${quiz.id}`}><Button variant="outline" size="sm">Back to summary</Button></Link>
      </div>

      {!attempt ? (
        <Empty><EmptyHeader><EmptyTitle>No attempt to review</EmptyTitle><EmptyDescription>No submitted answers were found for this assessment. Open the assessment to start an attempt.</EmptyDescription></EmptyHeader></Empty>
      ) : quiz.questions.map((question, index) => {
        const written = isWrittenQuestion(question);
        const selected = answers[question.id];
        const correct = selected === question.answer;
        return (
          <Card key={question.id} className={written ? undefined : correct ? "border-green-300" : "border-red-300"}>
            <CardHeader><CardTitle className="text-base">{index + 1}. {question.text}</CardTitle></CardHeader>
            <CardContent className="space-y-2 text-sm">
              {written ? <><p>Your answer: <span className="whitespace-pre-wrap">{typeof selected === "string" && selected.trim() ? selected : "No answer"}</span></p><p className="text-muted-foreground">Awaiting teacher grading · {question.points} marks</p></> : <><p>Selected: <span className={correct ? "text-green-700" : "text-red-700"}>{selected !== undefined ? question.options[Number(selected)] : "No answer"}</span></p><p>Correct: <span className="font-medium">{question.options[question.answer]}</span></p><p>Points: {correct ? question.points : 0} / {question.points}</p></>}
            </CardContent>
          </Card>
        );
      })}
    </div>
  );
}

function QuizReviewPage() {
  const { quizId } = useParams();
  const assessmentId = quizId && /^\d+$/.test(quizId) ? Number(quizId) : undefined;
  return assessmentId !== undefined
    ? <BackendQuizReviewPage assessmentId={assessmentId} />
    : <LegacyQuizReviewPage />;
}

export default QuizReviewPage;
