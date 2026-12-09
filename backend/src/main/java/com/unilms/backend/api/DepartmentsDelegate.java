package com.unilms.backend.api;

import com.unilms.backend.dto.DtoMapper;
import com.unilms.backend.model.generated.Department;
import com.unilms.backend.model.generated.DepartmentWrite;
import com.unilms.backend.service.DepartmentService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DepartmentsDelegate implements DepartmentsApiDelegate {

    private final DepartmentService departmentService;
    private final DtoMapper dtoMapper;

    @Override
    public ResponseEntity<List<Department>> listDepartments(
        Long departmentId,
        String code
    ) {
        return ResponseEntity.ok(
            departmentService
                .find(departmentId, code)
                .stream()
                .map(dtoMapper::toDto)
                .toList()
        );
    }

    @Override
    public ResponseEntity<Department> getDepartment(Long departmentId) {
        return ResponseEntity.ok(
            dtoMapper.toDto(departmentService.getById(departmentId))
        );
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Department> createDepartment(DepartmentWrite body) {
        Long createdId = departmentService.create(dtoMapper.toModel(body));
        return ResponseEntity.status(HttpStatus.CREATED).body(
            dtoMapper.toDto(departmentService.getById(createdId))
        );
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Department> updateDepartment(
        Long departmentId,
        DepartmentWrite body
    ) {
        return ResponseEntity.ok(
            dtoMapper.toDto(
                departmentService.update(departmentId, dtoMapper.toModel(body))
            )
        );
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteDepartment(Long departmentId) {
        departmentService.delete(departmentId);
        return ResponseEntity.noContent().build();
    }
}
