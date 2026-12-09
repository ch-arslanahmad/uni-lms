package com.unilms.backend.api;

import com.unilms.backend.dto.DtoMapper;
import com.unilms.backend.model.generated.Subject;
import com.unilms.backend.model.generated.SubjectWrite;
import com.unilms.backend.service.SubjectService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SubjectsDelegate implements SubjectsApiDelegate {

    private final SubjectService subjectService;
    private final DtoMapper dtoMapper;

    @Override
    public ResponseEntity<List<Subject>> listSubjects(Long departmentId) {
        return ResponseEntity.ok(
            subjectService.find(null, null, departmentId).stream().map(dtoMapper::toDto).toList()
        );
    }

    @Override
    public ResponseEntity<Subject> getSubject(Long subjectId) {
        return ResponseEntity.ok(dtoMapper.toDto(subjectService.getById(subjectId)));
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Subject> createSubject(SubjectWrite body) {
        Long createdId = subjectService.create(dtoMapper.toModel(body));
        return ResponseEntity.status(HttpStatus.CREATED).body(dtoMapper.toDto(subjectService.getById(createdId)));
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Subject> updateSubject(Long subjectId, SubjectWrite body) {
        return ResponseEntity.ok(
            dtoMapper.toDto(subjectService.update(subjectId, dtoMapper.toModel(body)))
        );
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteSubject(Long subjectId) {
        subjectService.delete(subjectId);
        return ResponseEntity.noContent().build();
    }
}
