package com.unilms.backend.api;

import com.unilms.backend.dto.DtoMapper;
import com.unilms.backend.model.generated.Semester;
import com.unilms.backend.model.generated.SemesterWrite;
import com.unilms.backend.service.SemesterService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SemestersDelegate implements SemestersApiDelegate {

    private final SemesterService semesterService;
    private final DtoMapper dtoMapper;

    @Override
    public ResponseEntity<List<Semester>> listSemesters(Boolean isCurrent) {
        return ResponseEntity.ok(
            semesterService.find(null, null, isCurrent).stream().map(dtoMapper::toDto).toList()
        );
    }

    @Override
    public ResponseEntity<Semester> getSemester(Long semesterId) {
        return ResponseEntity.ok(dtoMapper.toDto(semesterService.getById(semesterId)));
    }

    @Override
    public ResponseEntity<Semester> createSemester(SemesterWrite body) {
        var created = semesterService.create(dtoMapper.toModel(body));
        return ResponseEntity.status(HttpStatus.CREATED).body(dtoMapper.toDto(created));
    }

    @Override
    public ResponseEntity<Semester> updateSemester(Long semesterId, SemesterWrite body) {
        return ResponseEntity.ok(
            dtoMapper.toDto(semesterService.update(semesterId, dtoMapper.toModel(body)))
        );
    }

    @Override
    public ResponseEntity<Void> deleteSemester(Long semesterId) {
        semesterService.delete(semesterId);
        return ResponseEntity.noContent().build();
    }
}
