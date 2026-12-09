package com.unilms.backend.api;

import com.unilms.backend.config.security.GradeAccessService;
import com.unilms.backend.config.security.SectionAccessService;
import com.unilms.backend.dto.DtoMapper;
import com.unilms.backend.model.generated.Grade;
import com.unilms.backend.model.generated.GradeWrite;
import com.unilms.backend.service.GradeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GradesDelegate implements GradesApiDelegate {

    private final GradeService gradeService;
    private final GradeAccessService gradeAccessService;
    private final SectionAccessService sectionAccessService;
    private final DtoMapper dtoMapper;

    @Override
    @PreAuthorize("@gradeAccessService.canReadSubmission(#submissionId)")
    public ResponseEntity<Grade> getSubmissionGrade(Long submissionId) {
        return ResponseEntity.ok(
            dtoMapper.toDto(gradeService.getGradeBySubmissionId(submissionId))
        );
    }

    @Override
    @PreAuthorize("@gradeAccessService.canWriteSubmission(#submissionId)")
    public ResponseEntity<Grade> saveSubmissionGrade(
        Long submissionId,
        GradeWrite gradeWrite
    ) {
        return ResponseEntity.ok(
            dtoMapper.toDto(
                gradeService.saveSubmissionGrade(
                    submissionId,
                    dtoMapper.toModel(gradeWrite),
                    sectionAccessService.getCurrentUserId()
                )
            )
        );
    }

    @Override
    @PreAuthorize("@gradeAccessService.canManageGrade(#gradeId)")
    public ResponseEntity<Grade> publishGrade(Long gradeId) {
        return ResponseEntity.ok(
            dtoMapper.toDto(gradeService.publishGrade(gradeId))
        );
    }

    @Override
    @PreAuthorize("@gradeAccessService.canReadAttempt(#assessmentAttemptId)")
    public ResponseEntity<Grade> getAttemptGrade(Long assessmentAttemptId) {
        return ResponseEntity.ok(
            dtoMapper.toDto(gradeService.getGradeByAttemptId(assessmentAttemptId))
        );
    }

    @Override
    @PreAuthorize("@gradeAccessService.canWriteAttempt(#assessmentAttemptId)")
    public ResponseEntity<Grade> saveAttemptGrade(
        Long assessmentAttemptId,
        GradeWrite gradeWrite
    ) {
        return ResponseEntity.ok(
            dtoMapper.toDto(
                gradeService.saveAttemptGrade(
                    assessmentAttemptId,
                    dtoMapper.toModel(gradeWrite),
                    sectionAccessService.getCurrentUserId()
                )
            )
        );
    }
}
