package com.unilms.backend.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import lombok.Data;

/** Read-only projection of an assessment attempt joined with its assessment. */
@Data
public class AssessmentAttemptDetails {
    private Long attemptId;
    private Long assessmentId;
    private String assessmentKind;
    private String assessmentMode;
    private BigDecimal assessmentMaxMarks;
    private OffsetDateTime assessmentOpensAt;
    private OffsetDateTime assessmentDeadline;
    private Long sectionId;
    private Long studentId;
}
