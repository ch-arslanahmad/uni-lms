package com.unilms.backend.repository;

import com.unilms.backend.model.AssessmentAnswer;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface AssessmentAnswerMapper {
    @Select(
        "SELECT assessment_answer_id, assessment_attempt_id, assessment_question_id, assessment_option_id, text_answer, marks_awarded, comment FROM assessment_answer WHERE assessment_answer_id = #{assessmentAnswerId}"
    )
    Optional<AssessmentAnswer> findById(
        @Param("assessmentAnswerId") Long assessmentAnswerId
    );

    @Select(
        "SELECT assessment_answer_id, assessment_attempt_id, assessment_question_id, assessment_option_id, text_answer, marks_awarded, comment FROM assessment_answer WHERE assessment_attempt_id = #{attemptId} ORDER BY assessment_answer_id"
    )
    List<AssessmentAnswer> findByAttemptId(@Param("attemptId") Long attemptId);

    @Select(
        "SELECT assessment_answer_id, assessment_attempt_id, assessment_question_id, assessment_option_id, text_answer, marks_awarded, comment FROM assessment_answer WHERE assessment_attempt_id = #{attemptId} AND assessment_question_id = #{questionId} FOR UPDATE"
    )
    java.util.Optional<AssessmentAnswer> findByAttemptAndQuestion(
        @Param("attemptId") Long attemptId,
        @Param("questionId") Long questionId
    );

    @Insert(
        "INSERT INTO assessment_answer (assessment_attempt_id, assessment_question_id, assessment_option_id, text_answer, marks_awarded, comment) VALUES (#{assessmentAttemptId}, #{assessmentQuestionId}, #{assessmentOptionId}, #{textAnswer}, #{marksAwarded}, #{comment})"
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "assessmentAnswerId",
        keyColumn = "assessment_answer_id"
    )
    Long insertRow(AssessmentAnswer answer);

    default Long insert(AssessmentAnswer answer) {
        insertRow(answer);
        return answer.getAssessmentAnswerId();
    }

    @Update(
        "UPDATE assessment_answer SET assessment_option_id = #{assessmentOptionId}, text_answer = #{textAnswer}, marks_awarded = #{marksAwarded}, comment = #{comment} WHERE assessment_answer_id = #{assessmentAnswerId}"
    )
    Long update(AssessmentAnswer answer);
}
