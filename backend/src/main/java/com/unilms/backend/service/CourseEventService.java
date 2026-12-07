package com.unilms.backend.service;

import com.unilms.backend.model.CourseEvent;
import com.unilms.backend.repository.CourseEventMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class CourseEventService {

    private final CourseEventMapper eventMapper;

    public List<CourseEvent> findBySectionId(Long sectionId) {
        return eventMapper.findBySectionId(sectionId);
    }

    public CourseEvent getById(Long eventId) {
        return eventMapper.findById(eventId).orElseThrow(() ->
            new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Course event not found"
            )
        );
    }

    public CourseEvent create(CourseEvent event) {
        validateRange(event);
        eventMapper.insert(event);
        return getById(event.getEventId());
    }

    public CourseEvent update(Long eventId, CourseEvent event) {
        event.setEventId(eventId);
        validateRange(event);
        if (eventMapper.update(event) == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Course event not found"
            );
        }
        return getById(eventId);
    }

    private void validateRange(CourseEvent event) {
        if (!event.getEndAt().isAfter(event.getStartAt())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "End time must be after start time"
            );
        }
    }

    public void delete(Long eventId) {
        if (eventMapper.delete(eventId) == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Course event not found"
            );
        }
    }
}
