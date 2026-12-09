package com.unilms.backend.repository;

import com.unilms.backend.model.TimetableSlot;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface TimetableSlotMapper {
    @Select(
        """
        <script>
        SELECT cs.class_schedule_id AS slot_id, cs.section_id, cs.teacher_id,
               lower(cs.day_of_week) AS day_of_week, cs.start_time, cs.end_time,
               cs.room, cs.effective_from, cs.effective_until, cs.created_by
        FROM class_schedule cs
        INNER JOIN section s ON s.section_id = cs.section_id
        <where>
            <if test="sectionId != null">AND cs.section_id = #{sectionId}</if>
            <if test="semesterId != null">AND s.semester_id = #{semesterId}</if>
            <if test="programId != null">AND s.program_id = #{programId}</if>
            <if test="memberId != null">AND (
                EXISTS (
                    SELECT 1 FROM teacher_section tsec
                    WHERE tsec.section_id = cs.section_id AND tsec.teacher_id = #{memberId}
                )
                OR EXISTS (
                    SELECT 1 FROM enrollment e
                    WHERE e.section_id = cs.section_id AND e.student_id = #{memberId}
                )
            )</if>
        </where>
        ORDER BY cs.day_of_week, cs.start_time, cs.class_schedule_id
        </script>
        """
    )
    List<TimetableSlot> find(
        @Param("programId") Long programId,
        @Param("semesterId") Long semesterId,
        @Param("sectionId") Long sectionId,
        @Param("memberId") Long memberId
    );

    @Select(
        """
        SELECT class_schedule_id AS slot_id, section_id, teacher_id,
               lower(day_of_week) AS day_of_week, start_time, end_time, room,
               effective_from, effective_until, created_by
        FROM class_schedule
        WHERE class_schedule_id = #{slotId}
        """
    )
    Optional<TimetableSlot> findById(@Param("slotId") Long slotId);

    @Insert(
        """
        INSERT INTO class_schedule (
            section_id, teacher_id, day_of_week, start_time, end_time, room,
            effective_from, effective_until, created_by
        )
        VALUES (
            #{sectionId}, #{teacherId}, #{dayOfWeek}, #{startTime}, #{endTime}, #{room},
            #{effectiveFrom}, #{effectiveUntil}, #{createdBy}
        )
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "slotId",
        keyColumn = "class_schedule_id"
    )
    Long insertRow(TimetableSlot slot);

    default Long insert(TimetableSlot slot) {
        insertRow(slot);
        return slot.getSlotId();
    }

    @Update(
        """
        UPDATE class_schedule
        SET section_id = #{sectionId},
            teacher_id = #{teacherId},
            day_of_week = #{dayOfWeek},
            start_time = #{startTime},
            end_time = #{endTime},
            room = #{room},
            effective_from = #{effectiveFrom},
            effective_until = #{effectiveUntil}
        WHERE class_schedule_id = #{slotId}
        """
    )
    Long update(TimetableSlot slot);

    @Delete("DELETE FROM class_schedule WHERE class_schedule_id = #{slotId}")
    int delete(@Param("slotId") Long slotId);
}
