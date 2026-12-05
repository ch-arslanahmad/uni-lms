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
        SELECT event_id, section_id, title, start_at, end_at, room, created_by
        FROM course_event
        WHERE section_id = #{sectionId}
        ORDER BY start_at, event_id
        """
    )
    List<CourseEvent> findBySectionId(@Param("sectionId") Long sectionId);

    @Select(
        """
        SELECT event_id, section_id, title, start_at, end_at, room, created_by
        FROM course_event
        WHERE event_id = #{eventId}
        """
    )
    Optional<CourseEvent> findById(@Param("eventId") Long eventId);

    @Insert(
        """
        INSERT INTO course_event (
            section_id, title, start_at, end_at, room, created_by
        )
        VALUES (
            #{sectionId}, #{title}, #{startAt}, #{endAt}, #{room}, #{createdBy}
        )
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "eventId",
        keyColumn = "event_id"
    )
    int insert(CourseEvent event);

    @Update(
        """
        UPDATE course_event
        SET title = #{title},
            start_at = #{startAt},
            end_at = #{endAt},
            room = #{room}
        WHERE event_id = #{eventId}
        """
    )
    int update(CourseEvent event);

    @Delete("DELETE FROM course_event WHERE event_id = #{eventId}")
    int delete(@Param("eventId") Long eventId);
}
