package com.unilms.backend.api;

import com.unilms.backend.config.security.CourseworkAccessService;
import com.unilms.backend.dto.DtoMapper;
import com.unilms.backend.model.generated.Requirement;
import com.unilms.backend.model.generated.RequirementWrite;
import com.unilms.backend.service.AssignmentService;
import com.unilms.backend.service.RequirementService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RequirementsDelegate implements RequirementsApiDelegate {
    private final RequirementService requirementService;
    private final AssignmentService assignmentService;
    private final CourseworkAccessService courseworkAccessService;
    private final DtoMapper dtoMapper;

    @Override
    @PreAuthorize("@courseworkAccessService.canManageAssignment(#assignmentId)")
    public ResponseEntity<List<Requirement>> listRequirements(Long assignmentId) {
        assignmentService.getById(assignmentId);
        return ResponseEntity.ok(requirementService.findByAssignmentId(assignmentId).stream().map(dtoMapper::toDto).toList());
    }

    @Override
    @PreAuthorize("@courseworkAccessService.canManageAssignment(#assignmentId)")
    public ResponseEntity<Requirement> createRequirement(Long assignmentId, RequirementWrite write) {
        assignmentService.getById(assignmentId);
        var requirement = dtoMapper.toModel(write);
        requirement.setAssignmentId(assignmentId);
        Long id = requirementService.create(requirement);
        return ResponseEntity.status(HttpStatus.CREATED).body(dtoMapper.toDto(requirementService.getById(id)));
    }

    @Override
    @PreAuthorize("@courseworkAccessService.canManageRequirement(#requirementId)")
    public ResponseEntity<Requirement> updateRequirement(Long requirementId, RequirementWrite write) {
        return ResponseEntity.ok(dtoMapper.toDto(requirementService.update(requirementId, dtoMapper.toModel(write))));
    }

    @Override
    @PreAuthorize("@courseworkAccessService.canManageRequirement(#requirementId)")
    public ResponseEntity<Void> deleteRequirement(Long requirementId) {
        requirementService.delete(requirementId);
        return ResponseEntity.noContent().build();
    }
}
