package com.unilms.backend.service;

import com.unilms.backend.model.FileRecord;
import com.unilms.backend.repository.FileRecordMapper;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class FileRecordService {

    private final FileRecordMapper fileRecordMapper;

    public List<FileRecord> findBySubmissionId(Long submissionId) {
        return fileRecordMapper.findBySubmissionId(submissionId);
    }

    public List<FileRecord> findByAttemptId(Long assessmentAttemptId) {
        return fileRecordMapper.findByAttemptId(assessmentAttemptId);
    }

    public FileRecord getById(Long fileRecordId) {
        return fileRecordMapper.findById(fileRecordId).orElseThrow(() ->
            new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "File record not found"
            )
        );
    }

    public Long create(FileRecord fileRecord) {
        if (fileRecord.getUploadedAt() == null) {
            fileRecord.setUploadedAt(OffsetDateTime.now());
        }
        fileRecordMapper.insert(fileRecord);
        return fileRecord.getFileRecordId();
    }

    public void delete(Long fileRecordId) {
        if (fileRecordMapper.delete(fileRecordId) == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "File record not found"
            );
        }
    }
}
