package io.stagetrack.auth;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
class LoginLimiter {
    private final Cache<String, AtomicInteger> attempts = Caffeine.newBuilder()
        .maximumSize(50000).expireAfterWrite(Duration.ofMinutes(5)).build();

    void check(String ip, String email) {
        count("ip:" + ip, 60);
        count("email:" + email, 10);
    }

    private void count(String key, int limit) {
        if (attempts.get(key, k -> new AtomicInteger()).incrementAndGet() > limit) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Réessayez dans cinq minutes.");
        }
    }

    void success(String email) {
        attempts.invalidate("email:" + email);
    }
}
