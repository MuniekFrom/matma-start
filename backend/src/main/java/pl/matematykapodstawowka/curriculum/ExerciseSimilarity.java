package pl.matematykapodstawowka.curriculum;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;

/** Lexical evidence complements authored families; changing numbers or data order is not a new family. */
public final class ExerciseSimilarity {
    private static final Pattern NUMBER = Pattern.compile("(?<![a-z])[-+]?\\d+(?:[.,]\\d+)?(?:/\\d+)?|[⁰¹²³⁴⁵⁶⁷⁸⁹]+", Pattern.CASE_INSENSITIVE);
    private static final Set<String> STOP = Set.of("i", "a", "w", "z", "na", "do", "o", "to", "ma", "jest", "ile", "wynosi", "oblicz", "podaj", "sie", "oraz");
    private ExerciseSimilarity() {}
    public static String exact(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT)
                .replace('−', '-').replace('×', '·').replaceAll("\\s+", " ").trim();
    }
    public static String structure(String text) {
        return NUMBER.matcher(exact(text)).replaceAll("#").replaceAll("\\s+", " ");
    }
    public static boolean similar(String first, String second) {
        String a = structure(first), b = structure(second);
        if (a.equals(b)) return true;
        Set<String> left = tokens(a), right = tokens(b);
        if (left.size() < 5 || right.size() < 5) return false;
        Set<String> intersection = new HashSet<>(left); intersection.retainAll(right);
        Set<String> union = new HashSet<>(left); union.addAll(right);
        return (double) intersection.size() / union.size() >= 0.82;
    }
    private static Set<String> tokens(String value) {
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}", "").replace('ł', 'l');
        Set<String> result = new HashSet<>(Arrays.asList(normalized.split("[^a-z#²³+*/<>=-]+")));
        result.removeAll(STOP); result.remove("");
        return result;
    }
}
