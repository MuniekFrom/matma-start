package pl.matematykapodstawowka.account.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.matematykapodstawowka.account.security.ratelimit.RateLimitAction;
import pl.matematykapodstawowka.account.security.ratelimit.RequestRateLimitService;
import pl.matematykapodstawowka.common.error.InvalidSecurityTokenException;
import pl.matematykapodstawowka.common.error.TooManyRequestsException;
import pl.matematykapodstawowka.monitoring.ApplicationMonitoringService;

@RestController
@RequestMapping("/api/auth")
public class AccountSecurityController {

    private static final String GENERIC_EMAIL_MESSAGE = "Jeśli konto istnieje, wysłaliśmy wiadomość z dalszymi instrukcjami.";
    private static final String GENERIC_VERIFICATION_MESSAGE = "Jeśli konto istnieje i nie zostało jeszcze aktywowane, wysłaliśmy nowy link. Jeśli konto jest już aktywne, możesz od razu się zalogować.";

    private final AccountSecurityService securityService;
    private final PasswordResetRequestProcessor passwordResetProcessor;
    private final AccountSecurityMailService mailService;
    private final UserDetailsService userDetailsService;
    private final AdminSessionService adminSessionService;
    private final RequestRateLimitService rateLimitService;
    private final ApplicationMonitoringService monitoring;

    public AccountSecurityController(
            AccountSecurityService securityService,
            PasswordResetRequestProcessor passwordResetProcessor,
            AccountSecurityMailService mailService,
            UserDetailsService userDetailsService,
            AdminSessionService adminSessionService,
            RequestRateLimitService rateLimitService,
            ApplicationMonitoringService monitoring
    ) {
        this.securityService = securityService;
        this.passwordResetProcessor = passwordResetProcessor;
        this.mailService = mailService;
        this.userDetailsService = userDetailsService;
        this.adminSessionService = adminSessionService;
        this.rateLimitService = rateLimitService;
        this.monitoring = monitoring;
    }

    @GetMapping("/mail-status")
    public MailDeliveryStatusResponse mailStatus() {
        return mailService.deliveryStatus();
    }

    @PostMapping("/password/forgot")
    public ResponseEntity<SecurityMessageResponse> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request,
            HttpServletRequest servletRequest
    ) {
        rateLimitService.check(RateLimitAction.PASSWORD_RESET, servletRequest, request.email());
        try {
            passwordResetProcessor.enqueue(request.email());
        } catch (TaskRejectedException exception) {
            monitoring.passwordResetDispatchFailed(exception.getClass());
        }
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(new SecurityMessageResponse(GENERIC_EMAIL_MESSAGE));
    }

    @PostMapping("/password/reset")
    public SecurityMessageResponse resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        securityService.resetPassword(request.token(), request.newPassword());
        return new SecurityMessageResponse("Hasło zostało zmienione. Możesz się teraz zalogować.");
    }

    @PostMapping("/verification/resend")
    public ResponseEntity<SecurityMessageResponse> resendVerification(
            @Valid @RequestBody ResendVerificationRequest request,
            HttpServletRequest servletRequest
    ) {
        rateLimitService.check(RateLimitAction.VERIFICATION_RESEND, servletRequest, request.email());
        securityService.resendVerification(request.email());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(new SecurityMessageResponse(GENERIC_VERIFICATION_MESSAGE));
    }

    @PostMapping("/verify-email")
    public SecurityMessageResponse verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        securityService.verifyEmail(request.token());
        return new SecurityMessageResponse("Adres e-mail został potwierdzony. Możesz się zalogować.");
    }

    @PostMapping("/guardian-consent")
    public SecurityMessageResponse confirmGuardianConsent(@Valid @RequestBody GuardianConsentRequest request) {
        securityService.confirmGuardianConsent(request.token());
        return new SecurityMessageResponse("Zgoda została potwierdzona. Konto ucznia jest już aktywne.");
    }

    @PostMapping("/admin-code")
    public SecurityMessageResponse verifyAdminCode(
            @Valid @RequestBody AdminCodeRequest request,
            HttpServletRequest servletRequest
    ) {
        try {
            rateLimitService.check(
                    RateLimitAction.ADMIN_CODE_VERIFY,
                    servletRequest,
                    securityService.adminChallengeRateLimitKey(request.challengeId())
            );
        } catch (TooManyRequestsException exception) {
            monitoring.adminCodeFailed(true);
            throw exception;
        }

        String nickname;
        try {
            nickname = securityService.verifyAdminCode(request.challengeId(), request.code());
        } catch (InvalidSecurityTokenException exception) {
            monitoring.adminCodeFailed(false);
            throw exception;
        }
        monitoring.adminCodeSucceeded();
        UserDetails details = userDetailsService.loadUserByUsername(nickname);
        UsernamePasswordAuthenticationToken authentication = UsernamePasswordAuthenticationToken.authenticated(details, null, details.getAuthorities());
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(servletRequest));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        var session = servletRequest.getSession(true);
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
        session.setAttribute(PasswordChangeSessionFilter.SESSION_PASSWORD_FINGERPRINT, details.getPassword());
        adminSessionService.registerSession(session.getId(), details);
        return new SecurityMessageResponse("Logowanie administratora zostało potwierdzone.");
    }
}
