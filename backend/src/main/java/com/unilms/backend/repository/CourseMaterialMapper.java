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

    @Select(
        """
        SELECT material_id, section_id, name, material_type, external_url, file_id,
               uploaded_by, created_at
        FROM course_material
        WHERE section_id = #{sectionId}
        ORDER BY created_at DESC, material_id DESC
        """
    )
    List<CourseMaterial> findBySectionId(@Param("sectionId") Long sectionId);

    @Select(
        """
        SELECT material_id, section_id, name, material_type, external_url, file_id,
               uploaded_by, created_at
        FROM course_material
        WHERE material_id = #{materialId}
        """
    )
    Optional<CourseMaterial> findById(@Param("materialId") Long materialId);

    @Insert(
        """
        INSERT INTO course_material (
            section_id, name, material_type, external_url, file_id, uploaded_by, created_at
        )
        VALUES (
            #{sectionId}, #{name}, #{materialType}, #{externalUrl}, #{fileId}, #{uploadedBy},
            #{createdAt}
        )
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "materialId",
        keyColumn = "material_id"
    )
    int insert(CourseMaterial material);

    @Delete("DELETE FROM course_material WHERE material_id = #{materialId}")
    int delete(@Param("materialId") Long materialId);
}
