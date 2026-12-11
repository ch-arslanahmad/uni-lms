package com.unilms.backend.api;

import com.unilms.backend.config.security.AssessmentAccessService;
import com.unilms.backend.config.security.SectionAccessService;
import com.unilms.backend.dto.DtoMapper;
import com.unilms.backend.model.generated.Assessment;
import com.unilms.backend.model.generated.AssessmentQuestion;
import com.unilms.backend.model.generated.AssessmentQuestionWrite;
import com.unilms.backend.model.generated.AssessmentWrite;
import com.unilms.backend.model.generated.AssessmentOption;
import com.unilms.backend.model.generated.StudentAssessmentOption;
import com.unilms.backend.model.generated.AssessmentOptionWrite;
import com.unilms.backend.model.generated.AssessmentAttempt;
import com.unilms.backend.model.generated.AssessmentAnswer;
import com.unilms.backend.model.generated.AssessmentAnswerMarkWrite;
import com.unilms.backend.model.generated.AssessmentAnswerWrite;
import com.unilms.backend.model.generated.VivaRecord;
import com.unilms.backend.model.generated.VivaRecordWrite;
import com.unilms.backend.service.AssessmentAnswerService;
import com.unilms.backend.service.AssessmentAttemptService;
import com.unilms.backend.service.AssessmentOptionService;
import com.unilms.backend.service.AssessmentService;
import com.unilms.backend.service.VivaRecordService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AssessmentsDelegate implements AssessmentsApiDelegate {
    private final AssessmentService assessmentService;
    private final AssessmentOptionService assessmentOptionService;
    private final AssessmentAttemptService assessmentAttemptService;
    private final AssessmentAnswerService assessmentAnswerService;
    private final VivaRecordService vivaRecordService;
    private final AssessmentAccessService assessmentAccessService;
    private final SectionAccessService sectionAccessService;
    private final DtoMapper dtoMapper;

    @Override
    @PreAuthorize("@sectionAccessService.canReadSection(#sectionId)")
    public ResponseEntity<List<Assessment>> listAssessments(Long sectionId) {
        return ResponseEntity.ok(assessmentService.findBySectionId(sectionId).stream().map(dtoMapper::toDto).toList());
    }

    @Override
    @PreAuthorize("@sectionAccessService.isAdmin() or @sectionAccessService.isTeacherOf(#sectionId)")
    public ResponseEntity<Assessment> createAssessment(Long sectionId, AssessmentWrite assessmentWrite) {
        Long id = assessmentService.create(sectionId, dtoMapper.toModel(assessmentWrite), sectionAccessService.getCurrentUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(dtoMapper.toDto(assessmentService.getById(id)));
    }

    @Override
    @PreAuthorize("@assessmentAccessService.canReadAssessment(#assessmentId)")
    public ResponseEntity<Assessment> getAssessment(Long assessmentId) {
        return ResponseEntity.ok(dtoMapper.toDto(assessmentService.getById(assessmentId)));
    }

    @Override
    @PreAuthorize("@assessmentAccessService.canManageAssessment(#assessmentId)")
    public ResponseEntity<Assessment> updateAssessment(Long assessmentId, AssessmentWrite assessmentWrite) {
        return ResponseEntity.ok(dtoMapper.toDto(assessmentService.update(assessmentId, dtoMapper.toModel(assessmentWrite))));
    }

    @Override
    @PreAuthorize("@assessmentAccessService.canManageAssessment(#assessmentId)")
    public ResponseEntity<Void> deleteAssessment(Long assessmentId) {
        assessmentService.delete(assessmentId);
        return ResponseEntity.noContent().build();
    }

    @Override
    @PreAuthorize("@assessmentAccessService.canReadAssessment(#assessmentId)")
    public ResponseEntity<List<AssessmentQuestion>> listAssessmentQuestions(Long assessmentId) {
        return ResponseEntity.ok(assessmentService.findQuestionsByAssessmentId(assessmentId).stream().map(dtoMapper::toDto).toList());
    }

    @Override
    @PreAuthorize("@assessmentAccessService.canManageAssessment(#assessmentId)")
    public ResponseEntity<AssessmentQuestion> createAssessmentQuestion(Long assessmentId, AssessmentQuestionWrite write) {
        Long id = assessmentService.addQuestion(assessmentId, dtoMapper.toModel(write));
        var question = assessmentService.findQuestionsByAssessmentId(assessmentId).stream()
            .filter(q -> q.getAssessmentQuestionId().equals(id)).findFirst().orElseThrow();
        return ResponseEntity.status(HttpStatus.CREATED).body(dtoMapper.toDto(question));
    }

    @Override
    @PreAuthorize("@assessmentAccessService.canManageQuestion(#assessmentQuestionId)")
    public ResponseEntity<List<AssessmentOption>> listAssessmentOptions(Long assessmentQuestionId) {
        return ResponseEntity.ok(assessmentOptionService.findByQuestionId(assessmentQuestionId).stream().map(dtoMapper::toDto).toList());
    }

    @Override
    @PreAuthorize("@assessmentAccessService.canReadAssessmentQuestion(#assessmentQuestionId)")
    public ResponseEntity<List<StudentAssessmentOption>> listStudentAssessmentOptions(Long assessmentQuestionId) {
        return ResponseEntity.ok(assessmentOptionService.findLabelsByQuestionId(assessmentQuestionId).stream().map(option -> {
            var safeOption = new StudentAssessmentOption();
            safeOption.setAssessmentOptionId(option.getAssessmentOptionId());
            safeOption.setAssessmentQuestionId(option.getAssessmentQuestionId());
            safeOption.setLabel(option.getLabel());
            return safeOption;
        }).toList());
    }

    @Override
    @PreAuthorize("@assessmentAccessService.canManageQuestion(#assessmentQuestionId)")
    public ResponseEntity<AssessmentOption> createAssessmentOption(Long assessmentQuestionId, AssessmentOptionWrite write) {
        Long id = assessmentOptionService.create(assessmentQuestionId, dtoMapper.toModel(write));
        return ResponseEntity.status(HttpStatus.CREATED).body(dtoMapper.toDto(assessmentOptionService.getById(id)));
    }

    @Override
    @PreAuthorize("@assessmentAccessService.canManageOption(#assessmentOptionId)")
    public ResponseEntity<AssessmentOption> updateAssessmentOption(Long assessmentOptionId, AssessmentOptionWrite write) {
        return ResponseEntity.ok(dtoMapper.toDto(assessmentOptionService.update(assessmentOptionId, dtoMapper.toModel(write))));
    }

    @Override
    @PreAuthorize("@assessmentAccessService.canManageOption(#assessmentOptionId)")
    public ResponseEntity<Void> deleteAssessmentOption(Long assessmentOptionId) {
        assessmentOptionService.delete(assessmentOptionId);
        return ResponseEntity.noContent().build();
    }

    @Override
    @PreAuthorize("@assessmentAccessService.canManageAssessment(#assessmentId)")
    public ResponseEntity<List<AssessmentAttempt>> listAssessmentAttempts(Long assessmentId) {
        return ResponseEntity.ok(
            assessmentAttemptService.findByAssessmentId(assessmentId).stream()
                .map(dtoMapper::toDto)
                .toList()
        );
    }

    @Override
    @PreAuthorize("@sectionAccessService.isStudentRole() and @assessmentAccessService.canReadAssessment(#assessmentId)")
    public ResponseEntity<AssessmentAttempt> getStudentAssessmentAttempt(Long assessmentId) {
        return assessmentAttemptService.findByAssessmentAndStudent(assessmentId, sectionAccessService.getCurrentUserId())
            .map(attempt -> ResponseEntity.ok(dtoMapper.toDto(attempt)))
            .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @Override
    @PreAuthorize("@sectionAccessService.isStudentRole() and @assessmentAccessService.canReadAssessment(#assessmentId)")
    public ResponseEntity<AssessmentAttempt> createAssessmentAttempt(Long assessmentId) {
        var attempt = assessmentAttemptService.createForStudent(
            assessmentId,
            sectionAccessService.getCurrentUserId()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(dtoMapper.toDto(attempt));
    }

    @Override
    @PreAuthorize("@gradeAccessService.canReadAttempt(#assessmentAttemptId)")
    public ResponseEntity<AssessmentAttempt> getAssessmentAttempt(Long assessmentAttemptId) {
        return ResponseEntity.ok(
            dtoMapper.toDto(assessmentAttemptService.getById(assessmentAttemptId))
        );
    }

    @Override
    @PreAuthorize("@gradeAccessService.isAttemptOwner(#assessmentAttemptId)")
    public ResponseEntity<AssessmentAttempt> submitAssessmentAttempt(Long assessmentAttemptId) {
        return ResponseEntity.ok(
            dtoMapper.toDto(assessmentAttemptService.submit(assessmentAttemptId))
        );
    }

    @Override
    @PreAuthorize("@gradeAccessService.canReadAttempt(#assessmentAttemptId)")
    public ResponseEntity<List<AssessmentAnswer>> listAssessmentAnswers(Long assessmentAttemptId) {
        return ResponseEntity.ok(
            assessmentAnswerService.findByAttemptId(assessmentAttemptId).stream()
                .map(dtoMapper::toDto)
                .toList()
        );
    }

    @Override
    @PreAuthorize("@gradeAccessService.isAttemptOwner(#assessmentAttemptId)")
    public ResponseEntity<AssessmentAnswer> saveAssessmentAnswer(
        Long assessmentAttemptId,
        Long assessmentQuestionId,
        AssessmentAnswerWrite write
    ) {
        return ResponseEntity.ok(
            dtoMapper.toDto(
                assessmentAnswerService.saveStudentAnswer(
                    assessmentAttemptId,
                    assessmentQuestionId,
                    dtoMapper.toModel(write)
                )
            )
        );
    }

    @Override
    @PreAuthorize("@gradeAccessService.canWriteAttempt(#assessmentAttemptId)")
    public ResponseEntity<AssessmentAnswer> markAssessmentAnswer(
        Long assessmentAttemptId,
        Long assessmentQuestionId,
        AssessmentAnswerMarkWrite write
    ) {
        return ResponseEntity.ok(
            dtoMapper.toDto(
                assessmentAnswerService.markWrittenAnswer(
                    assessmentAttemptId,
                    assessmentQuestionId,
                    write.getMarksAwarded(),
                    write.getComment()
                )
            )
        );
    }

    @Override
    @PreAuthorize("@gradeAccessService.canReadAttempt(#assessmentAttemptId)")
    public ResponseEntity<VivaRecord> getAssessmentAttemptViva(Long assessmentAttemptId) {
        return ResponseEntity.ok(
            dtoMapper.toDto(vivaRecordService.getProjectAttemptViva(assessmentAttemptId))
        );
    }

    @Override
    @PreAuthorize("@gradeAccessService.canWriteAttempt(#assessmentAttemptId)")
    public ResponseEntity<VivaRecord> saveAssessmentAttemptViva(
        Long assessmentAttemptId,
        VivaRecordWrite write
    ) {
        vivaRecordService.saveProjectAttemptViva(
            assessmentAttemptId,
            write,
            sectionAccessService.getCurrentUserId()
        );
        return ResponseEntity.ok(
            dtoMapper.toDto(vivaRecordService.getProjectAttemptViva(assessmentAttemptId))
        );
    }
}
