package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.account.persistence.UserAccountRepository;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseEntity;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseRepository;
import java.time.Instant;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class AnswerSafetyBoundaryTest {
    @Test void choosesWholeValuesNotNumberPrefixes() {
        assertThat(SolutionOptionMatcher.attach("Wybierz: A) 112 B) 12 C) -12 D) 1,2", "12")).isEqualTo("B) 12");
        assertThat(SolutionOptionMatcher.attach("Wybierz: A) 2/4 B) 1/3 C) 3/4 D) 4/5", "1/2")).isEqualTo("A) 1/2");
        assertThat(SolutionOptionMatcher.attach("Wybierz: A) 2/4 B) 1/2 C) 3/4 D) 4/5", "1/2")).isEqualTo("1/2");
        MathHelpSolution candidate = new MathHelpSolution("TEST", "Test", List.of("Dane.", "Obliczenia."), "A) 12", "", true);
        assertThat(new MathHelpSafetyValidator().verify("Wybierz A) 112 B) 12", candidate).supported()).isFalse();
    }

    @Test void independentlyRejectsFalseNumericSteps() {
        MathHelpSolution bad = new MathHelpSolution("ZADANIA TEKSTOWE", "Test",
                List.of("Obliczam: 10 + 3 = 10.", "Odpowiedź to 10."), "10", "", true);
        assertThat(new MathHelpSafetyValidator().verify("Ania miała 10 książek i dostała 3. Ile ma teraz?", bad).supported()).isFalse();
        assertThat(CalculationCheck.hasIncorrectEquality("10 + 3 = 13.")).isFalse();
        assertThat(CalculationCheck.hasIncorrectEquality("x + 3 = 13.")).isFalse();
    }

    @Test void bankMatchingPreservesDecimalsParenthesesAndTheWholeQuestion() {
        ExerciseRepository repository = mock(ExerciseRepository.class);
        ExerciseEntity exercise = mock(ExerciseEntity.class);
        when(exercise.isPublished()).thenReturn(true);
        when(repository.findAll()).thenReturn(List.of(exercise));
        CurriculumExerciseMatcher matcher = new CurriculumExerciseMatcher(repository);

        when(exercise.getQuestion()).thenReturn("Oblicz 2,5 + 1");
        assertThat(matcher.findVerifiedSolution("Oblicz 25 + 1")).isEmpty();
        when(exercise.getQuestion()).thenReturn("Oblicz (2 + 3) * 4");
        assertThat(matcher.findVerifiedSolution("Oblicz 2 + 3 * 4")).isEmpty();
        when(exercise.getQuestion()).thenReturn("Oblicz 12 + 3");
        assertThat(matcher.findVerifiedSolution("Oblicz 12 + 30")).isEmpty();
        assertThat(matcher.findVerifiedSolution("Oblicz 12 + 3, a potem odejmij 2")).isEmpty();
    }

    @Test void gradingDoesNotTrustAnOldIncorrectHistoryAnswerOrSpendAnotherRequest() {
        MathHelpRequestRepository repository = mock(MathHelpRequestRepository.class);
        MathHelpFeedbackRepository feedback = mock(MathHelpFeedbackRepository.class);
        UserAccountRepository users = mock(UserAccountRepository.class);
        UserAccountEntity user = mock(UserAccountEntity.class);
        Authentication auth = mock(Authentication.class);
        when(auth.getName()).thenReturn("student");
        when(user.getId()).thenReturn(42L);
        when(users.findBySecurityPrincipal("student")).thenReturn(java.util.Optional.of(user));
        MathHelpRequestEntity saved = new MathHelpRequestEntity(42L,
                "W klasie jest 26 uczniów. Dziewcząt jest o 4 więcej niż chłopców. Ile jest dziewcząt i chłopców?",
                "ZADANIA TEKSTOWE", "Stara odpowiedź", List.of("26 + 4 = 30.", "Odpowiedź 30."), "30", "", Instant.now());
        when(repository.findByIdAndUserIdAndDeletedAtIsNull(7L, 42L)).thenReturn(java.util.Optional.of(saved));
        MathHelpService service = new MathHelpService(repository, feedback, users, new MathProblemSolver(),
                new MathHelpSafetyValidator(), mock(CurriculumExerciseMatcher.class),
                new SolutionAttemptEvaluator(), mock(SimilarQuestionGenerator.class), 10);
        assertThat(service.checkAttempt(auth, 7L, "15 dziewcząt i 11 chłopców").status()).isEqualTo("CORRECT");
        assertThat(service.checkAttempt(auth, 7L, "30").status()).isEqualTo("INCORRECT");
        verify(repository, never()).save(any());
    }
}
