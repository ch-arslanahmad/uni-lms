package com.unilms.backend.service;

import com.unilms.backend.model.UserAccount;
import com.unilms.backend.model.UserAccount.Role;
import com.unilms.backend.repository.UserAccountMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class UserAccountService {

    private final UserAccountMapper userAccountMapper;

    public List<UserAccount> findAll(Role role) {
        if (role != null) {
            return userAccountMapper.findByRole(role);
        }
        return userAccountMapper.findAll();
    }

    public UserAccount getById(Long userId) {
        UserAccount user = userAccountMapper.findById(userId);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }
        return user;
    }

    public UserAccount getByEmail(String email) {
        UserAccount user = userAccountMapper.findByEmail(email);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }
        return user;
    }

    public UserAccount getByUsername(String username) {
        UserAccount user = userAccountMapper.findByUsername(username);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }
        return user;
    }

    /**
     * Login lookup by username or email. Unknown identifiers get the same 401
     * as a bad password so the caller cannot probe for valid accounts.
     */
    public UserAccount getByLogin(String login) {
        UserAccount user = userAccountMapper.findByUsernameOrEmail(login);
        if (user == null) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid username or password"
            );
        }
        return user;
    }

    public Long create(UserAccount userAccount) {
        ensureAdminAvailable(userAccount.getGlobalRole(), null);
        userAccountMapper.insert(userAccount);
        return userAccount.getUserId();
    }

    public UserAccount update(Long userId, UserAccount userAccount) {
        getById(userId);
        ensureAdminAvailable(userAccount.getGlobalRole(), userId);
        userAccount.setUserId(userId);
        if (userAccountMapper.update(userAccount) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }
        return getById(userId);
    }

    private void ensureAdminAvailable(Role requestedRole, Long userId) {
        if (requestedRole != Role.ADMIN) {
            return;
        }
        boolean anotherAdminExists = userId == null
            ? userAccountMapper.existsAdmin()
            : userAccountMapper.existsAdminOtherThan(userId);
        if (anotherAdminExists) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Only one admin account is allowed."
            );
        }
    }

    public void delete(Long userId) {
        UserAccount user = getById(userId);
        if (
            user.getGlobalRole() == Role.ADMIN &&
            !userAccountMapper.existsAdminOtherThan(userId)
        ) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "The only admin account cannot be deleted."
            );
        }
        // Check for dependencies that would prevent deletion
        StringBuilder blockers = new StringBuilder();
        if (userAccountMapper.hasEnrollments(userId)) {
            blockers.append("enrollments, ");
        }
        if (userAccountMapper.hasAssessmentsOrSubmissions(userId)) {
            blockers.append("assessments/submissions, ");
        }
        if (userAccountMapper.hasQuestions(userId)) {
            blockers.append("questions, ");
        }
        if (userAccountMapper.hasTeachingData(userId)) {
            blockers.append("teaching data, ");
        }
        if (blockers.length() > 0) {
            String message = "Cannot delete user: has " + blockers.substring(0, blockers.length() - 2) + ". Disable the account instead.";
            throw new ResponseStatusException(HttpStatus.CONFLICT, message);
        }
        if (userAccountMapper.deleteById(userId) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }
    }
}
