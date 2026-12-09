package com.unilms.backend.repository;

import com.unilms.backend.model.AssessmentOption;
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
public interface AssessmentOptionMapper {
    @Select(
        "SELECT assessment_option_id, assessment_question_id, label, is_correct FROM assessment_option WHERE assessment_option_id = #{optionId}"
    )
    Optional<AssessmentOption> findById(@Param("optionId") Long optionId);

    @Select(
        "SELECT assessment_option_id, assessment_question_id, label, is_correct FROM assessment_option WHERE assessment_question_id = #{questionId} ORDER BY assessment_option_id"
    )
    List<AssessmentOption> findByQuestionId(
        @Param("questionId") Long questionId
    );

    @Insert(
        "INSERT INTO assessment_option (assessment_question_id, label, is_correct) VALUES (#{assessmentQuestionId}, #{label}, #{isCorrect})"
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "assessmentOptionId",
        keyColumn = "assessment_option_id"
    )
    Long insertRow(AssessmentOption option);

    default Long insert(AssessmentOption option) {
        insertRow(option);
        return option.getAssessmentOptionId();
    }

    @Update(
        "UPDATE assessment_option SET label = #{label}, is_correct = #{isCorrect} WHERE assessment_option_id = #{assessmentOptionId}"
    )
    Long update(AssessmentOption option);

    @Delete(
        "DELETE FROM assessment_option WHERE assessment_option_id = #{optionId}"
    )
    int delete(@Param("optionId") Long optionId);
}
