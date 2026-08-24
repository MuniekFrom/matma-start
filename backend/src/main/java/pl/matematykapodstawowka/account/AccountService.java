package pl.matematykapodstawowka.account;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.account.persistence.UserAccountRepository;
import pl.matematykapodstawowka.account.persistence.UserRole;
import pl.matematykapodstawowka.account.security.AccountSecurityService;
import pl.matematykapodstawowka.common.error.ConflictException;
import pl.matematykapodstawowka.common.error.InvalidCurrentPasswordException;
import pl.matematykapodstawowka.common.error.ResourceNotFoundException;
import pl.matematykapodstawowka.curriculum.persistence.GradeRepository;

import java.util.Locale;
import java.util.Optional;

@Service
public class AccountService {

    public static final String TERMS_VERSION = "2026-08-16";
    public static final String PRIVACY_VERSION = "2026-08-16";
    public static final String PARENTAL_CONSENT_VERSION = "2026-08-17";

    private final UserAccountRepository userAccountRepository;
    private final GradeRepository gradeRepository;
    private final PasswordEncoder passwordEncoder;
    private final AccountSecurityService accountSecurityService;
    private final boolean requireRegistrationConsents;
    private final boolean requireAgeDeclaration;

    public AccountService(
            UserAccountRepository userAccountRepository,
            GradeRepository gradeRepository,
            PasswordEncoder passwordEncoder,
            AccountSecurityService accountSecurityService,
            @Value("${app.privacy.require-registration-consents:true}") boolean requireRegistrationConsents,
            @Value("${app.privacy.require-age-declaration:true}") boolean requireAgeDeclaration
    ) {
        this.userAccountRepository = userAccountRepository;
        this.gradeRepository = gradeRepository;
        this.passwordEncoder = passwordEncoder;
        this.accountSecurityService = accountSecurityService;
        this.requireRegistrationConsents = requireRegistrationConsents;
        this.requireAgeDeclaration = requireAgeDeclaration;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (requireAgeDeclaration && request.under16() == null) {
            throw new IllegalArgumentException("Wybierz, czy masz ukończone 16 lat.");
        }
        boolean under16 = Boolean.TRUE.equals(request.under16());
        String email = normalizeOptionalEmail(request.email());
        String guardianEmail = normalizeOptionalEmail(request.guardianEmail());
        String nickname = request.nickname().trim();

        if (under16 && guardianEmail == null) {
            throw new IllegalArgumentException("Podaj adres e-mail rodzica lub opiekuna.");
        }
        if (!under16 && email == null) {
            throw new IllegalArgumentException("Podaj swój adres e-mail.");
        }
        if (!under16 && userAccountRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Konto z tym adresem e-mail już istnieje.");
        }
        if (userAccountRepository.existsByNicknameIgnoreCase(nickname)) {
            throw new ConflictException("Ten nick jest już zajęty.");
        }
        if (!gradeRepository.existsById(request.gradeNumber())) {
            throw new ResourceNotFoundException("Nie znaleziono wybranej klasy.");
        }
        if (requireRegistrationConsents && !Boolean.TRUE.equals(request.termsAccepted())) {
            throw new IllegalArgumentException("Zaakceptuj regulamin.");
        }
        if (requireRegistrationConsents && !Boolean.TRUE.equals(request.privacyNoticeAcknowledged())) {
            throw new IllegalArgumentException("Potwierdź zapoznanie się z polityką prywatności.");
        }
        UserAccountEntity user = new UserAccountEntity(
                under16 ? null : email,
                under16 ? guardianEmail : null,
                under16,
                nickname,
                passwordEncoder.encode(request.password()),
                request.gradeNumber()
        );
        if (!under16) user.configurePrivacy(TERMS_VERSION, PRIVACY_VERSION);
        UserAccountEntity saved = userAccountRepository.save(user);
        accountSecurityService.sendInitialVerification(saved);
        return UserResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public UserResponse currentUser(Authentication authentication) {
        return UserResponse.from(requireCurrentUser(authentication));
    }

    @Transactional
    public UserResponse updateProfile(Authentication authentication, ProfileUpdateRequest request) {
        UserAccountEntity user = requireCurrentUser(authentication);
        String nickname = request.nickname().trim();

        if (!user.getNickname().equalsIgnoreCase(nickname)
                && userAccountRepository.existsByNicknameIgnoreCase(nickname)) {
            throw new ConflictException("Ten nick jest już zajęty.");
        }
        validateGradeForRole(user.getRole(), request.gradeNumber());

        user.updateProfile(nickname, request.gradeNumber());
        return UserResponse.from(user);
    }

    @Transactional
    public void changePassword(Authentication authentication, PasswordChangeRequest request) {
        UserAccountEntity user = requireCurrentUser(authentication);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new InvalidCurrentPasswordException();
        }
        user.changePasswordHash(passwordEncoder.encode(request.newPassword()));
    }

    @Transactional(readOnly = true)
    public UserAccountEntity requireCurrentUser(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new ResourceNotFoundException("Nie znaleziono zalogowanego użytkownika.");
        }
        return userAccountRepository.findBySecurityPrincipal(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Nie znaleziono zalogowanego użytkownika."));
    }

    @Transactional(readOnly = true)
    public Optional<UserAccountEntity> findCurrentUser(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        return userAccountRepository.findBySecurityPrincipal(authentication.getName());
    }

    private String normalizeOptionalEmail(String email) {
        if (email == null || email.isBlank()) return null;
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private void validateGradeForRole(UserRole role, Integer gradeNumber) {
        if (gradeNumber == null) {
            if (role != UserRole.ADMIN) {
                throw new ConflictException("Konto ucznia musi mieć przypisaną klasę.");
            }
            return;
        }
        if (!gradeRepository.existsById(gradeNumber)) {
            throw new ResourceNotFoundException("Nie znaleziono wybranej klasy.");
        }
    }
}
