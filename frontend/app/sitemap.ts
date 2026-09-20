import type { MetadataRoute } from "next";
import { getSeoIndex } from "../lib/curriculum-seo";
import { getSiteUrl } from "../lib/site-url";
import { maturaGrades, maturaLessons } from "../lib/matura-curriculum";

const publicPages = ["", "/diagnoza", "/laboratorium", "/aplikacja", "/polityka-prywatnosci", "/regulamin"];

export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  const [siteUrl, index] = await Promise.all([getSiteUrl(), getSeoIndex()]);
  const pages: MetadataRoute.Sitemap = publicPages.map((path, index) => ({
    url: `${siteUrl}${path}`,
    changeFrequency: index === 0 ? "weekly" : "monthly",
    priority: index === 0 ? 1 : 0.6,
  }));

  const grades = index?.grades ?? Array.from({ length: 8 }, (_, gradeIndex) => gradeIndex + 1);
  const gradePages: MetadataRoute.Sitemap = grades.map((gradeNumber) => ({
    url: `${siteUrl}/klasa/${gradeNumber}`,
    changeFrequency: "weekly",
    priority: 0.8,
  }));

  const topicPages: MetadataRoute.Sitemap = (index?.topics ?? []).map((topic) => ({
    url: `${siteUrl}/dzial/${topic.id}`,
    changeFrequency: "weekly",
    priority: 0.75,
  }));

  const lessonPages: MetadataRoute.Sitemap = (index?.lessons ?? []).map((lesson) => ({
    url: `${siteUrl}/lekcja/${lesson.id}`,
    changeFrequency: "monthly",
    priority: 0.7,
  }));

  const maturaPages: MetadataRoute.Sitemap = [
    { url: siteUrl + "/matura", changeFrequency: "monthly", priority: 0.8 },
    { url: siteUrl + "/matura/trening", changeFrequency: "weekly", priority: 0.85 },
    ...maturaGrades.map((grade) => ({ url: siteUrl + "/matura/klasa/" + grade, changeFrequency: "monthly" as const, priority: 0.7 })),
    ...maturaLessons.map((lesson) => ({ url: siteUrl + "/matura/lekcja/" + lesson.slug, changeFrequency: "monthly" as const, priority: 0.65 })),
  ];
  return [...pages, ...gradePages, ...topicPages, ...lessonPages, ...maturaPages];
}

