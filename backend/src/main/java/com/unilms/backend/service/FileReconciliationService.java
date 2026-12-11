package com.unilms.backend.service;

import com.unilms.backend.repository.FileRecordMapper;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.model.S3Object;

@Service
@RequiredArgsConstructor
public class FileReconciliationService {

    private static final Duration ORPHAN_GRACE_PERIOD = Duration.ofMinutes(15);

    private final StorageService storageService;
    private final FileRecordMapper fileRecordMapper;

    public int purgeOrphanedObjects() {
        Instant cutoff = Instant.now().minus(ORPHAN_GRACE_PERIOD);
        int deleted = 0;
        for (S3Object obj : storageService.listObjects()) {
            if (obj.lastModified() != null && obj.lastModified().isBefore(cutoff)) {
                if (!fileRecordMapper.existsByStoredLocation(obj.key())) {
                    storageService.delete(obj.key());
                    deleted++;
                }
            }
        }
        return deleted;
    }
}
