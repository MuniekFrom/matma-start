package pl.matematykapodstawowka.minigame;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MinigameProofTest {
    private static final List<String> BANK_GAMES = List.of(
            "RESULT_HUNTER", "MATH_SHOP", "NUMBER_RUNNER", "FRACTION_FACTORY",
            "ERROR_DETECTIVE", "GEOMETRY_MASTER", "PROPORTION_DUEL", "ROMAN_CIPHER", "ESCAPE_ROOM");

    @Test
    void acceptsSolutionsForEveryDrawnGame() {
        for (String game : BANK_GAMES) {
            var draw = MinigameQuestionBank.draw(game, Set.of());
            assertDoesNotThrow(() -> MinigameProof.verify(game, proof(game, draw)), game);
        }
        assertDoesNotThrow(() -> MinigameProof.verify("PLACE_VALUE_BUILDER", List.of("10", "10")));
        assertDoesNotThrow(() -> MinigameProof.verify("PROBABILITY_LAB", probabilityProof()));
    }

    @Test
    void rejectsWrongMissingDuplicatedAndForeignAnswers() {
        for (String game : BANK_GAMES) {
            var draw = MinigameQuestionBank.draw(game, Set.of());
            var correct = proof(game, draw);
            assertThrows(IllegalArgumentException.class, () -> MinigameProof.verify(game, null), game);
            assertThrows(IllegalArgumentException.class,
                    () -> MinigameProof.verify(game, correct.subList(0, correct.size() - 1)), game);
            var duplicate = new ArrayList<>(correct);
            duplicate.set(duplicate.size() - 1, duplicate.get(duplicate.size() - 2));
            assertThrows(IllegalArgumentException.class, () -> MinigameProof.verify(game, duplicate), game);
            var wrong = new ArrayList<>(correct);
            int firstQuestion = game.equals("GEOMETRY_MASTER") ? 1 : 0;
            wrong.set(firstQuestion, draw.get(0).id() + "|na pewno zła odpowiedź");
            if (game.equals("RESULT_HUNTER")) wrong.set(1, draw.get(1).id() + "|też zła odpowiedź");
            assertThrows(IllegalArgumentException.class, () -> MinigameProof.verify(game, wrong), game);
        }
        var shop = proof("MATH_SHOP", MinigameQuestionBank.draw("MATH_SHOP", Set.of()));
        shop.set(0, "R-R0|14");
        assertThrows(IllegalArgumentException.class, () -> MinigameProof.verify("MATH_SHOP", shop));
        assertThrows(IllegalArgumentException.class, () -> MinigameProof.verify("UNKNOWN", List.of()));
        assertThrows(IllegalArgumentException.class, () -> MinigameProof.verify("PROBABILITY_LAB", List.of("1/2", "1")));
        var probabilityWrong = probabilityProof();
        probabilityWrong.set(0, probabilityWrong.get(0).split("\\|")[0] + "|zła szansa");
        assertThrows(IllegalArgumentException.class, () -> MinigameProof.verify("PROBABILITY_LAB", probabilityWrong));
    }

    private static List<String> probabilityProof() {
        var round = MinigameQuestionBank.draw("PROBABILITY_LAB", Set.of()).get(0);
        var result = new ArrayList<String>();
        result.add(round.id() + "|" + round.answer());
        int hits = 0;
        for (int roll = 1; roll <= 10; roll++) {
            int value = (roll - 1) % 6 + 1;
            result.add(String.valueOf(value));
            if (Set.of(round.visual().split(",")).contains(String.valueOf(value))) hits++;
        }
        result.add(hits + "/10");
        return result;
    }
    private static List<String> proof(String game, List<MinigameQuestionBank.Round> draw) {
        List<String> result = new ArrayList<>();
        if (game.equals("GEOMETRY_MASTER")) result.add("0,0|3,0|3,2|0,2");
        for (var round : draw) result.add(round.id() + "|" + round.answer());
        return result;
    }
}
