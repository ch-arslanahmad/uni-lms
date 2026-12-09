package com.unilms.backend.repository;

import com.unilms.backend.model.Program;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ProgramMapper {
    @Select(
        """
        <script>
        SELECT * FROM program
        <where>
            <if test="programId != null">AND program_id = #{programId}</if>
            <if test="departmentId != null">AND department_id = #{departmentId}</if>
        </where>
        ORDER BY program_code
        </script>
        """
    )
    List<Program> find(
        @Param("programId") Long programId,
        @Param("departmentId") Long departmentId
    );

    @Insert(
        """
        INSERT INTO program (department_id, program_code, name, program_type, duration_years, total_semesters)
        VALUES (#{departmentId}, #{programCode}, #{name}, #{programType}, #{durationYears}, #{totalSemesters})
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "programId",
        keyColumn = "program_id"
    )
    Long insertRow(Program program);

    default Long insert(Program program) {
        insertRow(program);
        return program.getProgramId();
    }

    @Update(
        """
        UPDATE program
        SET department_id = #{departmentId},
            program_code = #{programCode},
            name = #{name},
            program_type = #{programType},
            duration_years = #{durationYears},
            total_semesters = #{totalSemesters}
        WHERE program_id = #{programId}
        """
    )
    Long update(Program program);

    @Delete("DELETE FROM program WHERE program_id = #{programId}")
    int delete(@Param("programId") Long programId);
}
