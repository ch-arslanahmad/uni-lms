package com.unilms.backend.api;

import com.unilms.backend.config.security.SectionAccessService;
import com.unilms.backend.dto.DtoMapper;
import com.unilms.backend.model.generated.Section;
import com.unilms.backend.model.generated.SectionWrite;
import com.unilms.backend.service.SectionService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SectionsDelegate implements SectionsApiDelegate {

    private final SectionService sectionService;
    private final SectionAccessService sectionAccessService;
    private final DtoMapper dtoMapper;

    @Override
    public ResponseEntity<List<Section>> listSections(
        Long subjectId,
        Long semesterId,
        Long programId
    ) {
        return ResponseEntity.ok(
            sectionAccessService
                .findReadableSections(semesterId, programId, subjectId)
                .stream()
                .map(dtoMapper::toDto)
                .toList()
        );
    }

    @Override
    @PreAuthorize("@sectionAccessService.canReadSection(#sectionId)")
    public ResponseEntity<Section> getSection(Long sectionId) {
        return ResponseEntity.ok(dtoMapper.toDto(sectionService.getById(sectionId)));
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Section> createSection(SectionWrite body) {
        Long createdId = sectionService.create(dtoMapper.toModel(body));
        return ResponseEntity.status(HttpStatus.CREATED).body(dtoMapper.toDto(sectionService.getById(createdId)));
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Section> updateSection(Long sectionId, SectionWrite body) {
        return ResponseEntity.ok(
            dtoMapper.toDto(sectionService.update(sectionId, dtoMapper.toModel(body)))
        );
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteSection(Long sectionId) {
        sectionService.delete(sectionId);
        return ResponseEntity.noContent().build();
    }
}
