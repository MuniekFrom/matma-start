package pl.matematykapodstawowka.diagnostic;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/diagnostics")
public class DiagnosticController {

    private final DiagnosticService diagnosticService;

    public DiagnosticController(DiagnosticService diagnosticService) {
        this.diagnosticService = diagnosticService;
    }

    @PostMapping("/start")
    public DiagnosticStartResponse start(
            Authentication authentication,
            @Valid @RequestBody DiagnosticStartRequest request
    ) {
        return diagnosticService.start(authentication, request);
    }

    @PostMapping("/{sessionId}/complete")
    public DiagnosticReportResponse complete(
            Authentication authentication,
            @PathVariable long sessionId,
            @Valid @RequestBody DiagnosticCompleteRequest request
    ) {
        return diagnosticService.complete(authentication, sessionId, request);
    }

    @GetMapping("/{sessionId}")
    public DiagnosticReportResponse report(Authentication authentication, @PathVariable long sessionId) {
        return diagnosticService.getReport(authentication, sessionId);
    }

    @GetMapping("/latest")
    public DiagnosticReportResponse latest(Authentication authentication) {
        return diagnosticService.latest(authentication);
    }
}
