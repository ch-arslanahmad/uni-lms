package com.unilms.backend.service;

import com.unilms.backend.model.Assessment;
import com.unilms.backend.model.AssessmentQuestion;
import com.unilms.backend.repository.AssessmentMapper;
import com.unilms.backend.repository.AssessmentQuestionMapper;
import com.unilms.backend.repository.GradingWeightMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AssessmentService {
    private final AssessmentMapper assessments;
    private final AssessmentQuestionMapper questions;
    private final GradingWeightMapper weights;
    private final SectionService sections;

    public List<Assessment> findBySectionId(Long sectionId) {
        sections.getById(sectionId);
        return assessments.findBySectionId(sectionId);
    }

    public Assessment getById(Long assessmentId) {
        return assessments.findById(assessmentId).orElseThrow(() -> notFound("Assessment"));
    }

    @Transactional
    public Long create(Long sectionId, Assessment assessment, Long callerId) {
        sections.getById(sectionId);
        assessment.setSectionId(sectionId);
        assessment.setCreatedBy(callerId);
        validateAssessment(assessment);
        return assessments.insert(assessment);
    }

    @Transactional
    public Assessment update(Long assessmentId, Assessment update) {
        var existing = getById(assessmentId);
        update.setAssessmentId(assessmentId);
        update.setSectionId(existing.getSectionId());
        update.setCreatedBy(existing.getCreatedBy());
        update.setPublishedAt(existing.getPublishedAt());
        validateAssessment(update);
        if (assessments.update(update) == 0) throw notFound("Assessment");
        return getById(assessmentId);
    }

    public void delete(Long assessmentId) {
        if (assessments.delete(assessmentId) == 0) throw notFound("Assessment");
    }

    public List<AssessmentQuestion> findQuestionsByAssessmentId(Long assessmentId) {
        getById(assessmentId);
        return questions.findByAssessmentId(assessmentId);
    }

    public AssessmentQuestion getQuestionById(Long questionId) {
        return questions.findById(questionId).orElseThrow(() -> notFound("Assessment question"));
    }

    @Transactional
    public Long addQuestion(Long assessmentId, AssessmentQuestion question) {
        var assessment = getById(assessmentId);
        if ("project".equals(assessment.getKind())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Project assessments are graded through a viva and cannot have questions");
        }
        question.setAssessmentId(assessmentId);
        question.setCreatedAt(OffsetDateTime.now());
        return questions.insert(question);
    }

    /** Equal question shares; cent rounding remainder is distributed from the first question. */
    public List<BigDecimal> calculateQuestionMarkShares(Long assessmentId) {
        var assessment = getById(assessmentId);
        int count = questions.findByAssessmentId(assessmentId).size();
        if (count == 0) return List.of();
        BigDecimal totalCents = assessment.getMaxMarks().movePointRight(2).setScale(0, RoundingMode.HALF_UP);
        BigDecimal[] divided = totalCents.divideAndRemainder(BigDecimal.valueOf(count));
        int remainder = divided[1].intValueExact();
        return java.util.stream.IntStream.range(0, count)
            .mapToObj(i -> divided[0].add(i < remainder ? BigDecimal.ONE : BigDecimal.ZERO).movePointLeft(2))
            .toList();
    }

    private void validateAssessment(Assessment assessment) {
        if (!List.of("quiz", "midterm", "final", "project").contains(assessment.getKind()) ||
            !List.of("mcq", "upload", "paper").contains(assessment.getMode())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Assessment kind or mode is invalid");
        }
        if (assessment.getMaxMarks() == null || assessment.getMaxMarks().signum() <= 0 ||
            assessment.getOpensAt() == null || assessment.getDeadline() == null ||
            assessment.getOpensAt().isAfter(assessment.getDeadline())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Assessment marks and time window are invalid");
        }
        if (("midterm".equals(assessment.getKind()) || "final".equals(assessment.getKind())) &&
            !"paper".equals(assessment.getMode())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Midterm and final assessments must use paper mode");
        }
        String category = switch (assessment.getKind()) {
            case "quiz" -> "quiz";
            case "project" -> "project";
            case "midterm" -> "midterm";
            case "final" -> "final";
            default -> throw new IllegalStateException();
        };
        var weight = weights.findById(assessment.getGradingWeightId())
            .orElseThrow(() -> notFound("Grading weight"));
        if (!weight.getSectionId().equals(assessment.getSectionId()) || !category.equals(weight.getCategoryName())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Assessment grading weight must match its section and kind");
        }
        if ("paper".equals(assessment.getMode())) {
            if (assessment.getPhysicalRoom() == null || assessment.getPhysicalRoom().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Paper assessments require a room");
            }
        } else if (assessment.getPhysicalRoom() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only paper assessments have a physical room");
        }
    }

    private static ResponseStatusException notFound(String item) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, item + " not found");
    }
}
