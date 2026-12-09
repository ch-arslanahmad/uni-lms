package com.unilms.backend.repository;

import com.unilms.backend.model.TeacherSection;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface TeacherSectionMapper {
    @Select(
        """
        <script>
        SELECT * FROM teacher_section
        <where>
            <if test="teacherSectionId != null">AND teacher_section_id = #{teacherSectionId}</if>
            <if test="sectionId != null">AND section_id = #{sectionId}</if>
            <if test="teacherId != null">AND teacher_id = #{teacherId}</if>
        </where>
        ORDER BY assigned_at
        </script>
        """
    )
    List<TeacherSection> find(
        @Param("teacherSectionId") Long teacherSectionId,
        @Param("sectionId") Long sectionId,
        @Param("teacherId") Long teacherId
    );

    @Insert(
        """
        INSERT INTO teacher_section (section_id, teacher_id, assigned_by, assigned_at)
        VALUES (#{sectionId}, #{teacherId}, #{assignedBy}, #{assignedAt})
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "teacherSectionId",
        keyColumn = "teacher_section_id"
    )
    Long insertRow(TeacherSection teacherSection);

    default Long insert(TeacherSection teacherSection) {
        insertRow(teacherSection);
        return teacherSection.getTeacherSectionId();
    }

    @Delete(
        "DELETE FROM teacher_section WHERE teacher_section_id = #{teacherSectionId}"
    )
    int delete(@Param("teacherSectionId") Long teacherSectionId);
}
