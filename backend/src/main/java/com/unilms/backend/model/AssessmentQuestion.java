package com.unilms.backend.model;

import jakarta.validation.constraints.NotBlank;
import java.time.OffsetDateTime;
import lombok.Data;

@Data
public class AssessmentQuestion {
    private Long assessmentQuestionId;
    private Long assessmentId;
    @NotBlank private String prompt;
    private OffsetDateTime createdAt;
}
