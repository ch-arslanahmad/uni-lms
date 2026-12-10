package com.unilms.backend.service;

import com.unilms.backend.model.Question;
import com.unilms.backend.model.QuestionReply;
import com.unilms.backend.repository.QuestionMapper;
import com.unilms.backend.repository.QuestionReplyMapper;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class QuestionService {

    private final QuestionMapper questionMapper;
    private final QuestionReplyMapper questionReplyMapper;

    public List<Question> findBySectionId(
        Long sectionId,
        String status,
        Long currentUserId,
        boolean privileged
    ) {
        // The OpenAPI enum is documentation for a String filter, so the
        // allowed values are checked here instead of silently matching none.
        if (
            status != null &&
            !status.equals("open") &&
            !status.equals("resolved")
        ) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "status must be open or resolved"
            );
        }
        var questions = questionMapper.findBySectionId(
            sectionId,
            status,
            currentUserId,
            privileged
        );
        Map<Long, QuestionReply> replies = questionReplyMapper
            .findBySectionId(sectionId)
            .stream()
            .collect(
                Collectors.toMap(QuestionReply::getQuestionId, Function.identity())
            );
        questions.forEach(q -> q.setReply(replies.get(q.getQuestionId())));
        return questions;
    }

    public Question getById(Long questionId) {
        var question = questionMapper.findById(questionId).orElseThrow(() ->
            new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Question not found"
            )
        );
        questionReplyMapper
            .findByQuestionId(questionId)
            .ifPresent(question::setReply);
        return question;
    }

    public Long create(Question question) {
        if (question.getStatus() == null) {
            question.setStatus("open");
        }
        if (question.getVisibility() == null) {
            question.setVisibility("public");
        }
        questionMapper.insert(question);
        return question.getQuestionId();
    }

    /**
     * Inserts the one reply. A second reply is rejected by UNIQUE(question_id)
     * and becomes a 409 through the shared exception handler.
     */
    @Transactional
    public QuestionReply reply(Long questionId, QuestionReply reply) {
        getById(questionId); // 404 for a missing question before the insert
        reply.setQuestionId(questionId);
        reply.setCreatedAt(OffsetDateTime.now());
        questionReplyMapper.insert(reply);
        return questionReplyMapper
            .findByQuestionId(questionId)
            .orElseThrow();
    }

    @Transactional
    public Question resolve(Long questionId) {
        var question = getById(questionId);
        if ("resolved".equals(question.getStatus())) {
            return question; // idempotent: keep the first resolved_at
        }
        questionMapper.resolve(questionId, OffsetDateTime.now());
        return getById(questionId);
    }
}
