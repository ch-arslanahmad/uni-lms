package com.unilms.backend.api;

import com.unilms.backend.config.security.CourseworkAccessService;
import com.unilms.backend.config.security.SectionAccessService;
import com.unilms.backend.dto.DtoMapper;
import com.unilms.backend.model.generated.DeadlineExtension;
import com.unilms.backend.model.generated.DeadlineExtensionWrite;
import com.unilms.backend.service.DeadlineExtensionService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DeadlineExtensionsDelegate implements DeadlineExtensionsApiDelegate {
    private final DeadlineExtensionService extensionService;
    private final CourseworkAccessService courseworkAccessService;
    private final SectionAccessService sectionAccessService;
    private final DtoMapper dtoMapper;

    @Override
    @PreAuthorize("@courseworkAccessService.canManageExtensionsForAssignment(#assignmentId)")
    public ResponseEntity<List<DeadlineExtension>> listDeadlineExtensions(Long assignmentId) {
        return ResponseEntity.ok(extensionService.findByAssignmentId(assignmentId).stream().map(dtoMapper::toDto).toList());
    }

    @Override
    @PreAuthorize("@courseworkAccessService.canManageExtensionsForAssignment(#assignmentId)")
    public ResponseEntity<DeadlineExtension> createDeadlineExtension(Long assignmentId, DeadlineExtensionWrite write) {
        var extension = dtoMapper.toModel(write);
        extension.setAssignmentId(assignmentId);
        extension.setApprovedBy(sectionAccessService.getCurrentUserId());
        Long id = extensionService.create(extension);
        return ResponseEntity.status(HttpStatus.CREATED).body(dtoMapper.toDto(extensionService.getById(id)));
    }

    @Override
    @PreAuthorize("@courseworkAccessService.canManageExtension(#deadlineExtensionId)")
    public ResponseEntity<DeadlineExtension> updateDeadlineExtension(Long deadlineExtensionId, DeadlineExtensionWrite write) {
        return ResponseEntity.ok(dtoMapper.toDto(extensionService.update(deadlineExtensionId, dtoMapper.toModel(write))));
    }

    @Override
    @PreAuthorize("@courseworkAccessService.canManageExtension(#deadlineExtensionId)")
    public ResponseEntity<Void> deleteDeadlineExtension(Long deadlineExtensionId) {
        extensionService.delete(deadlineExtensionId);
        return ResponseEntity.noContent().build();
    }
}
