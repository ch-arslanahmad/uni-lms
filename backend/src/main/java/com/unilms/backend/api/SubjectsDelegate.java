package com.unilms.backend.api;

import com.unilms.backend.dto.DtoMapper;
import com.unilms.backend.model.generated.Subject;
import com.unilms.backend.model.generated.SubjectWrite;
import com.unilms.backend.service.SubjectService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
    public ResponseEntity<Subject> createSubject(SubjectWrite body) {
        var created = subjectService.create(dtoMapper.toModel(body));
        return ResponseEntity.status(HttpStatus.CREATED).body(dtoMapper.toDto(created));
    }

    @Override
    public ResponseEntity<Subject> updateSubject(Long subjectId, SubjectWrite body) {
        return ResponseEntity.ok(
            dtoMapper.toDto(subjectService.update(subjectId, dtoMapper.toModel(body)))
        );
    }

    @Override
    public ResponseEntity<Void> deleteSubject(Long subjectId) {
        subjectService.delete(subjectId);
        return ResponseEntity.noContent().build();
    }
}
