package pl.matematykapodstawowka.account.security;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.account.persistence.UserAccountRepository;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class PasswordResetTokenService {

    private static final Duration RESET_LIFETIME = Duration.ofMinutes(30);

    private final UserAccountRepository userRepository;
    private final AccountSecurityLinkTokenIssuer tokenIssuer;

    public PasswordResetTokenService(
            UserAccountRepository userRepository,
            AccountSecurityLinkTokenIssuer tokenIssuer
    ) {
        this.userRepository = userRepository;
        this.tokenIssuer = tokenIssuer;
    }

    @Transactional
    public List<PasswordResetDelivery> issueForEmail(String rawEmail) {
        String email = rawEmail.trim().toLowerCase(Locale.ROOT);
        List<PasswordResetDelivery> deliveries = new ArrayList<>();
        userRepository.findAllByEmailIgnoreCaseOrGuardianEmailIgnoreCase(email, email).stream()
                .filter(UserAccountEntity::isEnabled)
                .filter(UserAccountEntity::isRegistrationApproved)
                .filter(UserAccountEntity::isEmailVerified)
                .forEach(user -> tokenIssuer.issue(
                                user,
                                SecurityTokenType.PASSWORD_RESET,
                                RESET_LIFETIME,
                                true
                        )
                        .ifPresent(token -> deliveries.add(new PasswordResetDelivery(user, token))));
        return List.copyOf(deliveries);
    }

    public record PasswordResetDelivery(UserAccountEntity user, String token) {
    }
}
