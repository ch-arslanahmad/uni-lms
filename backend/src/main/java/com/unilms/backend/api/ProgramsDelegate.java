package com.unilms.backend.api;

import com.unilms.backend.dto.DtoMapper;
import com.unilms.backend.model.generated.Program;
import com.unilms.backend.model.generated.ProgramWrite;
import com.unilms.backend.service.ProgramService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProgramsDelegate implements ProgramsApiDelegate {

    private final ProgramService programService;
    private final DtoMapper dtoMapper;

    @Override
    public ResponseEntity<List<Program>> listPrograms(Long departmentId) {
        return ResponseEntity.ok(
            programService.find(null, departmentId).stream().map(dtoMapper::toDto).toList()
        );
    }

    @Override
    public ResponseEntity<Program> getProgram(Long programId) {
        return ResponseEntity.ok(dtoMapper.toDto(programService.getById(programId)));
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Program> createProgram(ProgramWrite body) {
        Long createdId = programService.create(dtoMapper.toModel(body));
        return ResponseEntity.status(HttpStatus.CREATED).body(dtoMapper.toDto(programService.getById(createdId)));
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Program> updateProgram(Long programId, ProgramWrite body) {
        return ResponseEntity.ok(
            dtoMapper.toDto(programService.update(programId, dtoMapper.toModel(body)))
        );
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteProgram(Long programId) {
        programService.delete(programId);
        return ResponseEntity.noContent().build();
    }
}
