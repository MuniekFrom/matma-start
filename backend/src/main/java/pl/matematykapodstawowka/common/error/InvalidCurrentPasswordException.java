package pl.matematykapodstawowka.common.error;

public class InvalidCurrentPasswordException extends RuntimeException {

    public InvalidCurrentPasswordException() {
        super("Obecne hasło jest nieprawidłowe.");
    }
}
