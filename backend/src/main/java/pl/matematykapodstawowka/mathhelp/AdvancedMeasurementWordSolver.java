package pl.matematykapodstawowka.mathhelp;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Zadania praktyczne z jednostkami złożonymi, czasem, pieniędzmi, temperaturą i ruchem. */
final class AdvancedMeasurementWordSolver {
    private static final String N = "-?\\d+(?:[.,]\\d+)?";
    private static final Pattern COMPOUND_LENGTH = Pattern.compile("(" + N + ")\\s*m\\s+(" + N + ")\\s*cm.*?(?:ile\\s+m|w\\s+metrach|na\\s+metry)");
    private static final Pattern COMPOUND_MASS = Pattern.compile("(" + N + ")\\s*kg\\s+(" + N + ")\\s*g.*?(?:ile\\s+kg|w\\s+kilogramach|na\\s+kilogramy)");
    private static final Pattern COMPOUND_VOLUME = Pattern.compile("(" + N + ")\\s*l\\s+(" + N + ")\\s*ml.*?(?:ile\\s+l|w\\s+litrach|na\\s+litry)");
    private static final Pattern MONEY_CHANGE = Pattern.compile("(?:kosztuj\\p{L}*|cena\\s+wynosi)[^\\d]*(" + N + ")\\s*zł.*?(?:zapłacił\\p{L}*|zapłacono|dał\\p{L}*)[^\\d]*(" + N + ")\\s*zł.*?(?:reszt\\p{L}*|ile\\s+otrzyma)");
    private static final Pattern MONEY_CHANGE_REVERSED = Pattern.compile("(?:zapłacił\\p{L}*|zapłacono|dał\\p{L}*)[^\\d]*(" + N + ")\\s*zł.*?(?:kosztuj\\p{L}*|cena\\s+wynosi)[^\\d]*(" + N + ")\\s*zł.*?(?:reszt\\p{L}*|ile\\s+otrzyma)");
    private static final Pattern MONEY_CHANGE_BANKNOTE = Pattern.compile("(?:za\\s+zakup\\p{L}*\\s+zapłac\\p{L}*|zakup\\p{L}*\\s+(?:wyni\\p{L}*|kosztow\\p{L}*))[^\\d]*(" + N + ")\\s*zł.*?(?:banknot\\p{L}*|z\\s+kwot\\p{L}*)[^\\d]*(" + N + ")\\s*zł.*?reszt\\p{L}*");
    private static final Pattern TEMPERATURE = Pattern.compile("temperatur\\p{L}*[^\\d-]*(" + N + ")\\s*°?c?.*?(wzros\\p{L}*|podnios\\p{L}*|spad\\p{L}*|obniż\\p{L}*)[^\\d]*(" + N + ")\\s*°?c?");
    private static final Pattern SPEED_MINUTES = Pattern.compile("(?:prędkości\\p{L}*|prędkością)\\s*(" + N + ")\\s*km/h.*?(?:przez|w\\s+czasie)\\s*(" + N + ")\\s*min");
    private static final Pattern DISTANCE_MINUTES = Pattern.compile("(?:przejechał\\p{L}*|pokonał\\p{L}*|przebył\\p{L}*|droga\\s+wynosi)[^\\d]*(" + N + ")\\s*km.*?(?:w|przez)[^\\d]*(" + N + ")\\s*min.*?prędkoś\\p{L}*");
    private static final Pattern CLOCK_AFTER = Pattern.compile("(?:o(?:\\s+godzinie)?|godzina)\\s*([01]?\\d|2[0-3])[:.]([0-5]\\d).*?(?:trwał\\p{L}*|później|dodać)\\s*(" + N + ")\\s*min");
    private static final Pattern AVERAGE_SPEED = Pattern.compile("(?:łącznie|razem)[^\\d]*(" + N + ")\\s*km.*?(?:w|przez|łącznie|razem)[^\\d]*(" + N + ")\\s*(?:h|godzin\\p{L}*).*?(?:średni\\p{L}*\\s+prędkość|prędkość\\s+średni\\p{L}*)");
    private static final Pattern REVERSE_SCALE = Pattern.compile("skali\\s+1\\s*:\\s*(\\d+).*?(?:rzeczywist\\p{L}*|naprawdę)[^\\d]*(" + N + ")\\s*(m|km|cm).*?(?:na\\s+rysunku|na\\s+mapie)");

    MathHelpSolution solve(String raw) {
        String text = normalize(raw);
        MathHelpSolution result = compoundUnits(raw, text);
        if (result != null) return result;
        result = money(raw, text);
        if (result != null) return result;
        result = temperature(raw, text);
        if (result != null) return result;
        result = motion(raw, text);
        if (result != null) return result;
        result = clock(raw, text);
        if (result != null) return result;
        return reverseScale(raw, text);
    }

    private MathHelpSolution compoundUnits(String raw, String text) {
        Matcher matcher = COMPOUND_LENGTH.matcher(text);
        if (matcher.find()) return compound(raw, "DŁUGOŚĆ", matcher, BigDecimal.valueOf(100), "m", "cm");
        matcher = COMPOUND_MASS.matcher(text);
        if (matcher.find()) return compound(raw, "MASA", matcher, BigDecimal.valueOf(1000), "kg", "g");
        matcher = COMPOUND_VOLUME.matcher(text);
        if (matcher.find()) return compound(raw, "OBJĘTOŚĆ I POJEMNOŚĆ", matcher, BigDecimal.valueOf(1000), "l", "ml");
        return null;
    }

    private MathHelpSolution compound(String raw, String topic, Matcher matcher, BigDecimal divisor, String large, String small) {
        BigDecimal whole = decimal(matcher.group(1)), part = decimal(matcher.group(2));
        BigDecimal converted = part.divide(divisor, 10, RoundingMode.HALF_UP);
        BigDecimal result = whole.add(converted);
        return solution(raw, topic, "Zapis złożony w jednej jednostce", List.of(
                "Korzystam z zależności 1 " + large + " = " + format(divisor) + " " + small + ".",
                format(part) + " " + small + " = " + format(part) + " ÷ " + format(divisor) + " = " + format(converted) + " " + large + ".",
                "Dodaję całe jednostki: " + format(whole) + " + " + format(converted) + " = " + format(result) + " " + large + "."
        ), format(result) + " " + large, "Zapisz podobną wielkość w jednej jednostce.");
    }

    private MathHelpSolution money(String raw, String text) {
        Matcher matcher = MONEY_CHANGE_BANKNOTE.matcher(text);
        BigDecimal cost, paid;
        if (matcher.find()) { cost = decimal(matcher.group(1)); paid = decimal(matcher.group(2)); }
        else {
            matcher = MONEY_CHANGE.matcher(text);
            if (matcher.find()) { cost = decimal(matcher.group(1)); paid = decimal(matcher.group(2)); }
            else {
                matcher = MONEY_CHANGE_REVERSED.matcher(text);
                if (!matcher.find()) return null;
                paid = decimal(matcher.group(1)); cost = decimal(matcher.group(2));
            }
        }
        BigDecimal change = paid.subtract(cost);
        if (change.signum() < 0) return null;
        return solution(raw, "PIENIĄDZE", "Obliczanie reszty", List.of(
                "Od wpłaconej kwoty odejmuję cenę zakupu.",
                formatMoney(paid) + " zł − " + formatMoney(cost) + " zł = " + formatMoney(change) + " zł.",
                "Reszta wynosi " + formatMoney(change) + " zł."
        ), formatMoney(change) + " zł", "Zakup kosztuje 27,40 zł. Zapłacono 50 zł. Ile wynosi reszta?");
    }

    private MathHelpSolution temperature(String raw, String text) {
        Matcher matcher = TEMPERATURE.matcher(text);
        if (!matcher.find()) return null;
        BigDecimal start = decimal(matcher.group(1)), change = decimal(matcher.group(3));
        boolean increase = matcher.group(2).startsWith("wzros") || matcher.group(2).startsWith("podnios");
        BigDecimal result = increase ? start.add(change) : start.subtract(change);
        String operator = increase ? "+" : "−";
        return solution(raw, "TEMPERATURA I LICZBY ZE ZNAKIEM", "Zmiana temperatury", List.of(
                increase ? "Wzrost temperatury zapisuję jako dodawanie." : "Spadek temperatury zapisuję jako odejmowanie.",
                format(start) + " " + operator + " " + format(change) + " = " + format(result) + ".",
                "Temperatura końcowa wynosi " + format(result) + "°C."
        ), format(result) + "°C", "Temperatura wynosiła -4°C i wzrosła o 9°C. Ile wynosi teraz?");
    }

    private MathHelpSolution motion(String raw, String text) {
        Matcher matcher = SPEED_MINUTES.matcher(text);
        if (matcher.find() && text.contains("drog")) {
            BigDecimal speed = decimal(matcher.group(1)), minutes = decimal(matcher.group(2));
            BigDecimal hours = minutes.divide(BigDecimal.valueOf(60), 10, RoundingMode.HALF_UP);
            BigDecimal distance = speed.multiply(hours);
            return solution(raw, "PRĘDKOŚĆ, DROGA, CZAS", "Droga przy czasie podanym w minutach", List.of(
                    "Zamieniam minuty na godziny: " + format(minutes) + " ÷ 60 = " + format(hours) + " h.",
                    "Korzystam ze wzoru s = v · t.",
                    "s = " + format(speed) + " · " + format(hours) + " = " + format(distance) + " km."
            ), format(distance) + " km", "Pojazd jedzie 72 km/h przez 25 minut. Jaką drogę pokona?");
        }
        matcher = DISTANCE_MINUTES.matcher(text);
        if (matcher.find()) {
            BigDecimal distance = decimal(matcher.group(1)), minutes = decimal(matcher.group(2));
            if (minutes.signum() <= 0) return null;
            BigDecimal hours = minutes.divide(BigDecimal.valueOf(60), 10, RoundingMode.HALF_UP);
            BigDecimal speed = distance.divide(hours, 10, RoundingMode.HALF_UP);
            return solution(raw, "PRĘDKOŚĆ, DROGA, CZAS", "Prędkość przy czasie podanym w minutach", List.of(
                    "Zamieniam minuty na godziny: " + format(minutes) + " ÷ 60 = " + format(hours) + " h.",
                    "Korzystam ze wzoru v = s ÷ t.",
                    "v = " + format(distance) + " ÷ " + format(hours) + " = " + format(speed) + " km/h."
            ), format(speed) + " km/h", "Pojazd przejechał 84 km w 70 minut. Oblicz prędkość.");
        }
        matcher = AVERAGE_SPEED.matcher(text);
        if (matcher.find()) {
            BigDecimal distance = decimal(matcher.group(1)), time = decimal(matcher.group(2));
            if (time.signum() <= 0) return null;
            BigDecimal average = distance.divide(time, 10, RoundingMode.HALF_UP);
            return solution(raw, "PRĘDKOŚĆ, DROGA, CZAS", "Prędkość średnia", List.of(
                    "Prędkość średnią liczę z całej drogi i całego czasu, a nie jako średnią dwóch prędkości.",
                    "vśr = scałk ÷ tcałk.",
                    "vśr = " + format(distance) + " ÷ " + format(time) + " = " + format(average) + " km/h."
            ), format(average) + " km/h", "Łącznie pokonano 150 km w 3 h. Oblicz prędkość średnią.");
        }
        return null;
    }

    private MathHelpSolution clock(String raw, String text) {
        Matcher matcher = CLOCK_AFTER.matcher(text);
        if (!matcher.find() || !containsAny(text, "o której", "godzinie zakoń", "która będzie")) return null;
        int hour = Integer.parseInt(matcher.group(1)), minute = Integer.parseInt(matcher.group(2));
        long duration = decimal(matcher.group(3)).longValueExact();
        LocalTime start = LocalTime.of(hour, minute), end = start.plusMinutes(duration);
        return solution(raw, "CZAS", "Godzina zakończenia", List.of(
                "Zaczynam od godziny " + clock(start) + ".",
                "Dodaję " + duration + " minut.",
                "Otrzymuję godzinę " + clock(end) + "."
        ), clock(end), "Zajęcia zaczęły się o 09:35 i trwały 50 minut. O której się skończyły?");
    }

    private MathHelpSolution reverseScale(String raw, String text) {
        Matcher matcher = REVERSE_SCALE.matcher(text);
        if (!matcher.find()) return null;
        BigDecimal scale = decimal(matcher.group(1)), real = decimal(matcher.group(2));
        String unit = matcher.group(3);
        BigDecimal realCm = switch (unit) {
            case "km" -> real.multiply(BigDecimal.valueOf(100_000));
            case "m" -> real.multiply(BigDecimal.valueOf(100));
            default -> real;
        };
        BigDecimal drawingCm = realCm.divide(scale, 10, RoundingMode.HALF_UP);
        return solution(raw, "SKALA", "Długość na rysunku lub mapie", List.of(
                "Sprowadzam rzeczywistą długość do centymetrów: " + format(realCm) + " cm.",
                "W skali 1:" + format(scale) + " dzielę rzeczywistą długość przez " + format(scale) + ".",
                "Na rysunku długość wynosi " + format(drawingCm) + " cm."
        ), format(drawingCm) + " cm", "W skali 1:200 rzeczywista długość 8 m ma ile centymetrów na rysunku?");
    }

    private static boolean containsAny(String text, String... values) { for (String value : values) if (text.contains(value)) return true; return false; }
    private static BigDecimal decimal(String value) { return new BigDecimal(value.replace(',', '.')); }
    private static String format(BigDecimal value) { return value.stripTrailingZeros().toPlainString().replace('.', ','); }
    private static String formatMoney(BigDecimal value) { return value.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ','); }
    private static String clock(LocalTime value) { return String.format(Locale.ROOT, "%02d:%02d", value.getHour(), value.getMinute()); }
    private static String normalize(String value) { return value.toLowerCase(Locale.ROOT).replace('−', '-').replaceAll("\\s+", " ").trim(); }
    private static MathHelpSolution solution(String raw, String topic, String title, List<String> steps, String answer, String similar) {
        return new MathHelpSolution(topic, title, steps, SolutionOptionMatcher.attach(raw, answer), similar, true);
    }
}
