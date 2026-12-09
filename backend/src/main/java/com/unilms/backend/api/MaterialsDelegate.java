package com.unilms.backend.api;

import com.unilms.backend.config.security.SectionAccessService;
import com.unilms.backend.dto.DtoMapper;
import com.unilms.backend.model.generated.CourseMaterial;
import com.unilms.backend.model.generated.CourseMaterialWrite;
import com.unilms.backend.service.CourseMaterialService;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MaterialsDelegate implements MaterialsApiDelegate {

    private final CourseMaterialService materialService;
    private final SectionAccessService sectionAccessService;
    private final DtoMapper dtoMapper;

    @Override
    @PreAuthorize("@sectionAccessService.canReadSection(#sectionId)")
    public ResponseEntity<List<CourseMaterial>> listMaterials(Long sectionId) {
        return ResponseEntity.ok(
            materialService
                .findBySectionId(sectionId)
                .stream()
                .map(dtoMapper::toDto)
                .toList()
        );
    }

    @Override
    @PreAuthorize("@sectionAccessService.isTeacherOf(#sectionId)")
    public ResponseEntity<CourseMaterial> createMaterial(
        Long sectionId,
        CourseMaterialWrite courseMaterialWrite
    ) {
        var model = dtoMapper.toModel(courseMaterialWrite);
        model.setSectionId(sectionId);
        model.setUploadedBy(sectionAccessService.getCurrentUserId());
        model.setCreatedAt(OffsetDateTime.now());
        Long createdId = materialService.create(model);
        return ResponseEntity.status(HttpStatus.CREATED).body(
            dtoMapper.toDto(materialService.getById(createdId))
        );
    }

    @Override
    @PreAuthorize("@sectionAccessService.canManageMaterial(#materialId)")
    public ResponseEntity<Void> deleteMaterial(Long materialId) {
        materialService.delete(materialId);
        return ResponseEntity.noContent().build();
    }
}
