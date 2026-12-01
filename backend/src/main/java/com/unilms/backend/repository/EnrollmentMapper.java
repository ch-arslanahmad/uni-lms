package com.unilms.backend.repository;

import com.unilms.backend.model.Enrollment;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.ResultMap;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface EnrollmentMapper {
    String selectQuery = """
        SELECT enrollment_id, enrolled_at,
        student.user_id AS student_user_id, student.username, student.email, student.full_name, student.global_role,
        section.section_id AS section_section_id, section.section_code, section.results_published_at, section.published_by, section.subject_id, section.semester_id, section.program_id FROM enrollment
        INNER JOIN user_account as student ON enrollment.student_id = student.user_id
        INNER JOIN section ON enrollment.section_id = section.section_id
        WHERE student.global_role = 'student'
    """;

    @Select(
        """
            SELECT EXISTS (
            SELECT 1
            FROM enrollment
            WHERE

            <choose>
            <when test="sectionId != null>
                section_id = #{sectionId}
            </when>
            <when test=studentId != null>
                student_id = #{studentId}
            <otherwise>
                1 = 1
            </othwise
           </choose>
        )"""
    )
    boolean exists(
        @Param("sectionId") Long sectionId,
        @Param("studentId") Long studentId
    );

    // select by student & term
    @Select(
        """
        <script>
            SELECT enrollment_id, enrolled_at,
            student.user_id AS student_user_id, student.username, student.email, student.full_name, student.global_role,
            section.section_id AS section_section_id, section.section_code, section.results_published_at, section.published_by, section.subject_id, section.semester_id, section.program_id FROM enrollment
            INNER JOIN user_account as student ON enrollment.student_id = student.user_id
            INNER JOIN section ON enrollment.section_id = section.section_id
            WHERE student.global_role = 'student'
            <if test="studentId != null">
                AND student.user_id = #{studentId}
            </if>
            <if test="semesterId != null">
                AND section.semester_id = #{semesterId}
            </if>
        </script>
        """
    )
    Enrollment getByStudentAndTerm(
        @Param("studentId") Long studentId,
        @Param("semesterId") Long semesterId
    );

    @Select(
        """
        <script>
            """ +
            selectQuery +
            """
                <if test="enrollmentId != null">
                    AND enrollment.enrollment_id = #{enrollmentId}
                </if>
                <if test="studentId != null">
                    AND student.user_id = #{studentId}
                </if>
                <if test="sectionId != null">
                    AND section.section_id = #{sectionId}
                </if>
                <if test="semesterId != null">
                    AND section.semester_id = #{semesterId}
                </if>
            </script>
            """
    )
    @ResultMap("enrollmentResult")
    List<Enrollment> get(
        @Param("enrollmentId") Long enrollmentId,
        @Param("studentId") Long studentId,
        @Param("sectionId") Long sectionId,
        @Param("semesterId") Long semesterId
    );

    @Select(
        """
        <script>
        SELECT COUNT(*)
        FROM enrollment
        WHERE
        <choose>
            <when test="sectionId != null">
                section_id = #{sectionId}
            </when>
            <when test="studentId != null">
                student_id = #{studentId}
            </when>
            <otherwise>
                1 = 1
            </otherwise>
        </choose>
        </script>
        """
    )
    int count(
        @Param("sectionId") Long sectionId,
        @Param("studentId") Long studentId
    );

    @Insert(
        """
            INSERT INTO enrollment (section_id, student_id, enrolled_at)
            VALUES (#{sectionId}, #{studentId}, #{enrolledAt})
            RETURNING enrollment_id
        """
    )
    Long insert(Enrollment enrollment);

    @Insert(
        """
        <script>
        INSERT INTO enrollment (section_id, student_id, enrolled_at)
        VALUES
        <foreach collection="enrollments" item="enrollment" separator=",">
            (#{enrollment.sectionId}, #{enrollment.studentId}, #{enrollment.enrolledAt})
        </foreach>
        </script>
        """
    )
    int bulkInsert(@Param("enrollments") List<Enrollment> enrollments);

    @Delete("DELETE FROM enrollment WHERE enrollment_id = #{enrollmentId}")
    void delete(@Param("enrollmentId") Long enrollmentId);
}
