package com.unilms.backend.service;

import com.unilms.backend.model.Section;
import com.unilms.backend.repository.GradingWeightMapper;
import com.unilms.backend.repository.SectionMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class SectionService {

    private final SectionMapper sectionMapper;

    private final GradingWeightMapper gradingWeightMapper;

    public List<Section> find(
        Long sectionId,
        Long semesterId,
        Long programId,
        Long subjectId,
        String termYear,
        Long memberId
    ) {
        return sectionMapper.find(
            sectionId,
            semesterId,
            programId,
            subjectId,
            termYear,
            memberId
        );
    }

    public Section getById(Long sectionId) {
        return sectionMapper.find(sectionId, null, null, null, null, null).stream()
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Section not found"));
    }

    @Transactional
    public Long create(Section section) {
        sectionMapper.insert(section);
        gradingWeightMapper.insertDefaults(section.getSectionId());
        return section.getSectionId();
    }

    public Section update(Long sectionId, Section section) {
        section.setSectionId(sectionId);
        if (sectionMapper.update(section) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Section not found");
        }
        return getById(sectionId);
    }

    public void delete(Long sectionId) {
        if (sectionMapper.delete(sectionId) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Section not found");
        }
    }
}
