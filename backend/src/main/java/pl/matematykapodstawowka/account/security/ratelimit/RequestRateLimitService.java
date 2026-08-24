package pl.matematykapodstawowka.account.security.ratelimit;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class RequestRateLimitService {

    private final RateLimitCounterService counterService;
    private final RequestRateLimitProperties properties;

    public RequestRateLimitService(RateLimitCounterService counterService, RequestRateLimitProperties properties) {
        this.counterService = counterService;
        this.properties = properties;
    }

    public void check(RateLimitAction action, HttpServletRequest request, String accountKey) {
        RequestRateLimitProperties.Policy policy = policy(action);
        counterService.consume(action, "ip", normalize(request.getRemoteAddr()), policy, policy.getIpMax());
        if (accountKey != null && !accountKey.isBlank()) {
            counterService.consume(action, "account", normalize(accountKey), policy, policy.getAccountMax());
        }
    }

    private RequestRateLimitProperties.Policy policy(RateLimitAction action) {
        return switch (action) {
            case REGISTRATION -> properties.getRegistration();
            case PASSWORD_RESET -> properties.getPasswordReset();
            case VERIFICATION_RESEND -> properties.getVerificationResend();
            case ADMIN_CODE_ISSUE -> properties.getAdminCodeIssue();
            case ADMIN_CODE_VERIFY -> properties.getAdminCodeVerify();
            case ANSWER_CHECK -> properties.getAnswerCheck();
        };
    }

    private String normalize(String value) {
        return value == null ? "unknown" : value.trim().toLowerCase(Locale.ROOT);
    }
}
