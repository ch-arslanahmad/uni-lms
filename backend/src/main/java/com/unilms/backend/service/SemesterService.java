package com.unilms.backend.service;

import com.unilms.backend.model.Semester;
import com.unilms.backend.repository.SemesterMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class SemesterService {

    private final SemesterMapper semesterMapper;

    public List<Semester> find(Long semesterId, String termYear, Boolean isCurrent) {
        return semesterMapper.find(semesterId, termYear, isCurrent);
    }

    public Semester getById(Long semesterId) {
        return semesterMapper.find(semesterId, null, null).stream()
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Semester not found"));
    }

    public Semester create(Semester semester) {
        semesterMapper.insert(semester);
        return getById(semester.getSemesterId());
    }

    public Semester update(Long semesterId, Semester semester) {
        semester.setSemesterId(semesterId);
        if (semesterMapper.update(semester) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Semester not found");
        }
        return getById(semesterId);
    }

    public void delete(Long semesterId) {
        if (semesterMapper.delete(semesterId) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Semester not found");
        }
    }
}
