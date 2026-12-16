package com.unilms.backend.repository;

import com.unilms.backend.model.Department;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface DepartmentMapper {
    // OUTPUT WANTED — one row per department (Admin dashboard top-5, Departments tab).
    // department_id, department_code, department_name,
    // course_count (subjects in dept), teacher_count, student_count
    // Tables involved: departments, subject, user_account
    // Counts are scalar subqueries (no GROUP BY).
    //
    // Note: user_account.department_id is
    // unseeded → teacher/student counts return 0 until seed fills it.
    @Select(
        """
        <script>
        SELECT d.department_id, d.department_code, d.department_name,
               (SELECT COUNT(*) FROM subject sub WHERE sub.department_id = d.department_id) AS course_count,
               (SELECT COUNT(*) FROM user_account ua WHERE ua.department_id = d.department_id AND ua.global_role = 'teacher') AS teacher_count,
               (SELECT COUNT(*) FROM user_account ua WHERE ua.department_id = d.department_id AND ua.global_role = 'student') AS student_count
        FROM departments d
        <where>
            <if test="departmentId != null">AND d.department_id = #{departmentId}</if>
            <if test="code != null">AND d.department_code = #{code}</if>
        </where>
        ORDER BY d.department_id
        </script>
        """
    )
    List<Department> find(
        @Param("departmentId") Long departmentId,
        @Param("code") String code
    );

    @Insert(
        """
        INSERT INTO departments (department_code, department_name)
        VALUES (#{departmentCode}, #{departmentName})
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "departmentId",
        keyColumn = "department_id"
    )
    Long insertRow(Department department);

    default Long insert(Department department) {
        insertRow(department);
        return department.getDepartmentId();
    }

    @Update(
        """
        UPDATE departments
        SET department_code = #{departmentCode},
            department_name = #{departmentName}
        WHERE department_id = #{departmentId}
        """
    )
    Long update(Department department);

    @Delete("DELETE FROM departments WHERE department_id = #{departmentId}")
    int delete(@Param("departmentId") Long departmentId);

    // Check for dependencies that prevent deletion
    @Select("SELECT EXISTS (SELECT 1 FROM subject WHERE department_id = #{departmentId})")
    boolean hasSubjects(@Param("departmentId") Long departmentId);

    @Select("SELECT EXISTS (SELECT 1 FROM program WHERE department_id = #{departmentId})")
    boolean hasPrograms(@Param("departmentId") Long departmentId);

    @Select("SELECT EXISTS (SELECT 1 FROM user_account WHERE department_id = #{departmentId})")
    boolean hasUsers(@Param("departmentId") Long departmentId);
}
