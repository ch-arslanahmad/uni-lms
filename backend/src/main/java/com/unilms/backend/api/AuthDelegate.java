package com.unilms.backend.api;

import com.unilms.backend.config.security.JwtService;
import com.unilms.backend.dto.DtoMapper;
import com.unilms.backend.model.UserAccount;
import com.unilms.backend.model.generated.AuthResponse;
import com.unilms.backend.model.generated.LoginRequest;
import com.unilms.backend.service.UserAccountService;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
@RequiredArgsConstructor
public class AuthDelegate implements AuthApiDelegate {

    private final UserAccountService userAccountService;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final DtoMapper dtoMapper;

    @Value("${app.jwt.expiration-minutes}")
    private long expirationMinutes;

    @Value("${app.cookie.secure:false}")
    private boolean cookieSecure;

    @Override
    public ResponseEntity<AuthResponse> login(LoginRequest loginRequest) {
        UserAccount user = userAccountService.getByLogin(
            loginRequest.getLogin()
        );

        if (Boolean.TRUE.equals(user.getDisabled())) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid username or password"
            );
        }

        boolean passwordMatches = passwordEncoder.matches(
            loginRequest.getPassword(),
            user.getPasswordHash()
        );
        // Bad password, unknown login and disabled account all return the same
        // 401 body so the response never reveals account state.
        if (!passwordMatches || Boolean.TRUE.equals(user.getDisabled())) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid username or password"
            );
        }

        String token = jwtService.issue(user);

        ResponseCookie cookie = ResponseCookie.from(
            com.unilms.backend.config.security.CookieBearerTokenResolver.COOKIE_NAME,
            token
        )
            .httpOnly(true)
            .secure(cookieSecure)
            .path("/")
            .sameSite("Lax") // keeps the cookie off cross-site POSTs
            .maxAge(Duration.ofMinutes(expirationMinutes))
            .build();

        AuthResponse body = new AuthResponse()
            .accessToken(token)
            .tokenType("Bearer")
            .expiresIn((int) (expirationMinutes * 60))
            .user(dtoMapper.toDto(user));

        return ResponseEntity.ok()
            .header(HttpHeaders.SET_COOKIE, cookie.toString())
            .body(body);
    }

    @Override
    public ResponseEntity<com.unilms.backend.model.generated.UserAccount> getCurrentUser() {
        Authentication authentication =
            SecurityContextHolder.getContext().getAuthentication();

        Long userId;
        try {
            // Design A principal is the Jwt; its subject is the user id.
            var principal = authentication.getPrincipal();
            String subject =
                principal instanceof Jwt jwt
                    ? jwt.getSubject()
                    : authentication.getName();
            userId = Long.valueOf(subject);

            UserAccount user = userAccountService.getById(userId);

            if (Boolean.TRUE.equals(user.getDisabled())) {
                throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid username or password"
                );
            }
        } catch (NumberFormatException | NullPointerException e) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid authentication"
            );
        }

        UserAccount user = userAccountService.getById(userId);
        // The JWT is stateless: an account disabled after login still holds a
        // valid signature. /me is where that is caught, matching login's 401.
        if (Boolean.TRUE.equals(user.getDisabled())) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Account is disabled"
            );
        }

        return ResponseEntity.ok(dtoMapper.toDto(user));
    }

    @Override
    public ResponseEntity<Void> logout() {
        ResponseCookie cookie = ResponseCookie.from(
            com.unilms.backend.config.security.CookieBearerTokenResolver.COOKIE_NAME,
            ""
        )
            .httpOnly(true)
            .secure(cookieSecure)
            .path("/")
            .sameSite("Lax")
            .maxAge(Duration.ZERO)
            .build();
        return ResponseEntity.noContent()
            .header(HttpHeaders.SET_COOKIE, cookie.toString())
            .build();
    }
}
