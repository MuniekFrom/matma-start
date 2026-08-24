package pl.matematykapodstawowka.account.security;

public record IssuedAdminChallenge(String challengeId, String maskedEmail) {
}
