package com.unilms.backend.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import lombok.Data;

@Data
public class VivaRecord {
    private Long vivaRecordId;
    private Long submissionId;
    private Long assessmentAttemptId;
    private Long teacherId;
    private String status;
    private OffsetDateTime conductedAt;
    private BigDecimal marksAwarded;
    private String room;
    private String comment;
}
