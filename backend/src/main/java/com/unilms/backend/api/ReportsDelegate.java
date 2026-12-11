package com.unilms.backend.api;

import com.unilms.backend.config.security.SectionAccessService;
import com.unilms.backend.model.generated.ReportEnrollmentRow;
import com.unilms.backend.model.generated.ReportSectionGradebook;
import com.unilms.backend.model.generated.ReportSectionPublication;
import com.unilms.backend.model.generated.ReportStudentResults;
import com.unilms.backend.service.ReportService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReportsDelegate implements ReportsApiDelegate {

    private final ReportService reportService;
    private final SectionAccessService sectionAccessService;

    @Override
    @PreAuthorize("@sectionAccessService.canReadGradebook(#sectionId)")
    public ResponseEntity<ReportSectionGradebook> getSectionGradebook(
        Long sectionId
    ) {
        return ResponseEntity.ok(reportService.getSectionGradebook(sectionId));
    }

    @Override
    @PreAuthorize(
        "@sectionAccessService.isSelf(#studentId) or @sectionAccessService.isAdmin()"
    )
    public ResponseEntity<ReportStudentResults> getStudentResults(
        Long studentId
    ) {
        return ResponseEntity.ok(reportService.getStudentResults(studentId));
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ReportEnrollmentRow>> getEnrollmentSummary(
        Long semesterId,
        Long programId,
        Long subjectId
    ) {
        return ResponseEntity.ok(
            reportService.getEnrollmentSummary(semesterId, programId, subjectId)
        );
    }

    @Override
    @PreAuthorize("@sectionAccessService.canPublishResults(#sectionId)")
    public ResponseEntity<ReportSectionPublication> publishSectionResults(
        Long sectionId
    ) {
        return ResponseEntity.ok(
            reportService.publish(
                sectionId,
                sectionAccessService.getCurrentUserId()
            )
        );
    }

    @Override
    @PreAuthorize("@sectionAccessService.canPublishResults(#sectionId)")
    public ResponseEntity<ReportSectionPublication> retractSectionResults(
        Long sectionId
    ) {
        return ResponseEntity.ok(reportService.retract(sectionId));
    }
}
