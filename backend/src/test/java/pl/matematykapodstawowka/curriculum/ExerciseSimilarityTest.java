package pl.matematykapodstawowka.curriculum;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExerciseSimilarityTest {

    @Test
    void detectsNumberOnlyAndLightlyRewordedCopies() {
        assertTrue(ExerciseSimilarity.similar(
                "W pudełku jest 12 czerwonych i 8 niebieskich klocków. Ile jest razem?",
                "W pudełku jest 27 czerwonych i 5 niebieskich klocków. Ile klocków jest razem?"
        ));
        assertTrue(ExerciseSimilarity.similar("Oblicz 12 + 7.", "Oblicz 98 + 14."));
    }

    @Test
    void keepsDifferentReasoningAndContextsApart() {
        assertFalse(ExerciseSimilarity.similar(
                "Oblicz 12 + 7.",
                "Do liczby dodano 7 i otrzymano 19. Jaka była liczba?"
        ));
        assertFalse(ExerciseSimilarity.similar(
                "Zamień 3 m na centymetry.",
                "Trzy rzędy po cztery krzesła. Ile krzeseł ustawiono?"
        ));
    }
}
