package com.unilms.backend.service;

import com.unilms.backend.config.security.SectionAccessService;
import com.unilms.backend.model.Assignment;
import com.unilms.backend.repository.AssignmentMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AssignmentService {

    private final AssignmentMapper assignmentMapper;
    private final SectionService sectionService;
    private final SectionAccessService sectionAccessService;

    public List<Assignment> findBySectionId(Long sectionId) {
        sectionService.getById(sectionId);
        return assignmentMapper.findBySectionId(sectionId);
    }

    public Assignment getById(Long assignmentId) {
        return assignmentMapper
            .findById(assignmentId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Assignment not found"
                )
            );
    }

    public Long create(Long sectionId, Assignment assignment) {
        sectionService.getById(sectionId);
        assignment.setSectionId(sectionId);
        if (assignment.getCreatedBy() == null) {
            assignment.setCreatedBy(sectionAccessService.getCurrentUserId());
        }
        assignmentMapper.insert(assignment);
        return assignment.getAssignmentId();
    }

    public Assignment update(Long assignmentId, Assignment assignment) {
        var existing = getById(assignmentId);
        assignment.setAssignmentId(assignmentId);
        assignment.setSectionId(existing.getSectionId());
        assignment.setCreatedBy(existing.getCreatedBy());
        assignment.setPublishedAt(existing.getPublishedAt());
        if (assignment.getDeadline().isBefore(assignment.getOpensAt())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Assignment deadline must be after it opens"
            );
        }
        if (assignmentMapper.update(assignment) == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Assignment not found"
            );
        }
        return getById(assignmentId);
    }

    public void delete(Long assignmentId) {
        if (assignmentMapper.delete(assignmentId) == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Assignment not found"
            );
        }
    }
}
