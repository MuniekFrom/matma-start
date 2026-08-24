package pl.matematykapodstawowka.account;

public record CsrfResponse(
        String headerName,
        String parameterName,
        String token
) {
}
