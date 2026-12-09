package com.unilms.backend.config.security;

import com.unilms.backend.dto.AssessmentAttemptDetails;
import com.unilms.backend.repository.AssessmentAttemptMapper;
import com.unilms.backend.repository.AssignmentMapper;
import com.unilms.backend.repository.AssignmentSubmissionMapper;
import com.unilms.backend.repository.GradeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Component
@RequiredArgsConstructor
public class GradeAccessService {

    private final SectionAccessService access;
    private final AssignmentSubmissionMapper submissions;
    private final AssignmentMapper assignments;
    private final AssessmentAttemptMapper attempts;
    private final GradeMapper grades;

    public boolean canReadSubmission(Long id) {
        if (access.isAdmin()) return true;
        var submission = submissions.findById(id).orElseThrow(() -> missing("Submission"));
        var assignment = assignments.findById(submission.getAssignmentId()).orElseThrow(() -> missing("Assignment"));
        return access.isSelf(submission.getStudentId()) || access.isTeacherOf(assignment.getSectionId());
    }

    public boolean canWriteSubmission(Long id) {
        if (access.isAdmin()) return true;
        var submission = submissions.findById(id).orElseThrow(() -> missing("Submission"));
        var assignment = assignments.findById(submission.getAssignmentId()).orElseThrow(() -> missing("Assignment"));
        return access.isTeacherOf(assignment.getSectionId());
    }

    public boolean isSubmissionOwner(Long id) {
        var submission = submissions.findById(id).orElseThrow(() -> missing("Submission"));
        return access.isSelf(submission.getStudentId());
    }

    public boolean canReadAttempt(Long id) {
        if (access.isAdmin()) return true;
        var attemptDetails = attempts.findAssessmentAttemptDetails(id).orElseThrow(() -> missing("Assessment attempt"));
        return access.isSelf(attemptDetails.getStudentId()) || access.isTeacherOf(attemptDetails.getSectionId());
    }

    public boolean canWriteAttempt(Long id) {
        if (access.isAdmin()) return true;
        var attemptDetails = attempts.findAssessmentAttemptDetails(id).orElseThrow(() -> missing("Assessment attempt"));
        return access.isTeacherOf(attemptDetails.getSectionId());
    }

    public boolean isAttemptOwner(Long id) {
        var attemptDetails = attempts.findAssessmentAttemptDetails(id).orElseThrow(() -> missing("Assessment attempt"));
        return access.isSelf(attemptDetails.getStudentId());
    }

    public boolean canManageGrade(Long id) {
        if (access.isAdmin()) return true;
        var grade = grades.findById(id).orElseThrow(() -> missing("Grade"));
        if (grade.getSubmissionId() != null) return canWriteSubmission(grade.getSubmissionId());
        return canWriteAttempt(grade.getAssessmentAttemptId());
    }

    private static ResponseStatusException missing(String item) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, item + " not found");
    }
}
