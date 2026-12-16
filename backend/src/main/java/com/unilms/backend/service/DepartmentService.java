package com.unilms.backend.service;

import com.unilms.backend.model.Department;
import com.unilms.backend.repository.DepartmentMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class DepartmentService {

    private final DepartmentMapper departmentMapper;

    public List<Department> find(Long departmentId, String code) {
        return departmentMapper.find(departmentId, code);
    }

    public Department getById(Long departmentId) {
        return departmentMapper.find(departmentId, null).stream()
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found"));
    }

    public Long create(Department department) {
        departmentMapper.insert(department);
        return department.getDepartmentId();
    }

    public Department update(Long departmentId, Department department) {
        department.setDepartmentId(departmentId);
        if (departmentMapper.update(department) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found");
        }
        return getById(departmentId);
    }

    public void delete(Long departmentId) {
        // Check for dependencies that would prevent deletion
        StringBuilder blockers = new StringBuilder();
        if (departmentMapper.hasSubjects(departmentId)) {
            blockers.append("subjects, ");
        }
        if (departmentMapper.hasPrograms(departmentId)) {
            blockers.append("programs, ");
        }
        if (departmentMapper.hasUsers(departmentId)) {
            blockers.append("users, ");
        }
        if (blockers.length() > 0) {
            String message = "Cannot delete department: has " + blockers.substring(0, blockers.length() - 2) + ".";
            throw new ResponseStatusException(HttpStatus.CONFLICT, message);
        }
        if (departmentMapper.delete(departmentId) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found");
        }
    }
}
