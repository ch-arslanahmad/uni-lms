package com.unilms.backend.repository;

import com.unilms.backend.model.UserAccount;
import com.unilms.backend.model.UserAccount.Role;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface UserAccountMapper {
    String select_query = """
    SELECT user_id, username, email, full_name, global_role,
           password_hash, disabled, created_at
    FROM user_account
    """;

    @Select(select_query + " ORDER BY user_id")
    List<UserAccount> findAll();

    @Select(select_query + " WHERE user_id = #{userId}")
    UserAccount findById(@Param("userId") Long userId);

    @Select(select_query + " WHERE email = #{email}")
    UserAccount findByEmail(@Param("email") String email);

    @Select(select_query + " WHERE username = #{username}")
    UserAccount findByUsername(@Param("username") String username);

    // Login accepts either identifier; usernames and emails are both UNIQUE.
    @Select(
        select_query + " WHERE username = #{login} OR email = #{login} LIMIT 1"
    )
    UserAccount findByUsernameOrEmail(@Param("login") String login);

    @Select(select_query + " WHERE global_role = #{role} ORDER BY user_id")
    List<UserAccount> findByRole(@Param("role") Role role);

    @Select("SELECT EXISTS (SELECT 1 FROM user_account WHERE global_role = 'admin')")
    boolean existsAdmin();

    @Select("SELECT EXISTS (SELECT 1 FROM user_account WHERE global_role = 'admin' AND user_id <> #{userId})")
    boolean existsAdminOtherThan(@Param("userId") Long userId);

    // Check for dependencies that prevent deletion
    @Select("SELECT EXISTS (SELECT 1 FROM enrollment WHERE student_id = #{userId})")
    boolean hasEnrollments(@Param("userId") Long userId);

    @Select("SELECT (EXISTS (SELECT 1 FROM assessment WHERE created_by = #{userId}) OR EXISTS (SELECT 1 FROM assessment_attempt WHERE student_id = #{userId}) OR EXISTS (SELECT 1 FROM assessment_answer WHERE student_id = #{userId}) OR EXISTS (SELECT 1 FROM assignment_submission WHERE student_id = #{userId}))")
    boolean hasAssessmentsOrSubmissions(@Param("userId") Long userId);

    @Select("SELECT (EXISTS (SELECT 1 FROM question WHERE student_id = #{userId}) OR EXISTS (SELECT 1 FROM question_reply WHERE author_id = #{userId}))")
    boolean hasQuestions(@Param("userId") Long userId);

    @Select("SELECT (EXISTS (SELECT 1 FROM teacher_section WHERE teacher_id = #{userId}) OR EXISTS (SELECT 1 FROM grade WHERE graded_by = #{userId}) OR EXISTS (SELECT 1 FROM class_schedule WHERE teacher_id = #{userId}))")
    boolean hasTeachingData(@Param("userId") Long userId);

    @Insert(
        """
        INSERT INTO user_account
            (username, email, full_name, global_role, password_hash, disabled, created_at)
        VALUES
            (#{username}, #{email}, #{fullName}, #{globalRole}, #{passwordHash},
             #{disabled}, #{createdAt})
        """
    )
    @Options(
        useGeneratedKeys = true,
        keyProperty = "userId",
        keyColumn = "user_id"
    )
    Long insertRow(UserAccount userAccount);

    default Long insert(UserAccount userAccount) {
        insertRow(userAccount);
        return userAccount.getUserId();
    }

    @Update(
        """
        UPDATE user_account
        SET username = #{username},
            email = #{email},
            full_name = #{fullName},
            global_role = #{globalRole},
            disabled = #{disabled}
        WHERE user_id = #{userId}
        """
    )
    Long update(UserAccount userAccount);

    @Delete("DELETE FROM user_account WHERE user_id = #{userId}")
    int deleteById(@Param("userId") Long userId);
}
