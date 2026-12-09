package com.unilms.backend.repository;

import com.unilms.backend.model.ProgramCurriculum;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ProgramCurriculumMapper {
    // one row per curriculum entry (Roadmap semester groups).
    // program_curriculum_id, program_id, subject_id, program_semester_no,
    // subject_code, subject_title (subject.title), credit_hours
    // Tables involved: program_curriculum, subject
    @Select(
        """
        <script>
        SELECT pc.program_curriculum_id, pc.program_id, pc.subject_id, pc.program_semester_no,
               s.subject_code, s.title AS subject_title, s.credit_hours
        FROM program_curriculum pc
        INNER JOIN subject s ON s.subject_id = pc.subject_id
        <where>
            <if test="programCurriculumId != null">AND pc.program_curriculum_id = #{programCurriculumId}</if>
            <if test="programId != null">AND pc.program_id = #{programId}</if>
            <if test="subjectId != null">AND pc.subject_id = #{subjectId}</if>
            <if test="programSemesterNo != null">AND pc.program_semester_no = #{programSemesterNo}</if>
        </where>
        ORDER BY pc.program_id, pc.program_semester_no
        </script>
        """
    )
    List<ProgramCurriculum> find(
        @Param("programCurriculumId") Long programCurriculumId,
        @Param("programId") Long programId,
        @Param("subjectId") Long subjectId,
        @Param("programSemesterNo") Integer programSemesterNo
    );

    @Insert(
        """
        INSERT INTO program_curriculum (program_id, subject_id, program_semester_no)
        VALUES (#{programId}, #{subjectId}, #{programSemesterNo})
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "programCurriculumId",
        keyColumn = "program_curriculum_id"
    )
    Long insertRow(ProgramCurriculum programCurriculum);

    default Long insert(ProgramCurriculum programCurriculum) {
        insertRow(programCurriculum);
        return programCurriculum.getProgramCurriculumId();
    }

    @Delete(
        "DELETE FROM program_curriculum WHERE program_curriculum_id = #{programCurriculumId}"
    )
    int delete(@Param("programCurriculumId") Long programCurriculumId);
}
