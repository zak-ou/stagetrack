package io.stagetrack;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.util.*;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthenticationTests {
    static final String AUTH = "/api/v1/auth/";
    static final String ME = "/api/v1/users/me";
    final String email = UUID.randomUUID() + "@example.org";
    final String password = UUID.randomUUID().toString();

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcClient db;
    @Autowired JwtDecoder decoder;
    @Autowired SecretKey key;

    record Session(String jwt, Cookie cookie) {
        String bearer() { return "Bearer " + jwt; }
    }

    ResultActions postAuth(String endpoint, Object data) throws Exception {
        return mvc.perform(post(AUTH + endpoint).header("X-StageTrack", "1")
            .contentType("application/json").content(json.writeValueAsBytes(data)));
    }

    ResultActions register(String address) throws Exception {
        return postAuth("register", Map.of("firstName","Ada","lastName","Martin",
            "email",address,"password",password,"role","ADMIN"));
    }

    ResultActions login(String secret) throws Exception {
        return postAuth("login", Map.of("email",email,"password",secret));
    }

    ResultActions cookie(String endpoint, Cookie cookie) throws Exception {
        return mvc.perform(post(AUTH + endpoint).header("X-StageTrack","1").cookie(cookie));
    }

    Session session(ResultActions result) throws Exception {
        var response = result.andExpect(status().isOk()).andReturn().getResponse();
        String header = response.getHeader("Set-Cookie");
        assertThat(header).contains("HttpOnly", "SameSite=Strict", "Secure", "Path=/api/v1/auth");
        return new Session(json.readTree(response.getContentAsString()).get("accessToken").asText(),
            new Cookie("refresh", header.split(";",2)[0].substring("refresh=".length())));
    }

    Session account() throws Exception {
        register(email).andExpect(status().isCreated());
        return session(login(password));
    }

    ResultActions me(Session session) throws Exception {
        return mvc.perform(get(ME).header("Authorization", session.bearer()));
    }

    @Test
    void registrationAndLogin() throws Exception {
        postAuth("register", Map.of("email","invalid")).andExpect(status().isBadRequest());
        register(email).andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("USER"))
            .andExpect(jsonPath("$.passwordHash").doesNotExist());
        register(email.toUpperCase(Locale.ROOT)).andExpect(status().isConflict());
        assertThat(db.sql("select password_hash from stagetrack.users where email=?")
            .param(email).query(String.class).single()).startsWith("$2");
        login("incorrect").andExpect(status().isUnauthorized());
        me(session(login(password))).andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email));
    }

    @Test
    void privateRoutesAndCsrf() throws Exception {
        mvc.perform(get(ME)).andExpect(status().isUnauthorized());
        mvc.perform(post(AUTH + "logout")).andExpect(status().is4xxClientError());
        mvc.perform(post(AUTH + "refresh").header("X-StageTrack","1").header("Origin","https://other.example"))
            .andExpect(status().isForbidden());
        var session = account();
        mvc.perform(get("/api/v1/admin/users").header("Authorization",session.bearer()))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/users/" + UUID.randomUUID()).header("Authorization",session.bearer()))
            .andExpect(status().isForbidden());
        db.sql("update stagetrack.users set is_active=false where email=?").param(email).update();
        me(session).andExpect(status().isUnauthorized());
        cookie("refresh", session.cookie()).andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsExpiredSignedJwt() throws Exception {
        var session = account();
        var original = decoder.decode(session.jwt());
        var claims = JwtClaimsSet.builder().claims(m -> m.putAll(original.getClaims()))
            .issuedAt(Instant.now().minusSeconds(120)).expiresAt(Instant.now().minusSeconds(1)).build();
        var encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        String expired = encoder.encode(JwtEncoderParameters.from(
            JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        me(new Session(expired, session.cookie())).andExpect(status().isUnauthorized());
    }

    @Test
    void replacingTheCookieRevokesThePreviousBrowserSession() throws Exception {
        var previous = account();
        var next = session(mvc.perform(post(AUTH + "login").header("X-StageTrack","1")
            .cookie(previous.cookie()).contentType("application/json")
            .content(json.writeValueAsBytes(Map.of("email",email,"password",password)))));
        me(previous).andExpect(status().isUnauthorized());
        me(next).andExpect(status().isOk());
    }

    @Test
    void rejectsExpiredRefresh() throws Exception {
        var current = account();
        db.sql("update stagetrack.refresh_tokens set expires_at=? where user_id=?")
            .params(java.sql.Timestamp.from(Instant.now().minusSeconds(1)),
                UUID.fromString(decoder.decode(current.jwt()).getSubject())).update();
        cookie("refresh",current.cookie()).andExpect(status().isUnauthorized());
    }

    @Test
    void rotateOnceThenLogout() throws Exception {
        var first = account();
        var next = session(cookie("refresh",first.cookie()));
        assertThat(next.cookie().getValue()).isNotEqualTo(first.cookie().getValue());
        cookie("refresh",first.cookie()).andExpect(status().isUnauthorized());
        me(first).andExpect(status().isUnauthorized());
        me(next).andExpect(status().isOk());
        cookie("logout",next.cookie()).andExpect(status().isNoContent());
        me(next).andExpect(status().isUnauthorized());
        cookie("refresh",next.cookie()).andExpect(status().isUnauthorized());
    }

    @Test
    void editsOnlySelfAndRevokesEverySession() throws Exception {
        var first = account();
        var other = session(login(password));
        var target = register("other-" + email).andReturn().getResponse();
        String id = json.readTree(target.getContentAsString()).get("id").asText();
        mvc.perform(patch(ME).header("Authorization",first.bearer()).contentType("application/json")
            .content(json.writeValueAsBytes(Map.of("firstName","Lina","id",id,"role","ADMIN"))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.firstName").value("Lina"))
            .andExpect(jsonPath("$.role").value("USER")).andExpect(jsonPath("$.email").value(email));
        assertThat(db.sql("select first_name from stagetrack.users where id=?").param(UUID.fromString(id))
            .query(String.class).single()).isEqualTo("Ada");
        String changed = UUID.randomUUID().toString();
        mvc.perform(patch(ME+"/password").header("Authorization",first.bearer()).contentType("application/json")
            .content(json.writeValueAsBytes(Map.of("currentPassword",password,"newPassword",changed))))
            .andExpect(status().isNoContent());
        me(first).andExpect(status().isUnauthorized());
        me(other).andExpect(status().isUnauthorized());
        cookie("refresh",other.cookie()).andExpect(status().isUnauthorized());
        login(password).andExpect(status().isUnauthorized());
        login(changed).andExpect(status().isOk());
    }
}
