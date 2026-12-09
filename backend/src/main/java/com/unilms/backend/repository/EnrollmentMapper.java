package com.unilms.backend.repository;

import com.unilms.backend.model.Enrollment;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.ResultMap;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface EnrollmentMapper {
    String selectQuery = """
        SELECT enrollment_id, enrolled_at,
        student.user_id AS student_user_id, student.username, student.email, student.full_name, student.global_role,
        dept.department_name,
        semester.semester_no,
        section.section_id AS section_section_id, section.section_code, section.results_published_at, section.published_by, section.subject_id, section.semester_id, section.program_id FROM enrollment
        INNER JOIN user_account as student ON enrollment.student_id = student.user_id
        INNER JOIN section ON enrollment.section_id = section.section_id
        LEFT JOIN departments dept ON dept.department_id = student.department_id
        INNER JOIN semester ON section.semester_id = semester.semester_id
        WHERE student.global_role = 'student'
    """;

    @Select(
        """
        <script>
        SELECT EXISTS (
            SELECT 1
            FROM enrollment
            WHERE 1 = 1
            <if test="sectionId != null">
                AND section_id = #{sectionId}
            </if>
            <if test="studentId != null">
                AND student_id = #{studentId}
            </if>
        )
        </script>
        """
    )
    boolean exists(
        @Param("sectionId") Long sectionId,
        @Param("studentId") Long studentId
    );

    // select by student & term
    // list of the student's courses (My Courses tabs, Results semester filter).
    // enrollment_id, enrolled_at, student_user_id/username/email/full_name/global_role,
    // section_section_id/section_code/results_published_at/published_by/subject_id/semester_id/program_id,
    // subject_code, subject_title, credit_hours, term_name (semester.term_year), teacher_name, semester_no
    // Tables involved: enrollment, user_account, section, semester, subject, teacher_section
    @Select(
        """
        <script>
            SELECT enrollment_id, enrolled_at,
            student.user_id AS student_user_id, student.username, student.email, student.full_name, student.global_role,
            section.section_id AS section_section_id, section.section_code, section.results_published_at, section.published_by, section.subject_id, section.semester_id, section.program_id,
            sub.subject_code, sub.title AS subject_title, sub.credit_hours,
            semester.term_year AS term_name,
            semester.semester_no AS semester_no,
            teacher.full_name AS teacher_name
            FROM enrollment
            INNER JOIN user_account as student ON enrollment.student_id = student.user_id
            INNER JOIN section ON enrollment.section_id = section.section_id
            INNER JOIN semester ON section.semester_id = semester.semester_id
            INNER JOIN subject sub ON section.subject_id = sub.subject_id
            INNER JOIN teacher_section ts ON ts.section_id = section.section_id
            INNER JOIN user_account teacher ON ts.teacher_id = teacher.user_id
            WHERE student.global_role = 'student'
            <if test="studentId != null">
                AND student.user_id = #{studentId}
            </if>
            <if test="termYear != null">
                AND semester.term_year = #{termYear}
            </if>
            <if test="semesterNo != null">
                AND semester.semester_no = #{semesterNo}
            </if>
        </script>
        """
    )
    @ResultMap("enrollmentResult")
    List<Enrollment> getByStudentAndTerm(
        @Param("studentId") Long studentId,
        @Param("termYear") String termYear,
        @Param("semesterNo") Integer semesterNo
    );

    // participants of a section (ClassDetail participants, student CoursePage).
    // enrollment_id, enrolled_at,
    // student_user_id, username, email, full_name, global_role, department_name,
    // semester_no,
    // section_section_id, section_code, results_published_at, published_by, subject_id, semester_id, program_id
    // Tables involved: enrollment, user_account, departments, section, semester
    // NOTE: your SQL must additionally return student.department_name (join departments)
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
        WHERE 1 = 1
        <if test="sectionId != null">
            AND section_id = #{sectionId}
        </if>
        <if test="studentId != null">
            AND student_id = #{studentId}
        </if>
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
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "enrollmentId",
        keyColumn = "enrollment_id"
    )
    Long insertRow(Enrollment enrollment);

    default Long insert(Enrollment enrollment) {
        insertRow(enrollment);
        return enrollment.getEnrollmentId();
    }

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
