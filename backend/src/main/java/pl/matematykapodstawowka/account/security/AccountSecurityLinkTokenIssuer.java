package pl.matematykapodstawowka.account.security;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.account.security.persistence.AccountSecurityTokenEntity;
import pl.matematykapodstawowka.account.security.persistence.AccountSecurityTokenRepository;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

@Service
public class AccountSecurityLinkTokenIssuer {

    private static final Duration SEND_COOLDOWN = Duration.ofMinutes(1);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AccountSecurityTokenRepository tokenRepository;

    public AccountSecurityLinkTokenIssuer(AccountSecurityTokenRepository tokenRepository) {
        this.tokenRepository = tokenRepository;
    }

    @Transactional
    public Optional<String> issue(
            UserAccountEntity user,
            SecurityTokenType type,
            Duration lifetime,
            boolean enforceCooldown
    ) {
        Instant now = Instant.now();
        if (enforceCooldown) {
            Optional<AccountSecurityTokenEntity> latest = tokenRepository
                    .findTopByUser_IdAndTokenTypeOrderByCreatedAtDesc(user.getId(), type);
            if (latest.isPresent() && latest.get().getCreatedAt().isAfter(now.minus(SEND_COOLDOWN))) {
                return Optional.empty();
            }
        }

        tokenRepository.consumeActiveTokens(user.getId(), type, now);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes(32));
        tokenRepository.save(new AccountSecurityTokenEntity(
                UUID.randomUUID().toString(),
                user,
                type,
                SecurityHash.sha256(rawToken),
                now.plus(lifetime)
        ));
        return Optional.of(rawToken);
    }

    private byte[] randomBytes(int length) {
        byte[] bytes = new byte[length];
        RANDOM.nextBytes(bytes);
        return bytes;
    }
}
