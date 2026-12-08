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
        SELECT grade_id, submission_id, graded_by, marks_awarded, feedback,
               graded_at, published_at, updated_by, updated_at
        FROM grade
        """;

    @Select(SELECT_COLUMNS + " WHERE submission_id = #{submissionId}")
    Optional<Grade> findBySubmissionId(@Param("submissionId") Long submissionId);

    @Select(SELECT_COLUMNS + " WHERE grade_id = #{gradeId}")
    Optional<Grade> findById(@Param("gradeId") Long gradeId);

    @Insert("""
        INSERT INTO grade (
            submission_id, graded_by, marks_awarded, feedback, graded_at, updated_by, updated_at
        )
        VALUES (
            #{submissionId}, #{gradedBy}, #{marksAwarded}, #{feedback}, #{gradedAt},
            #{updatedBy}, #{updatedAt}
        )
        """)
    @Options(useGeneratedKeys = true, keyProperty = "gradeId", keyColumn = "grade_id")
    int insertRow(Grade grade);

    default Long insert(Grade grade) {
        insertRow(grade);
        return grade.getGradeId();
    }

    @Update("""
        UPDATE grade
        SET marks_awarded = #{marksAwarded},
            feedback = #{feedback},
            updated_by = #{updatedBy},
            updated_at = #{updatedAt}
        WHERE grade_id = #{gradeId}
        """)
    int update(Grade grade);

    @Update("UPDATE grade SET published_at = #{publishedAt} WHERE grade_id = #{gradeId}")
    int publish(
        @Param("gradeId") Long gradeId,
        @Param("publishedAt") java.time.OffsetDateTime publishedAt
    );

    @Delete("DELETE FROM grade WHERE grade_id = #{gradeId}")
    int delete(@Param("gradeId") Long gradeId);
}
