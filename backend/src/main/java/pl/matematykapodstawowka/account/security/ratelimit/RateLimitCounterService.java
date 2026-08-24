package pl.matematykapodstawowka.account.security.ratelimit;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.common.error.TooManyRequestsException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;

@Service
class RateLimitCounterService {

    private final RequestRateLimitRepository repository;

    RateLimitCounterService(RequestRateLimitRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void consume(RateLimitAction action, String scope, String discriminator, RequestRateLimitProperties.Policy policy, int maximumRequests) {
        String keyHash = sha256(action.code() + ":" + scope + ":" + discriminator);
        Instant now = Instant.now();
        RequestRateLimitEntity limit = repository.findByIdForUpdate(keyHash)
                .orElseGet(() -> new RequestRateLimitEntity(keyHash, action.code(), scope, now));
        if (!limit.consume(now, Math.max(1, maximumRequests), policy.getWindow())) {
            throw new TooManyRequestsException(
                    "Za dużo prób. Spróbuj ponownie później.",
                    limit.retryAfterSeconds(now, policy.getWindow())
            );
        }
        repository.save(limit);
    }

    private String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("Brak algorytmu SHA-256", exception);
        }
    }
}
