import type { MetadataRoute } from "next";
import { getSiteUrl } from "../lib/site-url";

export default async function robots(): Promise<MetadataRoute.Robots> {
  const siteUrl = await getSiteUrl();

  return {
    rules: {
      userAgent: "*",
      allow: "/",
      disallow: [
        "/admin/",
        "/dzisiaj/",
        "/logowanie/",
        "/mapa-postepu/",
        "/medale/",
        "/nie-pamietam-hasla/",
        "/profil/",
        "/punkty/",
        "/prywatnosc/",
        "/rejestracja/",
        "/reset-hasla/",
        "/sprawdz-email/",
        "/weryfikacja-email/",
        "/zeszyt-bledow/",
      ],
    },
    sitemap: `${siteUrl}/sitemap.xml`,
  };
}
