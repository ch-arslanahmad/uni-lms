package com.unilms.backend.service;

import com.unilms.backend.model.ExamDatesheet;
import com.unilms.backend.repository.ExamDatesheetMapper;
import com.unilms.backend.repository.TimetableSlotMapper;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class ExamDatesheetService {

    private final ExamDatesheetMapper examDatesheetMapper;
    private final TimetableSlotMapper timetableSlotMapper;
    private final SectionService sectionService;
    private final SemesterService semesterService;

    public List<ExamDatesheet> findPublished(Long semesterId, String examType) {
        if (
            examType != null
                && !examType.equals("midterm")
                && !examType.equals("final")
        ) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Exam type must be midterm or final"
            );
        }
        return examDatesheetMapper.findPublished(semesterId, examType);
    }

    public List<ExamDatesheet> findBySectionId(Long sectionId) {
        sectionService.getById(sectionId);
        return examDatesheetMapper.findBySectionId(sectionId);
    }

    public ExamDatesheet getById(Long examDatesheetId) {
        return examDatesheetMapper.findById(examDatesheetId).orElseThrow(() ->
            new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Exam datesheet entry not found"
            )
        );
    }

    public Long create(Long sectionId, ExamDatesheet examDatesheet) {
        sectionService.getById(sectionId);
        validateRange(examDatesheet);
        examDatesheet.setSectionId(sectionId);
        validateNoClassConflict(sectionId, examDatesheet);
        examDatesheetMapper.insert(examDatesheet);
        return examDatesheet.getExamDatesheetId();
    }

    public ExamDatesheet update(Long examDatesheetId, ExamDatesheet examDatesheet) {
        var existing = getById(examDatesheetId);
        validateRange(examDatesheet);
        examDatesheet.setExamDatesheetId(examDatesheetId);
        examDatesheet.setSectionId(existing.getSectionId());
        validateNoClassConflict(existing.getSectionId(), examDatesheet);
        if (examDatesheetMapper.update(examDatesheet) == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Exam datesheet entry not found"
            );
        }
        return getById(examDatesheetId);
    }

    public void delete(Long examDatesheetId) {
        if (examDatesheetMapper.delete(examDatesheetId) == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Exam datesheet entry not found"
            );
        }
    }

    @Transactional
    public List<ExamDatesheet> publish(Long semesterId, Long adminId) {
        semesterService.getById(semesterId);
        if (examDatesheetMapper.countBySemesterId(semesterId) == 0) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Cannot publish datesheet for semester: no exam datesheet entries exist"
            );
        }
        examDatesheetMapper.publishBySemester(
            semesterId,
            OffsetDateTime.now(),
            adminId
        );
        return examDatesheetMapper.findBySemesterId(semesterId);
    }

    @Transactional
    public List<ExamDatesheet> retract(Long semesterId) {
        semesterService.getById(semesterId);
        examDatesheetMapper.retractBySemester(semesterId);
        return examDatesheetMapper.findBySemesterId(semesterId);
    }

    private void validateRange(ExamDatesheet examDatesheet) {
        if (!examDatesheet.getEndTime().isAfter(examDatesheet.getStartTime())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Exam end time must be after start time"
            );
        }
    }

    /**
     * An exam must not fall on a day that already has a recurring class for the
     * same section, within that slot's effective range.
     */
    private void validateNoClassConflict(Long sectionId, ExamDatesheet examDatesheet) {
        LocalDate examDate = examDatesheet.getExamDate();
        if (sectionId == null || examDate == null) {
            return;
        }
        String day = examDate.getDayOfWeek().name().toLowerCase(Locale.ROOT);
        timetableSlotMapper
            .find(null, null, sectionId, null)
            .stream()
            .filter(slot -> slot.getDayOfWeek() != null && slot.getDayOfWeek().equalsIgnoreCase(day))
            .filter(slot -> slot.getEffectiveFrom() != null && !examDate.isBefore(slot.getEffectiveFrom()))
            .filter(
                slot ->
                    slot.getEffectiveUntil() == null ||
                    !examDate.isAfter(slot.getEffectiveUntil())
            )
            .findFirst()
            .ifPresent(slot -> {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot schedule " +
                        examDatesheet.getExamType() +
                        " on " +
                        examDate +
                        ": section has a class on " +
                        slot.getDayOfWeek() +
                        " " +
                        slot.getStartTime() +
                        "-" +
                        slot.getEndTime()
                );
            });
    }
}
