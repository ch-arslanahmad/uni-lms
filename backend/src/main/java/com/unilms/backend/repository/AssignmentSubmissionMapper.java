package com.unilms.backend.repository;

import com.unilms.backend.model.AssignmentSubmission;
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
public interface AssignmentSubmissionMapper {
    String SELECT_COLUMNS = """
    SELECT submission_id, assignment_id, student_id, submission_mode,
           first_submitted_at, submitted_at, is_locked
    FROM assignment_submission
    """;

    @Select(
        SELECT_COLUMNS +
            " WHERE assignment_id = #{assignmentId} ORDER BY submission_id"
    )
    List<AssignmentSubmission> findByAssignmentId(
        @Param("assignmentId") Long assignmentId
    );

    @Select(
        SELECT_COLUMNS +
            " WHERE assignment_id = #{assignmentId} AND student_id = #{studentId}"
    )
    Optional<AssignmentSubmission> findByAssignmentIdAndStudentId(
        @Param("assignmentId") Long assignmentId,
        @Param("studentId") Long studentId
    );

    @Select(SELECT_COLUMNS + " WHERE submission_id = #{submissionId}")
    Optional<AssignmentSubmission> findById(
        @Param("submissionId") Long submissionId
    );

    // Temporary PostgreSQL row lock;
    // held only until the surrounding transaction ends.
    // This is used to prevent concurrent grading of the same submission.
    @Select(
        SELECT_COLUMNS + " WHERE submission_id = #{submissionId} FOR UPDATE"
    )
    Optional<AssignmentSubmission> findByIdForUpdate(
        @Param("submissionId") Long submissionId
    );

    // Persistent business state: mark the submission as locked after grading.
    @Update(
        "UPDATE assignment_submission SET is_locked = TRUE WHERE submission_id = #{submissionId}"
    )
    int markSubmissionLocked(@Param("submissionId") Long submissionId);

    @Insert(
        """
        INSERT INTO assignment_submission (
            assignment_id, student_id, submission_mode, first_submitted_at, submitted_at
        )
        VALUES (
            #{assignmentId}, #{studentId}, #{submissionMode}, #{firstSubmittedAt}, #{submittedAt}
        )
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "submissionId",
        keyColumn = "submission_id"
    )
    Long insertRow(AssignmentSubmission submission);

    default Long insert(AssignmentSubmission submission) {
        insertRow(submission);
        return submission.getSubmissionId();
    }

    @Update(
        """
        UPDATE assignment_submission
        SET submission_mode = #{submissionMode},
            submitted_at = #{submittedAt},
            is_locked = #{isLocked}
        WHERE submission_id = #{submissionId}
        """
    )
    Long update(AssignmentSubmission submission);

    @Delete(
        "DELETE FROM assignment_submission WHERE submission_id = #{submissionId}"
    )
    int delete(@Param("submissionId") Long submissionId);
}
