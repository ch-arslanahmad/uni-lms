package com.unilms.backend.service;

import com.unilms.backend.config.security.SectionAccessService;
import com.unilms.backend.model.AssignmentSubmission;
import com.unilms.backend.repository.AssignmentSubmissionMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AssignmentSubmissionService {

    private final AssignmentSubmissionMapper assignmentSubmissionMapper;
    private final SectionAccessService sectionAccessService;

    public List<AssignmentSubmission> findByAssignmentId(Long assignmentId) {
        return assignmentSubmissionMapper.findByAssignmentId(assignmentId);
    }

    public AssignmentSubmission getByAssignmentIdAndStudentId(Long assignmentId, Long studentId) {
        return assignmentSubmissionMapper.findByAssignmentIdAndStudentId(assignmentId, studentId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Submission not found"
                )
            );
    }

    public AssignmentSubmission getById(Long submissionId) {
        return assignmentSubmissionMapper.findById(submissionId).orElseThrow(() ->
            new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Submission not found"
            )
        );
    }

    public Long create(AssignmentSubmission submission) {
        if (submission.getStudentId() == null) {
            submission.setStudentId(sectionAccessService.getCurrentUserId());
        }
        assignmentSubmissionMapper.insert(submission);
        return submission.getSubmissionId();
    }

    public AssignmentSubmission update(Long submissionId, AssignmentSubmission submission) {
        var existing = getById(submissionId);
        if (Boolean.TRUE.equals(existing.getIsLocked())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Submission is locked");
        }
        submission.setSubmissionId(submissionId);
        submission.setAssignmentId(existing.getAssignmentId());
        submission.setStudentId(existing.getStudentId());
        submission.setIsLocked(existing.getIsLocked());
        if (assignmentSubmissionMapper.update(submission) == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Submission not found"
            );
        }
        return getById(submissionId);
    }

    public void delete(Long submissionId) {
        if (assignmentSubmissionMapper.delete(submissionId) == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Submission not found"
            );
        }
    }
}
