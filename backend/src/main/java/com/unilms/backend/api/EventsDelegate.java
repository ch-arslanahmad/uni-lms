package com.unilms.backend.api;

import com.unilms.backend.config.security.SectionAccessService;
import com.unilms.backend.dto.DtoMapper;
import com.unilms.backend.model.generated.CourseEvent;
import com.unilms.backend.model.generated.CourseEventWrite;
import com.unilms.backend.service.CourseEventService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EventsDelegate implements EventsApiDelegate {

    private final CourseEventService eventService;
    private final SectionAccessService sectionAccessService;
    private final DtoMapper dtoMapper;

    @Override
    @PreAuthorize("@sectionAccessService.canReadSection(#sectionId)")
    public ResponseEntity<List<CourseEvent>> listEvents(Long sectionId) {
        return ResponseEntity.ok(
            eventService
                .findBySectionId(sectionId)
                .stream()
                .map(dtoMapper::toDto)
                .toList()
        );
    }

    @Override
    @PreAuthorize("@sectionAccessService.isTeacherOf(#sectionId)")
    public ResponseEntity<CourseEvent> createEvent(
        Long sectionId,
        CourseEventWrite courseEventWrite
    ) {
        var model = dtoMapper.toModel(courseEventWrite);
        model.setSectionId(sectionId);
        model.setCreatedBy(sectionAccessService.getCurrentUserId());
        Long createdId = eventService.create(model);
        return ResponseEntity.status(HttpStatus.CREATED).body(
            dtoMapper.toDto(eventService.getById(createdId))
        );
    }

    @Override
    @PreAuthorize("@sectionAccessService.canManageEvent(#eventId)")
    public ResponseEntity<CourseEvent> updateEvent(
        Long eventId,
        CourseEventWrite courseEventWrite
    ) {
        return ResponseEntity.ok(
            dtoMapper.toDto(
                eventService.update(
                    eventId,
                    dtoMapper.toModel(courseEventWrite)
                )
            )
        );
    }

    @Override
    @PreAuthorize("@sectionAccessService.canManageEvent(#eventId)")
    public ResponseEntity<Void> deleteEvent(Long eventId) {
        eventService.delete(eventId);
        return ResponseEntity.noContent().build();
    }
}
