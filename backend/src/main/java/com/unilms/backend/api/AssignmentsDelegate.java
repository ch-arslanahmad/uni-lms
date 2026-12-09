package com.unilms.backend.api;

import com.unilms.backend.config.security.CourseworkAccessService;
import com.unilms.backend.config.security.SectionAccessService;
import com.unilms.backend.dto.DtoMapper;
import com.unilms.backend.model.generated.Assignment;
import com.unilms.backend.model.generated.AssignmentWrite;
import com.unilms.backend.service.AssignmentService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AssignmentsDelegate implements AssignmentsApiDelegate {
    private final AssignmentService assignmentService;
    private final CourseworkAccessService courseworkAccessService;
    private final SectionAccessService sectionAccessService;
    private final DtoMapper dtoMapper;

    @Override
    @PreAuthorize("@sectionAccessService.canReadSection(#sectionId)")
    public ResponseEntity<List<Assignment>> listAssignments(Long sectionId) {
        return ResponseEntity.ok(assignmentService.findBySectionId(sectionId).stream().map(dtoMapper::toDto).toList());
    }

    @Override
    @PreAuthorize("@courseworkAccessService.canCreateAssignmentInSection(#sectionId)")
    public ResponseEntity<Assignment> createAssignment(Long sectionId, AssignmentWrite write) {
        var assignment = dtoMapper.toModel(write);
        assignment.setSectionId(sectionId);
        assignment.setCreatedBy(sectionAccessService.getCurrentUserId());
        Long id = assignmentService.create(sectionId, assignment);
        return ResponseEntity.status(HttpStatus.CREATED).body(dtoMapper.toDto(assignmentService.getById(id)));
    }

    @Override
    @PreAuthorize("@courseworkAccessService.canReadAssignment(#assignmentId)")
    public ResponseEntity<Assignment> getAssignment(Long assignmentId) {
        return ResponseEntity.ok(dtoMapper.toDto(assignmentService.getById(assignmentId)));
    }

    @Override
    @PreAuthorize("@courseworkAccessService.canManageAssignment(#assignmentId)")
    public ResponseEntity<Assignment> updateAssignment(Long assignmentId, AssignmentWrite write) {
        return ResponseEntity.ok(dtoMapper.toDto(assignmentService.update(assignmentId, dtoMapper.toModel(write))));
    }

    @Override
    @PreAuthorize("@courseworkAccessService.canManageAssignment(#assignmentId)")
    public ResponseEntity<Void> deleteAssignment(Long assignmentId) {
        assignmentService.delete(assignmentId);
        return ResponseEntity.noContent().build();
    }
}
