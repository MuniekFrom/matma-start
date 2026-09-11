import type { MetadataRoute } from "next";

export default function manifest(): MetadataRoute.Manifest {
  return {
    name: "MatmaStart — matematyka krok po kroku",
    short_name: "MatmaStart",
    description: "Lekcje, ćwiczenia i interaktywne laboratorium matematyczne dla klas 1–8.",
    start_url: "/?source=app",
    scope: "/",
    display: "standalone",
    background_color: "#F5F7FB",
    theme_color: "#14233D",
    orientation: "portrait",
    lang: "pl-PL",
    categories: ["education"],
    icons: [
      { src: "/icons/icon-192.png", sizes: "192x192", type: "image/png", purpose: "any" },
      { src: "/icons/icon-512.png", sizes: "512x512", type: "image/png", purpose: "any" },
      { src: "/icons/icon-maskable-512.png", sizes: "512x512", type: "image/png", purpose: "maskable" },
    ],
  };
}
