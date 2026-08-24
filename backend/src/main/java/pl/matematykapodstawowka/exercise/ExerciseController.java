package pl.matematykapodstawowka.exercise;

import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import pl.matematykapodstawowka.curriculum.CurriculumService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import pl.matematykapodstawowka.progress.ProgressService;
import pl.matematykapodstawowka.account.security.ratelimit.RateLimitAction;
import pl.matematykapodstawowka.account.security.ratelimit.RequestRateLimitService;

@RestController
@RequestMapping("/api/exercises")
public class ExerciseController {

    private final CurriculumService curriculumService;
    private final ProgressService progressService;
    private final RequestRateLimitService rateLimitService;

    public ExerciseController(
            CurriculumService curriculumService,
            ProgressService progressService,
            RequestRateLimitService rateLimitService
    ) {
        this.curriculumService = curriculumService;
        this.progressService = progressService;
        this.rateLimitService = rateLimitService;
    }

    @PostMapping("/{exerciseId}/check")
    public AnswerCheckResponse checkAnswer(
            @PathVariable String exerciseId,
            @Valid @RequestBody AnswerRequest request,
            Authentication authentication,
            HttpServletRequest servletRequest
    ) {
        String accountKey = authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)
                ? authentication.getName()
                : null;
        rateLimitService.check(RateLimitAction.ANSWER_CHECK, servletRequest, accountKey);
        AnswerCheckResponse response = curriculumService.checkAnswer(exerciseId, request.answer());
        progressService.recordExerciseAttempt(
                authentication,
                exerciseId,
                request.answer(),
                response.correct(),
                request.effectiveAttemptNumber(),
                request.effectiveHintUsed(),
                request.effectiveSolutionRevealed()
        );
        return response;
    }
}
