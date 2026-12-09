package com.unilms.backend.api;

import com.unilms.backend.config.security.SectionAccessService;
import com.unilms.backend.dto.DtoMapper;
import com.unilms.backend.model.generated.TimetableSlot;
import com.unilms.backend.model.generated.TimetableSlotWrite;
import com.unilms.backend.service.TimetableSlotService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TimetableDelegate implements TimetableApiDelegate {

    private final TimetableSlotService timetableSlotService;
    private final SectionAccessService sectionAccessService;
    private final DtoMapper dtoMapper;

    @Override
    @PreAuthorize("#sectionId == null or @sectionAccessService.canReadSection(#sectionId)")
    public ResponseEntity<List<TimetableSlot>> listTimetableSlots(
        Long programId,
        Long semesterId,
        Long sectionId
    ) {
        Long memberId = sectionAccessService.isAdmin() ? null : sectionAccessService.getCurrentUserId();
        return ResponseEntity.ok(
            timetableSlotService
                .find(programId, semesterId, sectionId, memberId)
                .stream()
                .map(dtoMapper::toDto)
                .toList()
        );
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TimetableSlot> createTimetableSlot(
        TimetableSlotWrite timetableSlotWrite
    ) {
        var model = dtoMapper.toModel(timetableSlotWrite);
        model.setCreatedBy(sectionAccessService.getCurrentUserId());
        Long createdId = timetableSlotService.create(model);
        return ResponseEntity.status(HttpStatus.CREATED).body(dtoMapper.toDto(timetableSlotService.getById(createdId)));
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TimetableSlot> updateTimetableSlot(
        Long slotId,
        TimetableSlotWrite timetableSlotWrite
    ) {
        return ResponseEntity.ok(
            dtoMapper.toDto(timetableSlotService.update(slotId, dtoMapper.toModel(timetableSlotWrite)))
        );
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteTimetableSlot(Long slotId) {
        timetableSlotService.delete(slotId);
        return ResponseEntity.noContent().build();
    }
}
