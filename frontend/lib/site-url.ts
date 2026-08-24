import { headers } from "next/headers";

export async function getSiteUrl(): Promise<string> {
  const configuredUrl = process.env.NEXT_PUBLIC_SITE_URL?.trim();
  if (configuredUrl) return configuredUrl.replace(/\/+$/, "");

  if (process.env.NODE_ENV === "production") {
    throw new Error("Brakuje NEXT_PUBLIC_SITE_URL w produkcyjnej konfiguracji frontendu.");
  }

  const requestHeaders = await headers();
  const host = requestHeaders.get("x-forwarded-host") ?? requestHeaders.get("host") ?? "localhost:3000";
  const protocol = requestHeaders.get("x-forwarded-proto") ?? (host.startsWith("localhost") ? "http" : "https");
  return `${protocol}://${host}`;
}
