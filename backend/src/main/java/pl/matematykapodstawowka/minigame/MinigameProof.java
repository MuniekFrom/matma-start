package pl.matematykapodstawowka.minigame;

import java.util.List;
import java.util.Map;

/** Checks completed stages before they can count toward the minigame medals. */
final class MinigameProof {
    private static final Map<String, List<String>> ANSWERS = Map.ofEntries(
            Map.entry("PLACE_VALUE_BUILDER", List.of("10", "10")),
            Map.entry("MATH_SHOP", List.of("27", "16")),
            Map.entry("NUMBER_RUNNER", List.of("20", "26", "42", "8")),
            Map.entry("FRACTION_FACTORY", List.of("3/4", "2/3", "=")),
            Map.entry("ERROR_DETECTIVE", List.of("2", "3", "2")),
            Map.entry("GEOMETRY_MASTER", List.of("0,0|3,0|3,2|0,2", "24 cm²", "20 cm", "16 cm²")),
            Map.entry("PROPORTION_DUEL", List.of("450 g", "12 km", "18 zł")),
            Map.entry("ROMAN_CIPHER", List.of("44", "XIX", "90", "XLVIII")),
            Map.entry("ESCAPE_ROOM", List.of("8", "42", "12"))
    );
    private static final List<String> HUNTER_ANSWERS = List.of("63", "55", "56", "8", "200");

    private MinigameProof() {}

    static void verify(String gameId, List<String> answers) {
        if ("RESULT_HUNTER".equals(gameId)) {
            if (answers == null || answers.size() != HUNTER_ANSWERS.size()) throw invalid();
            int correct = 0;
            for (int i = 0; i < answers.size(); i++) {
                if (HUNTER_ANSWERS.get(i).equals(answers.get(i))) correct++;
            }
            if (correct < 4) throw invalid();
            return;
        }
        if ("PROBABILITY_LAB".equals(gameId)) {
            verifyProbability(answers);
            return;
        }
        List<String> expected = ANSWERS.get(gameId);
        if (expected == null) throw new IllegalArgumentException("Nieznana minigra.");
        if (!expected.equals(answers)) throw invalid();
    }

    private static void verifyProbability(List<String> answers) {
        if (answers == null || answers.size() != 12 || !"1/2".equals(answers.get(0))) throw invalid();
        int even = 0;
        for (int i = 1; i <= 10; i++) {
            int roll;
            try {
                roll = Integer.parseInt(answers.get(i));
            } catch (NumberFormatException | NullPointerException ex) {
                throw invalid();
            }
            if (roll < 1 || roll > 6) throw invalid();
            if (roll % 2 == 0) even++;
        }
        if (!(even + "/10").equals(answers.get(11))) throw invalid();
    }

    private static IllegalArgumentException invalid() {
        return new IllegalArgumentException("Ukończ poprawnie wszystkie etapy minigry.");
    }
}
