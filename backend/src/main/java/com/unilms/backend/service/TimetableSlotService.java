package com.unilms.backend.service;

import com.unilms.backend.model.TimetableSlot;
import com.unilms.backend.repository.ExamDatesheetMapper;
import com.unilms.backend.repository.TimetableSlotMapper;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class TimetableSlotService {

    private final TimetableSlotMapper timetableSlotMapper;
    private final ExamDatesheetMapper examDatesheetMapper;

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

    public Long create(TimetableSlot slot) {
        validateSlot(slot);
        timetableSlotMapper.insert(slot);
        return slot.getSlotId();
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
        validateNoExamConflict(slot);
    }

    /**
     * A recurring class must not fall on a day that already has a midterm or
     * final exam for the same section, within the slot's effective range.
     */
    private void validateNoExamConflict(TimetableSlot slot) {
        if (
            slot.getSectionId() == null ||
            slot.getDayOfWeek() == null ||
            slot.getEffectiveFrom() == null
        ) {
            return;
        }
        String day = slot.getDayOfWeek().toLowerCase(Locale.ROOT);
        examDatesheetMapper
            .findBySectionId(slot.getSectionId())
            .stream()
            .filter(exam -> exam.getExamDate() != null)
            .filter(exam -> exam.getExamDate().getDayOfWeek().name().equalsIgnoreCase(day))
            .filter(exam -> !exam.getExamDate().isBefore(slot.getEffectiveFrom()))
            .filter(
                exam ->
                    slot.getEffectiveUntil() == null ||
                    !exam.getExamDate().isAfter(slot.getEffectiveUntil())
            )
            .findFirst()
            .ifPresent(exam -> {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot schedule a class on " +
                        slot.getDayOfWeek() +
                        ": section has " +
                        exam.getExamType() +
                        " (" +
                        exam.getSubjectCode() +
                        ") on " +
                        exam.getExamDate()
                );
            });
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
