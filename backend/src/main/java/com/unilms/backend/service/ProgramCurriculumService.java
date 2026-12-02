package com.unilms.backend.service;

import com.unilms.backend.model.ProgramCurriculum;
import com.unilms.backend.repository.ProgramCurriculumMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class ProgramCurriculumService {

    private final ProgramCurriculumMapper programCurriculumMapper;

    public List<ProgramCurriculum> find(
        Long programCurriculumId,
        Long programId,
        Long subjectId,
        Integer programSemesterNo
    ) {
        return programCurriculumMapper.find(programCurriculumId, programId, subjectId, programSemesterNo);
    }

    public ProgramCurriculum getById(Long programCurriculumId) {
        return programCurriculumMapper.find(programCurriculumId, null, null, null).stream()
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Program curriculum not found"));
    }

    public ProgramCurriculum create(ProgramCurriculum entry) {
        programCurriculumMapper.insert(entry);
        return getById(entry.getProgramCurriculumId());
    }

    public void delete(Long programCurriculumId) {
        if (programCurriculumMapper.delete(programCurriculumId) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Program curriculum not found");
        }
    }
}
