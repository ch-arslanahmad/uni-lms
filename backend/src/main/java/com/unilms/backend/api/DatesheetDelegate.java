package com.unilms.backend.api;

import com.unilms.backend.config.security.SectionAccessService;
import com.unilms.backend.dto.DtoMapper;
import com.unilms.backend.model.generated.ExamDatesheet;
import com.unilms.backend.model.generated.ExamDatesheetWrite;
import com.unilms.backend.service.ExamDatesheetService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DatesheetDelegate implements DatesheetApiDelegate {

    private final ExamDatesheetService examDatesheetService;
    private final SectionAccessService sectionAccessService;
    private final DtoMapper dtoMapper;

    @Override
    public ResponseEntity<List<ExamDatesheet>> listPublishedDatesheet(
        Long semesterId,
        String examType
    ) {
        return ResponseEntity.ok(
            examDatesheetService
                .findPublished(semesterId, examType)
                .stream()
                .map(dtoMapper::toDto)
                .toList()
        );
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ExamDatesheet>> listSectionDatesheet(
        Long sectionId
    ) {
        return ResponseEntity.ok(
            examDatesheetService
                .findBySectionId(sectionId)
                .stream()
                .map(dtoMapper::toDto)
                .toList()
        );
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ExamDatesheet> createExamDatesheetEntry(
        Long sectionId,
        ExamDatesheetWrite examDatesheetWrite
    ) {
        Long createdId = examDatesheetService.create(
            sectionId,
            dtoMapper.toModel(examDatesheetWrite)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(
            dtoMapper.toDto(examDatesheetService.getById(createdId))
        );
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ExamDatesheet> updateExamDatesheetEntry(
        Long examDatesheetId,
        ExamDatesheetWrite examDatesheetWrite
    ) {
        return ResponseEntity.ok(
            dtoMapper.toDto(
                examDatesheetService.update(
                    examDatesheetId,
                    dtoMapper.toModel(examDatesheetWrite)
                )
            )
        );
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteExamDatesheetEntry(Long examDatesheetId) {
        examDatesheetService.delete(examDatesheetId);
        return ResponseEntity.noContent().build();
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ExamDatesheet>> publishDatesheet(
        Long semesterId
    ) {
        return ResponseEntity.ok(
            examDatesheetService
                .publish(semesterId, sectionAccessService.getCurrentUserId())
                .stream()
                .map(dtoMapper::toDto)
                .toList()
        );
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ExamDatesheet>> retractDatesheet(
        Long semesterId
    ) {
        return ResponseEntity.ok(
            examDatesheetService
                .retract(semesterId)
                .stream()
                .map(dtoMapper::toDto)
                .toList()
        );
    }
}
