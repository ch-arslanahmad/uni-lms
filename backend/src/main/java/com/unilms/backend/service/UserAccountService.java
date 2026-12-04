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

    public UserAccount create(UserAccount userAccount) {
        userAccountMapper.insert(userAccount);
        return getById(userAccount.getUserId());
    }

    public UserAccount update(Long userId, UserAccount userAccount) {
        userAccount.setUserId(userId);
        if (userAccountMapper.update(userAccount) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }
        return getById(userId);
    }

    public void setDisabled(Long userId, boolean disabled) {
        if (userAccountMapper.softDeleteById(userId, disabled) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
        }
    }
}
