package com.unilms.backend.config.security;

import com.unilms.backend.model.FileRecord;
import com.unilms.backend.repository.AssessmentAnswerMapper;
import com.unilms.backend.service.CourseMaterialService;
import com.unilms.backend.service.FileRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
@RequiredArgsConstructor
public class FileRecordAccessService {

    public enum Operation {
        READ,
        WRITE,
    }

    private final FileRecordService fileRecordService;
    private final GradeAccessService gradeAccessService;
    private final AssessmentAccessService assessmentAccessService;
    private final SectionAccessService sectionAccessService;
    private final CourseMaterialService courseMaterialService;
    private final AssessmentAnswerMapper assessmentAnswerMapper;

    public void authorizeParent(
        String parentType,
        Long parentId,
        Operation operation
    ) {
        if (parentType == null || parentType.isBlank() || parentId == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "parentType and parentId are required"
            );
        }

        if (!isVisible(parentType, parentId)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Resource not found"
            );
        }

        boolean allowed = switch (parentType) {
            case "submission" -> operation == Operation.READ
                ? gradeAccessService.canReadSubmission(parentId)
                : gradeAccessService.isSubmissionOwner(parentId) ||
                  gradeAccessService.canWriteSubmission(parentId);
            case "assessment_attempt" -> operation == Operation.READ
                ? gradeAccessService.canReadAttempt(parentId)
                : gradeAccessService.isAttemptOwner(parentId) ||
                  gradeAccessService.canWriteAttempt(parentId);
            case "assessment_answer" -> {
                var answer = assessmentAnswerMapper
                    .findById(parentId)
                    .orElseThrow(() ->
                        new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Assessment answer not found"
                        )
                    );
                Long attemptId = answer.getAssessmentAttemptId();
                yield operation == Operation.READ
                    ? gradeAccessService.canReadAttempt(attemptId)
                    : gradeAccessService.isAttemptOwner(attemptId) ||
                      gradeAccessService.canWriteAttempt(attemptId);
            }
            case "assessment" -> operation == Operation.READ
                ? assessmentAccessService.canReadAssessment(parentId)
                : assessmentAccessService.canManageAssessment(parentId);
            case "learning_material" -> {
                var material = courseMaterialService.getById(parentId);
                yield operation == Operation.READ
                    ? sectionAccessService.canReadSection(
                          material.getSectionId()
                      )
                    : sectionAccessService.canManageMaterial(parentId);
            }
            default -> throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Unsupported parentType: " + parentType
            );
        };

        if (!allowed) {
            throw new AccessDeniedException("Access Denied, Unauthorized");
        }
    }

    public void authorizeFile(Long fileRecordId, Operation operation) {
        FileRecord file = fileRecordService.getById(fileRecordId);
        if (file.getSubmissionId() != null) {
            authorizeParent("submission", file.getSubmissionId(), operation);
        } else if (file.getAssessmentAttemptId() != null) {
            authorizeParent("assessment_attempt", file.getAssessmentAttemptId(), operation);
        } else if (file.getAssessmentAnswerId() != null) {
            authorizeParent("assessment_answer", file.getAssessmentAnswerId(), operation);
        } else if (file.getAssessmentId() != null) {
            authorizeParent("assessment", file.getAssessmentId(), operation);
        } else if (file.getLearningMaterialId() != null) {
            authorizeParent("learning_material", file.getLearningMaterialId(), operation);
        } else {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Resource not found");
        }
    }

    private boolean isVisible(String parentType, Long parentId) {
        return switch (parentType) {
            case "submission" -> gradeAccessService.canReadSubmission(parentId);
            case "assessment_attempt" -> gradeAccessService.canReadAttempt(parentId);
            case "assessment_answer" -> {
                var answer = assessmentAnswerMapper.findById(parentId).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND, "Resource not found")
                );
                yield gradeAccessService.canReadAttempt(answer.getAssessmentAttemptId());
            }
            case "assessment" -> assessmentAccessService.canReadAssessment(parentId);
            case "learning_material" -> {
                var material = courseMaterialService.getById(parentId);
                yield sectionAccessService.canReadSection(material.getSectionId());
            }
            default -> throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Unsupported parentType: " + parentType
            );
        };
    }

    public boolean canRead(Long fileRecordId) {
        if (sectionAccessService.isAdmin()) return true;
        var file = fileRecordService.getById(fileRecordId);
        return isAllowedForFile(file, Operation.READ);
    }

    public boolean canDelete(Long fileRecordId) {
        if (sectionAccessService.isAdmin()) return true;
        var file = fileRecordService.getById(fileRecordId);
        return isAllowedForFile(file, Operation.WRITE);
    }

    private boolean isAllowedForFile(FileRecord file, Operation operation) {
        try {
            if (file.getSubmissionId() != null) {
                authorizeParent(
                    "submission",
                    file.getSubmissionId(),
                    operation
                );
                return true;
            }
            if (file.getAssessmentAttemptId() != null) {
                authorizeParent(
                    "assessment_attempt",
                    file.getAssessmentAttemptId(),
                    operation
                );
                return true;
            }
            if (file.getAssessmentAnswerId() != null) {
                authorizeParent(
                    "assessment_answer",
                    file.getAssessmentAnswerId(),
                    operation
                );
                return true;
            }
            if (file.getAssessmentId() != null) {
                authorizeParent(
                    "assessment",
                    file.getAssessmentId(),
                    operation
                );
                return true;
            }
            if (file.getLearningMaterialId() != null) {
                authorizeParent(
                    "learning_material",
                    file.getLearningMaterialId(),
                    operation
                );
                return true;
            }
            return false;
        } catch (AccessDeniedException ex) {
            return false;
        }
    }
}
