package com.unilms.backend.api;

import com.unilms.backend.config.security.SectionAccessService;
import com.unilms.backend.dto.DtoMapper;
import com.unilms.backend.model.generated.Question;
import com.unilms.backend.model.generated.QuestionReply;
import com.unilms.backend.model.generated.QuestionReplyWrite;
import com.unilms.backend.model.generated.QuestionStatus;
import com.unilms.backend.model.generated.QuestionWrite;
import com.unilms.backend.service.QuestionService;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class QuestionsDelegate implements QuestionsApiDelegate {

    private final QuestionService questionService;
    private final SectionAccessService sectionAccessService;
    private final DtoMapper dtoMapper;

    @Override
    @PreAuthorize("@sectionAccessService.canReadSection(#sectionId)")
    public ResponseEntity<List<Question>> listQuestions(
        Long sectionId,
        QuestionStatus status
    ) {
        Long currentUserId = sectionAccessService.getCurrentUserId();
        // Teachers and admins see every question; students see public ones
        // plus their own private ones.
        boolean privileged =
            sectionAccessService.isAdmin() ||
            sectionAccessService.isTeacherOf(sectionId);
        return ResponseEntity.ok(
            questionService
                .findBySectionId(
                    sectionId,
                    status == null ? null : status.getValue(),
                    currentUserId,
                    privileged
                )
                .stream()
                .map(dtoMapper::toDto)
                .toList()
        );
    }

    @Override
    @PreAuthorize("@sectionAccessService.isEnrolled(#sectionId)")
    public ResponseEntity<Question> createQuestion(
        Long sectionId,
        QuestionWrite questionWrite
    ) {
        var model = dtoMapper.toModel(questionWrite);
        model.setSectionId(sectionId);
        model.setStudentId(sectionAccessService.getCurrentUserId());
        model.setCreatedAt(OffsetDateTime.now());
        Long createdId = questionService.create(model);
        return ResponseEntity.status(HttpStatus.CREATED).body(
            dtoMapper.toDto(questionService.getById(createdId))
        );
    }

    @Override
    @PreAuthorize("@sectionAccessService.canManageQuestion(#questionId)")
    public ResponseEntity<QuestionReply> replyToQuestion(
        Long questionId,
        QuestionReplyWrite questionReplyWrite
    ) {
        var reply = dtoMapper.toModel(questionReplyWrite);
        reply.setAuthorId(sectionAccessService.getCurrentUserId());
        return ResponseEntity.ok(
            dtoMapper.toDto(questionService.reply(questionId, reply))
        );
    }

    @Override
    @PreAuthorize("@sectionAccessService.canManageQuestion(#questionId)")
    public ResponseEntity<Question> resolveQuestion(Long questionId) {
        return ResponseEntity.ok(
            dtoMapper.toDto(questionService.resolve(questionId))
        );
    }
}
