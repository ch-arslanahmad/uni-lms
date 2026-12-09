package com.unilms.backend.repository;

import com.unilms.backend.model.DeadlineExtension;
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
public interface DeadlineExtensionMapper {
    String SELECT_COLUMNS = """
    SELECT deadline_extension_id, assignment_id, student_id, extended_until,
           approved_by, approved_at, reason
    FROM deadline_extension
    """;

    @Select(SELECT_COLUMNS + " WHERE assignment_id = #{assignmentId}")
    List<DeadlineExtension> findByAssignmentId(
        @Param("assignmentId") Long assignmentId
    );

    @Select(
        SELECT_COLUMNS +
            " WHERE assignment_id = #{assignmentId} AND student_id = #{studentId}"
    )
    Optional<DeadlineExtension> findByAssignmentIdAndStudentId(
        @Param("assignmentId") Long assignmentId,
        @Param("studentId") Long studentId
    );

    @Select(
        SELECT_COLUMNS + " WHERE deadline_extension_id = #{deadlineExtensionId}"
    )
    Optional<DeadlineExtension> findById(
        @Param("deadlineExtensionId") Long deadlineExtensionId
    );

    @Insert(
        """
        INSERT INTO deadline_extension (
            assignment_id, student_id, extended_until, approved_by, approved_at, reason
        )
        VALUES (
            #{assignmentId}, #{studentId}, #{extendedUntil}, #{approvedBy}, #{approvedAt}, #{reason}
        )
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "deadlineExtensionId",
        keyColumn = "deadline_extension_id"
    )
    Long insertRow(DeadlineExtension extension);

    default Long insert(DeadlineExtension extension) {
        insertRow(extension);
        return extension.getDeadlineExtensionId();
    }

    @Update(
        """
        UPDATE deadline_extension
        SET extended_until = #{extendedUntil}, reason = #{reason}
        WHERE deadline_extension_id = #{deadlineExtensionId}
        """
    )
    Long update(DeadlineExtension extension);

    @Delete(
        "DELETE FROM deadline_extension WHERE deadline_extension_id = #{deadlineExtensionId}"
    )
    int delete(@Param("deadlineExtensionId") Long deadlineExtensionId);
}
