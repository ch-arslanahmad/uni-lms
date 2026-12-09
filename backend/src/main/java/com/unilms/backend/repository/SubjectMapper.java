package com.unilms.backend.repository;

import com.unilms.backend.model.Subject;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface SubjectMapper {
    // OUTPUT WANTED — one row per subject (Courses tab).
    // subject_id, department_id, subject_code AS code, title, credit_hours, department_code
    // Tables involved: subject, departments
    @Select(
        """
        <script>
        SELECT s.subject_id, s.department_id, s.subject_code AS code, s.title, s.credit_hours,
               d.department_code
        FROM subject s
        INNER JOIN departments d ON d.department_id = s.department_id
        <where>
            <if test="subjectId != null">AND s.subject_id = #{subjectId}</if>
            <if test="code != null">AND s.subject_code = #{code}</if>
            <if test="departmentId != null">AND s.department_id = #{departmentId}</if>
        </where>
        ORDER BY s.subject_code
        </script>
        """
    )
    List<Subject> find(
        @Param("subjectId") Long subjectId,
        @Param("code") String code,
        @Param("departmentId") Long departmentId
    );

    @Insert(
        """
        INSERT INTO subject (department_id, subject_code, title, credit_hours)
        VALUES (#{departmentId}, #{code}, #{title}, #{creditHours})
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "subjectId",
        keyColumn = "subject_id"
    )
    Long insertRow(Subject subject);

    default Long insert(Subject subject) {
        insertRow(subject);
        return subject.getSubjectId();
    }

    @Update(
        """
        UPDATE subject
        SET department_id = #{departmentId},
            subject_code = #{code},
            title = #{title},
            credit_hours = #{creditHours}
        WHERE subject_id = #{subjectId}
        """
    )
    Long update(Subject subject);

    @Delete("DELETE FROM subject WHERE subject_id = #{subjectId}")
    int delete(@Param("subjectId") Long subjectId);
}
