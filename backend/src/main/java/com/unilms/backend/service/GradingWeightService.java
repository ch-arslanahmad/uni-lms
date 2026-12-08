package com.unilms.backend.service;

import com.unilms.backend.model.GradingWeight;
import com.unilms.backend.repository.GradingWeightMapper;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class GradingWeightService {

    private final GradingWeightMapper gradingWeightMapper;

    private final SectionService sectionService;

    public List<GradingWeight> findBySectionId(Long sectionId) {
        sectionService.getById(sectionId);
        return gradingWeightMapper.findBySectionId(sectionId);
    }

    public List<GradingWeight> replace(
        Long sectionId,
        BigDecimal assignments,
        BigDecimal lab,
        BigDecimal quiz,
        BigDecimal project,
        BigDecimal midterm,
        BigDecimal finalPercent
    ) {
        sectionService.getById(sectionId);
        validate(assignments, lab, quiz, project, midterm, finalPercent);
        gradingWeightMapper.replace(
            sectionId,
            assignments,
            lab,
            quiz,
            project,
            midterm,
            finalPercent
        );
        return gradingWeightMapper.findBySectionId(sectionId);
    }

    private void validate(BigDecimal... weights) {
        var total = BigDecimal.ZERO;
        for (var weight : weights) {
            if (
                weight == null ||
                weight.compareTo(BigDecimal.ONE) < 0 ||
                weight.compareTo(BigDecimal.valueOf(100)) > 0
            ) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Each grading weight must be between 1 and 100"
                );
            }
            total = total.add(weight);
        }
        if (total.compareTo(BigDecimal.valueOf(100)) != 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Grading weights must total 100 percent"
            );
        }
    }
}
