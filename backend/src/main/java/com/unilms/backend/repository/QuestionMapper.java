package com.unilms.backend.repository;

import com.unilms.backend.model.Question;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface QuestionMapper {
    /**
     * Rows the caller may see: public questions in the section, plus the
     * caller's own private ones. Teachers and admins pass privileged = true
     * and see every question in the section.
     */
    @Select(
        """
        SELECT question_id, section_id, assignment_id, assessment_id, student_id,
               title, body, visibility, created_at
        FROM question
        WHERE section_id = #{sectionId}
          AND (#{privileged} OR visibility = 'public' OR student_id = #{currentUserId,jdbcType=BIGINT})
        ORDER BY created_at DESC, question_id DESC
        """
    )
    List<Question> findBySectionId(
        @Param("sectionId") Long sectionId,
        @Param("currentUserId") Long currentUserId,
        @Param("privileged") boolean privileged
    );

    @Select(
        """
        SELECT question_id, section_id, assignment_id, assessment_id, student_id,
               title, body, visibility, created_at
        FROM question
        WHERE question_id = #{questionId}
        """
    )
    Optional<Question> findById(@Param("questionId") Long questionId);

    @Insert(
        """
        INSERT INTO question (
            section_id, assignment_id, assessment_id, student_id,
            title, body, visibility, created_at
        )
        VALUES (
            #{sectionId}, #{assignmentId}, #{assessmentId}, #{studentId},
            #{title}, #{body}, #{visibility}, #{createdAt}
        )
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "questionId",
        keyColumn = "question_id"
    )
    Long insertRow(Question question);

    default Long insert(Question question) {
        insertRow(question);
        return question.getQuestionId();
    }
}
