package pl.matematykapodstawowka.account;

import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.matematykapodstawowka.account.security.ratelimit.RateLimitAction;
import pl.matematykapodstawowka.account.security.ratelimit.RequestRateLimitService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AccountService accountService;
    private final RequestRateLimitService rateLimitService;

    public AuthController(
            AccountService accountService,
            RequestRateLimitService rateLimitService
    ) {
        this.accountService = accountService;
        this.rateLimitService = rateLimitService;
    }

    @GetMapping("/csrf")
    public CsrfResponse csrf(CsrfToken csrfToken) {
        return new CsrfResponse(csrfToken.getHeaderName(), csrfToken.getParameterName(), csrfToken.getToken());
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest servletRequest
    ) {
        String contactEmail = Boolean.TRUE.equals(request.under16()) ? request.guardianEmail() : request.email();
        rateLimitService.check(
                RateLimitAction.REGISTRATION,
                servletRequest,
                contactEmail
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(accountService.register(request));
    }

    @GetMapping("/me")
    public UserResponse me(Authentication authentication) {
        return accountService.currentUser(authentication);
    }
}
