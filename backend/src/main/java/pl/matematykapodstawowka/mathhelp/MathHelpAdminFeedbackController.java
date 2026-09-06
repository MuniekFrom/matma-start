package pl.matematykapodstawowka.mathhelp;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/math-help/feedback")
public class MathHelpAdminFeedbackController {
    private final MathHelpAdminFeedbackService service;

    public MathHelpAdminFeedbackController(MathHelpAdminFeedbackService service) {
        this.service = service;
    }

    @GetMapping
    public MathHelpAdminFeedbackPageResponse reports(
            @RequestParam(required = false) MathHelpFeedbackType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return service.findReports(type, page, size);
    }
}
