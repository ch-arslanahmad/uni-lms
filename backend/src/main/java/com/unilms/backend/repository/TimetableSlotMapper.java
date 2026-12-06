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
    // fetch timetable slots based on optional filters: programId, semesterId, sectionId, memberId
    @Select(
        """
        <script>
        SELECT ts.slot_id, ts.section_id, ts.day_of_week, ts.start_time, ts.end_time, ts.room
        FROM timetable_slot ts
        INNER JOIN section s ON s.section_id = ts.section_id
        <where>
            <if test="sectionId != null">AND ts.section_id = #{sectionId}</if>
            <if test="semesterId != null">AND s.semester_id = #{semesterId}</if>
            <if test="programId != null">AND s.program_id = #{programId}</if>
            <if test="memberId != null">AND (
                EXISTS (
                    SELECT 1 FROM teacher_section tsec
                    WHERE tsec.section_id = ts.section_id AND tsec.teacher_id = #{memberId}
                )
                OR EXISTS (
                    SELECT 1 FROM enrollment e
                    WHERE e.section_id = ts.section_id AND e.student_id = #{memberId}
                )
            )</if>
        </where>
        ORDER BY ts.day_of_week, ts.start_time, ts.slot_id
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
        SELECT slot_id, section_id, day_of_week, start_time, end_time, room
        FROM timetable_slot
        WHERE slot_id = #{slotId}
        """
    )
    Optional<TimetableSlot> findById(@Param("slotId") Long slotId);

    @Insert(
        """
        INSERT INTO timetable_slot (section_id, day_of_week, start_time, end_time, room)
        VALUES (#{sectionId}, #{dayOfWeek}, #{startTime}, #{endTime}, #{room})
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "slotId",
        keyColumn = "slot_id"
    )
    int insert(TimetableSlot slot);

    @Update(
        """
        UPDATE timetable_slot
        SET section_id = #{sectionId},
            day_of_week = #{dayOfWeek},
            start_time = #{startTime},
            end_time = #{endTime},
            room = #{room}
        WHERE slot_id = #{slotId}
        """
    )
    int update(TimetableSlot slot);

    @Delete("DELETE FROM timetable_slot WHERE slot_id = #{slotId}")
    int delete(@Param("slotId") Long slotId);
}
