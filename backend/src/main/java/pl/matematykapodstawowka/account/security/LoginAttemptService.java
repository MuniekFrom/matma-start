package pl.matematykapodstawowka.account.security;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.account.security.persistence.LoginAttemptLimitEntity;
import pl.matematykapodstawowka.account.security.persistence.LoginAttemptLimitRepository;

import java.time.Instant;
import java.util.Locale;

@Service
public class LoginAttemptService {

    private final LoginAttemptLimitRepository repository;

    public LoginAttemptService(LoginAttemptLimitRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public boolean isBlocked(String identifier) {
        return repository.findById(identifierHash(identifier)).map(limit -> limit.isBlocked(Instant.now())).orElse(false);
    }

    @Transactional
    public boolean recordFailure(String identifier) {
        String hash = identifierHash(identifier);
        Instant now = Instant.now();
        LoginAttemptLimitEntity limit = repository.findById(hash).orElseGet(() -> new LoginAttemptLimitEntity(hash, now));
        limit.recordFailure(now);
        repository.save(limit);
        return limit.isBlocked(now);
    }

    @Transactional
    public void clear(String identifier) {
        repository.deleteById(identifierHash(identifier));
    }

    private String identifierHash(String identifier) {
        String normalized = identifier == null ? "" : identifier.trim().toLowerCase(Locale.ROOT);
        return SecurityHash.sha256(normalized);
    }
}
