package com.unilms.backend.config.security;

import com.unilms.backend.service.FileRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FileRecordAccessService {
    private final FileRecordService fileRecordService;
    private final GradeAccessService gradeAccessService;
    private final SectionAccessService sectionAccessService;

    public boolean canDelete(Long fileRecordId) {
        if (sectionAccessService.isAdmin()) return true;
        var file = fileRecordService.getById(fileRecordId);
        if (file.getSubmissionId() != null) {
            return gradeAccessService.isSubmissionOwner(file.getSubmissionId()) ||
                gradeAccessService.canWriteSubmission(file.getSubmissionId());
        }
        if (file.getAssessmentAttemptId() != null) {
            return gradeAccessService.isAttemptOwner(file.getAssessmentAttemptId()) ||
                gradeAccessService.canWriteAttempt(file.getAssessmentAttemptId());
        }
        return false;
    }
}
