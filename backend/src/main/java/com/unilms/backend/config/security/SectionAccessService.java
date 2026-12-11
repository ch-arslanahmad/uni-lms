package com.unilms.backend.config.security;

import com.unilms.backend.model.Section;
import com.unilms.backend.service.AnnouncementService;
import com.unilms.backend.service.CourseEventService;
import com.unilms.backend.service.CourseMaterialService;
import com.unilms.backend.service.EnrollmentService;
import com.unilms.backend.service.QuestionService;
import com.unilms.backend.service.SectionService;
import com.unilms.backend.service.TeacherSectionService;
import java.util.List;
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
    private final AnnouncementService announcementService;
    private final CourseMaterialService courseMaterialService;
    private final CourseEventService courseEventService;
    private final QuestionService questionService;

    public Long getCurrentUserId() {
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

    public boolean isTeacherRole() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities()
            .contains(new SimpleGrantedAuthority("ROLE_TEACHER"));
    }

    public boolean isStudentRole() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities()
            .contains(new SimpleGrantedAuthority("ROLE_STUDENT"));
    }

    /**
     * Sections the caller may see in a list: every section for an admin, and
     * only the sections the caller belongs to otherwise. Membership is a
     * teacher assignment or a student enrollment, so one id covers both.
     */
    public List<Section> findReadableSections(
        Long semesterId,
        Long programId,
        Long subjectId
    ) {
        if (isAdmin()) {
            return sectionService.find(
                null,
                semesterId,
                programId,
                subjectId,
                null,
                null
            );
        }
        Long current = getCurrentUserId();
        if (current == null) {
            return List.of();
        }
        return sectionService.find(
            null,
            semesterId,
            programId,
            subjectId,
            null,
            current
        );
    }

    public boolean isSelf(Long id) {
        if (id == null) {
            return false;
        }
        Long current = getCurrentUserId();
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

        Long current = getCurrentUserId();
        if (sectionId == null || current == null) {
            return false;
        }

        return !teacherSectionService
            .find(null, sectionId, current)
            .isEmpty();
    }

    public boolean isEnrolled(Long sectionId) {
        Long current = getCurrentUserId();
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

    /** Gradebooks are a teacher's working view, not a student-facing report. */
    public boolean canReadGradebook(Long sectionId) {
        return isAdmin() || isTeacherOf(sectionId);
    }

    /** Result publication is an assigned-teacher or admin action. */
    public boolean canPublishResults(Long sectionId) {
        return isAdmin() || isTeacherOf(sectionId);
    }

    /**
     * Nested writes authorize through the owning section. The announcement is
     * loaded first so a missing id is a 404 and a non-teacher is a 403.
     */
    public boolean canManageAnnouncement(Long announcementId) {
        if (announcementId == null) {
            return false;
        }
        var announcement = announcementService.getById(announcementId);
        return isTeacherOf(announcement.getSectionId());
    }

    public boolean canManageMaterial(Long materialId) {
        if (materialId == null) {
            return false;
        }
        var material = courseMaterialService.getById(materialId);
        return isTeacherOf(material.getSectionId());
    }

    public boolean canManageEvent(Long eventId) {
        if (eventId == null) {
            return false;
        }
        var event = courseEventService.getById(eventId);
        return isTeacherOf(event.getSectionId());
    }

    /**
     * Question writes authorize through the owning section, like
     * announcements. The question is loaded first so a missing id is a 404
     * and a non-teacher is a 403.
     */
    public boolean canManageQuestion(Long questionId) {
        if (questionId == null) {
            return false;
        }
        var question = questionService.getById(questionId);
        return isTeacherOf(question.getSectionId());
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
