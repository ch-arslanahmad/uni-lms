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
    @Select("SELECT * FROM departments ORDER BY department_id")
    List<Department> findAll();

    @Select("SELECT * FROM departments WHERE department_id = #{departmentId}")
    Department findById(@Param("departmentId") Long departmentId);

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
    int insert(Department department);

    @Update(
        """
        UPDATE departments
        SET department_code = #{departmentCode},
            department_name = #{departmentName}
        WHERE department_id = #{departmentId}
        """
    )
    int update(Department department);

    @Delete("DELETE FROM departments WHERE department_id = #{departmentId}")
    int deleteById(@Param("departmentId") Long departmentId);
}
