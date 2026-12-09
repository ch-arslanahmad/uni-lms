package com.unilms.backend.repository;

import com.unilms.backend.model.Requirement;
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
public interface RequirementMapper {
    String SELECT_COLUMNS = """
    SELECT requirement_id, assignment_id, assessment_id, requirement_type, is_required
    FROM requirement
    """;

    @Select(SELECT_COLUMNS + " WHERE assignment_id = #{assignmentId}")
    List<Requirement> findByAssignmentId(
        @Param("assignmentId") Long assignmentId
    );

    @Select(SELECT_COLUMNS + " WHERE assessment_id = #{assessmentId}")
    List<Requirement> findByAssessmentId(
        @Param("assessmentId") Long assessmentId
    );

    @Select(SELECT_COLUMNS + " WHERE requirement_id = #{requirementId}")
    Optional<Requirement> findById(@Param("requirementId") Long requirementId);

    @Insert(
        """
        INSERT INTO requirement (assignment_id, assessment_id, requirement_type, is_required)
        VALUES (#{assignmentId}, #{assessmentId}, #{requirementType}, #{isRequired})
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "requirementId",
        keyColumn = "requirement_id"
    )
    Long insertRow(Requirement requirement);

    default Long insert(Requirement requirement) {
        insertRow(requirement);
        return requirement.getRequirementId();
    }

    @Update(
        """
        UPDATE requirement
        SET requirement_type = #{requirementType}, is_required = #{isRequired}
        WHERE requirement_id = #{requirementId}
        """
    )
    Long update(Requirement requirement);

    @Delete("DELETE FROM requirement WHERE requirement_id = #{requirementId}")
    int delete(@Param("requirementId") Long requirementId);
}
