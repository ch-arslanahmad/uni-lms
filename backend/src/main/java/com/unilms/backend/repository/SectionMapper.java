package com.unilms.backend.repository;

import com.unilms.backend.model.Section;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface SectionMapper {
    // one row per section (Sections tab, My Classes, ClassDetail header, TeacherProfile courses).
    // section_id, section_code, subject_id, semester_id, program_id, results_published_at, published_by,
    // subject_code, subject_title (subject.title), program_code,
    // term_name (alias semester.term_year), teacher_name (user_account.full_name via teacher_section), enrolled_count
    // Tables involved: section, subject, program, semester, enrollment
    // enrolled_count: scalar subquery (no GROUP BY). teacher_name: YOUR subquery, marked below.
    @Select(
        """
        <script>
        SELECT s.section_id, s.subject_id, s.semester_id, s.program_id, s.section_code,
               s.results_published_at, s.published_by,
               sub.subject_code, sub.title AS subject_title,
               p.program_code,
               sem.term_year AS term_name,
               (SELECT ua.full_name FROM user_account ua
               INNER JOIN teacher_section ts ON ts.teacher_id = ua.user_id
               WHERE ts.section_id = s.section_id AND ua.global_role = 'teacher'
               LIMIT 1) AS teacher_name,
               (SELECT COUNT(*) FROM enrollment e WHERE e.section_id = s.section_id) AS enrolled_count
        FROM section s
        INNER JOIN subject sub ON sub.subject_id = s.subject_id
        INNER JOIN program p ON p.program_id = s.program_id
        INNER JOIN semester sem ON sem.semester_id = s.semester_id
        <where>
            <if test="sectionId != null">AND s.section_id = #{sectionId}</if>
            <if test="semesterId != null">AND s.semester_id = #{semesterId}</if>
            <if test="programId != null">AND s.program_id = #{programId}</if>
            <if test="subjectId != null">AND s.subject_id = #{subjectId}</if>
            <if test="termYear != null">AND sem.term_year = #{termYear}</if>
            <if test="memberId != null">AND (
                EXISTS (
                    SELECT 1 FROM teacher_section ts
                    WHERE ts.section_id = s.section_id AND ts.teacher_id = #{memberId}
                )
                OR EXISTS (
                    SELECT 1 FROM enrollment e
                    WHERE e.section_id = s.section_id AND e.student_id = #{memberId}
                )
            )</if>
        </where>
        ORDER BY s.section_code
        </script>
        """
    )
    List<Section> find(
        @Param("sectionId") Long sectionId,
        @Param("semesterId") Long semesterId,
        @Param("programId") Long programId,
        @Param("subjectId") Long subjectId,
        @Param("termYear") String termYear,
        @Param("memberId") Long memberId
    );

    @Insert(
        """
        INSERT INTO section (section_code, subject_id, semester_id, program_id)
        VALUES (#{sectionCode}, #{subjectId}, #{semesterId}, #{programId})
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "sectionId",
        keyColumn = "section_id"
    )
    Long insertRow(Section section);

    default Long insert(Section section) {
        insertRow(section);
        return section.getSectionId();
    }

    @Update(
        """
        UPDATE section
        SET section_code = #{sectionCode},
            subject_id = #{subjectId},
            semester_id = #{semesterId},
            program_id = #{programId}
        WHERE section_id = #{sectionId}
        """
    )
    Long update(Section section);

    @Delete("DELETE FROM section WHERE section_id = #{sectionId}")
    int delete(@Param("sectionId") Long sectionId);
}
