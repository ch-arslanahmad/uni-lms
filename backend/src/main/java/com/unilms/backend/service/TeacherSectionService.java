package com.unilms.backend.service;

import com.unilms.backend.model.TeacherSection;
import com.unilms.backend.repository.TeacherSectionMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class TeacherSectionService {

    private final TeacherSectionMapper teacherSectionMapper;

    public List<TeacherSection> find(Long teacherSectionId, Long sectionId, Long teacherId) {
        return teacherSectionMapper.find(teacherSectionId, sectionId, teacherId);
    }

    public TeacherSection getById(Long teacherSectionId) {
        return teacherSectionMapper.find(teacherSectionId, null, null).stream()
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "TeacherSection not found"));
    }

    public TeacherSection create(TeacherSection teacherSection) {
        teacherSectionMapper.insert(teacherSection);
        return getById(teacherSection.getTeacherSectionId());
    }

    public void delete(Long teacherSectionId) {
        if (teacherSectionMapper.delete(teacherSectionId) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "TeacherSection not found");
        }
    }
}
