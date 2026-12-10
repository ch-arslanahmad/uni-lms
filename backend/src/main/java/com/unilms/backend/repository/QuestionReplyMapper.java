package com.unilms.backend.repository;

import com.unilms.backend.model.QuestionReply;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface QuestionReplyMapper {
    @Select(
        """
        SELECT question_reply_id, question_id, author_id, body, created_at
        FROM question_reply
        WHERE question_id = #{questionId}
        """
    )
    Optional<QuestionReply> findByQuestionId(@Param("questionId") Long questionId);

    /** All replies for a section in one query, attached to questions by the service. */
    @Select(
        """
        SELECT r.question_reply_id, r.question_id, r.author_id, r.body, r.created_at
        FROM question_reply r
        JOIN question q ON q.question_id = r.question_id
        WHERE q.section_id = #{sectionId}
        """
    )
    List<QuestionReply> findBySectionId(@Param("sectionId") Long sectionId);

    @Insert(
        """
        INSERT INTO question_reply (question_id, author_id, body, created_at)
        VALUES (#{questionId}, #{authorId}, #{body}, #{createdAt})
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "questionReplyId",
        keyColumn = "question_reply_id"
    )
    Long insertRow(QuestionReply reply);

    default Long insert(QuestionReply reply) {
        insertRow(reply);
        return reply.getQuestionReplyId();
    }
}
