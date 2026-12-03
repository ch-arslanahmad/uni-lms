package com.unilms.backend.api;

import com.unilms.backend.dto.DtoMapper;
import com.unilms.backend.model.generated.TeacherSection;
import com.unilms.backend.model.generated.TeacherSectionWrite;
import com.unilms.backend.service.TeacherSectionService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TeacherSectionsDelegate implements TeacherSectionsApiDelegate {

    private final TeacherSectionService teacherSectionService;
    private final DtoMapper dtoMapper;

    @Override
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
    public ResponseEntity<TeacherSection> getTeacherSection(Long teacherSectionId) {
        return ResponseEntity.ok(
            dtoMapper.toDto(teacherSectionService.getById(teacherSectionId))
        );
    }

    @Override
    public ResponseEntity<TeacherSection> createTeacherSection(TeacherSectionWrite body) {
        var created = teacherSectionService.create(dtoMapper.toModel(body));
        return ResponseEntity.status(HttpStatus.CREATED).body(dtoMapper.toDto(created));
    }

    @Override
    public ResponseEntity<Void> deleteTeacherSection(Long teacherSectionId) {
        teacherSectionService.delete(teacherSectionId);
        return ResponseEntity.noContent().build();
    }
}
