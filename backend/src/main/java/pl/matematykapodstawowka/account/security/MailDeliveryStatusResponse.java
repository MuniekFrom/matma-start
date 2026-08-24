package pl.matematykapodstawowka.account.security;

public record MailDeliveryStatusResponse(
        boolean deliveryEnabled,
        boolean localPreviewEnabled
) {
}
