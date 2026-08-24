package pl.matematykapodstawowka.account.security.ratelimit;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@ConfigurationProperties(prefix = "app.rate-limit")
public class RequestRateLimitProperties {

    private Policy registration = new Policy(10, 3, Duration.ofHours(1));
    private Policy passwordReset = new Policy(10, 3, Duration.ofHours(1));
    private Policy verificationResend = new Policy(10, 3, Duration.ofHours(1));
    private Policy adminCodeIssue = new Policy(10, 5, Duration.ofMinutes(15));
    private Policy adminCodeVerify = new Policy(20, 5, Duration.ofMinutes(10));
    private Policy answerCheck = new Policy(120, 180, Duration.ofMinutes(1));

    public Policy getRegistration() { return registration; }
    public void setRegistration(Policy registration) { this.registration = registration; }
    public Policy getPasswordReset() { return passwordReset; }
    public void setPasswordReset(Policy passwordReset) { this.passwordReset = passwordReset; }
    public Policy getVerificationResend() { return verificationResend; }
    public void setVerificationResend(Policy verificationResend) { this.verificationResend = verificationResend; }
    public Policy getAdminCodeIssue() { return adminCodeIssue; }
    public void setAdminCodeIssue(Policy adminCodeIssue) { this.adminCodeIssue = adminCodeIssue; }
    public Policy getAdminCodeVerify() { return adminCodeVerify; }
    public void setAdminCodeVerify(Policy adminCodeVerify) { this.adminCodeVerify = adminCodeVerify; }
    public Policy getAnswerCheck() { return answerCheck; }
    public void setAnswerCheck(Policy answerCheck) { this.answerCheck = answerCheck; }

    public static class Policy {
        private int ipMax;
        private int accountMax;
        private Duration window;

        public Policy() {
        }

        public Policy(int ipMax, int accountMax, Duration window) {
            this.ipMax = ipMax;
            this.accountMax = accountMax;
            this.window = window;
        }

        public int getIpMax() { return ipMax; }
        public void setIpMax(int ipMax) { this.ipMax = ipMax; }
        public int getAccountMax() { return accountMax; }
        public void setAccountMax(int accountMax) { this.accountMax = accountMax; }
        public Duration getWindow() { return window; }
        public void setWindow(Duration window) { this.window = window; }
    }
}
