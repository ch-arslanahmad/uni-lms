package com.unilms.backend.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import lombok.Data;

@Data
public class Assessment {
    private Long assessmentId;
    private Long sectionId;
    @NotNull private Long gradingWeightId;
    @NotBlank private String title;
    private String instructions;
    @NotBlank private String kind;
    @NotBlank private String mode;
    private String physicalRoom;
    @NotNull private BigDecimal maxMarks;
    @NotNull private OffsetDateTime opensAt;
    @NotNull private OffsetDateTime deadline;
    private OffsetDateTime publishedAt;
    private Long createdBy;
}
