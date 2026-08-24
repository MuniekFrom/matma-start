package pl.matematykapodstawowka.account;

public final class PasswordPolicy {

    public static final int MIN_LENGTH = 12;
    public static final int MAX_LENGTH = 64;
    public static final String MESSAGE = "Hasło musi mieć od 12 do 64 znaków";
    public static final String NEW_PASSWORD_MESSAGE = "Nowe hasło musi mieć od 12 do 64 znaków";

    private PasswordPolicy() {
    }
}
