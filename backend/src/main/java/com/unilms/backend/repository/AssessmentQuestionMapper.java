package com.unilms.backend.repository;

import com.unilms.backend.model.AssessmentQuestion;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AssessmentQuestionMapper {
    @Select(
        "SELECT assessment_question_id, assessment_id, prompt, created_at FROM assessment_question WHERE assessment_question_id = #{questionId}"
    )
    Optional<AssessmentQuestion> findById(@Param("questionId") Long questionId);

    @Select(
        "SELECT assessment_question_id, assessment_id, prompt, created_at FROM assessment_question WHERE assessment_id = #{assessmentId} ORDER BY assessment_question_id"
    )
    List<AssessmentQuestion> findByAssessmentId(
        @Param("assessmentId") Long assessmentId
    );

    @Insert(
        "INSERT INTO assessment_question (assessment_id, prompt, created_at) VALUES (#{assessmentId}, #{prompt}, #{createdAt})"
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "assessmentQuestionId",
        keyColumn = "assessment_question_id"
    )
    Long insertRow(AssessmentQuestion question);

    default Long insert(AssessmentQuestion question) {
        insertRow(question);
        return question.getAssessmentQuestionId();
    }
}
