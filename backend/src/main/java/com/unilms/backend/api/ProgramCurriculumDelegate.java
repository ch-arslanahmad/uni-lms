package com.unilms.backend.api;

import com.unilms.backend.dto.DtoMapper;
import com.unilms.backend.model.generated.ProgramCurriculum;
import com.unilms.backend.model.generated.ProgramCurriculumWrite;
import com.unilms.backend.service.ProgramCurriculumService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProgramCurriculumDelegate implements ProgramCurriculumApiDelegate {

    private final ProgramCurriculumService programCurriculumService;
    private final DtoMapper dtoMapper;

    @Override
    public ResponseEntity<List<ProgramCurriculum>> listProgramCurricula(
        Long programId,
        Long subjectId
    ) {
        return ResponseEntity.ok(
            programCurriculumService
                .find(null, programId, subjectId, null)
                .stream()
                .map(dtoMapper::toDto)
                .toList()
        );
    }

    @Override
    public ResponseEntity<ProgramCurriculum> getProgramCurriculum(
        Long programCurriculumId
    ) {
        return ResponseEntity.ok(
            dtoMapper.toDto(
                programCurriculumService.getById(programCurriculumId)
            )
        );
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProgramCurriculum> createProgramCurriculum(
        ProgramCurriculumWrite body
    ) {
        Long createdId = programCurriculumService.create(dtoMapper.toModel(body));
        return ResponseEntity.status(HttpStatus.CREATED).body(
            dtoMapper.toDto(programCurriculumService.getById(createdId))
        );
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteProgramCurriculum(
        Long programCurriculumId
    ) {
        programCurriculumService.delete(programCurriculumId);
        return ResponseEntity.noContent().build();
    }
}
