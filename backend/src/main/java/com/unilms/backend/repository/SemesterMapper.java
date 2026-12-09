package com.unilms.backend.repository;

import com.unilms.backend.model.Semester;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface SemesterMapper {
    // model field is `isCurrent`, DB column is `is_active` — alias required.
    // `term_year` is GENERATED, so it is selectable but never insertable/updatable.
    @Select(
        """
        <script>
        SELECT semester_id, semester_no, start_date, end_date, is_active AS is_current, term_year,
               EXISTS (
                   SELECT 1 FROM exam_datesheet ed
                   JOIN section sec ON sec.section_id = ed.section_id
                   WHERE sec.semester_id = semester.semester_id
                     AND ed.published_at IS NOT NULL
               ) AS datesheet_published
        FROM semester
        <where>
            <if test="semesterId != null">AND semester_id = #{semesterId}</if>
            <if test="termYear != null">AND term_year = #{termYear}</if>
            <if test="isCurrent != null">AND is_active = #{isCurrent}</if>
        </where>
        ORDER BY start_date
        </script>
        """
    )
    List<Semester> find(
        @Param("semesterId") Long semesterId,
        @Param("termYear") String termYear,
        @Param("isCurrent") Boolean isCurrent
    );

    @Insert(
        """
        INSERT INTO semester (semester_no, start_date, end_date, is_active)
        VALUES (#{semesterNo}, #{startDate}, #{endDate}, #{isCurrent})
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "semesterId",
        keyColumn = "semester_id"
    )
    Long insertRow(Semester semester);

    default Long insert(Semester semester) {
        insertRow(semester);
        return semester.getSemesterId();
    }

    @Update(
        """
        UPDATE semester
        SET semester_no = #{semesterNo},
            start_date = #{startDate},
            end_date = #{endDate},
            is_active = #{isCurrent}
        WHERE semester_id = #{semesterId}
        """
    )
    Long update(Semester semester);

    @Delete("DELETE FROM semester WHERE semester_id = #{semesterId}")
    int delete(@Param("semesterId") Long semesterId);
}
