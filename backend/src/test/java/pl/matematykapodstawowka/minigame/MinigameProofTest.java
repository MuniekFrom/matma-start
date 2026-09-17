package pl.matematykapodstawowka.minigame;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MinigameProofTest {
    @Test
    void acceptsCompleteSolutionsForEveryGame() {
        Map<String, List<String>> solutions = Map.ofEntries(
                Map.entry("PLACE_VALUE_BUILDER", List.of("10", "10")),
                Map.entry("RESULT_HUNTER", List.of("63", "55", "56", "8", "200")),
                Map.entry("MATH_SHOP", List.of("27", "16")),
                Map.entry("NUMBER_RUNNER", List.of("20", "26", "42", "8")),
                Map.entry("FRACTION_FACTORY", List.of("3/4", "2/3", "=")),
                Map.entry("ERROR_DETECTIVE", List.of("2", "3", "2")),
                Map.entry("GEOMETRY_MASTER", List.of("0,0|3,0|3,2|0,2", "24 cm²", "20 cm", "16 cm²")),
                Map.entry("PROPORTION_DUEL", List.of("450 g", "12 km", "18 zł")),
                Map.entry("ROMAN_CIPHER", List.of("44", "XIX", "90", "XLVIII")),
                Map.entry("ESCAPE_ROOM", List.of("8", "42", "12"))
        );
        solutions.forEach((game, answers) -> assertDoesNotThrow(() -> MinigameProof.verify(game, answers), game));
        assertDoesNotThrow(() -> MinigameProof.verify("RESULT_HUNTER", List.of("63", "55", "56", "7", "200")));
        assertDoesNotThrow(() -> MinigameProof.verify("PROBABILITY_LAB", List.of("1/2", "1", "2", "3", "4", "5", "6", "1", "2", "3", "4", "5/10")));
    }

    @Test
    void rejectsMissingIncompleteAndIncorrectProofs() {
        assertThrows(IllegalArgumentException.class, () -> MinigameProof.verify("MATH_SHOP", null));
        assertThrows(IllegalArgumentException.class, () -> MinigameProof.verify("MATH_SHOP", List.of("27")));
        assertThrows(IllegalArgumentException.class, () -> MinigameProof.verify("MATH_SHOP", List.of("27", "17")));
        assertThrows(IllegalArgumentException.class, () -> MinigameProof.verify("RESULT_HUNTER", List.of("63", "55", "0", "0", "0")));
        assertThrows(IllegalArgumentException.class, () -> MinigameProof.verify("PROBABILITY_LAB", List.of("1/2", "1", "2")));
        assertThrows(IllegalArgumentException.class, () -> MinigameProof.verify("PROBABILITY_LAB", List.of("1/2", "1", "2", "3", "4", "5", "6", "1", "2", "3", "7", "5/10")));
        assertThrows(IllegalArgumentException.class, () -> MinigameProof.verify("PROBABILITY_LAB", List.of("1/2", "1", "2", "3", "4", "5", "6", "1", "2", "3", "4", "4/10")));
        assertThrows(IllegalArgumentException.class, () -> MinigameProof.verify("UNKNOWN", List.of()));
    }
}
