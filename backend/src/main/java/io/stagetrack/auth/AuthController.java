package io.stagetrack.auth;

import io.stagetrack.user.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
class AuthController {
    record Access(String accessToken) {}

    private final Credentials credentials;
    private final Sessions sessions;
    private final boolean secure;

    AuthController(Credentials credentials, Sessions sessions, @Value("${auth.secure-cookie:true}") boolean secure) {
        this.credentials = credentials;
        this.sessions = sessions;
        this.secure = secure;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    User.Profile register(@Valid @RequestBody Credentials.Registration input) {
        return credentials.register(input).profile();
    }

    @PostMapping("/login")
    ResponseEntity<Access> login(@Valid @RequestBody Credentials.Login input, HttpServletRequest request,
                                 @CookieValue(name="refresh", required=false) String previous) {
        return response(sessions.start(credentials.login(input, request.getRemoteAddr()), previous));
    }

    @PostMapping("/refresh")
    ResponseEntity<Access> refresh(@CookieValue(name="refresh", required=false) String cookie) {
        return response(sessions.rotate(cookie));
    }

    @PostMapping("/logout")
    ResponseEntity<Void> logout(@CookieValue(name="refresh", required=false) String cookie) {
        sessions.logout(cookie);
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO)).build();
    }

    private ResponseEntity<Access> response(Sessions.Pair pair) {
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie(pair.refresh(), Sessions.LIFETIME))
            .body(new Access(pair.access()));
    }

    private String cookie(String value, Duration age) {
        return ResponseCookie.from("refresh", value).path("/api/v1/auth").httpOnly(true)
            .secure(secure).sameSite("Strict").maxAge(age).build().toString();
    }
}
