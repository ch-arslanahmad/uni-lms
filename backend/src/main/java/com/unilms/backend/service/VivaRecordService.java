package com.unilms.backend.service;

import com.unilms.backend.model.VivaRecord;
import com.unilms.backend.model.generated.VivaRecordWrite;
import com.unilms.backend.repository.AssessmentAttemptMapper;
import com.unilms.backend.repository.GradeMapper;
import com.unilms.backend.repository.VivaRecordMapper;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class VivaRecordService {

    private final AssessmentAttemptMapper assessmentAttemptMapper;
    private final GradeMapper gradeMapper;
    private final VivaRecordMapper vivaRecordMapper;

    public VivaRecord getProjectAttemptViva(Long attemptId) {
        var attemptDetails = assessmentAttemptMapper
            .findAssessmentAttemptDetails(attemptId)
            .orElseThrow(() -> notFound("Assessment attempt"));
        requireProjectAttempt(attemptDetails.getAssessmentKind());
        return vivaRecordMapper.findByAttemptId(attemptId)
            .orElseThrow(() -> notFound("Viva record"));
    }

    @Transactional
    public Long saveProjectAttemptViva(
        Long attemptId,
        VivaRecordWrite request,
        Long teacherId
    ) {
        var attemptDetails = assessmentAttemptMapper
            .findAssessmentAttemptDetailsForUpdate(attemptId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Assessment attempt not found"
                )
            );

        requireProjectAttempt(attemptDetails.getAssessmentKind());
        if (request == null || request.getStatus() == null) {
            throw badRequest("Viva status is required");
        }

        String status = request.getStatus().getValue();
        BigDecimal marks = request.getMarksAwarded();
        if ("conducted".equals(status)) {
            if (request.getConductedAt() == null) {
                throw badRequest("A conducted viva requires conductedAt");
            }
            if (
                marks == null ||
                marks.signum() < 0 ||
                marks.compareTo(attemptDetails.getAssessmentMaxMarks()) > 0
            ) {
                throw badRequest("Viva marks must be between zero and the project maximum");
            }
        } else if ("absent".equals(status)) {
            if (request.getConductedAt() != null) {
                throw badRequest("An absent viva cannot have conductedAt");
            }
            if (marks == null || marks.compareTo(BigDecimal.ZERO) != 0) {
                throw badRequest("An absent viva must have exactly zero marks");
            }
        } else {
            throw badRequest("Viva status must be 'conducted' or 'absent'");
        }

        var existingGrade = gradeMapper.findByAttemptIdForUpdate(attemptId).orElse(null);
        if (existingGrade != null && existingGrade.getPublishedAt() != null) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Cannot change a viva after the attempt grade is published"
            );
        }

        var vivaRecord = vivaRecordMapper
            .findByAttemptId(attemptId)
            .orElseGet(VivaRecord::new); // create a new if not exists

        // create the viva record
        vivaRecord.setAssessmentAttemptId(attemptId);
        vivaRecord.setTeacherId(teacherId);
        vivaRecord.setStatus(status);
        vivaRecord.setConductedAt(request.getConductedAt());
        vivaRecord.setRoom(request.getRoom());
        vivaRecord.setComment(request.getComment());
        vivaRecord.setMarksAwarded(marks);

        if (vivaRecord.getVivaRecordId() == null) {
            vivaRecordMapper.insert(vivaRecord);
        } else {
            if (vivaRecordMapper.update(vivaRecord) == 0) {
                throw notFound("Viva record");
            }
        }

        return vivaRecord.getVivaRecordId();
    }

    private static void requireProjectAttempt(String assessmentKind) {
        if (!"project".equals(assessmentKind)) {
            throw badRequest("Viva records are only for project attempts");
        }
    }

    private static ResponseStatusException notFound(String resource) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, resource + " not found");
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
