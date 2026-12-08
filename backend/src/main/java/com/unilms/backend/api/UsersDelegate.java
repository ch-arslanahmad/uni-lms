package com.unilms.backend.api;

import com.unilms.backend.dto.DtoMapper;
import com.unilms.backend.model.generated.Role;
import com.unilms.backend.model.generated.UserAccount;
import com.unilms.backend.model.generated.UserAccountWrite;
import com.unilms.backend.service.UserAccountService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UsersDelegate implements UsersApiDelegate {

    private final UserAccountService userAccountService;
    private final DtoMapper dtoMapper;

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserAccount>> listUsers(
        Long departmentId,
        Role globalRole,
        Boolean disabled
    ) {
        var users = userAccountService.findAll(dtoMapper.toModelRole(globalRole)).stream()
            .filter(u -> departmentId == null || departmentId.equals(u.getDepartmentId()))
            .filter(u -> disabled == null || disabled.equals(u.getDisabled()))
            .map(dtoMapper::toDto)
            .toList();
        return ResponseEntity.ok(users);
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserAccount> getUser(Long userId) {
        return ResponseEntity.ok(dtoMapper.toDto(userAccountService.getById(userId)));
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserAccount> createUser(UserAccountWrite body) {
        Long createdId = userAccountService.create(dtoMapper.toModel(body));
        return ResponseEntity.status(HttpStatus.CREATED).body(dtoMapper.toDto(userAccountService.getById(createdId)));
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserAccount> updateUser(Long userId, UserAccountWrite body) {
        return ResponseEntity.ok(
            dtoMapper.toDto(userAccountService.update(userId, dtoMapper.toModel(body)))
        );
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteUser(Long userId) {
        userAccountService.setDisabled(userId, true);
        return ResponseEntity.noContent().build();
    }
}
