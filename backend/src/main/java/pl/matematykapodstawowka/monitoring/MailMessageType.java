package pl.matematykapodstawowka.monitoring;

public enum MailMessageType {
    EMAIL_VERIFICATION("email_verification"),
    GUARDIAN_CONSENT("guardian_consent"),
    PASSWORD_RESET("password_reset"),
    ADMIN_CODE("admin_code");

    private final String metricValue;

    MailMessageType(String metricValue) {
        this.metricValue = metricValue;
    }

    public String metricValue() {
        return metricValue;
    }
}
