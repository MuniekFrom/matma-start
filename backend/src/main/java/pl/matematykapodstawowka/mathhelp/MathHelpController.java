package pl.matematykapodstawowka.mathhelp;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/math-help")
public class MathHelpController {
    private final MathHelpService service;
    public MathHelpController(MathHelpService service) { this.service = service; }
    @PostMapping
    public MathHelpResponse ask(Authentication authentication, @Valid @RequestBody MathHelpRequest request) { return service.ask(authentication, request.question()); }
    @PostMapping("/{requestId}/check")
    public MathHelpAttemptResponse checkAttempt(
            Authentication authentication,
            @PathVariable long requestId,
            @Valid @RequestBody MathHelpAttemptRequest request
    ) {
        return service.checkAttempt(authentication, requestId, request.attempt());
    }
    @GetMapping("/history")
    public MathHelpHistoryResponse history(Authentication authentication) { return service.history(authentication); }
    @DeleteMapping("/history")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clearHistory(Authentication authentication) { service.clearHistory(authentication); }
    @DeleteMapping("/history/{requestId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteHistoryItem(Authentication authentication, @PathVariable long requestId) {
        service.deleteHistoryItem(authentication, requestId);
    }
}


