package com.unilms.backend.api;

import com.unilms.backend.dto.DtoMapper;
import com.unilms.backend.model.generated.TeacherSection;
import com.unilms.backend.model.generated.TeacherSectionWrite;
import com.unilms.backend.service.TeacherSectionService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TeacherSectionsDelegate implements TeacherSectionsApiDelegate {

    private final TeacherSectionService teacherSectionService;
    private final DtoMapper dtoMapper;

    @Override
    @PreAuthorize(
        "hasRole('ADMIN') or (#teacherId != null and @sectionAccessService.isSelf(#teacherId))"
    )
    public ResponseEntity<List<TeacherSection>> listTeacherSections(
        Long sectionId,
        Long teacherId
    ) {
        return ResponseEntity.ok(
            teacherSectionService.find(null, sectionId, teacherId).stream()
                .map(dtoMapper::toDto)
                .toList()
        );
    }

    @Override
    @PreAuthorize("@sectionAccessService.canReadTeacherSection(#teacherSectionId)")
    public ResponseEntity<TeacherSection> getTeacherSection(Long teacherSectionId) {
        return ResponseEntity.ok(
            dtoMapper.toDto(teacherSectionService.getById(teacherSectionId))
        );
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TeacherSection> createTeacherSection(TeacherSectionWrite body) {
        Long createdId = teacherSectionService.create(dtoMapper.toModel(body));
        return ResponseEntity.status(HttpStatus.CREATED).body(dtoMapper.toDto(teacherSectionService.getById(createdId)));
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteTeacherSection(Long teacherSectionId) {
        teacherSectionService.delete(teacherSectionId);
        return ResponseEntity.noContent().build();
    }
}
