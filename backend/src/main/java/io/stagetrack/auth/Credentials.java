package io.stagetrack.auth;

import io.stagetrack.user.User;
import io.stagetrack.user.UserRepository;
import jakarta.validation.constraints.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class Credentials {
    record Registration(@NotBlank @Size(max=80) String firstName,
                        @NotBlank @Size(max=80) String lastName,
                        @NotBlank @Email @Size(max=254) String email,
                        @NotBlank @Size(min=12, max=72) String password) {}

    record Login(@NotBlank @Email @Size(max=254) String email,
                 @NotBlank @Size(max=72) String password) {}

    private final UserRepository users;
    private final LoginLimiter limiter;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12);
    private final String dummy = encoder.encode(java.util.UUID.randomUUID().toString());

    Credentials(UserRepository users, LoginLimiter limiter) {
        this.users = users;
        this.limiter = limiter;
    }

    User register(Registration input) {
        return users.create(input.firstName().strip(), input.lastName().strip(),
            input.email().toLowerCase(Locale.ROOT), hash(input.password()));
    }

    User login(Login input, String ip) {
        String email = input.email().toLowerCase(Locale.ROOT);
        limiter.check(ip, email);
        User user = users.byEmail(email).orElse(null);
        verify(input.password(), user == null ? dummy : user.passwordHash());
        if (user == null || !user.isActive()) throw denied();
        limiter.success(email);
        return user;
    }

    public String hash(String password) {
        if (tooLong(password)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Maximum de 72 octets UTF-8.");
        }
        return encoder.encode(password);
    }

    public void verify(String password, String hash) {
        if (tooLong(password) || !encoder.matches(password, hash)) throw denied();
    }

    private boolean tooLong(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > 72;
    }

    public static ResponseStatusException denied() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identifiants ou session invalides.");
    }
}
