package com.unilms.backend.repository;

import com.unilms.backend.model.CourseMaterial;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface CourseMaterialMapper {
    String SELECT_COLUMNS = """
    learning_material_id AS material_id, section_id, title AS name,
    CASE WHEN link_url IS NULL THEN 'file' ELSE 'link' END AS material_type,
    link_url AS external_url, NULL::integer AS file_id,
    posted_by AS uploaded_by, posted_at AS created_at
    """;

    @Select(
        "SELECT " +
            SELECT_COLUMNS +
            " FROM learning_material WHERE section_id = #{sectionId} " +
            "ORDER BY posted_at DESC, learning_material_id DESC"
    )
    List<CourseMaterial> findBySectionId(@Param("sectionId") Long sectionId);

    @Select(
        "SELECT " +
            SELECT_COLUMNS +
            " FROM learning_material WHERE learning_material_id = #{materialId}"
    )
    Optional<CourseMaterial> findById(@Param("materialId") Long materialId);

    @Insert(
        """
        INSERT INTO learning_material (section_id, title, link_url, posted_by, posted_at)
        VALUES (
            #{sectionId}, #{name},
            CASE WHEN #{materialType} = 'link' THEN #{externalUrl} ELSE NULL END,
            #{uploadedBy}, #{createdAt}
        )
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "materialId",
        keyColumn = "learning_material_id"
    )
    Long insertRow(CourseMaterial material);

    default Long insert(CourseMaterial material) {
        insertRow(material);
        return material.getMaterialId();
    }

    @Delete(
        "DELETE FROM learning_material WHERE learning_material_id = #{materialId}"
    )
    int delete(@Param("materialId") Long materialId);
}
