package com.unilms.backend.api;

import com.unilms.backend.config.security.FileRecordAccessService;
import com.unilms.backend.config.security.FileRecordAccessService.Operation;
import com.unilms.backend.config.security.GradeAccessService;
import com.unilms.backend.dto.DtoMapper;
import com.unilms.backend.model.generated.FileRecord;
import com.unilms.backend.service.FileRecordService;
import com.unilms.backend.service.StorageService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Component
@RequiredArgsConstructor
public class FileRecordsDelegate implements FileRecordsApiDelegate {

    private final FileRecordService fileRecordService;
    private final StorageService storageService;
    private final GradeAccessService gradeAccessService; // used for pre-authz
    private final FileRecordAccessService fileRecordAccessService;
    private final DtoMapper dtoMapper;

    @Override
    @PreAuthorize("@gradeAccessService.canReadSubmission(#submissionId)")
    public ResponseEntity<List<FileRecord>> listSubmissionFiles(
        Long submissionId
    ) {
        return ResponseEntity.ok(
            fileRecordService
                .findBySubmissionId(submissionId)
                .stream()
                .map(dtoMapper::toDto)
                .toList()
        );
    }

    @Override
    @PreAuthorize("@gradeAccessService.canReadAttempt(#assessmentAttemptId)")
    public ResponseEntity<List<FileRecord>> listAttemptFiles(
        Long assessmentAttemptId
    ) {
        return ResponseEntity.ok(
            fileRecordService
                .findByAttemptId(assessmentAttemptId)
                .stream()
                .map(dtoMapper::toDto)
                .toList()
        );
    }

    @Override
    public ResponseEntity<FileRecord> uploadFile(
        MultipartFile file,
        String parentType,
        Long parentId
    ) {
        fileRecordAccessService.authorizeParent(
            parentType,
            parentId,
            Operation.WRITE
        );
        var saved = fileRecordService.upload(file, parentType, parentId);
        return ResponseEntity.status(HttpStatus.CREATED).body(
            dtoMapper.toDto(saved)
        );
    }

    @Override
    public ResponseEntity<Resource> downloadFile(Long fileRecordId) {
        fileRecordAccessService.authorizeFile(fileRecordId, FileRecordAccessService.Operation.READ);
        var record = fileRecordService.getById(fileRecordId);
        if (
            record.getStoredLocation() == null ||
            record.getStoredLocation().isBlank()
        ) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Stored object not found"
            );
        }
        var s3Stream = storageService.get(record.getStoredLocation());
        MediaType mediaType = MediaType.parseMediaType(record.getMimeType());
        ContentDisposition disposition = ContentDisposition.attachment()
            .filename(record.getOriginalName())
            .build();
        return ResponseEntity.ok()
            .contentType(mediaType)
            .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
            .body(new InputStreamResource(s3Stream));
    }

    @Override
    public ResponseEntity<Void> deleteFileRecord(Long fileRecordId) {
        fileRecordAccessService.authorizeFile(fileRecordId, FileRecordAccessService.Operation.WRITE);
        fileRecordService.delete(fileRecordId);
        return ResponseEntity.noContent().build();
    }
}
