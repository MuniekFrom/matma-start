package pl.matematykapodstawowka.mathhelp;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class MathProblemSolver {
    private final MoneyCollectionWordSolver moneyCollectionWordSolver = new MoneyCollectionWordSolver();
    private final CollectionChallengeSolver collectionChallengeSolver = new CollectionChallengeSolver();
    private final ExtendedCurriculumProblemSolver extendedCurriculumProblemSolver = new ExtendedCurriculumProblemSolver();
    private final AdvancedGeometryReasoningSolver advancedGeometryReasoningSolver = new AdvancedGeometryReasoningSolver();
    private final AdvancedNumberConceptSolver advancedNumberConceptSolver = new AdvancedNumberConceptSolver();
    private final MultiStepStoryProblemSolver multiStepStoryProblemSolver = new MultiStepStoryProblemSolver();
    private final AppliedNarrativeProblemSolver appliedNarrativeProblemSolver = new AppliedNarrativeProblemSolver();
    private final AdvancedMeasurementWordSolver advancedMeasurementWordSolver = new AdvancedMeasurementWordSolver();
    private final AdvancedGeometryStatisticsSolver advancedGeometryStatisticsSolver = new AdvancedGeometryStatisticsSolver();
    private final CurriculumRuleSolver curriculumRuleSolver = new CurriculumRuleSolver();
    private final AdvancedNumberRuleSolver advancedNumberRuleSolver = new AdvancedNumberRuleSolver();
    private final AdvancedAppliedRuleSolver advancedAppliedRuleSolver = new AdvancedAppliedRuleSolver();
    private final AdvancedAlgebraRuleSolver advancedAlgebraRuleSolver = new AdvancedAlgebraRuleSolver();
    private final PolynomialExpressionSolver polynomialExpressionSolver = new PolynomialExpressionSolver();
    private final LinearAlgebraRuleSolver linearAlgebraRuleSolver = new LinearAlgebraRuleSolver();
    private final ElementaryWordProblemSolver elementaryWordProblemSolver = new ElementaryWordProblemSolver();
    private final RichNarrativeProblemSolver richNarrativeProblemSolver = new RichNarrativeProblemSolver();
    private static final String NUMBER = "-?\\d+(?:[.,]\\d+)?";
    private static final Pattern PERCENT_OF = Pattern.compile("(" + NUMBER + ")\\s*(?:%|procent(?:a|ów)?)\\s*(?:z(?:\\s+liczby|\\s+kwoty)?\\s+)(" + NUMBER + ")");
    private static final Pattern DISCOUNT = Pattern.compile("(?:cena|koszt|kwota)\\D*(" + NUMBER + ").*?(?:obniż|rabat|przecen).*?(" + NUMBER + ")\\s*%");
    private static final Pattern COST_VARIABLE = Pattern.compile("kosztuje\\s+([a-z])(?:\\s+złotych)?");
    private static final Pattern DISCOUNT_PERCENT = Pattern.compile("(?:zniżk|rabat|obniż)[^\\d%]{0,24}(" + NUMBER + ")\\s*%");
    private static final Pattern OPTION_XY = Pattern.compile("([a-d])\\)\\s*(" + NUMBER + ")\\s*\\*?\\s*x\\s*\\+\\s*(" + NUMBER + ")\\s*\\*?\\s*y");
    private static final Pattern CONTAINER_COUNT = Pattern.compile("(?:do|w)\\s+(\\d+)\\s+(?:pustych\\s+)?(?:kosz\\p{L}*|pudeł\\p{L}*|skrzyn\\p{L}*|pojemnik\\p{L}*)");
    private static final Pattern TOTAL_ITEMS = Pattern.compile("(?:łącznie|razem)\\s+(" + NUMBER + ")\\s+(?:sztuk|owoc\\p{L}*|przedmiot\\p{L}*)");
    private static final Pattern GREATER_GROUP = Pattern.compile("liczba\\s+([\\p{L}-]+)\\s+jest\\s+o\\s+(" + NUMBER + ")\\s+większa\\s+od\\s+liczby\\s+([\\p{L}-]+)");
    private static final Pattern QUESTION_GROUP = Pattern.compile("ile\\s+(?:sztuk\\s+)?([\\p{L}-]+)\\s+jest\\s+(?:łącznie|razem)");
    private static final Pattern OPTION_NUMBER = Pattern.compile("([a-d])\\)\\s*(" + NUMBER + ")");
    private static final Pattern FRACTION_OF = Pattern.compile("(\\d+)\\s*/\\s*(\\d+)\\s+(?:z|liczby)\\s+(" + NUMBER + ")");
    private static final Pattern FRACTION_OPERATION = Pattern.compile("(?<!\\d)(\\d+)\\s*/\\s*(\\d+)\\s*([+\\-*:/])\\s*(\\d+)\\s*/\\s*(\\d+)");
    private static final Pattern FRACTION = Pattern.compile("(?<!\\d)(\\d+)\\s*/\\s*(\\d+)(?!\\s*[+\\-*:/])");
    private static final Pattern POWER = Pattern.compile("(?<!\\d)(\\d+)\\s*(?:\\^|do potęgi)\\s*(\\d+)");
    private static final Pattern ROOT = Pattern.compile("pierwiast(?:ek|ka)\\s+(?:kwadratow(?:y|ego)|z)\\s*(?:z\\s*)?(\\d+)");
    private static final Pattern EQUATION_ADD = Pattern.compile("x\\s*([+-])\\s*(" + NUMBER + ")\\s*=\\s*(" + NUMBER + ")");
    private static final Pattern EQUATION_MULTIPLY = Pattern.compile("(" + NUMBER + ")\\s*(?:\\*\\s*)?x\\s*=\\s*(" + NUMBER + ")");
    private static final Pattern WORD_OPERATION = Pattern.compile("(" + NUMBER + ")\\s*(plus|dodać|minus|odjąć|razy|pomnożyć przez|podzielić przez)\\s*(" + NUMBER + ")");
    private static final Pattern NAMED_OPERATION = Pattern.compile("(suma|różnica|iloczyn|iloraz)(?:\\s+liczb)?\\s+(" + NUMBER + ")\\s+(?:i|oraz)\\s+(" + NUMBER + ")");
    private static final Pattern ARITHMETIC = Pattern.compile("(?<![\\d.])(" + NUMBER + ")\\s*([+\\-*:/])\\s*(" + NUMBER + ")(?![\\d.])");
    private static final Pattern COMPOUND_EXPRESSION = Pattern.compile("[()\\d.,+\\-*/:\\s]{3,}");
    private static final Pattern ANY_NUMBER = Pattern.compile(NUMBER);

    public MathHelpSolution solve(String question) {
        MathHelpSolution scopeRejection = MathHelpScopeGuard.rejectIfOutOfScope(question);
        if (scopeRejection != null) return scopeRejection;
        String normalized = normalize(question);
        MathHelpSolution narrative = richNarrativeProblemSolver.solvePriority(question);
        if (narrative != null) return narrative;
        MathHelpSolution moneyCollectionSolution = moneyCollectionWordSolver.solve(question);
        if (moneyCollectionSolution != null) return moneyCollectionSolution;
        MathHelpSolution collectionChallengeSolution = collectionChallengeSolver.solve(question);
        if (collectionChallengeSolution != null) return collectionChallengeSolution;
        MathHelpSolution extendedCurriculumSolution = extendedCurriculumProblemSolver.solve(question);
        if (extendedCurriculumSolution != null) return extendedCurriculumSolution;
        if (normalized.contains("skala") || normalized.contains("skali")) {
            MathHelpSolution scaleSolution = advancedAppliedRuleSolver.solve(question);
            if (scaleSolution != null) return scaleSolution;
        }
        MathHelpSolution advancedGeometrySolution = advancedGeometryReasoningSolver.solve(question);
        if (advancedGeometrySolution != null) return advancedGeometrySolution;
        MathHelpSolution advancedNumberConceptSolution = advancedNumberConceptSolver.solve(question);
        if (advancedNumberConceptSolution != null) return advancedNumberConceptSolution;
        MathHelpSolution multiStepStorySolution = multiStepStoryProblemSolver.solve(question);
        if (multiStepStorySolution != null) return multiStepStorySolution;
        MathHelpSolution appliedNarrativeSolution = appliedNarrativeProblemSolver.solve(question);
        if (appliedNarrativeSolution != null) return appliedNarrativeSolution;
        MathHelpSolution advancedMeasurementSolution = advancedMeasurementWordSolver.solve(question);
        if (advancedMeasurementSolution != null) return advancedMeasurementSolution;
        MathHelpSolution advancedGeometryStatisticsSolution = advancedGeometryStatisticsSolver.solve(question);
        if (advancedGeometryStatisticsSolution != null) return advancedGeometryStatisticsSolution;
        MathHelpSolution curriculumSolution = curriculumRuleSolver.solve(question);
        if (curriculumSolution != null) return curriculumSolution;
        MathHelpSolution advancedNumberSolution = advancedNumberRuleSolver.solve(question);
        if (advancedNumberSolution != null) return advancedNumberSolution;
        MathHelpSolution advancedAppliedSolution = advancedAppliedRuleSolver.solve(question);
        if (advancedAppliedSolution != null) return advancedAppliedSolution;
        MathHelpSolution advancedAlgebraSolution = advancedAlgebraRuleSolver.solve(question);
        if (advancedAlgebraSolution != null) return advancedAlgebraSolution;
        MathHelpSolution polynomialSolution = polynomialExpressionSolver.solve(question);
        if (polynomialSolution != null) return polynomialSolution;
        MathHelpSolution linearAlgebraSolution = linearAlgebraRuleSolver.solve(question);
        if (linearAlgebraSolution != null) return linearAlgebraSolution;
        MathHelpSolution elementaryWordSolution = elementaryWordProblemSolver.solve(question);
        if (elementaryWordSolution != null) return elementaryWordSolution;
        Matcher matcher;

        MathHelpSolution groupedContainers = equalContainerGroupsProblem(normalized);
        if (groupedContainers != null) return groupedContainers;
        MathHelpSolution algebraicDiscount = algebraicDiscountChoice(normalized);
        if (algebraicDiscount != null) return algebraicDiscount;

        matcher = PERCENT_OF.matcher(normalized);
        if (matcher.find()) return percentage(matcher.group(1), matcher.group(2));
        matcher = DISCOUNT.matcher(normalized);
        if (matcher.find()) return discount(matcher.group(1), matcher.group(2));
        matcher = FRACTION_OF.matcher(normalized);
        if (matcher.find()) return fractionOfNumber(matcher.group(1), matcher.group(2), matcher.group(3));
        matcher = FRACTION_OPERATION.matcher(normalized);
        if (matcher.find()) return fractionOperation(matcher);
        matcher = EQUATION_ADD.matcher(normalized);
        if (matcher.find()) return equationAdd(matcher.group(1), matcher.group(2), matcher.group(3));
        matcher = EQUATION_MULTIPLY.matcher(normalized);
        if (matcher.find()) return equationMultiply(matcher.group(1), matcher.group(2));
        matcher = POWER.matcher(normalized);
        if (matcher.find()) return power(matcher.group(1), matcher.group(2));
        matcher = ROOT.matcher(normalized);
        if (matcher.find()) return root(matcher.group(1));
        if (normalized.contains("średni")) {
            List<BigDecimal> numbers = numbers(normalized);
            if (numbers.size() >= 2) return average(numbers);
        }
        if (normalized.contains("prostokąt")) {
            MathHelpSolution geometry = rectangle(normalized);
            if (geometry != null) return geometry;
        }
        if (normalized.contains("kwadrat")) {
            MathHelpSolution geometry = square(normalized);
            if (geometry != null) return geometry;
        }
        MathHelpSolution compound = compoundArithmetic(normalized);
        if (compound != null) return compound;
        matcher = WORD_OPERATION.matcher(normalized);
        if (matcher.find()) return arithmetic(matcher.group(1), wordOperator(matcher.group(2)), matcher.group(3), "Działanie zapisane słowami");
        matcher = NAMED_OPERATION.matcher(normalized);
        if (matcher.find()) return arithmetic(matcher.group(2), namedOperator(matcher.group(1)), matcher.group(3), "Działanie zapisane słowami");

        matcher = ARITHMETIC.matcher(normalized);
        if (matcher.find()) return arithmetic(matcher.group(1), matcher.group(2), matcher.group(3), "Działania na liczbach");
        MathHelpSolution richNarrativeSolution = richNarrativeProblemSolver.solve(question);
        if (richNarrativeSolution != null) return richNarrativeSolution;
        matcher = FRACTION.matcher(normalized);
        if (matcher.find()) return simplifyFraction(matcher.group(1), matcher.group(2));
        return unsupported();
    }

    private MathHelpSolution percentage(String percentText, String numberText) {
        BigDecimal percent = decimal(percentText), number = decimal(numberText);
        BigDecimal factor = percent.divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP);
        BigDecimal result = factor.multiply(number);
        return solution("PROCENTY", "Procent z liczby", List.of(
                "Zapisuję " + format(percent) + "% jako ułamek dziesiętny: " + format(percent) + " ÷ 100 = " + format(factor) + ".",
                "Mnożę ułamek przez liczbę: " + format(factor) + " · " + format(number) + ".",
                "Otrzymuję " + format(result) + "."
        ), result, "Ile to " + format(percent.add(BigDecimal.valueOf(5))) + "% z liczby " + format(number.add(BigDecimal.TEN)) + "?");
    }

    private MathHelpSolution equalContainerGroupsProblem(String text) {
        Matcher containerMatcher = CONTAINER_COUNT.matcher(text);
        Matcher totalMatcher = TOTAL_ITEMS.matcher(text);
        Matcher relationMatcher = GREATER_GROUP.matcher(text);
        Matcher questionMatcher = QUESTION_GROUP.matcher(text);
        if (!containerMatcher.find() || !totalMatcher.find() || !relationMatcher.find() || !questionMatcher.find()) return null;
        if (!containsAny(text, "w każdym", "w każdej") || !containsAny(text, "taka sama", "tyle samo")) return null;

        BigDecimal containers = decimal(containerMatcher.group(1));
        BigDecimal total = decimal(totalMatcher.group(1));
        String greaterName = relationMatcher.group(1);
        BigDecimal difference = decimal(relationMatcher.group(2));
        String smallerName = relationMatcher.group(3);
        String requestedName = questionMatcher.group(1);
        if (containers.signum() <= 0 || total.signum() < 0 || difference.signum() < 0) return null;

        BigDecimal perContainer = total.divide(containers, 10, RoundingMode.HALF_UP);
        if (perContainer.compareTo(difference) < 0) return unsupported("Warunki liczbowe w tym zadaniu są ze sobą sprzeczne.");
        BigDecimal greaterPerContainer = perContainer.add(difference).divide(BigDecimal.valueOf(2), 10, RoundingMode.HALF_UP);
        BigDecimal smallerPerContainer = perContainer.subtract(difference).divide(BigDecimal.valueOf(2), 10, RoundingMode.HALF_UP);

        BigDecimal requestedPerContainer;
        if (requestedName.equals(greaterName)) requestedPerContainer = greaterPerContainer;
        else if (requestedName.equals(smallerName)) requestedPerContainer = smallerPerContainer;
        else return null;
        BigDecimal requestedTotal = requestedPerContainer.multiply(containers);

        String optionLabel = null;
        Matcher optionMatcher = OPTION_NUMBER.matcher(text);
        while (optionMatcher.find()) {
            if (decimal(optionMatcher.group(2)).compareTo(requestedTotal) == 0) {
                optionLabel = optionMatcher.group(1).toUpperCase(Locale.ROOT);
                break;
            }
        }

        List<String> steps = new ArrayList<>();
        steps.add("Najpierw obliczam liczbę owoców w jednym koszu: "
                + formatPolish(total) + " ÷ " + formatPolish(containers) + " = " + formatPolish(perContainer) + ".");
        steps.add("Oznaczam liczbę " + smallerName + " w jednym koszu przez p. Wtedy " + greaterName
                + " jest p + " + formatPolish(difference) + ".");
        steps.add("Układam równanie dla jednego kosza: p + (p + " + formatPolish(difference) + ") = "
                + formatPolish(perContainer) + ", więc 2p = "
                + formatPolish(perContainer.subtract(difference)) + " i p = " + formatPolish(smallerPerContainer) + ".");
        steps.add("W jednym koszu jest " + formatPolish(greaterPerContainer) + " " + greaterName + " oraz "
                + formatPolish(smallerPerContainer) + " " + smallerName + ".");
        steps.add("Szukana liczba we wszystkich koszach: " + formatPolish(requestedPerContainer) + " · "
                + formatPolish(containers) + " = " + formatPolish(requestedTotal) + ".");
        if (optionLabel != null) steps.add("Wśród podanych możliwości jest to odpowiedź " + optionLabel + ".");

        String answer = (optionLabel == null ? "" : optionLabel + ") ") + formatPolish(requestedTotal);
        return new MathHelpSolution(
                "ZADANIA TEKSTOWE I RÓWNANIA",
                "Równe grupy i różnica liczebności",
                steps,
                answer,
                "Do 8 pudełek włożono razem 240 piłek. W każdym pudełku jest tyle samo piłek, a czerwonych jest o 4 więcej niż niebieskich. Ile jest wszystkich czerwonych piłek?",
                true
        );
    }

    private MathHelpSolution algebraicDiscountChoice(String text) {
        if (!text.contains("x") || !text.contains("y") || !containsAny(text, "zniżk", "rabat", "obniż")) return null;

        List<String> variables = new ArrayList<>();
        Matcher variableMatcher = COST_VARIABLE.matcher(text);
        while (variableMatcher.find()) variables.add(variableMatcher.group(1));

        List<BigDecimal> discounts = new ArrayList<>();
        Matcher discountMatcher = DISCOUNT_PERCENT.matcher(text);
        while (discountMatcher.find()) discounts.add(decimal(discountMatcher.group(1)));

        if (variables.size() < 2 || discounts.size() < 2) return null;
        String firstVariable = variables.get(0);
        String secondVariable = variables.get(1);
        BigDecimal firstDiscount = discounts.get(0);
        BigDecimal secondDiscount = discounts.get(1);
        BigDecimal firstFactor = BigDecimal.ONE.subtract(firstDiscount.divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP));
        BigDecimal secondFactor = BigDecimal.ONE.subtract(secondDiscount.divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP));

        String expression = formatPolish(firstFactor) + firstVariable + " + " + formatPolish(secondFactor) + secondVariable;
        String optionLabel = null;
        if ("x".equals(firstVariable) && "y".equals(secondVariable)) {
            Matcher optionMatcher = OPTION_XY.matcher(text);
            while (optionMatcher.find()) {
                if (decimal(optionMatcher.group(2)).compareTo(firstFactor) == 0
                        && decimal(optionMatcher.group(3)).compareTo(secondFactor) == 0) {
                    optionLabel = optionMatcher.group(1).toUpperCase(Locale.ROOT);
                    break;
                }
            }
        }

        List<String> steps = new ArrayList<>();
        steps.add("Zniżka " + formatPolish(firstDiscount) + "% oznacza, że płaci się 100% − "
                + formatPolish(firstDiscount) + "% = " + formatPolish(BigDecimal.valueOf(100).subtract(firstDiscount))
                + "% ceny, czyli " + formatPolish(firstFactor) + firstVariable + ".");
        steps.add("Zniżka " + formatPolish(secondDiscount) + "% oznacza, że płaci się 100% − "
                + formatPolish(secondDiscount) + "% = " + formatPolish(BigDecimal.valueOf(100).subtract(secondDiscount))
                + "% ceny, czyli " + formatPolish(secondFactor) + secondVariable + ".");
        steps.add("Dodaję obie zapłacone kwoty: " + expression + ".");
        if (optionLabel != null) steps.add("Porównuję otrzymane wyrażenie z odpowiedziami. Pasuje odpowiedź " + optionLabel + ".");

        String answer = optionLabel == null ? expression : optionLabel + ") " + expression;
        return new MathHelpSolution(
                "PROCENTY I WYRAŻENIA",
                "Zniżki zapisane za pomocą wyrażenia algebraicznego",
                steps,
                answer,
                "Produkt kosztuje a zł, a drugi b zł. Pierwszy kupiono ze zniżką 25%, a drugi ze zniżką 10%. Zapisz łączny koszt.",
                true
        );
    }

    private MathHelpSolution discount(String priceText, String percentText) {
        BigDecimal price = decimal(priceText), percent = decimal(percentText);
        BigDecimal discount = price.multiply(percent).divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP);
        BigDecimal result = price.subtract(discount);
        return solution("PROCENTY", "Cena po obniżce", List.of(
                "Obliczam wartość rabatu: " + format(price) + " · " + format(percent) + "% = " + format(discount) + ".",
                "Odejmuję rabat od ceny początkowej: " + format(price) + " − " + format(discount) + ".",
                "Cena po obniżce wynosi " + format(result) + "."
        ), result, "Cena wynosi " + format(price.add(BigDecimal.valueOf(20))) + " zł. Obniżono ją o " + format(percent) + "%. Ile kosztuje po obniżce?");
    }

    private MathHelpSolution fractionOfNumber(String numeratorText, String denominatorText, String numberText) {
        BigDecimal number = decimal(numberText);
        BigDecimal numerator = decimal(numeratorText), denominator = decimal(denominatorText);
        if (denominator.signum() == 0) return unsupported();
        BigDecimal onePart = number.divide(denominator, 10, RoundingMode.HALF_UP);
        BigDecimal result = onePart.multiply(numerator);
        return solution("UŁAMKI", "Ułamek z liczby", List.of(
                "Dzielę liczbę przez mianownik: " + format(number) + " ÷ " + format(denominator) + " = " + format(onePart) + ".",
                "Mnożę otrzymaną część przez licznik: " + format(onePart) + " · " + format(numerator) + ".",
                "Wynik to " + format(result) + "."
        ), result, "Oblicz " + (Integer.parseInt(numeratorText) + 1) + "/" + denominatorText + " z liczby " + format(number.add(denominator)) + ".");
    }

    private MathHelpSolution fractionOperation(Matcher matcher) {
        Fraction left = fraction(matcher.group(1), matcher.group(2));
        Fraction right = fraction(matcher.group(4), matcher.group(5));
        String operator = matcher.group(3).replace(':', '/');
        Fraction result = switch (operator) {
            case "+" -> left.add(right);
            case "-" -> left.subtract(right);
            case "*" -> left.multiply(right);
            case "/" -> left.divide(right);
            default -> left;
        };
        List<String> steps = new ArrayList<>();
        steps.add("Rozpoznaję działanie: " + left + " " + displayOperator(operator) + " " + right + ".");
        if (operator.equals("+") || operator.equals("-")) {
            BigInteger common = left.denominator.multiply(right.denominator);
            steps.add("Sprowadzam ułamki do wspólnego mianownika " + common + ".");
        } else if (operator.equals("/")) {
            steps.add("Dzielenie zamieniam na mnożenie przez odwrotność drugiego ułamka.");
        } else {
            steps.add("Mnożę liczniki przez siebie i mianowniki przez siebie.");
        }
        steps.add("Skracam wynik do najprostszej postaci: " + result + ".");
        return new MathHelpSolution("UŁAMKI", "Działania na ułamkach", steps, result.toString(), "Oblicz 2/3 " + displayOperator(operator) + " 1/6.", true);
    }

    private MathHelpSolution equationAdd(String operator, String valueText, String resultText) {
        BigDecimal value = decimal(valueText), right = decimal(resultText);
        BigDecimal result = operator.equals("+") ? right.subtract(value) : right.add(value);
        String inverse = operator.equals("+") ? "odejmuję" : "dodaję";
        return solution("RÓWNANIA", "Proste równanie z niewiadomą", List.of(
                "Chcę pozostawić x samo po lewej stronie.",
                "Po obu stronach " + inverse + " " + format(value) + ".",
                "Otrzymuję x = " + format(result) + ".",
                "Sprawdzenie: " + format(result) + " " + operator + " " + format(value) + " = " + format(right) + "."
        ), result, "Rozwiąż równanie x + " + format(value.add(BigDecimal.ONE)) + " = " + format(right.add(BigDecimal.valueOf(3))) + ".");
    }

    private MathHelpSolution equationMultiply(String coefficientText, String resultText) {
        BigDecimal coefficient = decimal(coefficientText), right = decimal(resultText);
        if (coefficient.signum() == 0) return unsupported();
        BigDecimal result = right.divide(coefficient, 10, RoundingMode.HALF_UP);
        return solution("RÓWNANIA", "Proste równanie z niewiadomą", List.of(
                "W równaniu " + format(coefficient) + "x = " + format(right) + " liczba " + format(coefficient) + " mnoży x.",
                "Dzielę obie strony przez " + format(coefficient) + ".",
                "Otrzymuję x = " + format(result) + "."
        ), result, "Rozwiąż równanie " + format(coefficient.add(BigDecimal.ONE)) + "x = " + format(right.add(coefficient)) + ".");
    }

    private MathHelpSolution average(List<BigDecimal> values) {
        BigDecimal sum = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal result = sum.divide(BigDecimal.valueOf(values.size()), 10, RoundingMode.HALF_UP);
        return solution("STATYSTYKA", "Średnia arytmetyczna", List.of(
                "Dodaję wszystkie liczby: " + values.stream().map(MathProblemSolver::format).reduce((a, b) -> a + " + " + b).orElse("") + " = " + format(sum) + ".",
                "Liczb jest " + values.size() + ".",
                "Dzielę sumę przez ich liczbę: " + format(sum) + " ÷ " + values.size() + " = " + format(result) + "."
        ), result, "Oblicz średnią liczb 6, 8, 10 i 12.");
    }

    private MathHelpSolution rectangle(String text) {
        List<BigDecimal> values = numbers(text);
        if (values.size() != 2) return null;
        BigDecimal a = values.get(0), b = values.get(1);
        if (text.contains("obwód")) {
            BigDecimal result = a.add(b).multiply(BigDecimal.valueOf(2));
            return solution("GEOMETRIA", "Obwód prostokąta", List.of("Obwód prostokąta obliczam ze wzoru O = 2 · (a + b).", "Podstawiam: O = 2 · (" + format(a) + " + " + format(b) + ").", "O = " + format(result) + "."), result, "Oblicz obwód prostokąta o bokach " + format(a.add(BigDecimal.ONE)) + " i " + format(b.add(BigDecimal.valueOf(2))) + ".");
        }
        BigDecimal result = a.multiply(b);
        return solution("GEOMETRIA", "Pole prostokąta", List.of("Pole prostokąta obliczam ze wzoru P = a · b.", "Podstawiam: P = " + format(a) + " · " + format(b) + ".", "P = " + format(result) + "."), result, "Oblicz pole prostokąta o bokach " + format(a.add(BigDecimal.ONE)) + " i " + format(b.add(BigDecimal.valueOf(2))) + ".");
    }

    private MathHelpSolution square(String text) {
        List<BigDecimal> values = numbers(text);
        if (values.isEmpty()) return null;
        BigDecimal side = values.get(0);
        if (text.contains("obwód")) {
            BigDecimal result = side.multiply(BigDecimal.valueOf(4));
            return solution("GEOMETRIA", "Obwód kwadratu", List.of("Kwadrat ma cztery równe boki.", "Obwód: O = 4 · " + format(side) + ".", "O = " + format(result) + "."), result, "Oblicz obwód kwadratu o boku " + format(side.add(BigDecimal.ONE)) + ".");
        }
        BigDecimal result = side.multiply(side);
        return solution("GEOMETRIA", "Pole kwadratu", List.of("Pole kwadratu obliczam ze wzoru P = a².", "Podstawiam: P = " + format(side) + " · " + format(side) + ".", "P = " + format(result) + "."), result, "Oblicz pole kwadratu o boku " + format(side.add(BigDecimal.ONE)) + ".");
    }

    private MathHelpSolution compoundArithmetic(String text) {
        Matcher expressionMatcher = COMPOUND_EXPRESSION.matcher(text);
        while (expressionMatcher.find()) {
            String candidate = normalizeMultiplicationDots(expressionMatcher.group().trim());
            if (!candidate.matches(".*[+\\-*/:].*") || numbers(candidate).size() < 2) continue;
            Optional<ArithmeticExpressionEvaluator.Result> evaluated = ArithmeticExpressionEvaluator.evaluate(candidate);
            if (evaluated.isEmpty()) continue;

            ArithmeticExpressionEvaluator.Result result = evaluated.get();
            List<String> steps = new ArrayList<>();
            if (candidate.matches(".*[+\\-].*[*/:].*") || candidate.matches(".*[*/:].*[+\\-].*")) {
                steps.add("Stosuję kolejność działań: najpierw nawiasy, potem mnożenie i dzielenie, a na końcu dodawanie i odejmowanie.");
            }
            steps.addAll(result.steps());
            if (steps.size() == 1) {
                steps.add(0, "Zapisuję działanie i obliczam je zgodnie z zasadami działań: " + candidate + ".");
            }
            return new MathHelpSolution(
                    "DZIAŁANIA",
                    "Wyrażenie z kolejnością działań",
                    steps,
                    formatPolish(result.value()),
                    "Oblicz: (12 + 8) ÷ 4 + 3 · 2.",
                    true
            );
        }
        return null;
    }

    /** Wpisana ze spacjami kropka jest szkolnym zapisem mnożenia; kropka dziesiętna bez spacji zostaje liczbą. */
    private static String normalizeMultiplicationDots(String expression) {
        return expression.replaceAll("(?<=\\d)\\s+\\.\\s*(?=\\d)", "*");
    }

    private MathHelpSolution simplifyFraction(String numerator, String denominator) {
        Fraction original = fraction(numerator, denominator);
        BigInteger gcd = new BigInteger(numerator).gcd(new BigInteger(denominator));
        return new MathHelpSolution("UŁAMKI", "Skracanie ułamka", List.of(
                "Największy wspólny dzielnik liczb " + numerator + " i " + denominator + " to " + gcd + ".",
                "Dzielę licznik i mianownik przez " + gcd + ".",
                "Otrzymuję " + original + "."
        ), original.toString(), "Skróć ułamek 18/24.", true);
    }

    private MathHelpSolution power(String baseText, String exponentText) {
        int base = Integer.parseInt(baseText), exponent = Integer.parseInt(exponentText);
        if (exponent < 0 || exponent > 12) return unsupported();
        long result = 1;
        for (int i = 0; i < exponent; i++) result *= base;
        String expanded = exponent == 0 ? "1" : String.join(" · ", Collections.nCopies(exponent, Integer.toString(base)));
        return new MathHelpSolution("POTĘGI", "Potęgowanie", List.of("Wykładnik mówi, ile razy mnożę podstawę przez siebie.", expanded + " = " + result + "."), Long.toString(result), "Oblicz " + (base + 1) + "^" + Math.max(2, exponent) + ".", true);
    }

    private MathHelpSolution root(String valueText) {
        int value = Integer.parseInt(valueText), root = (int) Math.sqrt(value);
        if (root * root != value) return unsupported("Rozpoznaję pierwiastki z pełnych kwadratów, np. 25, 36, 49 lub 64.");
        int similarRoot = root + 1;
        return new MathHelpSolution("PIERWIASTKI", "Pierwiastek kwadratowy", List.of("Szukam liczby, która pomnożona przez siebie daje " + value + ".", root + " · " + root + " = " + value + "."), Integer.toString(root), "Oblicz pierwiastek kwadratowy z " + (similarRoot * similarRoot) + ".", true);
    }

    private MathHelpSolution arithmetic(String leftText, String operator, String rightText, String title) {
        BigDecimal left = decimal(leftText), right = decimal(rightText), result;
        String normalizedOperator = operator.equals(":") ? "/" : operator;
        switch (normalizedOperator) {
            case "+" -> result = left.add(right);
            case "-" -> result = left.subtract(right);
            case "*" -> result = left.multiply(right);
            case "/" -> { if (right.signum() == 0) return unsupported("Nie można dzielić przez zero."); result = left.divide(right, 10, RoundingMode.HALF_UP); }
            default -> { return unsupported(); }
        }
        String name = switch (normalizedOperator) { case "+" -> "dodawanie"; case "-" -> "odejmowanie"; case "*" -> "mnożenie"; default -> "dzielenie"; };
        BigDecimal shift = BigDecimal.valueOf(Math.max(1, Math.abs(result.intValue() % 5) + 1));
        return solution("DZIAŁANIA", title, List.of(
                "Z treści wybieram działanie: " + format(left) + " " + displayOperator(normalizedOperator) + " " + format(right) + ".",
                "Wykonuję " + name + ".",
                "Otrzymuję " + format(result) + "."
        ), result, "Spróbuj: " + format(left.add(shift)) + " " + displayOperator(normalizedOperator) + " " + format(right.add(shift)) + " = ?");
    }

    private MathHelpSolution unsupported() { return unsupported("Treść może być kompletna, ale ten typ zadania nie jest jeszcze obsługiwany."); }

    private MathHelpSolution unsupported(String detail) {
        return new MathHelpSolution("OUT_OF_SCOPE", "Tego typu zadania jeszcze nie obsługuję", List.of(
                detail,
                "Rozpoznaję działania i zadania tekstowe z klas 1–8, między innymi zakupy, czas, wiek, procenty, ułamki, proporcje, średnią, równania oraz geometrię.",
                "Przepisz pełną treść wraz z pytaniem, jednostkami i wszystkimi danymi liczbowymi."
        ), "Nie potrafię jeszcze pewnie rozpoznać tego typu zadania, więc nie będę zgadywać wyniku.", "Napisz: Ile to 20% z liczby 50?", false);
    }

    private static MathHelpSolution solution(String topic, String title, List<String> steps, BigDecimal answer, String similar) {
        return new MathHelpSolution(topic, title, steps, format(answer), similar, true);
    }
    private static String normalize(String text) { return text.toLowerCase(Locale.ROOT).replace('×', '*').replace('÷', '/').replace('·', '*').replace('−', '-').replace(',', '.').replaceAll("\\s+", " ").trim(); }
    private static List<BigDecimal> numbers(String text) { Matcher matcher = ANY_NUMBER.matcher(text); List<BigDecimal> result = new ArrayList<>(); while (matcher.find()) result.add(decimal(matcher.group())); return result; }
    private static boolean containsAny(String text, String... values) { for (String value : values) if (text.contains(value)) return true; return false; }
    private static String wordOperator(String value) { return switch (value) { case "plus", "dodać" -> "+"; case "minus", "odjąć" -> "-"; case "razy", "pomnożyć przez" -> "*"; default -> "/"; }; }
    private static String namedOperator(String value) { return switch (value) { case "suma" -> "+"; case "różnica" -> "-"; case "iloczyn" -> "*"; default -> "/"; }; }
    private static String displayOperator(String value) { return switch (value) { case "*" -> "·"; case "/" -> "÷"; default -> value; }; }
    private static BigDecimal decimal(String value) { return new BigDecimal(value.replace(',', '.')); }
    private static String format(BigDecimal value) { return value.stripTrailingZeros().toPlainString(); }
    private static String formatPolish(BigDecimal value) { return format(value).replace('.', ','); }
    private static Fraction fraction(String numerator, String denominator) { return new Fraction(new BigInteger(numerator), new BigInteger(denominator)); }

    private static final class Fraction {
        private final BigInteger numerator;
        private final BigInteger denominator;
        private Fraction(BigInteger numerator, BigInteger denominator) {
            if (denominator.signum() == 0) throw new IllegalArgumentException("Mianownik nie może być zerem.");
            if (denominator.signum() < 0) { numerator = numerator.negate(); denominator = denominator.negate(); }
            BigInteger gcd = numerator.gcd(denominator);
            this.numerator = numerator.divide(gcd);
            this.denominator = denominator.divide(gcd);
        }
        private Fraction add(Fraction other) { return new Fraction(numerator.multiply(other.denominator).add(other.numerator.multiply(denominator)), denominator.multiply(other.denominator)); }
        private Fraction subtract(Fraction other) { return new Fraction(numerator.multiply(other.denominator).subtract(other.numerator.multiply(denominator)), denominator.multiply(other.denominator)); }
        private Fraction multiply(Fraction other) { return new Fraction(numerator.multiply(other.numerator), denominator.multiply(other.denominator)); }
        private Fraction divide(Fraction other) { return new Fraction(numerator.multiply(other.denominator), denominator.multiply(other.numerator)); }
        @Override public String toString() { return denominator.equals(BigInteger.ONE) ? numerator.toString() : numerator + "/" + denominator; }
    }
}

