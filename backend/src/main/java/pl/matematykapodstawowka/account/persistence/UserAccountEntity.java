package pl.matematykapodstawowka.account.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "app_users")
public class UserAccountEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, length = 254)
    private String email;

    @Column(name = "guardian_email", length = 254)
    private String guardianEmail;

    @Column(name = "requires_parental_consent", nullable = false)
    private boolean requiresParentalConsent;

    @Enumerated(EnumType.STRING)
    @Column(name = "parental_consent_status", nullable = false, length = 20)
    private ParentalConsentStatus parentalConsentStatus;

    @Column(name = "parental_consent_at")
    private Instant parentalConsentAt;

    @Column(name = "parental_consent_version", length = 20)
    private String parentalConsentVersion;

    @Column(nullable = false, unique = true, length = 32)
    private String nickname;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "grade_number")
    private Integer gradeNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserRole role;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified;

    @Column(name = "email_verified_at")
    private Instant emailVerifiedAt;

    @Column(name = "admin_two_factor_enabled", nullable = false)
    private boolean adminTwoFactorEnabled;

    @Column(name = "terms_accepted_at")
    private Instant termsAcceptedAt;

    @Column(name = "privacy_notice_acknowledged_at")
    private Instant privacyNoticeAcknowledgedAt;

    @Column(name = "terms_version", length = 20)
    private String termsVersion;

    @Column(name = "privacy_notice_version", length = 20)
    private String privacyNoticeVersion;

    @Column(name = "public_profile_enabled", nullable = false)
    private boolean publicProfileEnabled;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected UserAccountEntity() {
    }

    public UserAccountEntity(
            String email,
            String nickname,
            String passwordHash,
            Integer gradeNumber
    ) {
        this(email, null, false, nickname, passwordHash, gradeNumber);
    }

    public UserAccountEntity(
            String email,
            String guardianEmail,
            boolean requiresParentalConsent,
            String nickname,
            String passwordHash,
            Integer gradeNumber
    ) {
        Instant now = Instant.now();
        this.email = email;
        this.guardianEmail = guardianEmail;
        this.requiresParentalConsent = requiresParentalConsent;
        this.parentalConsentStatus = requiresParentalConsent
                ? ParentalConsentStatus.PENDING
                : ParentalConsentStatus.NOT_REQUIRED;
        this.nickname = nickname;
        this.passwordHash = passwordHash;
        this.gradeNumber = gradeNumber;
        this.role = UserRole.STUDENT;
        this.enabled = true;
        this.emailVerified = false;
        this.emailVerifiedAt = null;
        this.adminTwoFactorEnabled = false;
        this.publicProfileEnabled = false;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getGuardianEmail() { return guardianEmail; }
    public String getContactEmail() { return requiresParentalConsent ? guardianEmail : email; }
    public boolean isRequiresParentalConsent() { return requiresParentalConsent; }
    public ParentalConsentStatus getParentalConsentStatus() { return parentalConsentStatus; }
    public Instant getParentalConsentAt() { return parentalConsentAt; }
    public String getParentalConsentVersion() { return parentalConsentVersion; }

    public String getNickname() {
        return nickname;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Integer getGradeNumber() {
        return gradeNumber;
    }

    public UserRole getRole() {
        return role;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public Instant getEmailVerifiedAt() {
        return emailVerifiedAt;
    }

    public boolean isAdminTwoFactorEnabled() {
        return role == UserRole.ADMIN;
    }

    public Instant getTermsAcceptedAt() { return termsAcceptedAt; }
    public Instant getPrivacyNoticeAcknowledgedAt() { return privacyNoticeAcknowledgedAt; }
    public String getTermsVersion() { return termsVersion; }
    public String getPrivacyNoticeVersion() { return privacyNoticeVersion; }
    public boolean isPublicProfileEnabled() { return publicProfileEnabled; }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void updateProfile(String nickname, Integer gradeNumber) {
        this.nickname = nickname;
        this.gradeNumber = gradeNumber;
        this.updatedAt = Instant.now();
    }

    public void updateAdministration(UserRole role, Integer gradeNumber, boolean enabled) {
        this.role = role;
        this.gradeNumber = gradeNumber;
        this.enabled = enabled;
        this.adminTwoFactorEnabled = role == UserRole.ADMIN;
        this.updatedAt = Instant.now();
    }

    public void changePasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
        this.updatedAt = Instant.now();
    }

    public void verifyEmail() {
        this.emailVerified = true;
        this.emailVerifiedAt = Instant.now();
        this.updatedAt = this.emailVerifiedAt;
    }

    public boolean isRegistrationApproved() {
        return !requiresParentalConsent || parentalConsentStatus == ParentalConsentStatus.CONSENTED;
    }

    public void grantParentalConsent(String consentVersion, String termsVersion, String privacyNoticeVersion) {
        Instant now = Instant.now();
        this.parentalConsentStatus = ParentalConsentStatus.CONSENTED;
        this.parentalConsentAt = now;
        this.parentalConsentVersion = consentVersion;
        this.termsAcceptedAt = now;
        this.privacyNoticeAcknowledgedAt = now;
        this.termsVersion = termsVersion;
        this.privacyNoticeVersion = privacyNoticeVersion;
        this.emailVerified = true;
        this.emailVerifiedAt = now;
        this.updatedAt = now;
    }

    public void configurePrivacy(String termsVersion, String privacyNoticeVersion) {
        Instant now = Instant.now();
        this.termsAcceptedAt = now;
        this.privacyNoticeAcknowledgedAt = now;
        this.termsVersion = termsVersion;
        this.privacyNoticeVersion = privacyNoticeVersion;
        this.publicProfileEnabled = false;
        this.updatedAt = now;
    }

}
