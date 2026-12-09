package com.unilms.backend.repository;

import com.unilms.backend.model.Assignment;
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
public interface AssignmentMapper {
    String SELECT_COLUMNS = """
    SELECT assignment_id, section_id, grading_weight_id, title, instructions,
           max_marks, opens_at, deadline, published_at, created_by
    FROM assignment
    """;

    @Select(
        SELECT_COLUMNS +
            " WHERE section_id = #{sectionId} ORDER BY assignment_id"
    )
    List<Assignment> findBySectionId(@Param("sectionId") Long sectionId);

    @Select(SELECT_COLUMNS + " WHERE assignment_id = #{assignmentId}")
    Optional<Assignment> findById(@Param("assignmentId") Long assignmentId);

    @Insert(
        """
        INSERT INTO assignment (
            section_id, grading_weight_id, title, instructions, max_marks,
            opens_at, deadline, created_by
        )
        VALUES (
            #{sectionId}, #{gradingWeightId}, #{title}, #{instructions}, #{maxMarks},
            #{opensAt}, #{deadline}, #{createdBy}
        )
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "assignmentId",
        keyColumn = "assignment_id"
    )
    Long insertRow(Assignment assignment);

    default Long insert(Assignment assignment) {
        insertRow(assignment);
        return assignment.getAssignmentId();
    }

    @Update(
        """
        UPDATE assignment
        SET grading_weight_id = #{gradingWeightId},
            title = #{title},
            instructions = #{instructions},
            max_marks = #{maxMarks},
            opens_at = #{opensAt},
            deadline = #{deadline}
        WHERE assignment_id = #{assignmentId}
        """
    )
    Long update(Assignment assignment);

    @Delete("DELETE FROM assignment WHERE assignment_id = #{assignmentId}")
    int delete(@Param("assignmentId") Long assignmentId);
}
