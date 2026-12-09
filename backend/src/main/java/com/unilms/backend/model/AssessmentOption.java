package com.unilms.backend.model;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AssessmentOption {
    private Long assessmentOptionId;
    private Long assessmentQuestionId;
    @NotBlank private String label;
    private Boolean isCorrect;
}
