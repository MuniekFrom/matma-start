import type { Metadata } from "next";

export function detailMetadata(
  title: string,
  description: string,
  canonicalUrl: string,
): Metadata {
  return {
    title,
    description,
    alternates: { canonical: canonicalUrl },
    openGraph: {
      title,
      description,
      type: "website",
      locale: "pl_PL",
      url: canonicalUrl,
      images: [],
    },
    twitter: {
      card: "summary",
      title,
      description,
      images: [],
    },
  };
}

export function unavailableMetadata(title: string): Metadata {
  return {
    title,
    description: "Materiał edukacyjny Matma Start jest chwilowo niedostępny.",
    robots: { index: false, follow: false },
    openGraph: { title, description: "Materiał chwilowo niedostępny.", images: [] },
    twitter: { card: "summary", title, description: "Materiał chwilowo niedostępny.", images: [] },
  };
}

export function typicalAgeRange(gradeNumber: number): string {
  const startingAge = gradeNumber + 6;
  return `${startingAge}-${startingAge + 1}`;
}

export function organization() {
  return { "@type": "Organization", name: "Matma Start" };
}

export function breadcrumbs(items: { name: string; url: string }[]) {
  return {
    "@type": "BreadcrumbList",
    itemListElement: items.map((item, index) => ({
      "@type": "ListItem",
      position: index + 1,
      name: item.name,
      item: item.url,
    })),
  };
}
