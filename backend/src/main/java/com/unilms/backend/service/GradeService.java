package com.unilms.backend.service;

import com.unilms.backend.model.Grade;
import com.unilms.backend.repository.AssessmentAnswerMapper;
import com.unilms.backend.repository.AssessmentAttemptMapper;
import com.unilms.backend.repository.AssessmentOptionMapper;
import com.unilms.backend.repository.AssignmentMapper;
import com.unilms.backend.repository.AssignmentSubmissionMapper;
import com.unilms.backend.repository.GradeMapper;
import com.unilms.backend.repository.VivaRecordMapper;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class GradeService {

    private final GradeMapper gradeMapper;
    private final AssignmentMapper assignmentMapper;
    private final AssignmentSubmissionMapper submissionMapper;
    private final AssessmentAttemptMapper attemptMapper;
    private final AssessmentAnswerMapper answerMapper;
    private final AssessmentOptionMapper optionMapper;
    private final AssessmentService assessmentService;
    private final VivaRecordMapper vivaRecordMapper;

    public Grade getGradeBySubmissionId(Long submissionId) {
        requireExistingSubmission(submissionId);
        return gradeMapper
            .findBySubmissionId(submissionId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    " Grade not found"
                )
            );
    }

    public Grade getGradeByAttemptId(Long attemptId) {
        requireExistingAttempt(attemptId);
        return gradeMapper
            .findByAttemptId(attemptId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Grade not found"
                )
            );
    }

    public Grade getGradeById(Long gradeId) {
        return gradeMapper
            .findById(gradeId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Grade not found"
                )
            );
    }

    @Transactional
    public Grade saveSubmissionGrade(Long submissionId, Grade grade, Long callerId) {
        var submission = submissionMapper
            .findByIdForUpdate(submissionId) // use to prevent concurrent grading of the same submission
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Submission not found"
                )
            );

        var assignment = assignmentMapper
            .findById(submission.getAssignmentId())
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Assignment not found"
                )
            );

        if (
            grade.getMarksAwarded() == null || // marks must not be NULL
            assignment.getMaxMarks().signum() < 0 || // max marks must not be negative (double check, already in DB)
            grade.getMarksAwarded().compareTo(assignment.getMaxMarks()) > 0 // marks must not exceed max marks (0=equal, 1=greater than, -1=less than)
        ) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Marks must be between zero and the maximum"
            );
        }

        var existing = gradeMapper
            .findBySubmissionIdForUpdate(submissionId)
            .orElse(null);
        var now = OffsetDateTime.now();
        grade.setSubmissionId(submissionId);
        grade.setAssessmentAttemptId(null);
        grade.setUpdatedBy(callerId);
        grade.setUpdatedAt(now);
        if (existing != null) {
            if (existing.getPublishedAt() != null) throwConflict(
                "Cannot update a published grade"
            );
            grade.setGradeId(existing.getGradeId());
            grade.setGradedBy(existing.getGradedBy());
            grade.setGradedAt(existing.getGradedAt());
            gradeMapper.update(grade);
        } else {
            // if there is no existing grade, then insert a new grade record
            grade.setGradedBy(callerId);
            grade.setGradedAt(now);
            gradeMapper.insert(grade);
        }
        submissionMapper.markSubmissionLocked(submissionId);
        return gradeMapper
            .findBySubmissionId(submissionId)
            .orElseThrow(() -> notFoundException("Grade"));
    }

    @Transactional
    public Grade saveAttemptGrade(Long attemptId, Grade grade, Long callerId) {
        var attemptDetails = attemptMapper
            .findAssessmentAttemptDetailsForUpdate(attemptId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Assessment Attempt not found"
                )
            );

        BigDecimal totalMarks = attemptDetails.getAssessmentMaxMarks();
        BigDecimal calculatedMarks = BigDecimal.ZERO;

        if ("project".equals(attemptDetails.getAssessmentKind())) {
            var viva = vivaRecordMapper.findByAttemptId(attemptId).orElse(null);
            if (viva != null) {
                calculatedMarks = "absent".equals(viva.getStatus())
                    ? BigDecimal.ZERO
                    : viva.getMarksAwarded();
            }
        } else {
            var questions = assessmentService.findQuestionsByAssessmentId(
                attemptDetails.getAssessmentId()
            );
            var questionShares = assessmentService.calculateQuestionMarkShares(
                attemptDetails.getAssessmentId()
            );
            var answersByQuestion = new java.util.HashMap<Long, com.unilms.backend.model.AssessmentAnswer>();
            for (var answer : answerMapper.findByAttemptId(attemptId)) {
                answersByQuestion.put(answer.getAssessmentQuestionId(), answer);
            }

            for (int i = 0; i < questions.size(); i++) {
                var question = questions.get(i);
                var answer = answersByQuestion.get(question.getAssessmentQuestionId());
                if (answer == null) continue;

                BigDecimal questionShare = questionShares.get(i);
                if ("mcq".equals(attemptDetails.getAssessmentMode())) {
                    if (answer.getAssessmentOptionId() == null) continue;
                    var selectedOption = optionMapper
                        .findById(answer.getAssessmentOptionId())
                        .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "The selected assessment option does not exist"
                        ));
                    if (!question.getAssessmentQuestionId().equals(selectedOption.getAssessmentQuestionId())) {
                        throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "The selected option does not belong to the answered question"
                        );
                    }
                    if (Boolean.TRUE.equals(selectedOption.getIsCorrect())) {
                        calculatedMarks = calculatedMarks.add(questionShare);
                    }
                } else {
                    BigDecimal answerMarks = answer.getMarksAwarded() == null
                        ? BigDecimal.ZERO
                        : answer.getMarksAwarded();
                    if (
                        answerMarks.signum() < 0 ||
                        answerMarks.compareTo(questionShare) > 0
                    ) {
                        throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Written-answer marks must be between zero and that question's share"
                        );
                    }
                    calculatedMarks = calculatedMarks.add(answerMarks);
                }
            }
        }

        if (
            calculatedMarks.signum() < 0 ||
            calculatedMarks.compareTo(totalMarks) > 0
        ) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Calculated marks exceed the assessment maximum"
            );
        }

        var existing = gradeMapper
            .findByAttemptIdForUpdate(attemptId)
            .orElse(null);
        var now = OffsetDateTime.now();
        grade.setSubmissionId(null);
        grade.setAssessmentAttemptId(attemptId);
        grade.setMarksAwarded(calculatedMarks);
        grade.setUpdatedBy(callerId);
        grade.setUpdatedAt(now);
        if (existing != null) {
            if (existing.getPublishedAt() != null) throwConflict(
                "Cannot update a published grade"
            );
            grade.setGradeId(existing.getGradeId());
            grade.setGradedBy(existing.getGradedBy());
            grade.setGradedAt(existing.getGradedAt());
            gradeMapper.update(grade);
        } else {
            grade.setGradedBy(callerId);
            grade.setGradedAt(now);
            gradeMapper.insert(grade);
        }
        return gradeMapper
            .findByAttemptId(attemptId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Grade not found"
                )
            );
    }

    @Transactional
    public Grade publishGrade(Long gradeId) {
        var gradeParent = gradeMapper
            .findById(gradeId)
            .orElseThrow(() -> notFoundException("Grade"));
        if (gradeParent.getAssessmentAttemptId() != null) {
            attemptMapper
                .findAssessmentAttemptDetailsForUpdate(gradeParent.getAssessmentAttemptId())
                .orElseThrow(() -> notFoundException("Assessment attempt"));
        }
        var grade = gradeMapper
            .findByIdForUpdate(gradeId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Grade not found"
                )
            );
        if (grade.getPublishedAt() != null) throwConflict(
            "Grade is already published"
        );

        if (grade.getSubmissionId() != null) {
            var submission = submissionMapper
                .findById(grade.getSubmissionId())
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Submission Attempt not found"
                    )
                );
            if (
                "physical".equals(submission.getSubmissionMode()) &&
                !vivaRecordMapper.existsBySubmissionId(
                    submission.getSubmissionId()
                )
            ) {
                throwConflict(
                    "A viva record is required before publishing this grade"
                );
            }
        } else {
            var attemptDetails = attemptMapper
                .findAssessmentAttemptDetails(grade.getAssessmentAttemptId())
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Assessment Attempt not found"
                    )
                );

            // if the assessment is a project, then a viva record is required before publishing the grade
            if (
                "project".equals(attemptDetails.getAssessmentKind()) &&
                !vivaRecordMapper.existsByAttemptId(attemptDetails.getAttemptId())
            ) {
                throwConflict(
                    "A viva record is required before publishing this grade"
                );
            }
        }
        if (gradeMapper.publishGrade(gradeId, OffsetDateTime.now()) == 0) {
            throw notFoundException("Grade");
        }
        return gradeMapper
            .findById(gradeId)
            .orElseThrow(() -> notFoundException("Grade"));
    }

    private void requireExistingSubmission(Long id) {
        if (submissionMapper.findById(id).isEmpty()) throw notFoundException(
            "Submission"
        );
    }

    private void requireExistingAttempt(Long id) {
        if (attemptMapper.findAssessmentAttemptDetails(id).isEmpty()) throw notFoundException(
            "Assessment attempt"
        );
    }

    private static void throwConflict(String message) {
        throw new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    private static ResponseStatusException notFoundException(String item) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, item + " not found");
    }
}
