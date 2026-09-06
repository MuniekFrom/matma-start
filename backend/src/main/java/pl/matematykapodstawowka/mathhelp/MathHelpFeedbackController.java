package pl.matematykapodstawowka.mathhelp;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/math-help")
public class MathHelpFeedbackController {
    private final MathHelpFeedbackService service;

    public MathHelpFeedbackController(MathHelpFeedbackService service) {
        this.service = service;
    }

    @PostMapping("/{requestId}/feedback")
    public MathHelpFeedbackResponse report(
            Authentication authentication,
            @PathVariable long requestId,
            @Valid @RequestBody MathHelpFeedbackRequest request
    ) {
        return service.report(authentication, requestId, request.type(), request.comment());
    }
}
