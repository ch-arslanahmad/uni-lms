package com.unilms.backend.service;

import com.unilms.backend.model.Subject;
import com.unilms.backend.repository.SubjectMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class SubjectService {

    private final SubjectMapper subjectMapper;

    public List<Subject> find(Long subjectId, String code, Long departmentId) {
        return subjectMapper.find(subjectId, code, departmentId);
    }

    public Subject getById(Long subjectId) {
        return subjectMapper.find(subjectId, null, null).stream()
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Subject not found"));
    }

    public Subject create(Subject subject) {
        subjectMapper.insert(subject);
        return getById(subject.getSubjectId());
    }

    public Subject update(Long subjectId, Subject subject) {
        subject.setSubjectId(subjectId);
        if (subjectMapper.update(subject) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Subject not found");
        }
        return getById(subjectId);
    }

    public void delete(Long subjectId) {
        if (subjectMapper.delete(subjectId) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Subject not found");
        }
    }
}
