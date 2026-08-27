import type { Metadata } from "next";
import "./globals.css";
import "./redesign.css";
import { AuthProvider } from "../components/AuthContext";
import { LegalFooter } from "../components/LegalFooter";
import { getSiteUrl } from "../lib/site-url";

const title = "Matma Start — matematyka od klasy 1 do 8";
const description =
  "Proste lekcje matematyki, przykłady krok po kroku i interaktywne zadania dla uczniów klas 1–8.";

export async function generateMetadata(): Promise<Metadata> {
  const siteUrl = await getSiteUrl();

  return {
    metadataBase: new URL(siteUrl),
    applicationName: "Matma Start",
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

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="pl">
      <body><AuthProvider>{children}<LegalFooter /></AuthProvider></body>
    </html>
  );
}
