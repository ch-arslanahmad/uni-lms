package com.unilms.backend.config;

import com.unilms.backend.config.security.CookieBearerTokenResolver;
import com.unilms.backend.config.security.JwtService;
import com.unilms.backend.model.generated.ErrorResponse;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.cors.CorsConfigurationSource;
import tools.jackson.databind.ObjectMapper;

/**
 * Design A: Spring's built-in {@code BearerTokenAuthenticationFilter} reads the
 * token (through {@link CookieBearerTokenResolver}), decodes it and fills the
 * SecurityContext. There is no hand-written JWT filter in this project.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtService jwtService;
    private final CookieBearerTokenResolver cookieBearerTokenResolver;
    private final CorsConfigurationSource corsConfigurationSource;
    // Only used to serialize the 401/403 bodies below.
    private final ObjectMapper objectMapper;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public JwtDecoder jwtDecoder() {
        return jwtService.decoder();
    }

    /**
     * The token stores the role uppercase ({@code ADMIN}) and Spring's
     * {@code hasRole("ADMIN")} matches {@code ROLE_ADMIN}; the prefix is all
     * that is added here.
     */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(
            SecurityConfig::authoritiesFromRoleClaim
        );
        return converter;
    }

    private static List<GrantedAuthority> authoritiesFromRoleClaim(Jwt jwt) {
        String role = jwt.getClaimAsString("role");
        if (role == null || role.isBlank()) {
            return List.of();
        }
        return List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        // One entry point, both filters.
        AuthenticationEntryPoint entryPoint = restEntryPoint();
        AccessDeniedHandler deniedHandler = restDeniedHandler();

        http.cors(cors -> cors.configurationSource(corsConfigurationSource))
            // Stateless JWT in a SameSite=Lax cookie: no session, no CSRF token.
            // SameSite=Lax keeps the cookie off cross-site POSTs.
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .authorizeHttpRequests(auth ->
                auth
                    .dispatcherTypeMatchers(DispatcherType.ERROR)
                    .permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/auth/login")
                    .permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/auth/logout")
                    .permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/datesheet")
                    .permitAll()
                    .requestMatchers("/", "/health")

                    .permitAll()
                    .anyRequest()
                    .authenticated()
            )
            .exceptionHandling(ex ->
                // Anonymous request denied by AuthorizationFilter
                ex
                    .authenticationEntryPoint(entryPoint)
                    .accessDeniedHandler(deniedHandler)
            )
            .oauth2ResourceServer(oauth ->
                oauth
                    .bearerTokenResolver(cookieBearerTokenResolver)
                    // Bad token rejected during decode
                    .authenticationEntryPoint(entryPoint)
                    .accessDeniedHandler(deniedHandler)
                    .jwt(jwt ->
                        jwt
                            .decoder(jwtDecoder())
                            .jwtAuthenticationConverter(
                                jwtAuthenticationConverter()
                            )
                    )
            );
        return http.build();
    }

    /** 401 for anonymous or invalid-token requests. */
    private AuthenticationEntryPoint restEntryPoint() {
        return (request, response, authException) ->
            writeErrorBody(
                request,
                response,
                HttpServletResponse.SC_UNAUTHORIZED,
                "Unauthorized",
                "Missing or invalid authentication credentials"
            );
    }

    /**
     * 403 when an authenticated caller fails an authorization rule (wrong role not the section's teacher, not enrolled, ...).
     */

    private AccessDeniedHandler restDeniedHandler() {
        return (request, response, accessDeniedException) ->
            writeErrorBody(
                request,
                response,
                HttpServletResponse.SC_FORBIDDEN,
                "Forbidden",
                "Access denied"
            );
    }

    // generic function to create Error Response
    private void writeErrorBody(
        HttpServletRequest request,
        HttpServletResponse response,
        int status,
        String error,
        String message
    ) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");

        ErrorResponse body = new ErrorResponse()
            .timestamp(OffsetDateTime.now())
            .status(status)
            .error(error)
            .message(message)
            .path(request.getRequestURI());

        objectMapper.writeValue(response.getWriter(), body);
    }
}
