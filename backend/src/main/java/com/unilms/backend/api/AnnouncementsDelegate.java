package com.unilms.backend.api;

import com.unilms.backend.config.security.SectionAccessService;
import com.unilms.backend.dto.DtoMapper;
import com.unilms.backend.model.generated.Announcement;
import com.unilms.backend.model.generated.AnnouncementWrite;
import com.unilms.backend.service.AnnouncementService;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AnnouncementsDelegate implements AnnouncementsApiDelegate {

    private final AnnouncementService announcementService;
    private final SectionAccessService sectionAccessService;
    private final DtoMapper dtoMapper;

    @Override
    @PreAuthorize("@sectionAccessService.canReadSection(#sectionId)")
    public ResponseEntity<List<Announcement>> listAnnouncements(Long sectionId) {
        return ResponseEntity.ok(
            announcementService
                .findBySectionId(sectionId)
                .stream()
                .map(dtoMapper::toDto)
                .toList()
        );
    }

    @Override
    @PreAuthorize("@sectionAccessService.isTeacherOf(#sectionId)")
    public ResponseEntity<Announcement> createAnnouncement(
        Long sectionId,
        AnnouncementWrite announcementWrite
    ) {
        var model = dtoMapper.toModel(announcementWrite);
        model.setSectionId(sectionId);
        model.setCreatedBy(sectionAccessService.getCurrentUserId());
        model.setCreatedAt(OffsetDateTime.now());
        Long createdId = announcementService.create(model);
        return ResponseEntity.status(HttpStatus.CREATED).body(
            dtoMapper.toDto(announcementService.getById(createdId))
        );
    }

    @Override
    @PreAuthorize("@sectionAccessService.canManageAnnouncement(#announcementId)")
    public ResponseEntity<Announcement> updateAnnouncement(
        Long announcementId,
        AnnouncementWrite announcementWrite
    ) {
        return ResponseEntity.ok(
            dtoMapper.toDto(
                announcementService.update(
                    announcementId,
                    dtoMapper.toModel(announcementWrite)
                )
            )
        );
    }

    @Override
    @PreAuthorize("@sectionAccessService.canManageAnnouncement(#announcementId)")
    public ResponseEntity<Void> deleteAnnouncement(Long announcementId) {
        announcementService.delete(announcementId);
        return ResponseEntity.noContent().build();
    }
}
