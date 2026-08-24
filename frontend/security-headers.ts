function apiOrigin(): string {
  const configuredApiUrl = process.env.NEXT_PUBLIC_API_URL?.trim();
  if (!configuredApiUrl && process.env.NODE_ENV === "production") {
    throw new Error("Brakuje NEXT_PUBLIC_API_URL w produkcyjnej konfiguracji frontendu.");
  }

  try {
    return new URL(configuredApiUrl ?? "http://localhost:8080").origin;
  } catch {
    if (process.env.NODE_ENV === "production") {
      throw new Error("NEXT_PUBLIC_API_URL nie jest poprawnym adresem URL.");
    }
    return "http://localhost:8080";
  }
}

const developmentConnectSources = process.env.NODE_ENV === "production"
  ? ""
  : " http://localhost:* http://127.0.0.1:* ws://localhost:* ws://127.0.0.1:*";

export const CONTENT_SECURITY_POLICY = [
  "default-src 'self'",
  "base-uri 'self'",
  "object-src 'none'",
  "frame-ancestors 'none'",
  "form-action 'self'",
  "script-src 'self' 'unsafe-inline'",
  "style-src 'self' 'unsafe-inline'",
  "img-src 'self' data: blob:",
  "font-src 'self' data:",
  `connect-src 'self' ${apiOrigin()}${developmentConnectSources}`,
  "frame-src 'none'",
  "media-src 'self'",
  "manifest-src 'self'",
  "worker-src 'self' blob:",
  "report-uri /api/csp-report",
].join("; ");

const contentSecurityPolicyHeader = process.env.NODE_ENV === "production"
  ? "Content-Security-Policy"
  : "Content-Security-Policy-Report-Only";

export const PERMISSIONS_POLICY = [
  "accelerometer=()",
  "autoplay=()",
  "camera=()",
  "display-capture=()",
  "encrypted-media=()",
  "fullscreen=(self)",
  "geolocation=()",
  "gyroscope=()",
  "magnetometer=()",
  "microphone=()",
  "payment=()",
  "picture-in-picture=()",
  "publickey-credentials-get=()",
  "screen-wake-lock=()",
  "usb=()",
].join(", ");

export const SECURITY_RESPONSE_HEADERS = [
  { key: contentSecurityPolicyHeader, value: CONTENT_SECURITY_POLICY },
  { key: "Referrer-Policy", value: "strict-origin-when-cross-origin" },
  { key: "Permissions-Policy", value: PERMISSIONS_POLICY },
  { key: "X-Content-Type-Options", value: "nosniff" },
  { key: "X-Frame-Options", value: "DENY" },
] as const;

export function applySecurityHeaders(response: Response): Response {
  const securedResponse = new Response(response.body, response);
  for (const header of SECURITY_RESPONSE_HEADERS) {
    securedResponse.headers.set(header.key, header.value);
  }
  return securedResponse;
}
