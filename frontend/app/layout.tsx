import type { Metadata, Viewport } from "next";
import "@fontsource-variable/plus-jakarta-sans";
import "./globals.css";
import "./redesign.css";
import "./study.css";
import { AuthProvider } from "../components/AuthContext";
import { LegalFooter } from "../components/LegalFooter";
import { getSiteUrl } from "../lib/site-url";
import { PwaRegistration } from "../components/PwaRegistration";

const title = "Matma Start — matematyka od klasy 1 do 8";
const description =
  "Proste lekcje matematyki, przykłady krok po kroku i interaktywne zadania dla uczniów klas 1–8.";

export async function generateMetadata(): Promise<Metadata> {
  const siteUrl = await getSiteUrl();

  return {
    metadataBase: new URL(siteUrl),
    applicationName: "Matma Start",
    manifest: "/manifest.webmanifest",
    appleWebApp: { capable: true, title: "MatmaStart", statusBarStyle: "black-translucent" },
    icons: {
      icon: [{ url: "/icons/icon-192.png", sizes: "192x192", type: "image/png" }, { url: "/icons/icon-512.png", sizes: "512x512", type: "image/png" }],
      apple: [{ url: "/icons/apple-touch-icon.png", sizes: "180x180", type: "image/png" }],
    },
    title,
    description,
    alternates: { canonical: siteUrl },
    openGraph: {
      title,
      description,
      type: "website",
      locale: "pl_PL",
      siteName: "Matma Start",
      url: siteUrl,
      images: [{ url: `${siteUrl}/og.png`, width: 1536, height: 1024, alt: "Matma Start" }],
    },
    twitter: {
      card: "summary_large_image",
      title,
      description,
      images: [`${siteUrl}/og.png`],
    },
  };
}

export const viewport: Viewport = {
  width: "device-width",
  initialScale: 1,
  viewportFit: "cover",
  themeColor: "#14233D",
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="pl">
      <body><AuthProvider><PwaRegistration />{children}<LegalFooter /></AuthProvider></body>
    </html>
  );
}

