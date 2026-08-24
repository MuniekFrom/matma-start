package pl.matematykapodstawowka.review;

import org.junit.jupiter.api.Test;
import pl.matematykapodstawowka.review.persistence.SpacedRepetitionStateEntity;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpacedRepetitionStateTest {

    @Test
    void shouldMoveCorrectSeriesThroughOneThreeSevenAndFourteenDays() {
        LocalDate firstDay = LocalDate.of(2026, 8, 1);
        SpacedRepetitionStateEntity state = new SpacedRepetitionStateEntity(null, null, true, firstDay);

        assertReview(state, 1, firstDay.plusDays(1), 1);

        state.recordAnswer(true, firstDay.plusDays(1));
        assertReview(state, 3, firstDay.plusDays(4), 2);

        state.recordAnswer(true, firstDay.plusDays(4));
        assertReview(state, 7, firstDay.plusDays(11), 3);

        state.recordAnswer(true, firstDay.plusDays(11));
        assertReview(state, 14, firstDay.plusDays(25), 4);
        assertTrue(state.isLastAnswerCorrect());
    }

    @Test
    void shouldBringReviewBackToTomorrowAfterMistake() {
        LocalDate firstDay = LocalDate.of(2026, 8, 1);
        SpacedRepetitionStateEntity state = new SpacedRepetitionStateEntity(null, null, true, firstDay);
        state.recordAnswer(true, firstDay.plusDays(1));
        state.recordAnswer(true, firstDay.plusDays(4));

        LocalDate mistakeDay = firstDay.plusDays(7);
        state.recordAnswer(false, mistakeDay);

        assertReview(state, 1, mistakeDay.plusDays(1), 0);
        assertFalse(state.isLastAnswerCorrect());

        state.recordAnswer(true, mistakeDay);
        assertReview(state, 1, mistakeDay.plusDays(1), 1);
    }

    @Test
    void shouldNotAdvanceSeveralStagesDuringOneDay() {
        LocalDate today = LocalDate.of(2026, 8, 1);
        SpacedRepetitionStateEntity state = new SpacedRepetitionStateEntity(null, null, true, today);

        state.recordAnswer(true, today);
        state.recordAnswer(true, today);

        assertReview(state, 1, today.plusDays(1), 1);
    }

    private void assertReview(
            SpacedRepetitionStateEntity state,
            int intervalDays,
            LocalDate nextReview,
            int correctStreak
    ) {
        assertEquals(intervalDays, state.getIntervalDays());
        assertEquals(nextReview, state.getNextReviewOn());
        assertEquals(correctStreak, state.getCorrectStreak());
    }
}
