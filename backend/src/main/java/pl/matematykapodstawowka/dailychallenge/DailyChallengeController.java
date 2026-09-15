package pl.matematykapodstawowka.dailychallenge;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import pl.matematykapodstawowka.account.security.ratelimit.RateLimitAction;
import pl.matematykapodstawowka.account.security.ratelimit.RequestRateLimitService;
@RestController
@RequestMapping("/api/progress/daily-challenge")
public class DailyChallengeController {
    private final DailyChallengeService service;
    private final RequestRateLimitService rateLimits;
    public DailyChallengeController(DailyChallengeService service, RequestRateLimitService rateLimits) {
        this.service = service; this.rateLimits = rateLimits;
    }
    @GetMapping
    public ResponseEntity<DailyChallengeResponse> today(Authentication authentication) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.today(authentication));
    }
    @PostMapping
    public ResponseEntity<DailyChallengeService.Submission> submit(Authentication authentication,
            @Valid @RequestBody DailyChallengeRequest request, HttpServletRequest servletRequest) {
        rateLimits.check(RateLimitAction.ANSWER_CHECK, servletRequest, authentication.getName());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.submit(authentication, request));
    }
}
