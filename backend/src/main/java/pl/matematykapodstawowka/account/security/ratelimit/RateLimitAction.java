package pl.matematykapodstawowka.account.security.ratelimit;

public enum RateLimitAction {
    REGISTRATION("registration"),
    PASSWORD_RESET("password-reset"),
    VERIFICATION_RESEND("verification-resend"),
    ADMIN_CODE_ISSUE("admin-code-issue"),
    ADMIN_CODE_VERIFY("admin-code-verify"),
    ANSWER_CHECK("answer-check");

    private final String code;

    RateLimitAction(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}
