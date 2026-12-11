package com.unilms.backend.service;

import com.unilms.backend.model.AssessmentOption;
import com.unilms.backend.repository.AssessmentOptionMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AssessmentOptionService {
    private final AssessmentOptionMapper options;
    private final AssessmentService assessmentService;

    public List<AssessmentOption> findByQuestionId(Long questionId) {
        requireMcqQuestion(questionId);
        return options.findByQuestionId(questionId);
    }

    public List<AssessmentOption> findLabelsByQuestionId(Long questionId) {
        requireMcqQuestion(questionId);
        return options.findByQuestionId(questionId);
    }

    public AssessmentOption getById(Long optionId) {
        return options.findById(optionId).orElseThrow(() -> notFound("Assessment option"));
    }

    public Long create(Long questionId, AssessmentOption option) {
        requireMcqQuestion(questionId);
        option.setAssessmentQuestionId(questionId);
        return options.insert(option);
    }

    public AssessmentOption update(Long optionId, AssessmentOption update) {
        var existing = getById(optionId);
        requireMcqQuestion(existing.getAssessmentQuestionId());
        update.setAssessmentOptionId(optionId);
        update.setAssessmentQuestionId(existing.getAssessmentQuestionId());
        if (options.update(update) == 0) throw notFound("Assessment option");
        return getById(optionId);
    }

    public void delete(Long optionId) {
        getById(optionId);
        if (options.delete(optionId) == 0) throw notFound("Assessment option");
    }

    private void requireMcqQuestion(Long questionId) {
        var question = assessmentService.getQuestionById(questionId);
        var assessment = assessmentService.getById(question.getAssessmentId());
        if (!"mcq".equals(assessment.getMode())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Options can only be added to MCQ assessments");
        }
    }

    private static ResponseStatusException notFound(String item) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, item + " not found");
    }
}
