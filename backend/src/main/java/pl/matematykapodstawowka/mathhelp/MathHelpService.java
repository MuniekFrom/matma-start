package pl.matematykapodstawowka.mathhelp;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.account.persistence.UserAccountRepository;
import pl.matematykapodstawowka.common.error.TooManyRequestsException;
import pl.matematykapodstawowka.common.error.ResourceNotFoundException;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
public class MathHelpService {
    private static final String UNSUPPORTED_TOPIC = "OUT_OF_SCOPE";

    private final MathHelpRequestRepository repository;
    private final MathHelpFeedbackRepository feedbackRepository;
    private final UserAccountRepository userRepository;
    private final MathProblemSolver solver;
    private final MathHelpSafetyValidator safetyValidator;
    private final CurriculumExerciseMatcher curriculumMatcher;
    private final SolutionAttemptEvaluator attemptEvaluator;
    private final SimilarQuestionGenerator similarQuestionGenerator;
    private final int dailyLimit;

    public MathHelpService(
            MathHelpRequestRepository repository,
            MathHelpFeedbackRepository feedbackRepository,
            UserAccountRepository userRepository,
            MathProblemSolver solver,
            MathHelpSafetyValidator safetyValidator,
            CurriculumExerciseMatcher curriculumMatcher,
            SolutionAttemptEvaluator attemptEvaluator,
            SimilarQuestionGenerator similarQuestionGenerator,
            @Value("${math-help.daily-limit:10}") int dailyLimit
    ) {
        this.repository = repository;
        this.feedbackRepository = feedbackRepository;
        this.userRepository = userRepository;
        this.solver = solver;
        this.safetyValidator = safetyValidator;
        this.curriculumMatcher = curriculumMatcher;
        this.attemptEvaluator = attemptEvaluator;
        this.similarQuestionGenerator = similarQuestionGenerator;
        this.dailyLimit = Math.max(1, dailyLimit);
    }

    @Transactional
    public MathHelpResponse ask(Authentication authentication, String rawQuestion) {
        UserAccountEntity user = currentUser(authentication);
        Instant now = Instant.now();
        Instant cutoff = now.minus(Duration.ofHours(24));
        String question = rawQuestion.trim().replaceAll("\\s+", " ");
        MathHelpSolution proposed = curriculumMatcher.findVerifiedSolution(question).orElseGet(() -> solver.solve(question));
        MathHelpSolution solved = safetyValidator.verify(question, proposed);
        long used = usedRequests(user.getId(), cutoff);

        // Nierozpoznana treść nie zużywa limitu — uczeń może ją poprawić i spróbować ponownie.
        if (solved.supported() && used >= dailyLimit) {
            throw new TooManyRequestsException(
                    "Wykorzystano limit " + dailyLimit + " pytań pomocy na 24 godziny.",
                    secondsUntilReset(user.getId(), cutoff)
            );
        }

        MathHelpRequestEntity entity = repository.save(new MathHelpRequestEntity(
                user.getId(), question, solved.topic(), solved.title(), solved.steps(),
                solved.answer(), solved.similarQuestion(), now
        ));
        int remaining = Math.max(0, dailyLimit - (int) used - (solved.supported() ? 1 : 0));
        return toResponse(entity, remaining, solved.supported());
    }

    @Transactional(readOnly = true)
    public MathHelpHistoryResponse history(Authentication authentication) {
        Long userId = currentUser(authentication).getId();
        long used = usedRequests(userId, Instant.now().minus(Duration.ofHours(24)));
        int remaining = Math.max(0, dailyLimit - (int) used);
        return new MathHelpHistoryResponse(
                repository.findTop20ByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(userId).stream()
                        .map(item -> toResponse(item, remaining, !UNSUPPORTED_TOPIC.equals(item.getTopic())))
                        .toList(),
                remaining
        );
    }

    @Transactional(readOnly = true)
    public MathHelpAttemptResponse checkAttempt(Authentication authentication, long requestId, String rawAttempt) {
        Long userId = currentUser(authentication).getId();
        MathHelpRequestEntity request = repository.findByIdAndUserIdAndDeletedAtIsNull(requestId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Nie znaleziono tego rozwiązania w Twojej historii."));
        if (UNSUPPORTED_TOPIC.equals(request.getTopic())) {
            throw new ResourceNotFoundException("To zadanie nie ma sprawdzonego rozwiązania do porównania.");
        }
        // Recalculate: saved history may contain an answer produced before a solver correction.
        MathHelpSolution current = safetyValidator.verify(request.getQuestion(),
                curriculumMatcher.findVerifiedSolution(request.getQuestion()).orElseGet(() -> solver.solve(request.getQuestion())));
        if (!current.supported()) {
            throw new ResourceNotFoundException("Nie można teraz potwierdzić tego rozwiązania. Wpisz ponownie treść zadania.");
        }
        return attemptEvaluator.evaluate(current.answer(), current.steps(), rawAttempt);
    }

    @Transactional
    public void clearHistory(Authentication authentication) {
        Long userId = currentUser(authentication).getId();
        feedbackRepository.deleteByUserId(userId);
        Instant deletedAt = Instant.now();
        var visibleRequests = repository.findByUserIdAndDeletedAtIsNull(userId);
        visibleRequests.forEach(item -> item.hideFromHistory(deletedAt));
        repository.saveAll(visibleRequests);
    }

    @Transactional
    public void deleteHistoryItem(Authentication authentication, long requestId) {
        Long userId = currentUser(authentication).getId();
        MathHelpRequestEntity request = repository.findByIdAndUserIdAndDeletedAtIsNull(requestId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Nie znaleziono tego zadania w Twojej historii."));
        feedbackRepository.deleteByRequestIdAndUserId(requestId, userId);
        request.hideFromHistory(Instant.now());
        repository.save(request);
    }
    private long usedRequests(Long userId, Instant cutoff) {
        return repository.countByUserIdAndCreatedAtAfterAndTopicNot(userId, cutoff, UNSUPPORTED_TOPIC);
    }

    private UserAccountEntity currentUser(Authentication authentication) {
        return userRepository.findBySecurityPrincipal(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Nie znaleziono konta użytkownika."));
    }

    private long secondsUntilReset(Long userId, Instant cutoff) {
        Optional<MathHelpRequestEntity> oldest = repository.findTop20ByUserIdOrderByCreatedAtDesc(userId).stream()
                .filter(item -> !UNSUPPORTED_TOPIC.equals(item.getTopic()))
                .filter(item -> item.getCreatedAt().isAfter(cutoff))
                .reduce((first, second) -> second);
        return oldest
                .map(item -> Math.max(60, Duration.between(Instant.now(), item.getCreatedAt().plus(Duration.ofHours(24))).getSeconds()))
                .orElse(86400L);
    }

    private MathHelpResponse toResponse(MathHelpRequestEntity entity, int remaining, boolean supported) {
        var similarQuestions = supported
                ? similarQuestionGenerator.generate(entity.getQuestion(), entity.getTopic(), entity.getResponseTitle(), entity.getSimilarQuestion())
                : java.util.List.of(entity.getSimilarQuestion());
        return new MathHelpResponse(
                entity.getId(), entity.getQuestion(), entity.getTopic(), entity.getResponseTitle(),
                entity.getSteps(), entity.getAnswer(), entity.getSimilarQuestion(), similarQuestions, entity.getCreatedAt(),
                remaining, supported, confidence(entity, supported)
        );
    }

    private MathHelpConfidence confidence(MathHelpRequestEntity entity, boolean supported) {
        if (!supported) return MathHelpConfidence.INSUFFICIENT;
        return switch (entity.getTopic()) {
            case "DZIAŁANIA", "UŁAMKI", "PROCENTY", "RÓWNANIA", "POTĘGI", "PIERWIASTKI" -> MathHelpConfidence.HIGH;
            default -> MathHelpConfidence.CHECK;
        };
    }
}


