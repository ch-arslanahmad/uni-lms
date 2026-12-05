package com.unilms.backend.config.security;

import com.unilms.backend.service.EnrollmentService;
import com.unilms.backend.service.SectionService;
import com.unilms.backend.service.TeacherSectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SectionAccessService {

    private final SectionService sectionService;
    private final EnrollmentService enrollmentService;
    private final TeacherSectionService teacherSectionService;

    public Long userId() {
        var authentication =
            SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return null;
        }

        if (!(authentication.getPrincipal() instanceof Jwt jwt)) {
            return null;
        }
        String subject = jwt.getSubject();
        if (subject == null || subject.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(subject);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public boolean isAdmin() {
        var authentication =
            SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return false;
        }
        return authentication
            .getAuthorities()
            .contains(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    public boolean isSelf(Long id) {
        if (id == null) {
            return false;
        }
        Long current = userId();
        return current != null && id.equals(current);
    }

    public boolean isTeacherOf(Long sectionId) {
        var authentication =
            SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return false;
        }
        if (
            !authentication
                .getAuthorities()
                .contains(new SimpleGrantedAuthority("ROLE_TEACHER"))
        ) {
            return false;
        }

        Long current = userId();
        if (sectionId == null || current == null) {
            return false;
        }

        return !sectionService
            .find(sectionId, null, null, null, null, current)
            .isEmpty();
    }

    public boolean isEnrolled(Long sectionId) {
        Long current = userId();
        if (sectionId == null || current == null) {
            return false;
        }
        // exists() now ANDs both ids, so the pair is what gets checked.
        return enrollmentService.exists(sectionId, current);
    }

    public boolean canReadSection(Long sectionId) {
        if (sectionId == null) {
            return false;
        }
        if (isAdmin()) {
            return true;
        }
        // Load first: a section that never existed is a 404, not a 403.
        sectionService.getById(sectionId);
        return isTeacherOf(sectionId) || isEnrolled(sectionId);
    }

    public boolean canReadEnrollment(Long enrollmentId) {
        if (enrollmentId == null) {
            return false;
        }
        if (isAdmin()) {
            return true;
        }
        var enrollment = enrollmentService.getById(enrollmentId);
        return (
            isSelf(enrollment.getStudentId()) ||
            isTeacherOf(enrollment.getSectionId())
        );
    }

    public boolean canReadTeacherSection(Long teacherSectionId) {
        if (teacherSectionId == null) {
            return false;
        }
        if (isAdmin()) {
            return true;
        }
        var assignment = teacherSectionService.getById(teacherSectionId);
        return isSelf(assignment.getTeacherId());
    }
}
