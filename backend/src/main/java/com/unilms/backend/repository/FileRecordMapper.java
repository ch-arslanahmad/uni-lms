package com.unilms.backend.repository;

import com.unilms.backend.model.FileRecord;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface FileRecordMapper {
    String SELECT_COLUMNS = """
    SELECT file_record_id, submission_id, assessment_attempt_id, assessment_answer_id, assessment_id,
           learning_material_id, original_name, stored_location, mime_type,
           byte_size, sha256, uploaded_at
    FROM file_record
    """;

    @Select(SELECT_COLUMNS + " WHERE submission_id = #{submissionId}")
    List<FileRecord> findBySubmissionId(
        @Param("submissionId") Long submissionId
    );

    @Select(
        SELECT_COLUMNS + " WHERE assessment_attempt_id = #{assessmentAttemptId}"
    )
    List<FileRecord> findByAttemptId(
        @Param("assessmentAttemptId") Long assessmentAttemptId
    );

    @Select(SELECT_COLUMNS + " WHERE file_record_id = #{fileRecordId}")
    Optional<FileRecord> findById(@Param("fileRecordId") Long fileRecordId);

    @Insert(
        """
        INSERT INTO file_record (
            submission_id, assessment_attempt_id, assessment_answer_id, assessment_id, learning_material_id,
            original_name, stored_location, mime_type, byte_size, sha256, uploaded_at
        )
        VALUES (
            #{submissionId}, #{assessmentAttemptId}, #{assessmentAnswerId}, #{assessmentId}, #{learningMaterialId},
            #{originalName}, #{storedLocation}, #{mimeType}, #{byteSize},
            #{sha256}, #{uploadedAt}
        )
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "fileRecordId",
        keyColumn = "file_record_id"
    )
    Long insertRow(FileRecord fileRecord);

    default Long insert(FileRecord fileRecord) {
        insertRow(fileRecord);
        return fileRecord.getFileRecordId();
    }

    @Delete("DELETE FROM file_record WHERE file_record_id = #{fileRecordId}")
    int delete(@Param("fileRecordId") Long fileRecordId);

    @Select(
        "SELECT EXISTS(SELECT 1 FROM file_record WHERE stored_location = #{storedLocation})"
    )
    boolean existsByStoredLocation(
        @Param("storedLocation") String storedLocation
    );
}
