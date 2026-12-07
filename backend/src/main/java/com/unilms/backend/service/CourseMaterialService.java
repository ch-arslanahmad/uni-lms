package com.unilms.backend.service;

import com.unilms.backend.model.CourseMaterial;
import com.unilms.backend.repository.CourseMaterialMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class CourseMaterialService {

    private final CourseMaterialMapper materialMapper;

    public List<CourseMaterial> findBySectionId(Long sectionId) {
        return materialMapper.findBySectionId(sectionId);
    }

    public CourseMaterial getById(Long materialId) {
        return materialMapper.findById(materialId).orElseThrow(() ->
            new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Course material not found"
            )
        );
    }

    public CourseMaterial create(CourseMaterial material) {
        if (
            "link".equals(material.getMaterialType())
                && (material.getExternalUrl() == null || material.getExternalUrl().isBlank())
        ) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "A link material requires a URL"
            );
        }
        materialMapper.insert(material);
        return getById(material.getMaterialId());
    }

    public void delete(Long materialId) {
        if (materialMapper.delete(materialId) == 0) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Course material not found"
            );
        }
    }
}
