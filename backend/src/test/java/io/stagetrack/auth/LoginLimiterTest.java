package io.stagetrack.auth;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class LoginLimiterTest {
    @Test
    void limitsAttemptsAcrossAddressesAndResetsOnSuccess() {
        var limiter = new LoginLimiter();
        for (int i=0; i<10; i++) limiter.check("host" + i, "account");
        var error = assertThrows(ResponseStatusException.class, () -> limiter.check("other", "account"));
        assertEquals(429, error.getStatusCode().value());
        limiter.success("account");
        limiter.check("other", "account");
    }
}
