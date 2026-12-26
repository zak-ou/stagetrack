package io.stagetrack.auth;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import io.stagetrack.user.User;
import io.stagetrack.user.UserRepository;
import java.security.SecureRandom;
import java.time.*;
import java.util.*;
import javax.crypto.SecretKey;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Sessions {
    static final Duration LIFETIME = Duration.ofDays(7);
    public record Pair(String access, String refresh) {}

    private final TokenRepository tokens;
    private final UserRepository users;
    private final JwtEncoder encoder;
    private final SecureRandom random = new SecureRandom();

    Sessions(TokenRepository tokens, UserRepository users, SecretKey key) {
        this.tokens = tokens;
        this.users = users;
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    @Transactional
    public Pair start(User authenticated, String previous) {
        User user = users.active(authenticated.id(), true).orElseThrow(Credentials::denied);
        if (!user.passwordHash().equals(authenticated.passwordHash())) throw Credentials.denied();
        if (previous != null && previous.length() == 43) tokens.revoke(hash(previous));
        return issue(user,null);
    }

    @Transactional
    public Pair rotate(String raw) {
        String hash = hash(raw);
        User user = users.active(tokens.owner(hash), true).orElseThrow(Credentials::denied);
        if (tokens.extensionId(hash)!=null || !tokens.revoke(hash)) throw Credentials.denied();
        return issue(user,null);
    }

    public void logout(String raw) {
        if (raw != null) tokens.revoke(hash(raw));
    }

    public void revokeAll(UUID user) {
        tokens.revokeAll(user);
    }

    @Transactional
    public Pair extension(UUID owner) {
        return issue(users.active(owner,true).orElseThrow(Credentials::denied),UUID.randomUUID());
    }

    @Transactional
    public Pair renewExtension(String raw) {
        String digest=hash(raw);
        User user=users.active(tokens.owner(digest),true).orElseThrow(Credentials::denied);
        UUID session=tokens.extensionId(digest);
        if(session==null || !tokens.revoke(digest)) throw Credentials.denied();
        return issue(user,session);
    }

    private Pair issue(User user, UUID extension) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant now = Instant.now();
        UUID sid = UUID.randomUUID();
        tokens.save(new RefreshToken(sid, user.id(), hash(raw), now.plus(LIFETIME), null, now),extension);
        var claims = JwtClaimsSet.builder().issuer("stagetrack").subject(user.id().toString())
            .issuedAt(now).expiresAt(now.plusSeconds(extension==null?600:300)).claim("sid", sid.toString())
            .claim("role", extension==null?user.role().name():"CAPTURE").build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return new Pair(encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue(), raw);
    }

    private String hash(String raw) {
        if (raw == null || raw.length() != 43) throw Credentials.denied();
        try {
            var digest = java.security.MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(raw.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
