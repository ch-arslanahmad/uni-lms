package com.unilms.backend.api;

import com.unilms.backend.dto.DtoMapper;
import com.unilms.backend.model.generated.Enrollment;
import com.unilms.backend.model.generated.EnrollmentWrite;
import com.unilms.backend.service.EnrollmentService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EnrollmentsDelegate implements EnrollmentsApiDelegate {

    private final EnrollmentService enrollmentService;
    private final DtoMapper dtoMapper;

    @Override
    @PreAuthorize(
        "hasRole('ADMIN') or (#studentId != null and @sectionAccessService.isSelf(#studentId))"
    )
    public ResponseEntity<List<Enrollment>> listEnrollments(Long sectionId, Long studentId) {
        return ResponseEntity.ok(
            enrollmentService.find(null, studentId, sectionId, null).stream()
                .map(dtoMapper::toDto)
                .toList()
        );
    }

    @Override
    @PreAuthorize("@sectionAccessService.canReadEnrollment(#enrollmentId)")
    public ResponseEntity<Enrollment> getEnrollment(Long enrollmentId) {
        return ResponseEntity.ok(dtoMapper.toDto(enrollmentService.getById(enrollmentId)));
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Enrollment> createEnrollment(EnrollmentWrite body) {
        Long createdId = enrollmentService.create(dtoMapper.toModel(body));
        return ResponseEntity.status(HttpStatus.CREATED).body(dtoMapper.toDto(enrollmentService.getById(createdId)));
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteEnrollment(Long enrollmentId) {
        enrollmentService.delete(enrollmentId);
        return ResponseEntity.noContent().build();
    }
}
