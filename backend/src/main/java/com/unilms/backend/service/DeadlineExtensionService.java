package com.unilms.backend.service;

import com.unilms.backend.config.security.SectionAccessService;
import com.unilms.backend.model.DeadlineExtension;
import com.unilms.backend.repository.DeadlineExtensionMapper;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class DeadlineExtensionService {

    private final DeadlineExtensionMapper deadlineExtensionMapper;
    private final SectionAccessService sectionAccessService;

    public List<DeadlineExtension> findByAssignmentId(Long assignmentId) {
        return deadlineExtensionMapper.findByAssignmentId(assignmentId);
    }

    public DeadlineExtension getByAssignmentIdAndStudentId(Long assignmentId, Long studentId) {
        return deadlineExtensionMapper.findByAssignmentIdAndStudentId(assignmentId, studentId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Deadline extension not found"
                )
            );
    }

    public DeadlineExtension getById(Long deadlineExtensionId) {
        return deadlineExtensionMapper.findById(deadlineExtensionId).orElseThrow(() ->
            new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Deadline extension not found"
            )
        );
    }

    public Long create(DeadlineExtension extension) {
        if (extension.getApprovedBy() == null) {
            extension.setApprovedBy(sectionAccessService.getCurrentUserId());
        }
        if (extension.getApprovedAt() == null) {
            extension.setApprovedAt(OffsetDateTime.now());
        }
        deadlineExtensionMapper.insert(extension);
        return extension.getDeadlineExtensionId();
    }

    public DeadlineExtension update(Long deadlineExtensionId, DeadlineExtension extension) {
        var existing = getById(deadlineExtensionId);
        extension.setDeadlineExtensionId(deadlineExtensionId);
        extension.setAssignmentId(existing.getAssignmentId());
        extension.setStudentId(existing.getStudentId());
        extension.setApprovedBy(existing.getApprovedBy());
        extension.setApprovedAt(existing.getApprovedAt());
        if (deadlineExtensionMapper.update(extension) == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Deadline extension not found"
            );
        }
        return getById(deadlineExtensionId);
    }

    public void delete(Long deadlineExtensionId) {
        if (deadlineExtensionMapper.delete(deadlineExtensionId) == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Deadline extension not found"
            );
        }
    }
}
