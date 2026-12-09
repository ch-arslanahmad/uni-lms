package com.unilms.backend.config.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.stereotype.Component;

/**
 * Bearer token transport for this project:
 * the JWT lives in an httpOnly cookie, not in an {@code Authorization} header.
 * Spring's resource-server filter asks this resolver for the token on every request.
 */
@Component
public class CookieBearerTokenResolver implements BearerTokenResolver {

    public static final String COOKIE_NAME = "jwt_token";

    @Override
    public String resolve(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (COOKIE_NAME.equals(cookie.getName())) {
                String value = cookie.getValue();
                return value == null || value.isBlank() ? null : value;
            }
        }
        return null;
    }
}
