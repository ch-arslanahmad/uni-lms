package com.unilms.backend.repository;

import com.unilms.backend.model.VivaRecord;
import java.util.Optional;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface VivaRecordMapper {
    String SELECT_COLUMNS = """
    SELECT viva_record_id, submission_id, assessment_attempt_id, teacher_id,
           status, conducted_at, marks_awarded, room, comment
    FROM viva_record
    """;

    @Select(SELECT_COLUMNS + " WHERE submission_id = #{submissionId}")
    Optional<VivaRecord> findBySubmissionId(
        @Param("submissionId") Long submissionId
    );

    @Select(SELECT_COLUMNS + " WHERE assessment_attempt_id = #{attemptId}")
    Optional<VivaRecord> findByAttemptId(@Param("attemptId") Long attemptId);

    @Select(SELECT_COLUMNS + " WHERE viva_record_id = #{vivaRecordId}")
    Optional<VivaRecord> findById(@Param("vivaRecordId") Long vivaRecordId);

    @Select(
        "SELECT EXISTS (SELECT 1 FROM viva_record WHERE submission_id = #{submissionId})"
    )
    boolean existsBySubmissionId(@Param("submissionId") Long submissionId);

    @Select(
        "SELECT EXISTS (SELECT 1 FROM viva_record WHERE assessment_attempt_id = #{attemptId})"
    )
    boolean existsByAttemptId(@Param("attemptId") Long attemptId);

    @Insert(
        """
        INSERT INTO viva_record (
            submission_id, assessment_attempt_id, teacher_id, status, conducted_at,
            marks_awarded, room, comment
        )
        VALUES (
            #{submissionId}, #{assessmentAttemptId}, #{teacherId}, #{status}, #{conductedAt},
            #{marksAwarded}, #{room}, #{comment}
        )
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "vivaRecordId",
        keyColumn = "viva_record_id"
    )
    Long insertRow(VivaRecord record);

    default Long insert(VivaRecord record) {
        insertRow(record);
        return record.getVivaRecordId();
    }

    @Update(
        """
        UPDATE viva_record
        SET teacher_id = #{teacherId}, status = #{status}, conducted_at = #{conductedAt},
            marks_awarded = #{marksAwarded}, room = #{room}, comment = #{comment}
        WHERE viva_record_id = #{vivaRecordId}
        """
    )
    int update(VivaRecord record);

    @Delete("DELETE FROM viva_record WHERE viva_record_id = #{vivaRecordId}")
    int delete(@Param("vivaRecordId") Long vivaRecordId);
}
