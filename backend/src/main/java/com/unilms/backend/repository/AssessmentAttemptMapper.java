package com.unilms.backend.repository;

import com.unilms.backend.dto.AssessmentAttemptDetails;
import com.unilms.backend.model.AssessmentAttempt;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface AssessmentAttemptMapper {
    @Select(
        "SELECT assessment_attempt_id, assessment_id, student_id, submitted_at FROM assessment_attempt WHERE assessment_id = #{assessmentId} ORDER BY assessment_attempt_id"
    )
    List<AssessmentAttempt> findByAssessmentId(
        @Param("assessmentId") Long assessmentId
    );

    @Select("SELECT assessment_attempt_id, assessment_id, student_id, submitted_at FROM assessment_attempt WHERE assessment_id = #{assessmentId} AND student_id = #{studentId}")
    Optional<AssessmentAttempt> findByAssessmentAndStudent(@Param("assessmentId") Long assessmentId, @Param("studentId") Long studentId);

    @Select(
        "SELECT assessment_attempt_id, assessment_id, student_id, submitted_at FROM assessment_attempt WHERE assessment_attempt_id = #{attemptId}"
    )
    Optional<AssessmentAttempt> findById(@Param("attemptId") Long attemptId);

    @Insert(
        "INSERT INTO assessment_attempt (assessment_id, student_id, submitted_at) VALUES (#{assessmentId}, #{studentId}, #{submittedAt})"
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "assessmentAttemptId",
        keyColumn = "assessment_attempt_id"
    )
    Long insertRow(AssessmentAttempt attempt);

    default Long insert(AssessmentAttempt attempt) {
        insertRow(attempt);
        return attempt.getAssessmentAttemptId();
    }

    @Update("UPDATE assessment_attempt SET submitted_at = #{submittedAt} WHERE assessment_attempt_id = #{assessmentAttemptId} AND submitted_at IS NULL")
    int markSubmitted(AssessmentAttempt attempt);

    @Select(
        """
        SELECT aa.assessment_attempt_id AS attempt_id,
               a.assessment_id,
               a.kind AS assessment_kind,
               a.mode AS assessment_mode,
               a.max_marks AS assessment_max_marks,
               a.opens_at AS assessment_opens_at,
               a.deadline AS assessment_deadline,
               a.section_id,
               aa.student_id
        FROM assessment_attempt aa
        JOIN assessment a ON a.assessment_id = aa.assessment_id
        WHERE aa.assessment_attempt_id = #{attemptId}
        """
    )
    Optional<AssessmentAttemptDetails> findAssessmentAttemptDetails(
        @Param("attemptId") Long attemptId
    );

    @Select(
        """
        SELECT aa.assessment_attempt_id AS attempt_id,
               a.assessment_id,
               a.kind AS assessment_kind,
               a.mode AS assessment_mode,
               a.max_marks AS assessment_max_marks,
               a.opens_at AS assessment_opens_at,
               a.deadline AS assessment_deadline,
               a.section_id,
               aa.student_id
        FROM assessment_attempt aa
        JOIN assessment a ON a.assessment_id = aa.assessment_id
        WHERE aa.assessment_attempt_id = #{attemptId}
        FOR UPDATE OF aa
        """
    )
    Optional<AssessmentAttemptDetails> findAssessmentAttemptDetailsForUpdate(
        @Param("attemptId") Long attemptId
    );
}
