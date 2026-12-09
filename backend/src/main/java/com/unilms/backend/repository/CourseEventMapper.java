package com.unilms.backend.repository;

import com.unilms.backend.model.CourseEvent;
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
public interface CourseEventMapper {
    @Select(
        """
        SELECT calendar_event_id AS event_id, section_id, title,
               starts_at AS start_at, ends_at AS end_at, room, created_by
        FROM calendar_event
        WHERE section_id = #{sectionId}
        ORDER BY start_at, event_id
        """
    )
    List<CourseEvent> findBySectionId(@Param("sectionId") Long sectionId);

    @Select(
        """
        SELECT calendar_event_id AS event_id, section_id, title,
               starts_at AS start_at, ends_at AS end_at, room, created_by
        FROM calendar_event
        WHERE calendar_event_id = #{eventId}
        """
    )
    Optional<CourseEvent> findById(@Param("eventId") Long eventId);

    @Insert(
        """
        INSERT INTO calendar_event (
            section_id, title, starts_at, ends_at, room, created_by
        )
        VALUES (
            #{sectionId}, #{title}, #{startAt}, #{endAt}, #{room}, #{createdBy}
        )
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "eventId",
        keyColumn = "calendar_event_id"
    )
    Long insertRow(CourseEvent event);

    default Long insert(CourseEvent event) {
        insertRow(event);
        return event.getEventId();
    }

    @Update(
        """
        UPDATE calendar_event
        SET title = #{title},
            starts_at = #{startAt},
            ends_at = #{endAt},
            room = #{room}
        WHERE calendar_event_id = #{eventId}
        """
    )
    Long update(CourseEvent event);

    @Delete("DELETE FROM calendar_event WHERE calendar_event_id = #{eventId}")
    int delete(@Param("eventId") Long eventId);
}
