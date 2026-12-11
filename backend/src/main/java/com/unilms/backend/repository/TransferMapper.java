package com.unilms.backend.repository;

import com.unilms.backend.model.Enrollment;
import com.unilms.backend.model.Section;
import com.unilms.backend.model.UserAccount;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * CSV transfer queries: natural-key lookups and inserts for the
 * bulk import, plus the export reads. Plain CRUD stays in the per-table
 * mappers; this one only holds what the transfer endpoints need.
 */
@Mapper
public interface TransferMapper {
    // --- users import ---

    // UserAccountMapper.insert omits department_id, so transfer inserts
    // need their own statement to keep the CSV department.
    @Insert(
        """
        INSERT INTO user_account
            (username, email, full_name, global_role, password_hash, disabled, created_at, department_id)
        VALUES
            (#{username}, #{email}, #{fullName}, #{globalRole}, #{passwordHash},
             #{disabled}, #{createdAt}, #{departmentId})
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "userId",
        keyColumn = "user_id"
    )
    Long insertUser(UserAccount user);

    @Select(
        "SELECT department_id FROM departments WHERE department_code = #{departmentCode}"
    )
    Long findDepartmentIdByCode(@Param("departmentCode") String departmentCode);

    @Select("SELECT EXISTS (SELECT 1 FROM user_account WHERE email = #{email})")
    boolean existsByEmail(@Param("email") String email);

    @Select(
        "SELECT EXISTS (SELECT 1 FROM user_account WHERE username = #{username})"
    )
    boolean existsByUsername(@Param("username") String username);

    @Select("SELECT EXISTS (SELECT 1 FROM user_account WHERE global_role = 'admin')")
    boolean existsAdmin();

    // --- subjects import ---

    // SubjectMapper.insert does the insert; this is only the duplicate check.
    @Select(
        "SELECT subject_id FROM subject WHERE subject_code = #{subjectCode}"
    )
    Long findSubjectIdByCode(@Param("subjectCode") String subjectCode);

    // --- enrollments import: resolve the CSV natural keys ---

    // student_roll_no is the student's user_id (the frontend mock exports
    // and imports it that way); non-students never match.
    @Select(
        "SELECT user_id FROM user_account WHERE user_id = #{rollNo} AND global_role = 'student'"
    )
    Long findStudentIdByRollNo(@Param("rollNo") Long rollNo);

    // term_year is not unique — the DB reuses term names across semesters,
    // so the section lookup below resolves a term and a section together
    // and there is no term_name -> semester lookup here.

    // section_code labels a class group and repeats across subjects in the
    // same term, so this can return several sections. The service must
    // treat anything but exactly one match as a row error.
    @Select(
        """
        SELECT s.section_id, s.section_code, s.subject_id, s.semester_id, s.program_id
        FROM section s
        INNER JOIN semester sem ON sem.semester_id = s.semester_id
        WHERE sem.term_year = #{termYear} AND s.section_code = #{sectionCode}
        ORDER BY s.section_id
        """
    )
    List<Section> findSectionsByTermAndCode(
        @Param("termYear") String termYear,
        @Param("sectionCode") String sectionCode
    );

    // --- exports: one row per record, in table order ---

    @Select(
        """
        SELECT ua.full_name, ua.email, ua.global_role, d.department_code
        FROM user_account ua
        LEFT JOIN departments d ON d.department_id = ua.department_id
        ORDER BY ua.user_id
        """
    )
    List<UserAccount> findUsersForExport();

    @Select(
        """
        SELECT e.student_id, sem.term_year AS term_name, s.section_code
        FROM enrollment e
        INNER JOIN section s ON s.section_id = e.section_id
        INNER JOIN semester sem ON sem.semester_id = s.semester_id
        ORDER BY e.enrollment_id
        """
    )
    List<Enrollment> findEnrollmentsForExport();

    // Subjects export reuses SubjectMapper.find(null, null, null), which
    // already returns department_code. Enrollment insert and duplicate
    // check reuse EnrollmentMapper.insert / exists.
}
