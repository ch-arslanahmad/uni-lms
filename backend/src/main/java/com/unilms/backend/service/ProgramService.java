package com.unilms.backend.service;

import com.unilms.backend.model.Program;
import com.unilms.backend.repository.ProgramMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class ProgramService {

    private final ProgramMapper programMapper;

    public List<Program> find(Long programId, Long departmentId) {
        return programMapper.find(programId, departmentId);
    }

    public Program getById(Long programId) {
        return programMapper
            .find(programId, null)
            .stream()
            .findFirst()
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Program not found"
                )
            );
    }

    public Long create(Program program) {
        programMapper.insert(program);
        return program.getProgramId();
    }

    public Program update(Long programId, Program program) {
        program.setProgramId(programId);
        if (programMapper.update(program) == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Program not found"
            );
        }
        return getById(programId);
    }

    public void delete(Long programId) {
        if (programMapper.delete(programId) == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Program not found"
            );
        }
    }
}
