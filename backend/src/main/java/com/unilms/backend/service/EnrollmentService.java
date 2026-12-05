package com.unilms.backend.service;

import com.unilms.backend.model.Enrollment;
import com.unilms.backend.repository.EnrollmentMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class EnrollmentService {

    private final EnrollmentMapper enrollmentMapper;

    public boolean exists(Long sectionId, Long studentId) {
        if (sectionId == null || studentId == null) {
            return false;
        }
        return enrollmentMapper.exists(sectionId, studentId);
    }

    public List<Enrollment> getByStudentAndTerm(Long studentId, String termYear, Integer semesterNo) {
        return enrollmentMapper.getByStudentAndTerm(studentId, termYear, semesterNo);
    }

    public List<Enrollment> find(Long enrollmentId, Long studentId, Long sectionId, Long semesterId) {
        return enrollmentMapper.get(enrollmentId, studentId, sectionId, semesterId);
    }

    public Enrollment getById(Long enrollmentId) {
        return enrollmentMapper.get(enrollmentId, null, null, null).stream()
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Enrollment not found"));
    }

    public int count(Long sectionId, Long studentId) {
        return enrollmentMapper.count(sectionId, studentId);
    }

    @Transactional
    public Enrollment create(Enrollment enrollment) {
        enrollmentMapper.insert(enrollment);
        return getById(enrollment.getEnrollmentId());
    }

    @Transactional
    public int bulkCreate(List<Enrollment> enrollments) {
        return enrollmentMapper.bulkInsert(enrollments);
    }

    public void delete(Long enrollmentId) {
        getById(enrollmentId);
        enrollmentMapper.delete(enrollmentId);
    }
}
