package io.stagetrack.extension;

import io.stagetrack.auth.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/extension")
public class ExtensionAuth {
    private static final String KEY="[A-Za-z0-9_-]{43}";
    record Request(@NotNull @Pattern(regexp=KEY) String state,@NotNull @Pattern(regexp=KEY) String challenge) {}
    record Exchange(@NotNull @Pattern(regexp=KEY) String state,@NotNull @Pattern(regexp=KEY) String code,
                    @NotNull @Pattern(regexp=KEY) String verifier) {}
    record Renewal(@NotNull @Pattern(regexp=KEY) String refresh) {}
    record Device(UUID id,Instant createdAt,Instant expiresAt) {}

    private final Sessions sessions;
    private final JdbcClient db;
    private final Clock clock;
    private final SecureRandom random=new SecureRandom();

    ExtensionAuth(Sessions sessions,JdbcClient db,Clock clock) {
        this.sessions=sessions;
        this.db=db;
        this.clock=clock;
    }

    static String encode(byte[] bytes) { return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes); }
    static String digest(String value) {
        try { return encode(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch(NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    @PostMapping("/authorize")
    @Transactional
    public Map<String,String> authorize(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody Request request) {
        byte[] bytes=new byte[32];
        random.nextBytes(bytes);
        String code=encode(bytes);
        db.sql("DELETE FROM stagetrack.extension_codes WHERE expires_at<=CURRENT_TIMESTAMP").update();
        db.sql("INSERT INTO stagetrack.extension_codes(code_hash,web_session,challenge,state_hash,expires_at) VALUES(?,?,?,?,?)")
            .params(digest(code),UUID.fromString(jwt.getClaimAsString("sid")),request.challenge(),digest(request.state()),
                java.sql.Timestamp.from(clock.instant().plusSeconds(90))).update();
        return Map.of("code",code,"state",request.state());
    }

    @Transactional
    @PostMapping("/auth/token")
    public Sessions.Pair exchange(@Valid @RequestBody Exchange input) {
        String hash=digest(input.code());
        UUID owner=db.sql("""
            SELECT t.user_id FROM stagetrack.extension_codes c JOIN stagetrack.refresh_tokens t ON t.id=c.web_session
            WHERE c.code_hash=? AND c.state_hash=? AND c.challenge=? AND c.expires_at>CURRENT_TIMESTAMP
            AND t.extension_session_id IS NULL AND t.revoked_at IS NULL AND t.expires_at>CURRENT_TIMESTAMP
            """).params(hash,digest(input.state()),digest(input.verifier())).query(UUID.class).optional().orElseThrow(Credentials::denied);
        lock(owner);
        if(db.sql("""
            DELETE FROM stagetrack.extension_codes WHERE code_hash=? AND expires_at>CURRENT_TIMESTAMP
            AND web_session IN (SELECT id FROM stagetrack.refresh_tokens WHERE revoked_at IS NULL AND expires_at>CURRENT_TIMESTAMP)
            """).param(hash).update()!=1) throw Credentials.denied();
        return sessions.extension(owner);
    }

    private void lock(UUID owner) {
        db.sql("SELECT id FROM stagetrack.users WHERE id=? FOR UPDATE").param(owner).query(UUID.class).single();
    }

    @PostMapping("/auth/refresh")
    Sessions.Pair refresh(@Valid @RequestBody Renewal body) { return sessions.renewExtension(body.refresh()); }

    @PostMapping("/auth/logout")
    void logout(@Valid @RequestBody Renewal body) { sessions.logout(body.refresh()); }

    @GetMapping("/sessions")
    List<Device> devices(Principal p) {
        return db.sql("""
            SELECT extension_session_id AS id,created_at,expires_at FROM stagetrack.refresh_tokens
            WHERE user_id=? AND extension_session_id IS NOT NULL AND revoked_at IS NULL
              AND expires_at>CURRENT_TIMESTAMP ORDER BY created_at DESC
            """).param(UUID.fromString(p.getName())).query(Device.class).list();
    }

    @DeleteMapping("/sessions/{id}")
    @Transactional
    public void revoke(Principal p,@PathVariable UUID id) {
        UUID owner=UUID.fromString(p.getName());
        lock(owner);
        db.sql("UPDATE stagetrack.refresh_tokens SET revoked_at=CURRENT_TIMESTAMP WHERE user_id=? AND extension_session_id=? AND revoked_at IS NULL")
            .params(owner,id).update();
    }
}
