package com.unilms.backend.config.security;

import com.unilms.backend.model.UserAccount;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

@Component
public class JwtService {

    @Value("${app.jwt.expiration-minutes}")
    long expirationMinutes;

    private final SecretKey secretKey;
    private final JwtEncoder encoder;
    private final JwtDecoder decoder;

    public JwtService(@Value("${app.jwt.secret}") String secret) {
        this.secretKey = new SecretKeySpec(
            secret.getBytes(StandardCharsets.UTF_8),
            "HmacSHA256"
        );
        this.encoder = NimbusJwtEncoder.withSecretKey(secretKey).build();
        this.decoder = NimbusJwtDecoder.withSecretKey(secretKey)
            .macAlgorithm(MacAlgorithm.HS256)
            .build();
    }

    public String issue(UserAccount user) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuer("uni-lms")
            .subject(String.valueOf(user.getUserId())) // sub = id as text
            .issuedAt(Instant.now())
            .expiresAt(
                Instant.now().plus(expirationMinutes, ChronoUnit.MINUTES)
            )
            .claim("username", user.getUsername())
            .claim("role", user.getGlobalRole().name()) // uppercase; converter adds ROLE_
            .build();
        return encoder
            .encode(JwtEncoderParameters.from(claims))
            .getTokenValue();
    }

    public Jwt decode(String token) {
        return decoder.decode(token); // throws JWT exception on invalid JWT
    }

    /**
     * The same decoder the service uses, exposed for the resource-server
     * filter so both read tokens with one SecretKey and one algorithm.
     */
    public JwtDecoder decoder() {
        return decoder;
    }
}
