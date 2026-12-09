package com.unilms.backend.repository;

import com.unilms.backend.model.GradingWeight;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface GradingWeightMapper {
    @Select(
        """
        SELECT grading_weight_id, section_id, category_name, weight_percent
        FROM grading_weight
        WHERE section_id = #{sectionId}
        ORDER BY category_name
        """
    )
    List<GradingWeight> findBySectionId(@Param("sectionId") Long sectionId);

    @Select(
        """
        SELECT grading_weight_id, section_id, category_name, weight_percent
        FROM grading_weight
        WHERE grading_weight_id = #{gradingWeightId}
        """
    )
    Optional<GradingWeight> findById(
        @Param("gradingWeightId") Long gradingWeightId
    );

    @Select(
        """
        SELECT COALESCE(SUM(weight_percent), 0)
        FROM grading_weight
        WHERE section_id = #{sectionId}
        """
    )
    BigDecimal sumBySectionId(@Param("sectionId") Long sectionId);

    @Insert(
        """
        INSERT INTO grading_weight (section_id, category_name, weight_percent)
        VALUES
            (#{sectionId}, 'assignments', 30),
            (#{sectionId}, 'lab', 10),
            (#{sectionId}, 'quiz', 10),
            (#{sectionId}, 'project', 10),
            (#{sectionId}, 'midterm', 20),
            (#{sectionId}, 'final', 20)
        ON CONFLICT (section_id, category_name) DO NOTHING
        """
    )
    Long insertDefaults(@Param("sectionId") Long sectionId);

    @Insert(
        """
        INSERT INTO grading_weight (section_id, category_name, weight_percent)
        VALUES
            (#{sectionId}, 'assignments', #{assignments}),
            (#{sectionId}, 'lab', #{lab}),
            (#{sectionId}, 'quiz', #{quiz}),
            (#{sectionId}, 'project', #{project}),
            (#{sectionId}, 'midterm', #{midterm}),
            (#{sectionId}, 'final', #{finalPercent})
        ON CONFLICT (section_id, category_name)
        DO UPDATE SET weight_percent = EXCLUDED.weight_percent
        """
    )
    int replace(
        @Param("sectionId") Long sectionId,
        @Param("assignments") BigDecimal assignments,
        @Param("lab") BigDecimal lab,
        @Param("quiz") BigDecimal quiz,
        @Param("project") BigDecimal project,
        @Param("midterm") BigDecimal midterm,
        @Param("final") BigDecimal finalPercent
    );
}
