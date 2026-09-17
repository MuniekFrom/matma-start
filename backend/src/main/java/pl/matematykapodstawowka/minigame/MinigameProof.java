package pl.matematykapodstawowka.minigame;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Checks completed stages before they can count toward the minigame medals. */
final class MinigameProof {
    private static final String GEOMETRY_SHAPE = "0,0|3,0|3,2|0,2";
    private static final Set<String> BANK_GAMES = Set.of(
            "RESULT_HUNTER", "MATH_SHOP", "NUMBER_RUNNER", "FRACTION_FACTORY",
            "ERROR_DETECTIVE", "GEOMETRY_MASTER", "PROPORTION_DUEL", "ROMAN_CIPHER", "ESCAPE_ROOM");

    private MinigameProof() {}

    static void verify(String gameId, List<String> answers) {
        if ("PLACE_VALUE_BUILDER".equals(gameId)) {
            if (!List.of("10", "10").equals(answers)) throw invalid();
            return;
        }
        if ("PROBABILITY_LAB".equals(gameId)) {
            verifyProbability(answers);
            return;
        }
        if (!BANK_GAMES.contains(gameId)) throw new IllegalArgumentException("Nieznana minigra.");
        if (answers == null) throw invalid();
        int start = 0;
        if ("GEOMETRY_MASTER".equals(gameId)) {
            if (answers.isEmpty() || !GEOMETRY_SHAPE.equals(answers.get(0))) throw invalid();
            start = 1;
        }
        if (answers.size() - start != MinigameQuestionBank.roundCount(gameId)) throw invalid();
        Set<String> seen = new HashSet<>();
        int correct = 0;
        for (int i = start; i < answers.size(); i++) {
            String value = answers.get(i);
            if (value == null) throw invalid();
            int separator = value.indexOf('|');
            if (separator < 1 || separator == value.length() - 1) throw invalid();
            String roundId = value.substring(0, separator);
            String response = value.substring(separator + 1);
            if (!seen.add(roundId)) throw invalid();
            MinigameQuestionBank.Round round = MinigameQuestionBank.find(gameId, roundId);
            if (round.answer().equals(response)) correct++;
        }
        int required = "RESULT_HUNTER".equals(gameId) ? 4 : MinigameQuestionBank.roundCount(gameId);
        if (correct < required) throw invalid();
    }

    private static void verifyProbability(List<String> answers) {
        if (answers == null || answers.size() != 12) throw invalid();
        String first = answers.get(0);
        if (first == null || !first.contains("|")) throw invalid();
        int separator = first.indexOf('|');
        MinigameQuestionBank.Round round = MinigameQuestionBank.find("PROBABILITY_LAB", first.substring(0, separator));
        if (!round.answer().equals(first.substring(separator + 1))) throw invalid();
        Set<String> winning = Set.of(round.visual().split(","));
        int hits = 0;
        for (int i = 1; i <= 10; i++) {
            int roll;
            try {
                roll = Integer.parseInt(answers.get(i));
            } catch (NumberFormatException | NullPointerException ex) {
                throw invalid();
            }
            if (roll < 1 || roll > 6) throw invalid();
            if (winning.contains(String.valueOf(roll))) hits++;
        }
        if (!(hits + "/10").equals(answers.get(11))) throw invalid();
    }
    private static IllegalArgumentException invalid() {
        return new IllegalArgumentException("Ukończ poprawnie wszystkie etapy minigry.");
    }
}
