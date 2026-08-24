package pl.matematykapodstawowka.account.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.account.persistence.UserAccountRepository;
import pl.matematykapodstawowka.account.AccountService;
import pl.matematykapodstawowka.account.security.persistence.AccountSecurityTokenEntity;
import pl.matematykapodstawowka.account.security.persistence.AccountSecurityTokenRepository;
import pl.matematykapodstawowka.common.error.InvalidSecurityTokenException;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class AccountSecurityService {

    private static final Duration SEND_COOLDOWN = Duration.ofMinutes(1);
    private static final Duration VERIFICATION_LIFETIME = Duration.ofHours(24);
    private static final Duration RESET_LIFETIME = Duration.ofMinutes(30);
    private static final Duration ADMIN_CODE_LIFETIME = Duration.ofMinutes(10);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserAccountRepository userRepository;
    private final AccountSecurityTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AccountSecurityMailService mailService;
    private final SessionRegistry sessionRegistry;

    public AccountSecurityService(
            UserAccountRepository userRepository,
            AccountSecurityTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            AccountSecurityMailService mailService,
            SessionRegistry sessionRegistry
    ) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailService = mailService;
        this.sessionRegistry = sessionRegistry;
    }

    @Transactional
    public void sendInitialVerification(UserAccountEntity user) {
        SecurityTokenType type = user.isRequiresParentalConsent()
                ? SecurityTokenType.PARENTAL_CONSENT
                : SecurityTokenType.EMAIL_VERIFICATION;
        issueLinkToken(user, type, VERIFICATION_LIFETIME, false)
                .ifPresent(token -> sendRegistrationMessage(user, type, token));
    }

    @Transactional
    public void resendVerification(String rawEmail) {
        String email = normalizeEmail(rawEmail);
        userRepository.findAllByEmailIgnoreCaseOrGuardianEmailIgnoreCase(email, email).stream()
                .filter(UserAccountEntity::isEnabled)
                .filter(user -> !user.isEmailVerified())
                .forEach(user -> {
                    SecurityTokenType type = user.isRequiresParentalConsent()
                            ? SecurityTokenType.PARENTAL_CONSENT
                            : SecurityTokenType.EMAIL_VERIFICATION;
                    issueLinkToken(user, type, VERIFICATION_LIFETIME, true)
                            .ifPresent(token -> sendRegistrationMessage(user, type, token));
                });
    }

    @Transactional
    public void requestPasswordReset(String rawEmail) {
        String email = normalizeEmail(rawEmail);
        userRepository.findAllByEmailIgnoreCaseOrGuardianEmailIgnoreCase(email, email).stream()
                .filter(UserAccountEntity::isEnabled)
                .filter(UserAccountEntity::isRegistrationApproved)
                .filter(UserAccountEntity::isEmailVerified)
                .forEach(user -> issueLinkToken(user, SecurityTokenType.PASSWORD_RESET, RESET_LIFETIME, true)
                        .ifPresent(token -> mailService.sendPasswordReset(user, token)));
    }

    @Transactional
    public void verifyEmail(String rawToken) {
        AccountSecurityTokenEntity token = requireUsableToken(rawToken, SecurityTokenType.EMAIL_VERIFICATION);
        token.consume();
        token.getUser().verifyEmail();
        tokenRepository.consumeActiveTokens(token.getUser().getId(), SecurityTokenType.EMAIL_VERIFICATION, Instant.now());
    }

    @Transactional
    public void confirmGuardianConsent(String rawToken) {
        AccountSecurityTokenEntity token = requireUsableToken(rawToken, SecurityTokenType.PARENTAL_CONSENT);
        UserAccountEntity user = token.getUser();
        if (!user.isRequiresParentalConsent()) {
            throw new InvalidSecurityTokenException("Ten link nie dotyczy zgody opiekuna.");
        }
        token.consume();
        user.grantParentalConsent(
                AccountService.PARENTAL_CONSENT_VERSION,
                AccountService.TERMS_VERSION,
                AccountService.PRIVACY_VERSION
        );
        tokenRepository.consumeActiveTokens(user.getId(), SecurityTokenType.PARENTAL_CONSENT, Instant.now());
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        AccountSecurityTokenEntity token = requireUsableToken(rawToken, SecurityTokenType.PASSWORD_RESET);
        UserAccountEntity user = token.getUser();
        token.consume();
        user.changePasswordHash(passwordEncoder.encode(newPassword));
        if (!user.isEmailVerified()) user.verifyEmail();
        tokenRepository.consumeActiveTokens(user.getId(), SecurityTokenType.PASSWORD_RESET, Instant.now());
        expireSessions(UserAccountRepository.securityPrincipal(user.getId()));
    }

    @Transactional
    public IssuedAdminChallenge issueAdminCode(String nickname) {
        UserAccountEntity user = userRepository.findByNicknameIgnoreCase(nickname).orElseThrow();
        tokenRepository.consumeActiveTokens(user.getId(), SecurityTokenType.ADMIN_LOGIN_CODE, Instant.now());
        String code = Integer.toString(100000 + RANDOM.nextInt(900000));
        String publicId = UUID.randomUUID().toString();
        tokenRepository.save(new AccountSecurityTokenEntity(publicId, user, SecurityTokenType.ADMIN_LOGIN_CODE, SecurityHash.sha256(code), Instant.now().plus(ADMIN_CODE_LIFETIME)));
        mailService.sendAdminCode(user, code);
        return new IssuedAdminChallenge(publicId, AccountSecurityMailService.maskEmail(user.getContactEmail()));
    }

    @Transactional(noRollbackFor = InvalidSecurityTokenException.class)
    public String verifyAdminCode(String challengeId, String code) {
        AccountSecurityTokenEntity token = tokenRepository.findByPublicIdAndTokenType(challengeId, SecurityTokenType.ADMIN_LOGIN_CODE)
                .orElseThrow(this::invalidAdminCode);
        if (!token.isUsable(Instant.now()) || !SecurityHash.equalsHash(token.getTokenHash(), code)) {
            token.recordFailedAttempt();
            throw invalidAdminCode();
        }
        token.consume();
        return token.getUser().getNickname();
    }

    @Transactional(readOnly = true)
    public String adminChallengeRateLimitKey(String challengeId) {
        return tokenRepository.findByPublicIdAndTokenType(challengeId, SecurityTokenType.ADMIN_LOGIN_CODE)
                .map(token -> UserAccountRepository.securityPrincipal(token.getUser().getId()))
                .orElse(challengeId);
    }

    private Optional<String> issueLinkToken(UserAccountEntity user, SecurityTokenType type, Duration lifetime, boolean enforceCooldown) {
        if (enforceCooldown) {
            Optional<AccountSecurityTokenEntity> latest = tokenRepository.findTopByUser_IdAndTokenTypeOrderByCreatedAtDesc(user.getId(), type);
            if (latest.isPresent() && latest.get().getCreatedAt().isAfter(Instant.now().minus(SEND_COOLDOWN))) return Optional.empty();
        }
        tokenRepository.consumeActiveTokens(user.getId(), type, Instant.now());
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes(32));
        tokenRepository.save(new AccountSecurityTokenEntity(UUID.randomUUID().toString(), user, type, SecurityHash.sha256(rawToken), Instant.now().plus(lifetime)));
        return Optional.of(rawToken);
    }

    private void sendRegistrationMessage(UserAccountEntity user, SecurityTokenType type, String token) {
        if (type == SecurityTokenType.PARENTAL_CONSENT) {
            mailService.sendGuardianConsent(user, token);
        } else {
            mailService.sendVerification(user, token);
        }
    }

    private AccountSecurityTokenEntity requireUsableToken(String rawToken, SecurityTokenType type) {
        return tokenRepository.findByTokenHashAndTokenType(SecurityHash.sha256(rawToken), type)
                .filter(token -> token.isUsable(Instant.now()))
                .orElseThrow(() -> new InvalidSecurityTokenException("Link jest nieprawidłowy, wygasł albo został już użyty."));
    }

    private void expireSessions(String securityPrincipal) {
        for (Object principal : sessionRegistry.getAllPrincipals()) {
            if (principal instanceof UserDetails details && details.getUsername().equalsIgnoreCase(securityPrincipal)) {
                for (SessionInformation session : sessionRegistry.getAllSessions(principal, false)) session.expireNow();
            }
        }
    }

    private InvalidSecurityTokenException invalidAdminCode() {
        return new InvalidSecurityTokenException("Kod jest nieprawidłowy, wygasł albo został już wykorzystany.");
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private byte[] randomBytes(int length) {
        byte[] bytes = new byte[length];
        RANDOM.nextBytes(bytes);
        return bytes;
    }

}
