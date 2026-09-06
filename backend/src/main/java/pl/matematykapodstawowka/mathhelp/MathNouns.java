package pl.matematykapodstawowka.mathhelp;

import java.util.Locale;

/** Explicit noun families, shared by question reading and answer grading. */
final class MathNouns {
    private MathNouns() {}
    static String key(String noun) {
        String s = noun.toLowerCase(Locale.ROOT).trim();
        if (s.matches("dziewcz(?:ynk\\p{L}*|ąt|ęta|yny|yn)")) return "dziewcząt";
        if (s.matches("chłop(?:c\\p{L}*|ak\\p{L}*)")) return "chłopców";
        if (s.matches("koleżank\\p{L}*|koleżanek")) return "koleżanek";
        if (s.matches("koleg\\p{L}*|koledzy")) return "kolegów";
        if (s.matches("uczni\\p{L}*|uczeń")) return "uczniów";
        if (s.matches("książ\\p{L}*")) return "książek";
        if (s.matches("długopis\\p{L}*")) return "długopisów";
        if (s.matches("naklejk\\p{L}*|naklejek")) return "naklejek";
        if (s.matches("klock\\p{L}*|klocek")) return "klocków";
        if (s.matches("kasztan\\p{L}*")) return "kasztanów";
        if (s.matches("cukierk\\p{L}*")) return "cukierków";
        if (s.matches("jabł\\p{L}*")) return "jabłek";
        if (s.matches("zeszyt\\p{L}*")) return "zeszytów";
        if (s.matches("kred(?:k\\p{L}*|ek)")) return "kredek";
        if (s.matches("pił(?:k\\p{L}*|ek)")) return "piłek";
        return s;
    }
    static boolean same(String a, String b) { return !a.isBlank() && key(a).equals(key(b)); }
    static boolean oppositeStudents(String a, String b) {
        return key(a).equals("dziewcząt") && key(b).equals("chłopców")
                || key(a).equals("chłopców") && key(b).equals("dziewcząt");
    }
}
