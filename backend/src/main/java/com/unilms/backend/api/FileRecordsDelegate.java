package com.unilms.backend.api;

import com.unilms.backend.config.security.FileRecordAccessService;
import com.unilms.backend.config.security.GradeAccessService;
import com.unilms.backend.dto.DtoMapper;
import com.unilms.backend.model.generated.FileRecord;
import com.unilms.backend.model.generated.FileRecordWrite;
import com.unilms.backend.service.FileRecordService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FileRecordsDelegate implements FileRecordsApiDelegate {
    private final FileRecordService fileRecordService;
    private final GradeAccessService gradeAccessService;
    private final FileRecordAccessService fileRecordAccessService;
    private final DtoMapper dtoMapper;

    @Override
    @PreAuthorize("@gradeAccessService.canReadSubmission(#submissionId)")
    public ResponseEntity<List<FileRecord>> listSubmissionFiles(Long submissionId) {
        return ResponseEntity.ok(fileRecordService.findBySubmissionId(submissionId).stream().map(dtoMapper::toDto).toList());
    }

    @Override
    @PreAuthorize("@gradeAccessService.isSubmissionOwner(#submissionId)")
    public ResponseEntity<FileRecord> recordSubmissionFile(Long submissionId, FileRecordWrite fileRecordWrite) {
        var file = dtoMapper.toModel(fileRecordWrite);
        file.setSubmissionId(submissionId);
        Long id = fileRecordService.create(file);
        return ResponseEntity.status(HttpStatus.CREATED).body(dtoMapper.toDto(fileRecordService.getById(id)));
    }

    @Override
    @PreAuthorize("@gradeAccessService.canReadAttempt(#assessmentAttemptId)")
    public ResponseEntity<List<FileRecord>> listAttemptFiles(Long assessmentAttemptId) {
        return ResponseEntity.ok(fileRecordService.findByAttemptId(assessmentAttemptId).stream().map(dtoMapper::toDto).toList());
    }

    @Override
    @PreAuthorize("@gradeAccessService.isAttemptOwner(#assessmentAttemptId)")
    public ResponseEntity<FileRecord> recordAttemptFile(Long assessmentAttemptId, FileRecordWrite fileRecordWrite) {
        var file = dtoMapper.toModel(fileRecordWrite);
        file.setAssessmentAttemptId(assessmentAttemptId);
        Long id = fileRecordService.create(file);
        return ResponseEntity.status(HttpStatus.CREATED).body(dtoMapper.toDto(fileRecordService.getById(id)));
    }

    @Override
    @PreAuthorize("@fileRecordAccessService.canDelete(#fileRecordId)")
    public ResponseEntity<Void> deleteFileRecord(Long fileRecordId) {
        fileRecordService.delete(fileRecordId);
        return ResponseEntity.noContent().build();
    }
}
