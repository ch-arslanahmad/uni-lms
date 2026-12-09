package com.unilms.backend.model;

import java.time.OffsetDateTime;
import lombok.Data;

@Data
public class AssessmentAttempt {
    private Long assessmentAttemptId;
    private Long assessmentId;
    private Long studentId;
    private OffsetDateTime submittedAt;
}
