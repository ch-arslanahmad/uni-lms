package com.unilms.backend.repository;

import com.unilms.backend.model.ExamDatesheet;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ExamDatesheetMapper {
    String SELECT_COLUMNS = """
    SELECT ed.exam_datesheet_id, sec.semester_id, ed.section_id, ed.exam_type,
           ed.exam_date, ed.start_time, ed.end_time, ed.room, ed.published_at, ed.published_by,
           sub.subject_code || '-' || sec.section_code AS class_code,
           CASE EXTRACT(ISODOW FROM ed.exam_date)
               WHEN 1 THEN 'Monday' WHEN 2 THEN 'Tuesday' WHEN 3 THEN 'Wednesday'
               WHEN 4 THEN 'Thursday' WHEN 5 THEN 'Friday' WHEN 6 THEN 'Saturday'
               WHEN 7 THEN 'Sunday'
           END AS day_of_week,
           sub.subject_code, sub.title AS subject_title
    FROM exam_datesheet ed
    JOIN section sec ON sec.section_id = ed.section_id
    JOIN subject sub ON sub.subject_id = sec.subject_id
    """;

    @Select(
        SELECT_COLUMNS +
            " WHERE ed.section_id = #{sectionId} ORDER BY ed.exam_date, ed.exam_type"
    )
    List<ExamDatesheet> findBySectionId(@Param("sectionId") Long sectionId);

    @Select(SELECT_COLUMNS + " WHERE ed.exam_datesheet_id = #{examDatesheetId}")
    Optional<ExamDatesheet> findById(
        @Param("examDatesheetId") Long examDatesheetId
    );

    @Select(
        """
        <script>
        """ +
            SELECT_COLUMNS +
            """
            <where>
                ed.published_at IS NOT NULL
                <if test="semesterId != null">AND sec.semester_id = #{semesterId}</if>
                <if test="examType != null">AND ed.exam_type = #{examType}</if>
            </where>
            ORDER BY ed.exam_date, ed.start_time, sec.semester_id, ed.section_id
            </script>
            """
    )
    List<ExamDatesheet> findPublished(
        @Param("semesterId") Long semesterId,
        @Param("examType") String examType
    );

    @Select(
        """
        SELECT COUNT(*)
        FROM exam_datesheet ed
        JOIN section sec ON sec.section_id = ed.section_id
        WHERE sec.semester_id = #{semesterId}
        """
    )
    int countBySemesterId(@Param("semesterId") Long semesterId);

    @Select(
        SELECT_COLUMNS +
            " WHERE sec.semester_id = #{semesterId} ORDER BY ed.exam_date, ed.exam_type"
    )
    List<ExamDatesheet> findBySemesterId(@Param("semesterId") Long semesterId);

    @Insert(
        """
        INSERT INTO exam_datesheet (
            section_id, exam_type, exam_date, start_time, end_time, room
        )
        VALUES (
            #{sectionId}, #{examType}, #{examDate}, #{startTime}, #{endTime}, #{room}
        )
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "examDatesheetId",
        keyColumn = "exam_datesheet_id"
    )
    Long insertRow(ExamDatesheet examDatesheet);

    default Long insert(ExamDatesheet examDatesheet) {
        insertRow(examDatesheet);
        return examDatesheet.getExamDatesheetId();
    }

    @Update(
        """
        UPDATE exam_datesheet
        SET exam_type = #{examType},
            exam_date = #{examDate},
            start_time = #{startTime},
            end_time = #{endTime},
            room = #{room}
        WHERE exam_datesheet_id = #{examDatesheetId}
        """
    )
    Long update(ExamDatesheet examDatesheet);

    @Delete(
        "DELETE FROM exam_datesheet WHERE exam_datesheet_id = #{examDatesheetId}"
    )
    int delete(@Param("examDatesheetId") Long examDatesheetId);

    @Update(
        """
        UPDATE exam_datesheet ed
        SET published_at = #{publishedAt}, published_by = #{publishedBy}
        FROM section sec
        WHERE sec.section_id = ed.section_id
          AND sec.semester_id = #{semesterId}
        """
    )
    int publishBySemester(
        @Param("semesterId") Long semesterId,
        @Param("publishedAt") OffsetDateTime publishedAt,
        @Param("publishedBy") Long publishedBy
    );

    @Update(
        """
        UPDATE exam_datesheet ed
        SET published_at = NULL, published_by = NULL
        FROM section sec
        WHERE sec.section_id = ed.section_id
          AND sec.semester_id = #{semesterId}
        """
    )
    int retractBySemester(@Param("semesterId") Long semesterId);
}
