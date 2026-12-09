package com.unilms.backend.config.security;

import com.unilms.backend.service.AssignmentService;
import com.unilms.backend.service.AssignmentSubmissionService;
import com.unilms.backend.service.DeadlineExtensionService;
import com.unilms.backend.service.RequirementService;
import com.unilms.backend.service.SectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CourseworkAccessService {
    private final AssignmentService assignments;
    private final AssignmentSubmissionService submissions;
    private final DeadlineExtensionService extensions;
    private final RequirementService requirements;
    private final SectionAccessService sectionAccess;
    private final GradeAccessService gradeAccess;
    private final SectionService sections;

    public boolean canReadAssignment(Long id) {
        return sectionAccess.canReadSection(assignments.getById(id).getSectionId());
    }

    public boolean canManageAssignment(Long id) {
        var assignment = assignments.getById(id);
        return sectionAccess.isAdmin() || sectionAccess.isTeacherOf(assignment.getSectionId());
    }

    public boolean canCreateAssignmentInSection(Long sectionId) {
        sections.getById(sectionId);
        return sectionAccess.isAdmin() || sectionAccess.isTeacherOf(sectionId);
    }

    public boolean canManageRequirement(Long id) {
        var requirement = requirements.getById(id);
        if (requirement.getAssignmentId() != null) return canManageAssignment(requirement.getAssignmentId());
        return false;
    }

    public boolean canManageExtensionsForAssignment(Long assignmentId) {
        return canManageAssignment(assignmentId);
    }

    public boolean canManageExtension(Long id) {
        return canManageAssignment(extensions.getById(id).getAssignmentId());
    }

    public boolean canListSubmissions(Long assignmentId) {
        return canManageAssignment(assignmentId);
    }

    public boolean canCreateSubmission(Long assignmentId) {
        var assignment = assignments.getById(assignmentId);
        return sectionAccess.isStudentRole() && sectionAccess.isEnrolled(assignment.getSectionId());
    }

    public boolean canReadSubmission(Long submissionId) {
        return gradeAccess.canReadSubmission(submissionId);
    }

    public boolean canUpdateSubmission(Long submissionId) {
        return gradeAccess.isSubmissionOwner(submissionId);
    }
}
