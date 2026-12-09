package com.unilms.backend.service;

import com.unilms.backend.model.AssessmentAnswer;
import com.unilms.backend.repository.AssessmentAnswerMapper;
import com.unilms.backend.repository.AssessmentAttemptMapper;
import com.unilms.backend.repository.AssessmentOptionMapper;
import com.unilms.backend.repository.GradeMapper;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AssessmentAnswerService {

    private final AssessmentAnswerMapper answers;
    private final AssessmentAttemptMapper attempts;
    private final AssessmentOptionMapper options;
    private final GradeMapper grades;
    private final AssessmentService assessments;

    public List<AssessmentAnswer> findByAttemptId(Long attemptId) {
        requireAttempt(attemptId);
        return answers.findByAttemptId(attemptId);
    }

    @Transactional
    public AssessmentAnswer saveStudentAnswer(Long attemptId, Long questionId, AssessmentAnswer answer) {
        var attempt = requireOpenAttempt(attemptId);
        var question = assessments.getQuestionById(questionId);
        if (!question.getAssessmentId().equals(attempt.getAssessmentId())) {
            throw notFound("Assessment question");
        }

        var assessment = assessments.getById(attempt.getAssessmentId());
        if ("mcq".equals(assessment.getMode())) {
            if (answer.getAssessmentOptionId() == null || answer.getTextAnswer() != null) {
                throw badRequest("MCQ answers must contain one selected option and no text answer");
            }
            var option = options.findById(answer.getAssessmentOptionId())
                .orElseThrow(() -> notFound("Assessment option"));
            if (!option.getAssessmentQuestionId().equals(questionId)) {
                throw badRequest("The selected option does not belong to this question");
            }
        } else if ("paper".equals(assessment.getMode())) {
            if (answer.getAssessmentOptionId() != null || answer.getTextAnswer() == null) {
                throw badRequest("Written answers must contain text and no selected option");
            }
        } else {
            throw conflict("Upload assessments accept files through the attempt-files route");
        }

        answer.setAssessmentAttemptId(attemptId);
        answer.setAssessmentQuestionId(questionId);
        answer.setMarksAwarded(BigDecimal.ZERO);

        var existing = answers.findByAttemptAndQuestion(attemptId, questionId).orElse(null);
        if (existing == null) {
            answers.insert(answer);
            return answer;
        }
        answer.setAssessmentAnswerId(existing.getAssessmentAnswerId());
        answer.setMarksAwarded(existing.getMarksAwarded());
        answer.setComment(existing.getComment());
        answers.update(answer);
        return answer;
    }

    @Transactional
    public AssessmentAnswer markWrittenAnswer(Long attemptId, Long questionId, BigDecimal marks, String comment) {
        attempts.findAssessmentAttemptDetailsForUpdate(attemptId)
            .orElseThrow(() -> notFound("Assessment attempt"));
        var attempt = requireAttempt(attemptId);
        if (attempt.getSubmittedAt() == null) {
            throw conflict("An answer can only be marked after the attempt is submitted");
        }
        var existingGrade = grades.findByAttemptIdForUpdate(attemptId).orElse(null);
        if (existingGrade != null && existingGrade.getPublishedAt() != null) {
            throw conflict("Cannot change answer marks after the attempt grade is published");
        }
        var question = assessments.getQuestionById(questionId);
        if (!question.getAssessmentId().equals(attempt.getAssessmentId())) {
            throw notFound("Assessment question");
        }
        var assessment = assessments.getById(attempt.getAssessmentId());
        if (!"paper".equals(assessment.getMode())) {
            throw conflict("Only written paper answers can be marked");
        }
        if (marks == null || marks.signum() < 0) {
            throw badRequest("Marks must be zero or greater");
        }
        var questions = assessments.findQuestionsByAssessmentId(attempt.getAssessmentId());
        int questionIndex = java.util.stream.IntStream.range(0, questions.size())
            .filter(index -> questions.get(index).getAssessmentQuestionId().equals(questionId))
            .findFirst()
            .orElseThrow(() -> notFound("Assessment question"));
        BigDecimal questionShare = assessments
            .calculateQuestionMarkShares(attempt.getAssessmentId())
            .get(questionIndex);
        if (marks.compareTo(questionShare) > 0) {
            throw badRequest("Marks cannot exceed this question's share of " + questionShare);
        }

        var answer = answers.findByAttemptAndQuestion(attemptId, questionId)
            .orElseThrow(() -> notFound("Assessment answer"));
        answer.setMarksAwarded(marks);
        answer.setComment(comment);
        answers.update(answer);
        return answer;
    }

    private com.unilms.backend.model.AssessmentAttempt requireOpenAttempt(Long attemptId) {
        var details = attempts.findAssessmentAttemptDetailsForUpdate(attemptId)
            .orElseThrow(() -> notFound("Assessment attempt"));
        var attempt = attempts.findById(attemptId).orElseThrow(() -> notFound("Assessment attempt"));
        var now = OffsetDateTime.now();
        if (attempt.getSubmittedAt() != null) {
            throw conflict("The assessment attempt is already submitted");
        }
        if (now.isBefore(details.getAssessmentOpensAt()) || now.isAfter(details.getAssessmentDeadline())) {
            throw conflict("The assessment answer window is closed");
        }
        return attempt;
    }

    private com.unilms.backend.model.AssessmentAttempt requireAttempt(Long attemptId) {
        attempts.findAssessmentAttemptDetails(attemptId)
            .orElseThrow(() -> notFound("Assessment attempt"));
        return attempts.findById(attemptId)
            .orElseThrow(() -> notFound("Assessment attempt"));
    }

    private static ResponseStatusException notFound(String resource) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, resource + " not found");
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
