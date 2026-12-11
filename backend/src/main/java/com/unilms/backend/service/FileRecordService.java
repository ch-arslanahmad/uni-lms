package com.unilms.backend.service;

import com.unilms.backend.model.FileRecord;
import com.unilms.backend.repository.FileRecordMapper;
import java.io.ByteArrayOutputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class FileRecordService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
        "pdf",
        "docx",
        "csv",
        "md",
        "markdown",
        "txt"
    );

    private static final Logger log = Logger.getLogger(
        FileRecordService.class.getName()
    );

    private final FileRecordMapper fileRecordMapper;
    private final StorageService storageService;

    @Value("${app.storage.max-upload-bytes:2097152}")
    private long maxUploadBytes;

    public List<FileRecord> findBySubmissionId(Long submissionId) {
        return fileRecordMapper.findBySubmissionId(submissionId);
    }

    public List<FileRecord> findByAttemptId(Long assessmentAttemptId) {
        return fileRecordMapper.findByAttemptId(assessmentAttemptId);
    }

    public FileRecord getById(Long fileRecordId) {
        return fileRecordMapper
            .findById(fileRecordId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "File record not found"
                )
            );
    }

    public FileRecord upload(
        MultipartFile file,
        String parentType,
        Long parentId
    ) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "File is required"
            );
        }
        if (file.getSize() > maxUploadBytes) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "File exceeds maximum size of " + maxUploadBytes + " bytes"
            );
        }

        String originalName = sanitizeFilename(file.getOriginalFilename());
        String extension = extractExtension(originalName);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Unsupported file type: ." + extension
            );
        }

        try {
            byte[] data = readBytes(file);

            String sha256 = sha256(data);

            String mimeType = detectAndValidateMimeType(
                extension,
                file.getContentType(),
                data
            );
            String objectKey =
                parentType + "/" + parentId + "/" + UUID.randomUUID();

            try (InputStream in = new ByteArrayInputStream(data)) {
                storageService.put(objectKey, in, data.length, mimeType);
            }

            FileRecord record = buildRecord(
                parentType,
                parentId,
                originalName,
                objectKey,
                mimeType,
                data.length,
                sha256
            );

            try {
                fileRecordMapper.insert(record);
            } catch (RuntimeException dbEx) {
                try {
                    storageService.delete(objectKey);
                } catch (RuntimeException ignored) {
                    log.warning(
                        "Failed to delete stored object after DB insert failure: " +
                            ignored.getMessage()
                    );
                }
                throw dbEx;
            }
            return record;
        } catch (IOException ex) {
            throw new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Failed to process uploaded file",
                ex
            );
        }
    }

    public Long create(FileRecord fileRecord) {
        if (fileRecord.getUploadedAt() == null) {
            fileRecord.setUploadedAt(OffsetDateTime.now());
        }
        fileRecordMapper.insert(fileRecord);
        return fileRecord.getFileRecordId();
    }

    public void delete(Long fileRecordId) {
        FileRecord record = getById(fileRecordId);

        if (fileRecordMapper.delete(fileRecordId) == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "File record not found"
            );
        }

        if (
            record.getStoredLocation() != null &&
            !record.getStoredLocation().isBlank()
        ) {
            try {
                storageService.delete(record.getStoredLocation());
            } catch (RuntimeException ex) {
                log.warning(
                    "Failed to delete stored object for fileRecordId " +
                        fileRecordId +
                        " : " +
                        ex.getMessage()
                );
            }
        }
    }

    private byte[] readBytes(MultipartFile file) throws IOException {
        try (
            InputStream input = file.getInputStream();
            ByteArrayOutputStream output = new ByteArrayOutputStream(
                (int) maxUploadBytes
            )
        ) {
            byte[] buffer = new byte[8192];
            long total = 0;
            int read;

            while ((read = input.read(buffer)) != -1) {
                total += read;

                if (total > maxUploadBytes) {
                    throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "File exceeds maximum size"
                    );
                }

                output.write(buffer, 0, read);
            }

            return output.toByteArray();
        }
    }

    private String sha256(byte[] data) {
        try {
            return HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(data)
            );
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    private String sanitizeFilename(String rawName) {
        if (rawName == null || rawName.isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Filename is required"
            );
        }
        String base = Path.of(rawName).getFileName().toString().trim();
        if (base.isEmpty() || base.contains("\r") || base.contains("\n")) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid filename"
            );
        }
        return base;
    }

    private String extractExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot <= 0 || dot == filename.length() - 1) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "File extension is required"
            );
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private String detectAndValidateMimeType(
        String extension,
        String declaredMime,
        byte[] bytes
    ) {
        if (bytes.length == 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "File is empty"
            );
        }

        return switch (extension) {
            case "pdf" -> {
                if (
                    bytes.length < 5 ||
                    bytes[0] != '%' ||
                    bytes[1] != 'P' ||
                    bytes[2] != 'D' ||
                    bytes[3] != 'F' ||
                    bytes[4] != '-'
                ) {
                    throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid PDF file"
                    );
                }
                yield "application/pdf";
            }
            case "docx" -> {
                if (
                    bytes.length < 4 ||
                    bytes[0] != 0x50 ||
                    bytes[1] != 0x4B ||
                    bytes[2] != 0x03 ||
                    bytes[3] != 0x04
                ) {
                    throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid DOCX file"
                    );
                }
                yield "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            }
            case "csv" -> {
                ensureNoNullBytes(bytes);
                yield "text/csv";
            }
            case "md", "markdown" -> {
                ensureNoNullBytes(bytes);
                yield "text/markdown";
            }
            case "txt" -> {
                ensureNoNullBytes(bytes);
                yield "text/plain";
            }
            default -> throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Unsupported file type"
            );
        };
    }

    private void ensureNoNullBytes(byte[] bytes) {
        for (byte value : bytes) {
            if (value == 0) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Binary content is not allowed for text files"
                );
            }
        }
    }

    private FileRecord buildRecord(
        String parentType,
        Long parentId,
        String originalName,
        String objectKey,
        String mimeType,
        long byteSize,
        String sha256
    ) {
        FileRecord record = new FileRecord();
        switch (parentType) {
            case "submission" -> record.setSubmissionId(parentId);
            case "assessment_attempt" -> record.setAssessmentAttemptId(
                parentId
            );
            case "assessment_answer" -> record.setAssessmentAnswerId(parentId);
            case "assessment" -> record.setAssessmentId(parentId);
            case "learning_material" -> record.setLearningMaterialId(parentId);
            default -> throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Unsupported parentType: " + parentType
            );
        }
        record.setOriginalName(originalName);
        record.setStoredLocation(objectKey);
        record.setMimeType(mimeType);
        record.setByteSize(byteSize);
        record.setSha256(sha256);
        record.setUploadedAt(OffsetDateTime.now());
        return record;
    }

}
