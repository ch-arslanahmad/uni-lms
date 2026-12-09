package com.unilms.backend.repository;

import com.unilms.backend.model.Grade;
import java.util.Optional;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface GradeMapper {
    String SELECT_COLUMNS = """
    SELECT grade_id, submission_id, assessment_attempt_id, graded_by,
           marks_awarded, feedback, graded_at, published_at, updated_by, updated_at
    FROM grade
    """;

    @Select(SELECT_COLUMNS + " WHERE submission_id = #{submissionId}")
    Optional<Grade> findBySubmissionId(
        @Param("submissionId") Long submissionId
    );

    @Select(
        SELECT_COLUMNS + " WHERE assessment_attempt_id = #{assessmentAttemptId}"
    )
    Optional<Grade> findByAttemptId(
        @Param("assessmentAttemptId") Long assessmentAttemptId
    );

    @Select(SELECT_COLUMNS + " WHERE grade_id = #{gradeId}")
    Optional<Grade> findById(@Param("gradeId") Long gradeId);

    @Select(SELECT_COLUMNS + " WHERE grade_id = #{gradeId} FOR UPDATE")
    Optional<Grade> findByIdForUpdate(@Param("gradeId") Long gradeId);

    @Select(
        SELECT_COLUMNS + " WHERE submission_id = #{submissionId} FOR UPDATE"
    )
    Optional<Grade> findBySubmissionIdForUpdate(
        @Param("submissionId") Long submissionId
    );

    @Select(
        SELECT_COLUMNS +
            " WHERE assessment_attempt_id = #{assessmentAttemptId} FOR UPDATE"
    )
    Optional<Grade> findByAttemptIdForUpdate(
        @Param("assessmentAttemptId") Long assessmentAttemptId
    );

    @Insert(
        """
        INSERT INTO grade (
            submission_id, assessment_attempt_id, graded_by, marks_awarded, feedback,
            graded_at, updated_by, updated_at
        )
        VALUES (
            #{submissionId}, #{assessmentAttemptId}, #{gradedBy}, #{marksAwarded}, #{feedback},
            #{gradedAt}, #{updatedBy}, #{updatedAt}
        )
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "gradeId",
        keyColumn = "grade_id"
    )
    Long insertRow(Grade grade);

    default Long insert(Grade grade) {
        insertRow(grade);
        return grade.getGradeId();
    }

    @Update(
        """
        UPDATE grade
        SET marks_awarded = #{marksAwarded},
            feedback = #{feedback},
            updated_by = #{updatedBy},
            updated_at = #{updatedAt}
        WHERE grade_id = #{gradeId}
        """
    )
    Long update(Grade grade);

    @Update(
        "UPDATE grade SET published_at = #{publishedAt} WHERE grade_id = #{gradeId}"
    )
    int publishGrade(
        @Param("gradeId") Long gradeId,
        @Param("publishedAt") java.time.OffsetDateTime publishedAt
    );

    @Delete("DELETE FROM grade WHERE grade_id = #{gradeId}")
    int delete(@Param("gradeId") Long gradeId);
}
