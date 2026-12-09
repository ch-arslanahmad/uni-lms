package com.unilms.backend.repository;

import com.unilms.backend.model.Announcement;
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
public interface AnnouncementMapper {
    @Select(
        """
        SELECT announcement_id, section_id, title, body,
               posted_by AS created_by, posted_at AS created_at
        FROM announcement
        WHERE section_id = #{sectionId}
        ORDER BY created_at DESC, announcement_id DESC
        """
    )
    List<Announcement> findBySectionId(@Param("sectionId") Long sectionId);

    @Select(
        """
        SELECT announcement_id, section_id, title, body,
               posted_by AS created_by, posted_at AS created_at
        FROM announcement
        WHERE announcement_id = #{announcementId}
        """
    )
    Optional<Announcement> findById(
        @Param("announcementId") Long announcementId
    );

    @Insert(
        """
        INSERT INTO announcement (section_id, title, body, posted_by, posted_at)
        VALUES (#{sectionId}, #{title}, #{body}, #{createdBy}, #{createdAt})
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "announcementId",
        keyColumn = "announcement_id"
    )
    Long insertRow(Announcement announcement);

    default Long insert(Announcement announcement) {
        insertRow(announcement);
        return announcement.getAnnouncementId();
    }

    @Update(
        """
        UPDATE announcement
        SET title = #{title},
            body = #{body}
        WHERE announcement_id = #{announcementId}
        """
    )
    Long update(Announcement announcement);

    @Delete(
        "DELETE FROM announcement WHERE announcement_id = #{announcementId}"
    )
    int delete(@Param("announcementId") Long announcementId);
}
