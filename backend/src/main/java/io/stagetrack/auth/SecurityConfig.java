package io.stagetrack.auth;

import java.time.Duration;
import java.util.*;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.*;

@Configuration
class SecurityConfig {
    @Bean
    SecretKey signingKey(@Value("${JWT_SECRET}") String secret) {
        byte[] bytes = Base64.getDecoder().decode(secret);
        if (bytes.length < 32) throw new IllegalArgumentException("JWT_SECRET requires at least 32 random bytes");
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtDecoder decoder(SecretKey key, TokenRepository tokens) {
        var decoder = NimbusJwtDecoder.withSecretKey(key).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
            new JwtTimestampValidator(Duration.ZERO), new JwtIssuerValidator("stagetrack"),
            jwt -> {
                if (jwt.getExpiresAt() != null && tokens.active(UUID.fromString(jwt.getClaimAsString("sid")),
                    UUID.fromString(jwt.getSubject()), jwt.getClaimAsString("role"))) {
                    return OAuth2TokenValidatorResult.success();
                }
                return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
            }));
        return decoder;
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http, @Value("${APP_ORIGIN:http://localhost:3000}") String origin,
        @Value("${EXTENSION_ORIGIN:chrome-extension://glaamldadcaoionmelkdfkidgepofkjm}") String extension)
            throws Exception {
        var cors = new CorsConfiguration();
        cors.setAllowedOrigins(List.of(origin));
        cors.setAllowedMethods(List.of("POST","GET","PATCH","DELETE"));
        cors.setAllowedHeaders(List.of("Content-Type","Authorization","X-StageTrack"));
        cors.setAllowCredentials(true);

        var chrome = new CorsConfiguration();
        chrome.setAllowedOrigins(List.of(extension));
        chrome.setAllowedMethods(List.of("POST"));
        chrome.setAllowedHeaders(List.of("Content-Type","Authorization"));

        var roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("role");
        roles.setAuthorityPrefix("ROLE_");
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);

        // Cookie endpoints accept only requests requiring a successful CORS preflight.
        return http.cors(c -> c.configurationSource(request ->
                request.getRequestURI().startsWith("/api/v1/extension/") && extension.equals(request.getHeader("Origin")) ? chrome : cors))
            .csrf(c -> c.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login",
                    "/api/v1/auth/refresh", "/api/v1/auth/logout")
                .access((auth, ctx) -> new AuthorizationDecision("1".equals(ctx.getRequest().getHeader("X-StageTrack"))))
                .requestMatchers(HttpMethod.POST,"/api/v1/extension/auth/token","/api/v1/extension/auth/refresh",
                    "/api/v1/extension/auth/logout").permitAll()
                .requestMatchers(HttpMethod.POST,"/api/v1/extension/capture","/api/v1/extension/capture/check-duplicate").hasRole("CAPTURE")
                .requestMatchers("/api/v1/extension/authorize","/api/v1/extension/sessions/**").hasAnyRole("USER","ADMIN")
                .requestMatchers("/api/v1/users/me", "/api/v1/users/me/password").hasAnyRole("USER","ADMIN")
                .requestMatchers("/api/v1/companies/**", "/api/v1/contacts/**", "/api/v1/job-offers/**",
                    "/api/v1/ai/**",
                    "/api/v1/documents/**", "/api/v1/document-versions/**",
                    "/api/v1/applications/**", "/api/v1/dashboard/**", "/api/v1/events/**",
                    "/api/v1/reminders/**", "/api/v1/notifications/**").hasAnyRole("USER","ADMIN")
                .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                .anyRequest().denyAll())
            .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(converter)))
            .build();
    }
}
