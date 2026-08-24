package pl.matematykapodstawowka.account.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

final class SecurityHash {
    private SecurityHash() {
    }

    static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("Brak algorytmu SHA-256", exception);
        }
    }

    static boolean equalsHash(String expected, String value) {
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII), sha256(value).getBytes(StandardCharsets.US_ASCII));
    }
}
