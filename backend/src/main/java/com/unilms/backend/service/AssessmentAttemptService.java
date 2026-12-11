package com.unilms.backend.service;

import com.unilms.backend.model.AssessmentAttempt;
import com.unilms.backend.repository.AssessmentAttemptMapper;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AssessmentAttemptService {

    private final AssessmentAttemptMapper attempts;
    private final AssessmentService assessments;

    public List<AssessmentAttempt> findByAssessmentId(Long assessmentId) {
        assessments.getById(assessmentId);
        return attempts.findByAssessmentId(assessmentId);
    }

    public java.util.Optional<AssessmentAttempt> findByAssessmentAndStudent(Long assessmentId, Long studentId) {
        assessments.getById(assessmentId);
        return attempts.findByAssessmentAndStudent(assessmentId, studentId);
    }

    public AssessmentAttempt getById(Long attemptId) {
        return attempts.findById(attemptId).orElseThrow(() -> notFound("Assessment attempt"));
    }

    @Transactional
    public AssessmentAttempt createForStudent(Long assessmentId, Long studentId) {
        var assessment = assessments.getById(assessmentId);
        var now = OffsetDateTime.now();
        if (now.isBefore(assessment.getOpensAt()) || now.isAfter(assessment.getDeadline())) {
            throw conflict("The assessment is not currently open");
        }

        var attempt = new AssessmentAttempt();
        attempt.setAssessmentId(assessmentId);
        attempt.setStudentId(studentId);
        attempts.insert(attempt);
        return attempt;
    }

    @Transactional
    public AssessmentAttempt submit(Long attemptId) {
        var attemptDetails = attempts.findAssessmentAttemptDetailsForUpdate(attemptId)
            .orElseThrow(() -> notFound("Assessment attempt"));
        var attempt = getById(attemptId);
        if (attempt.getSubmittedAt() != null) {
            throw conflict("Assessment attempt is already submitted");
        }

        var now = OffsetDateTime.now();
        if (now.isBefore(attemptDetails.getAssessmentOpensAt()) || now.isAfter(attemptDetails.getAssessmentDeadline())) {
            throw conflict("The assessment submission window is closed");
        }

        attempt.setSubmittedAt(now);
        if (attempts.markSubmitted(attempt) == 0) {
            throw conflict("Assessment attempt is already submitted");
        }
        return getById(attemptId);
    }

    private static ResponseStatusException notFound(String resource) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, resource + " not found");
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
