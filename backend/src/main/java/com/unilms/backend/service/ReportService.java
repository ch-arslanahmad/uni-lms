package com.unilms.backend.service;

import com.unilms.backend.dto.ReportGradebookRow;
import com.unilms.backend.model.generated.ReportCategoryScore;
import com.unilms.backend.model.generated.ReportEnrollmentRow;
import com.unilms.backend.model.generated.ReportSectionGradebook;
import com.unilms.backend.model.generated.ReportSectionPublication;
import com.unilms.backend.model.generated.ReportStudentGradebookRow;
import com.unilms.backend.model.generated.ReportStudentResults;
import com.unilms.backend.repository.ReportMapper;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Assembles the report views into the API's read shapes. */
@Service
@RequiredArgsConstructor
public class ReportService {

    private final ReportMapper reportMapper;
    private final UserAccountService userAccountService;

    public ReportSectionGradebook getSectionGradebook(Long sectionId) {
        var gradebook = reportMapper
            .findSectionHeader(sectionId)
            .orElseThrow(() -> notFound("Section"));

        Map<Long, ReportStudentGradebookRow> students = new LinkedHashMap<>();
        for (ReportGradebookRow row : reportMapper.findGradebookRows(sectionId)) {
            var student = students.computeIfAbsent(
                row.getStudentId(),
                id -> newStudent(row)
            );
            if (row.getCategoryName() != null) {
                var category = new ReportCategoryScore();
                category.setCategoryName(row.getCategoryName());
                category.setCategoryPercent(row.getCategoryPercent());
                category.setItemsTotal(row.getItemsTotal());
                student.getCategories().add(category);
            }
        }
        gradebook.setStudents(new ArrayList<>(students.values()));
        return gradebook;
    }

    public ReportStudentResults getStudentResults(Long studentId) {
        var user = userAccountService.getById(studentId);
        var results = reportMapper
            .findCgpa(studentId)
            .orElseGet(() -> emptyResults(studentId));
        results.setFullName(user.getFullName());
        results.setCourses(reportMapper.findStudentCourses(studentId));
        results.setSemesters(reportMapper.findStudentSemesters(studentId));
        return results;
    }

    public List<ReportEnrollmentRow> getEnrollmentSummary(
        Long semesterId,
        Long programId,
        Long subjectId
    ) {
        return reportMapper.findEnrollmentSummary(
            semesterId,
            programId,
            subjectId
        );
    }

    @Transactional
    public ReportSectionPublication publish(Long sectionId, Long callerId) {
        requireSection(sectionId);
        if (reportMapper.publish(sectionId, OffsetDateTime.now(), callerId) == 0) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Section results are already published"
            );
        }
        return requirePublication(sectionId);
    }

    @Transactional
    public ReportSectionPublication retract(Long sectionId) {
        requireSection(sectionId);
        if (reportMapper.retract(sectionId) == 0) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Section results are not published"
            );
        }
        return requirePublication(sectionId);
    }

    private ReportStudentGradebookRow newStudent(ReportGradebookRow row) {
        var student = new ReportStudentGradebookRow();
        student.setStudentId(row.getStudentId());
        student.setFullName(row.getFullName());
        student.setUsername(row.getUsername());
        student.setCreditHours(row.getCreditHours());
        student.setCoursePercent(row.getCoursePercent());
        student.setGradeLetter(row.getGradeLetter());
        student.setGradePoints(row.getGradePoints());
        student.setFinal(row.getFinalFlag());
        return student;
    }

    private ReportStudentResults emptyResults(Long studentId) {
        var results = new ReportStudentResults();
        results.setStudentId(studentId);
        results.setTotalCredits(0L);
        results.setTotalQualityPoints(BigDecimal.ZERO);
        results.setCgpa(BigDecimal.ZERO);
        return results;
    }

    private void requireSection(Long sectionId) {
        if (reportMapper.findPublication(sectionId).isEmpty()) {
            throw notFound("Section");
        }
    }

    private ReportSectionPublication requirePublication(Long sectionId) {
        return reportMapper
            .findPublication(sectionId)
            .orElseThrow(() -> notFound("Section"));
    }

    private ResponseStatusException notFound(String resource) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, resource + " not found");
    }
}
