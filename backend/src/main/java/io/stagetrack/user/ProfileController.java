package io.stagetrack.user;

import io.stagetrack.auth.Credentials;
import io.stagetrack.auth.Sessions;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/users/me")
class ProfileController {
    record Changes(@Size(max=80) @Pattern(regexp="(?s).*\\S.*") String firstName,
                   @Size(max=80) @Pattern(regexp="(?s).*\\S.*") String lastName,
                   @Email @Size(min=1,max=254) String email) {}
    record Password(@NotBlank @Size(max=72) String currentPassword,
                    @NotBlank @Size(min=12,max=72) String newPassword) {}

    private final UserRepository users;
    private final Credentials credentials;
    private final Sessions sessions;

    ProfileController(UserRepository users, Credentials credentials, Sessions sessions) {
        this.users = users;
        this.credentials = credentials;
        this.sessions = sessions;
    }

    private User current(Principal principal, boolean lock) {
        return users.active(UUID.fromString(principal.getName()), lock).orElseThrow(Credentials::denied);
    }

    @GetMapping
    User.Profile me(Principal principal) {
        return current(principal, false).profile();
    }

    @PatchMapping
    @Transactional
    public User.Profile update(Principal principal, @Valid @RequestBody Changes input) {
        User user = current(principal, true);
        users.update(user.id(),
            input.firstName() == null ? user.firstName() : input.firstName().strip(),
            input.lastName() == null ? user.lastName() : input.lastName().strip(),
            input.email() == null ? user.email() : input.email().toLowerCase(Locale.ROOT));
        return me(principal);
    }

    @PatchMapping("/password")
    @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void password(Principal principal, @Valid @RequestBody Password input) {
        User user = current(principal, true);
        try {
            credentials.verify(input.currentPassword(), user.passwordHash());
        } catch (ResponseStatusException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mot de passe actuel incorrect.");
        }
        if (input.currentPassword().equals(input.newPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choisissez un mot de passe différent.");
        }
        users.password(user.id(), credentials.hash(input.newPassword()));
        sessions.revokeAll(user.id());
    }
}
