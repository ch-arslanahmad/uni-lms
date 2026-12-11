package com.unilms.backend.repository;

import com.unilms.backend.dto.ReportGradebookRow;
import com.unilms.backend.model.generated.ReportCourseLine;
import com.unilms.backend.model.generated.ReportEnrollmentRow;
import com.unilms.backend.model.generated.ReportSectionGradebook;
import com.unilms.backend.model.generated.ReportSectionPublication;
import com.unilms.backend.model.generated.ReportSemesterLine;
import com.unilms.backend.model.generated.ReportStudentResults;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/** Read-only queries over the report views, plus the section publication stamp. */
@Mapper
public interface ReportMapper {

    @Select(
        """
        SELECT section_id, section_code, semester_id, subject_id, program_id,
               results_published_at
        FROM section
        WHERE section_id = #{sectionId}
        """
    )
    Optional<ReportSectionGradebook> findSectionHeader(
        @Param("sectionId") Long sectionId
    );

    @Select(
        """
        SELECT e.student_id,
               u.full_name,
               u.username,
               sub.credit_hours,
               r.course_percent,
               r.grade_letter,
               r.grade_points,
               r.final AS final_flag,
               cs.category_name,
               cs.category_percent,
               cs.items_total
        FROM enrollment e
        JOIN user_account u ON u.user_id = e.student_id
        JOIN section sec ON sec.section_id = e.section_id
        JOIN subject sub ON sub.subject_id = sec.subject_id
        JOIN report_course_result r
          ON r.student_id = e.student_id AND r.section_id = e.section_id
        LEFT JOIN report_category_score cs
          ON cs.student_id = e.student_id AND cs.section_id = e.section_id
        WHERE e.section_id = #{sectionId}
        ORDER BY u.full_name, u.user_id, cs.category_name
        """
    )
    List<ReportGradebookRow> findGradebookRows(@Param("sectionId") Long sectionId);

    @Select(
        """
        SELECT student_id, total_credits, total_quality_points, cgpa
        FROM report_student_cgpa
        WHERE student_id = #{studentId}
        """
    )
    Optional<ReportStudentResults> findCgpa(@Param("studentId") Long studentId);

    @Select(
        """
        SELECT r.section_id,
               sec.section_code,
               sub.subject_code,
               sub.title AS subject_title,
               r.semester_id,
               sem.semester_no,
               sem.term_year AS term_name,
               r.credit_hours,
               r.course_percent,
               r.grade_letter,
               r.grade_points,
               r.final,
               r.results_published_at
        FROM report_course_result r
        JOIN section sec ON sec.section_id = r.section_id
        JOIN subject sub ON sub.subject_id = sec.subject_id
        JOIN semester sem ON sem.semester_id = r.semester_id
        WHERE r.student_id = #{studentId}
          AND r.final
          AND r.results_published_at IS NOT NULL
        ORDER BY r.semester_id, sec.section_code
        """
    )
    List<ReportCourseLine> findStudentCourses(@Param("studentId") Long studentId);

    @Select(
        """
        SELECT g.semester_id,
               sem.semester_no,
               sem.term_year AS term_name,
               g.total_credits,
               g.total_quality_points,
               g.semester_gpa
        FROM report_semester_gpa g
        JOIN semester sem ON sem.semester_id = g.semester_id
        WHERE g.student_id = #{studentId}
        ORDER BY g.semester_id
        """
    )
    List<ReportSemesterLine> findStudentSemesters(
        @Param("studentId") Long studentId
    );

    @Select(
        """
        SELECT s.section_id,
               s.section_code,
               s.semester_id,
               s.subject_id,
               s.program_id,
               sub.subject_code,
               p.program_code,
               sem.term_year AS term_name,
               s.enrolled_students,
               s.assigned_teachers
        FROM report_enrollment_summary s
        LEFT JOIN subject sub ON sub.subject_id = s.subject_id
        LEFT JOIN program p ON p.program_id = s.program_id
        LEFT JOIN semester sem ON sem.semester_id = s.semester_id
        WHERE (#{semesterId}::bigint IS NULL OR s.semester_id = #{semesterId}::bigint)
          AND (#{programId}::bigint IS NULL OR s.program_id = #{programId}::bigint)
          AND (#{subjectId}::bigint IS NULL OR s.subject_id = #{subjectId}::bigint)
        ORDER BY s.section_id
        """
    )
    List<ReportEnrollmentRow> findEnrollmentSummary(
        @Param("semesterId") Long semesterId,
        @Param("programId") Long programId,
        @Param("subjectId") Long subjectId
    );

    @Select(
        """
        SELECT section_id, results_published_at, published_by
        FROM section
        WHERE section_id = #{sectionId}
        """
    )
    Optional<ReportSectionPublication> findPublication(
        @Param("sectionId") Long sectionId
    );

    @Update(
        """
        UPDATE section
        SET results_published_at = #{publishedAt}, published_by = #{callerId}
        WHERE section_id = #{sectionId} AND results_published_at IS NULL
        """
    )
    int publish(
        @Param("sectionId") Long sectionId,
        @Param("publishedAt") OffsetDateTime publishedAt,
        @Param("callerId") Long callerId
    );

    @Update(
        """
        UPDATE section
        SET results_published_at = NULL, published_by = NULL
        WHERE section_id = #{sectionId} AND results_published_at IS NOT NULL
        """
    )
    int retract(@Param("sectionId") Long sectionId);
}
