package pl.matematykapodstawowka.minigame;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MinigameQuestionBankTest {
    private static final List<String> GAMES = List.of(
            "RESULT_HUNTER", "MATH_SHOP", "NUMBER_RUNNER", "FRACTION_FACTORY",
            "ERROR_DETECTIVE", "GEOMETRY_MASTER", "PROPORTION_DUEL", "ROMAN_CIPHER", "PROBABILITY_LAB", "ESCAPE_ROOM");

    @Test
    void everyGameHasFortyDistinctQuestionsAndCorrectChoice() {
        for (String game : GAMES) {
            List<MinigameQuestionBank.Round> all = MinigameQuestionBank.all(game);
            assertEquals(40, all.size(), game);
            assertEquals(40, all.stream().map(MinigameQuestionBank.Round::id).distinct().count(), game);
            assertEquals(40, all.stream().map(MinigameQuestionBank.Round::question).distinct().count(), game);
            for (var round : all) {
                assertFalse(round.question().isBlank(), round.id());
                assertFalse(round.answer().isBlank(), round.id());
                if (!round.options().isEmpty()) {
                    assertTrue(round.options().contains(round.answer()), round.id());
                    assertEquals(round.options().size(), round.options().stream().distinct().count(), round.id());
                }
            }
        }
    }

    @Test
    void newSessionAvoidsAllQuestionsFromPreviousSession() {
        for (String game : GAMES) {
            var first = MinigameQuestionBank.draw(game, Set.of());
            assertEquals(MinigameQuestionBank.roundCount(game), first.size(), game);
            Set<String> previous = new HashSet<>();
            first.forEach(round -> previous.add(round.id()));
            var second = MinigameQuestionBank.draw(game, previous);
            assertEquals(first.size(), second.size(), game);
            assertTrue(second.stream().noneMatch(round -> previous.contains(round.id())), game);
            assertEquals(second.size(), second.stream().map(MinigameQuestionBank.Round::id).distinct().count(), game);
        }
    }

    @Test
    void arithmeticAndMoneyAnswersFollowTheQuestions() {
        Pattern expression = Pattern.compile("(\\d+) ([+−·:]) (\\d+) = \\?");
        for (String game : List.of("RESULT_HUNTER", "NUMBER_RUNNER")) {
            for (var round : MinigameQuestionBank.all(game)) {
                Matcher match = expression.matcher(round.question());
                assertTrue(match.matches(), round.id());
                int a = Integer.parseInt(match.group(1));
                int b = Integer.parseInt(match.group(3));
                int result = switch (match.group(2)) {
                    case "+" -> a + b;
                    case "−" -> a - b;
                    case "·" -> a * b;
                    default -> a / b;
                };
                assertEquals(String.valueOf(result), round.answer(), round.id());
            }
        }
        Pattern exact = Pattern.compile(".* za (\\d+) zł\\. Ułóż dokładną kwotę\\.");
        Pattern change = Pattern.compile("Płacisz (\\d+) zł za zakup wart (\\d+) zł\\. Ułóż należną resztę\\.");
        for (var round : MinigameQuestionBank.all("MATH_SHOP")) {
            Matcher match = (round.kind().equals("EXACT") ? exact : change).matcher(round.question());
            assertTrue(match.matches(), round.id());
            int expected = round.kind().equals("EXACT")
                    ? Integer.parseInt(match.group(1))
                    : Integer.parseInt(match.group(1)) - Integer.parseInt(match.group(2));
            assertEquals(String.valueOf(expected), round.answer(), round.id());
            assertTrue(expected > 0, round.id());
        }
    }

    @Test
    void probabilityAnswersMatchWinningOutcomes() {
        String[] chances = {"", "1/6", "1/3", "1/2", "2/3", "5/6"};
        for (var round : MinigameQuestionBank.all("PROBABILITY_LAB")) {
            String[] outcomes = round.visual().split(",");
            assertEquals(chances[outcomes.length], round.answer(), round.id());
            for (String outcome : outcomes) assertTrue(round.question().contains(outcome), round.id());
        }
    }

    @Test
    void geometryProportionsAndEscapeAnswersMatchTheQuestions() {
        for (var round : MinigameQuestionBank.all("GEOMETRY_MASTER")) {
            List<Integer> data = numbers(round.question());
            int value = switch (round.kind()) {
                case "RECT_AREA" -> data.get(0) * data.get(1);
                case "RECT_PERIMETER" -> 2 * (data.get(0) + data.get(1));
                case "SQUARE_AREA" -> data.get(0) * data.get(0);
                case "TRIANGLE_AREA" -> data.get(0) * data.get(1) / 2;
                default -> throw new AssertionError(round.kind());
            };
            assertEquals(value + (round.kind().equals("RECT_PERIMETER") ? " cm" : " cm²"), round.answer(), round.id());
        }
        for (var round : MinigameQuestionBank.all("PROPORTION_DUEL")) {
            List<Integer> data = numbers(round.question());
            assertEquals(3, data.size(), round.id());
            assertEquals(0, data.get(1) % data.get(0), round.id());
            int value = data.get(1) / data.get(0) * data.get(2);
            String unit = switch (round.kind()) {
                case "RECIPE" -> " g";
                case "MAP", "SPEED" -> " km";
                case "PRICE" -> " zł";
                default -> throw new AssertionError(round.kind());
            };
            assertEquals(value + unit, round.answer(), round.id());
        }
        for (var round : MinigameQuestionBank.all("ESCAPE_ROOM")) {
            List<Integer> data = numbers(round.question());
            assertEquals(2, data.size(), round.id());
            int value = switch (round.kind()) {
                case "ADD" -> data.get(0) + data.get(1);
                case "SUB" -> data.get(0) - data.get(1);
                case "MUL" -> data.get(0) * data.get(1);
                case "DIV" -> data.get(0) / data.get(1);
                default -> throw new AssertionError(round.kind());
            };
            assertEquals(String.valueOf(value), round.answer(), round.id());
        }
    }

    @Test
    void romanAnswersRepresentTheStatedNumbers() {
        for (var round : MinigameQuestionBank.all("ROMAN_CIPHER")) {
            if (round.kind().equals("READ")) {
                String roman = round.question().replace("Co oznacza ", "").replace("?", "");
                assertEquals(parseRoman(roman), Integer.parseInt(round.answer()), round.id());
            } else {
                int number = numbers(round.question()).get(0);
                assertEquals(number, parseRoman(round.answer()), round.id());
            }
        }
    }

    private static List<Integer> numbers(String value) {
        Matcher matcher = Pattern.compile("\\d+").matcher(value);
        java.util.ArrayList<Integer> result = new java.util.ArrayList<>();
        while (matcher.find()) result.add(Integer.parseInt(matcher.group()));
        return result;
    }

    private static int parseRoman(String roman) {
        String symbols = "IVXLCDM";
        int[] values = {1, 5, 10, 50, 100, 500, 1000};
        int total = 0;
        for (int i = 0; i < roman.length(); i++) {
            int current = values[symbols.indexOf(roman.charAt(i))];
            int next = i + 1 < roman.length() ? values[symbols.indexOf(roman.charAt(i + 1))] : 0;
            total += current < next ? -current : current;
        }
        return total;
    }
    @Test
    void fractionComparisonsUseTheMathematicalOrder() {
        Pattern pattern = Pattern.compile("Porównaj (\\d+)/(\\d+) i (\\d+)/(\\d+)\\..*");
        for (var round : MinigameQuestionBank.all("FRACTION_FACTORY")) {
            if (!round.kind().equals("COMPARE")) continue;
            Matcher match = pattern.matcher(round.question());
            assertTrue(match.matches(), round.id());
            int left = Integer.parseInt(match.group(1)) * Integer.parseInt(match.group(4));
            int right = Integer.parseInt(match.group(3)) * Integer.parseInt(match.group(2));
            assertEquals(left == right ? "=" : left < right ? "<" : ">", round.answer(), round.id());
        }
    }
}
