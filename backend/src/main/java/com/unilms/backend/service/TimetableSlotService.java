package com.unilms.backend.service;

import com.unilms.backend.model.TimetableSlot;
import com.unilms.backend.repository.TimetableSlotMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class TimetableSlotService {

    private final TimetableSlotMapper timetableSlotMapper;

    public List<TimetableSlot> find(
        Long programId,
        Long semesterId,
        Long sectionId,
        Long memberId
    ) {
        return timetableSlotMapper.find(
            programId,
            semesterId,
            sectionId,
            memberId
        );
    }

    public TimetableSlot getById(Long slotId) {
        return timetableSlotMapper
            .findById(slotId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Timetable slot not found"
                )
            );
    }

    public TimetableSlot create(TimetableSlot slot) {
        validateSlot(slot);
        timetableSlotMapper.insert(slot);
        return getById(slot.getSlotId());
    }

    public TimetableSlot update(Long slotId, TimetableSlot slot) {
        slot.setSlotId(slotId);

        validateSlot(slot);

        if (timetableSlotMapper.update(slot) == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Timetable slot not found"
            );
        }
        return getById(slotId);
    }

    private void validateSlot(TimetableSlot slot) {
        if (!slot.getEndTime().isAfter(slot.getStartTime())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "End time must be after start time"
            );
        }
        if (
            slot.getEffectiveUntil() != null
                && slot.getEffectiveUntil().isBefore(slot.getEffectiveFrom())
        ) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Effective end date must be on or after effective start date"
            );
        }
    }

    public void delete(Long slotId) {
        if (timetableSlotMapper.delete(slotId) == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Timetable slot not found"
            );
        }
    }
}
