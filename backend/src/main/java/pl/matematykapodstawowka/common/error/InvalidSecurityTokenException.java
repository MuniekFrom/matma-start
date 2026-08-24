package pl.matematykapodstawowka.common.error;

public class InvalidSecurityTokenException extends RuntimeException {
    public InvalidSecurityTokenException(String message) {
        super(message);
    }
}
