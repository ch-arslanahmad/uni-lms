package com.unilms.backend.service;

import com.unilms.backend.model.Announcement;
import com.unilms.backend.repository.AnnouncementMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AnnouncementService {

    private final AnnouncementMapper announcementMapper;

    public List<Announcement> findBySectionId(Long sectionId) {
        return announcementMapper.findBySectionId(sectionId);
    }

    public Announcement getById(Long announcementId) {
        return announcementMapper.findById(announcementId).orElseThrow(() ->
            new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Announcement not found"
            )
        );
    }

    public Announcement create(Announcement announcement) {
        announcementMapper.insert(announcement);
        return getById(announcement.getAnnouncementId());
    }

    public Announcement update(Long announcementId, Announcement announcement) {
        announcement.setAnnouncementId(announcementId);
        if (announcementMapper.update(announcement) == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Announcement not found"
            );
        }
        return getById(announcementId);
    }

    public void delete(Long announcementId) {
        if (announcementMapper.delete(announcementId) == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Announcement not found"
            );
        }
    }
}
