package com.unilms.backend.repository;

import com.unilms.backend.model.Assessment;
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
public interface AssessmentMapper {
    String COLUMNS =
        "SELECT assessment_id, section_id, grading_weight_id, title, instructions, kind, mode, physical_room, max_marks, opens_at, deadline, published_at, created_by FROM assessment ";

    @Select(COLUMNS + "WHERE section_id = #{sectionId} ORDER BY assessment_id")
    List<Assessment> findBySectionId(@Param("sectionId") Long sectionId);

    @Select(COLUMNS + "WHERE assessment_id = #{assessmentId}")
    Optional<Assessment> findById(@Param("assessmentId") Long assessmentId);

    @Insert(
        """
        INSERT INTO assessment (section_id, grading_weight_id, title, instructions, kind, mode,
            physical_room, max_marks, opens_at, deadline, created_by)
        VALUES (#{sectionId}, #{gradingWeightId}, #{title}, #{instructions}, #{kind}, #{mode},
            #{physicalRoom}, #{maxMarks}, #{opensAt}, #{deadline}, #{createdBy})
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "assessmentId",
        keyColumn = "assessment_id"
    )
    Long insertRow(Assessment assessment);

    default Long insert(Assessment assessment) {
        insertRow(assessment);
        return assessment.getAssessmentId();
    }

    @Update(
        """
        UPDATE assessment SET grading_weight_id = #{gradingWeightId}, title = #{title},
            instructions = #{instructions}, kind = #{kind}, mode = #{mode},
            physical_room = #{physicalRoom}, max_marks = #{maxMarks},
            opens_at = #{opensAt}, deadline = #{deadline}
        WHERE assessment_id = #{assessmentId}
        """
    )
    Long update(Assessment assessment);

    @Delete("DELETE FROM assessment WHERE assessment_id = #{assessmentId}")
    int delete(@Param("assessmentId") Long assessmentId);
}
