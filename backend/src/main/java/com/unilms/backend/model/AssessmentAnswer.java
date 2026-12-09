package com.unilms.backend.model;

import java.math.BigDecimal;
import lombok.Data;

@Data
public class AssessmentAnswer {
    private Long assessmentAnswerId;
    private Long assessmentAttemptId;
    private Long assessmentQuestionId;
    private Long assessmentOptionId;
    private String textAnswer;
    private BigDecimal marksAwarded;
    private String comment;
}
