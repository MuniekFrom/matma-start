package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.account.persistence.UserAccountRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MathHelpServiceAttemptTest {
    @Test
    void checksOnlyAVisibleRequestOwnedByTheSignedInUser() {
        MathHelpRequestRepository repository = mock(MathHelpRequestRepository.class);
        MathHelpFeedbackRepository feedbackRepository = mock(MathHelpFeedbackRepository.class);
        UserAccountRepository userRepository = mock(UserAccountRepository.class);
        Authentication authentication = mock(Authentication.class);
        UserAccountEntity user = mock(UserAccountEntity.class);
        SimilarQuestionGenerator generator = mock(SimilarQuestionGenerator.class);
        MathHelpRequestEntity request = requestForUser(42L);

        when(authentication.getName()).thenReturn("student-principal");
        when(user.getId()).thenReturn(42L);
        when(userRepository.findBySecurityPrincipal("student-principal")).thenReturn(Optional.of(user));
        when(repository.findByIdAndUserIdAndDeletedAtIsNull(7L, 42L)).thenReturn(Optional.of(request));

        MathHelpService service = service(repository, feedbackRepository, userRepository, generator);

        MathHelpAttemptResponse response = service.checkAttempt(authentication, 7L, "0,2 · 50 = 10");

        assertThat(response.status()).isEqualTo("CORRECT");
        verify(repository).findByIdAndUserIdAndDeletedAtIsNull(7L, 42L);
    }

    @Test
    void hidesOneOwnedHistoryItemAndRemovesItsFeedback() {
        MathHelpRequestRepository repository = mock(MathHelpRequestRepository.class);
        MathHelpFeedbackRepository feedbackRepository = mock(MathHelpFeedbackRepository.class);
        UserAccountRepository userRepository = mock(UserAccountRepository.class);
        Authentication authentication = mock(Authentication.class);
        UserAccountEntity user = mock(UserAccountEntity.class);
        MathHelpRequestEntity request = requestForUser(42L);

        when(authentication.getName()).thenReturn("student-principal");
        when(user.getId()).thenReturn(42L);
        when(userRepository.findBySecurityPrincipal("student-principal")).thenReturn(Optional.of(user));
        when(repository.findByIdAndUserIdAndDeletedAtIsNull(7L, 42L)).thenReturn(Optional.of(request));

        MathHelpService service = service(
                repository, feedbackRepository, userRepository, mock(SimilarQuestionGenerator.class)
        );

        service.deleteHistoryItem(authentication, 7L);

        assertThat(request.getDeletedAt()).isNotNull();
        assertThat(request.getQuestion()).isEqualTo("[usunięto]");
        assertThat(request.getAnswer()).isEqualTo("[usunięto]");
        verify(feedbackRepository).deleteByRequestIdAndUserId(7L, 42L);
        verify(repository).save(request);
    }

    private MathHelpService service(
            MathHelpRequestRepository repository,
            MathHelpFeedbackRepository feedbackRepository,
            UserAccountRepository userRepository,
            SimilarQuestionGenerator generator
    ) {
        return new MathHelpService(
                repository, feedbackRepository, userRepository, new MathProblemSolver(), new MathHelpSafetyValidator(),
                mock(CurriculumExerciseMatcher.class), new SolutionAttemptEvaluator(), generator, 10
        );
    }

    private MathHelpRequestEntity requestForUser(Long userId) {
        return new MathHelpRequestEntity(
                userId, "Ile to 20% z liczby 50?", "PROCENTY", "Procent liczby",
                List.of("Zamieniam 20% na 0,2.", "Mnożę 0,2 · 50 = 10."),
                "10", "Ile to 25% z liczby 80?", Instant.now()
        );
    }
}
