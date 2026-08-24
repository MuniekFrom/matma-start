import type { Metadata } from "next";
import { headers } from "next/headers";
import "./globals.css";
import "./redesign.css";
import { AuthProvider } from "../components/AuthContext";
import { LegalFooter } from "../components/LegalFooter";

const title = "Matma Start — matematyka od klasy 1 do 8";
const description =
  "Proste lekcje matematyki, przykłady krok po kroku i interaktywne zadania dla uczniów klas 1–8.";

export async function generateMetadata(): Promise<Metadata> {
  const requestHeaders = await headers();
  const host = requestHeaders.get("x-forwarded-host") ?? requestHeaders.get("host") ?? "localhost:3000";
  const protocol = requestHeaders.get("x-forwarded-proto") ?? (host.startsWith("localhost") ? "http" : "https");
  const origin = `${protocol}://${host}`;

  return {
    metadataBase: new URL(origin),
    title,
    description,
    openGraph: {
      title,
      description,
      type: "website",
      locale: "pl_PL",
      images: [{ url: `${origin}/og.png`, width: 1536, height: 1024, alt: "Matma Start" }],
    },
    twitter: {
      card: "summary_large_image",
      title,
      description,
      images: [`${origin}/og.png`],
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
