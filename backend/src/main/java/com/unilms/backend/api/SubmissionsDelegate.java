package com.unilms.backend.api;

import com.unilms.backend.config.security.CourseworkAccessService;
import com.unilms.backend.dto.DtoMapper;
import com.unilms.backend.model.generated.AssignmentSubmission;
import com.unilms.backend.model.generated.AssignmentSubmissionWrite;
import com.unilms.backend.service.AssignmentSubmissionService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SubmissionsDelegate implements SubmissionsApiDelegate {
    private final AssignmentSubmissionService submissionService;
    private final CourseworkAccessService courseworkAccessService;
    private final DtoMapper dtoMapper;

    @Override
    @PreAuthorize("@courseworkAccessService.canListSubmissions(#assignmentId)")
    public ResponseEntity<List<AssignmentSubmission>> listSubmissions(Long assignmentId) {
        return ResponseEntity.ok(submissionService.findByAssignmentId(assignmentId).stream().map(dtoMapper::toDto).toList());
    }

    @Override
    @PreAuthorize("@courseworkAccessService.canCreateSubmission(#assignmentId)")
    public ResponseEntity<AssignmentSubmission> createSubmission(Long assignmentId, AssignmentSubmissionWrite write) {
        var submission = dtoMapper.toModel(write);
        submission.setAssignmentId(assignmentId);
        Long id = submissionService.create(submission);
        return ResponseEntity.status(HttpStatus.CREATED).body(dtoMapper.toDto(submissionService.getById(id)));
    }

    @Override
    @PreAuthorize("@courseworkAccessService.canReadSubmission(#submissionId)")
    public ResponseEntity<AssignmentSubmission> getSubmission(Long submissionId) {
        return ResponseEntity.ok(dtoMapper.toDto(submissionService.getById(submissionId)));
    }

    @Override
    @PreAuthorize("@courseworkAccessService.canUpdateSubmission(#submissionId)")
    public ResponseEntity<AssignmentSubmission> updateSubmission(Long submissionId, AssignmentSubmissionWrite write) {
        return ResponseEntity.ok(dtoMapper.toDto(submissionService.update(submissionId, dtoMapper.toModel(write))));
    }
}
