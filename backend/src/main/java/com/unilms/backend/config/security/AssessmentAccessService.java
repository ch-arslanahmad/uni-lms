package com.unilms.backend.config.security;

import com.unilms.backend.service.AssessmentService;
import com.unilms.backend.service.AssessmentOptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AssessmentAccessService {
    private final AssessmentService assessmentService;
    private final SectionAccessService sectionAccessService;
    private final AssessmentOptionService assessmentOptionService;

    public boolean canReadAssessment(Long assessmentId) {
        var assessment = assessmentService.getById(assessmentId);
        return sectionAccessService.canReadSection(assessment.getSectionId());
    }

    public boolean canReadAssessmentQuestion(Long questionId) {
        var question = assessmentService.getQuestionById(questionId);
        return canReadAssessment(question.getAssessmentId());
    }

    public boolean canManageAssessment(Long assessmentId) {
        var assessment = assessmentService.getById(assessmentId);
        return sectionAccessService.isAdmin() || sectionAccessService.isTeacherOf(assessment.getSectionId());
    }

    public boolean canManageQuestion(Long questionId) {
        var question = assessmentService.getQuestionById(questionId);
        return canManageAssessment(question.getAssessmentId());
    }

    public boolean canManageOption(Long optionId) {
        var option = assessmentOptionService.getById(optionId);
        return canManageQuestion(option.getAssessmentQuestionId());
    }
}
