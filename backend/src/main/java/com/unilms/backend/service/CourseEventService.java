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
        eventMapper.insert(event);
        return getById(event.getEventId());
    }

    public CourseEvent update(Long eventId, CourseEvent event) {
        event.setEventId(eventId);
        if (eventMapper.update(event) == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Course event not found"
            );
        }
        return getById(eventId);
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
