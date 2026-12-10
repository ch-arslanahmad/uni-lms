package com.unilms.backend.api;

import com.unilms.backend.model.generated.ImportResult;
import com.unilms.backend.service.TransferService;
import lombok.RequiredArgsConstructor;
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
public class TransferDelegate implements TransferApiDelegate {

    private final TransferService transferService;

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ImportResult> importUsersCsv(MultipartFile file) {
        return ResponseEntity.ok(transferService.importUsers(bytes(file)));
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ImportResult> importEnrollmentsCsv(MultipartFile file) {
        return ResponseEntity.ok(transferService.importEnrollments(bytes(file)));
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ImportResult> importSubjectsCsv(MultipartFile file) {
        return ResponseEntity.ok(transferService.importSubjects(bytes(file)));
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> exportTransferCsv(String type) {
        return csvResponse(transferService.exportCsv(type), type + ".csv");
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> getTransferTemplate(String type) {
        return csvResponse(transferService.templateCsv(type), type + "_template.csv");
    }

    private byte[] bytes(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "The CSV file part is missing or empty."
            );
        }
        try {
            return file.getBytes();
        } catch (Exception e) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "The uploaded file could not be read."
            );
        }
    }

    private ResponseEntity<String> csvResponse(String csv, String filename) {
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType("text/csv"))
            .header(
                HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + filename + "\""
            )
            .body(csv);
    }
}