package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.account.persistence.UserAccountRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MathHelpFeedbackServiceTest {
    @Test
    void savesFeedbackOnlyForARequestOwnedByTheSignedInUser() {
        MathHelpFeedbackRepository feedbackRepository = mock(MathHelpFeedbackRepository.class);
        MathHelpRequestRepository requestRepository = mock(MathHelpRequestRepository.class);
        UserAccountRepository userRepository = mock(UserAccountRepository.class);
        Authentication authentication = mock(Authentication.class);
        UserAccountEntity user = mock(UserAccountEntity.class);
        MathHelpRequestEntity request = new MathHelpRequestEntity(
                42L,
                "Ile to 20% z liczby 50?",
                "PROCENTY",
                "Procent z liczby",
                List.of("Zapisuję 20% jako 0,2.", "Mnożę 0,2 · 50 = 10."),
                "10",
                "Ile to 25% z liczby 80?",
                Instant.now()
        );

        when(authentication.getName()).thenReturn("student-principal");
        when(user.getId()).thenReturn(42L);
        when(userRepository.findBySecurityPrincipal("student-principal")).thenReturn(Optional.of(user));
        when(requestRepository.findByIdAndUserIdAndDeletedAtIsNull(7L, 42L)).thenReturn(Optional.of(request));
        when(feedbackRepository.findByRequestIdAndUserId(7L, 42L)).thenReturn(Optional.empty());
        when(feedbackRepository.save(any(MathHelpFeedbackEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        MathHelpFeedbackService service = new MathHelpFeedbackService(
                feedbackRepository,
                requestRepository,
                userRepository
        );

        MathHelpFeedbackResponse response = service.report(
                authentication,
                7L,
                MathHelpFeedbackType.WRONG_ANSWER,
                "  Według mnie powinno wyjść 12.  "
        );

        assertThat(response.requestId()).isEqualTo(7L);
        assertThat(response.type()).isEqualTo(MathHelpFeedbackType.WRONG_ANSWER);
        verify(requestRepository).findByIdAndUserIdAndDeletedAtIsNull(7L, 42L);
        verify(feedbackRepository).save(any(MathHelpFeedbackEntity.class));
    }

    @Test
    void updatesAnExistingReportInsteadOfCreatingSpam() {
        MathHelpFeedbackRepository feedbackRepository = mock(MathHelpFeedbackRepository.class);
        MathHelpRequestRepository requestRepository = mock(MathHelpRequestRepository.class);
        UserAccountRepository userRepository = mock(UserAccountRepository.class);
        Authentication authentication = mock(Authentication.class);
        UserAccountEntity user = mock(UserAccountEntity.class);
        MathHelpRequestEntity request = new MathHelpRequestEntity(
                42L, "7 + 5", "DZIAŁANIA", "Dodawanie", List.of("7 + 5", "Wynik 12"),
                "12", "8 + 6", Instant.now()
        );
        MathHelpFeedbackEntity existing = new MathHelpFeedbackEntity(
                9L, 42L, MathHelpFeedbackType.UNCLEAR_EXPLANATION,
                "7 + 5", "12", null, Instant.now()
        );

        when(authentication.getName()).thenReturn("student-principal");
        when(user.getId()).thenReturn(42L);
        when(userRepository.findBySecurityPrincipal("student-principal")).thenReturn(Optional.of(user));
        when(requestRepository.findByIdAndUserIdAndDeletedAtIsNull(9L, 42L)).thenReturn(Optional.of(request));
        when(feedbackRepository.findByRequestIdAndUserId(9L, 42L)).thenReturn(Optional.of(existing));
        when(feedbackRepository.save(existing)).thenReturn(existing);

        MathHelpFeedbackService service = new MathHelpFeedbackService(
                feedbackRepository,
                requestRepository,
                userRepository
        );

        service.report(authentication, 9L, MathHelpFeedbackType.WRONG_ANSWER, "Błędny wynik");

        assertThat(existing.getType()).isEqualTo(MathHelpFeedbackType.WRONG_ANSWER);
        assertThat(existing.getComment()).isEqualTo("Błędny wynik");
        verify(feedbackRepository).save(existing);
    }
}

