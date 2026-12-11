package com.unilms.backend.dto;

import java.math.BigDecimal;
import lombok.Data;

/** One student/category line of a section gradebook before it is grouped. */
@Data
public class ReportGradebookRow {

    private Long studentId;
    private String fullName;
    private String username;
    private Integer creditHours;
    private BigDecimal coursePercent;
    private String gradeLetter;
    private BigDecimal gradePoints;
    private Boolean finalFlag;
    private String categoryName;
    private BigDecimal categoryPercent;
    private Long itemsTotal;
}
