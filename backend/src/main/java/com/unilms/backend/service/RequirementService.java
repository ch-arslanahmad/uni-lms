package com.unilms.backend.service;

import com.unilms.backend.model.Requirement;
import com.unilms.backend.repository.RequirementMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class RequirementService {

    private final RequirementMapper requirementMapper;

    public List<Requirement> findByAssignmentId(Long assignmentId) {
        return requirementMapper.findByAssignmentId(assignmentId);
    }

    public List<Requirement> findByAssessmentId(Long assessmentId) {
        return requirementMapper.findByAssessmentId(assessmentId);
    }

    public Requirement getById(Long requirementId) {
        return requirementMapper.findById(requirementId).orElseThrow(() ->
            new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Requirement not found"
            )
        );
    }

    public Long create(Requirement requirement) {
        requirementMapper.insert(requirement);
        return requirement.getRequirementId();
    }

    public Requirement update(Long requirementId, Requirement requirement) {
        var existing = getById(requirementId);
        requirement.setRequirementId(requirementId);
        requirement.setAssignmentId(existing.getAssignmentId());
        requirement.setAssessmentId(existing.getAssessmentId());
        if (requirementMapper.update(requirement) == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Requirement not found"
            );
        }
        return getById(requirementId);
    }

    public void delete(Long requirementId) {
        if (requirementMapper.delete(requirementId) == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Requirement not found"
            );
        }
    }
}
