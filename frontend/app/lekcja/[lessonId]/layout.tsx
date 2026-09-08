import type { Metadata } from "next";
import { StructuredData } from "../../../components/StructuredData";
import { getLessonBundle } from "../../../lib/curriculum-seo";
import { breadcrumbs, detailMetadata, organization, typicalAgeRange, unavailableMetadata } from "../../../lib/seo";
import { getSearchGuide } from "../../../lib/search-guides";
import { getSiteUrl } from "../../../lib/site-url";

type LessonLayoutProps = {
  children: React.ReactNode;
  params: Promise<{ lessonId: string }>;
};

function description(title: string, introduction: string, gradeNumber: number) {
  const summary = `${title} – matematyka, klasa ${gradeNumber}. ${introduction}`;
  return summary.length > 158 ? `${summary.slice(0, 155).trimEnd()}…` : summary;
}

export async function generateMetadata({ params }: LessonLayoutProps): Promise<Metadata> {
  const lessonId = (await params).lessonId;
  const bundle = await getLessonBundle(lessonId);
  if (!bundle) return unavailableMetadata("Lekcja matematyki | Matma Start");

  const { lesson, topic } = bundle;
  const guide = getSearchGuide(`/lekcja/${lessonId}`);
  return detailMetadata(
    guide?.title ?? `${lesson.title} – klasa ${topic.gradeNumber} | Matma Start`,
    guide?.description ?? description(lesson.title, lesson.introduction, topic.gradeNumber),
    `${await getSiteUrl()}/lekcja/${lesson.id}`,
  );
}

export default async function LessonLayout({ children, params }: LessonLayoutProps) {
  const lessonId = (await params).lessonId;
  const [bundle, siteUrl] = await Promise.all([getLessonBundle(lessonId), getSiteUrl()]);
  if (!bundle) return children;

  const { lesson, topic } = bundle;
  const canonicalUrl = `${siteUrl}/lekcja/${lesson.id}`;
  const guide = getSearchGuide(`/lekcja/${lessonId}`);
  const data = {
    "@context": "https://schema.org",
    "@graph": [
      {
        "@type": ["WebPage", "LearningResource"],
        "@id": `${canonicalUrl}#lekcja`,
        url: canonicalUrl,
        name: guide?.heading ?? lesson.title,
        description: guide?.description ?? lesson.introduction,
        inLanguage: "pl-PL",
        educationalLevel: `Klasa ${topic.gradeNumber} szkoły podstawowej`,
        typicalAgeRange: typicalAgeRange(topic.gradeNumber),
        learningResourceType: "Lekcja matematyki",
        educationalUse: ["nauka", "powtórka", "ćwiczenia"],
        interactivityType: "mixed",
        teaches: lesson.goal,
        competencyRequired: lesson.prerequisites,
        timeRequired: "PT20M",
        isAccessibleForFree: true,
        isFamilyFriendly: true,
        about: { "@type": "Thing", name: topic.title },
        provider: organization(),
      },
      breadcrumbs([
        { name: "Start", url: siteUrl },
        { name: `Klasa ${topic.gradeNumber}`, url: `${siteUrl}/klasa/${topic.gradeNumber}` },
        { name: topic.title, url: `${siteUrl}/dzial/${topic.id}` },
        { name: lesson.title, url: canonicalUrl },
      ]),
    ],
  };

  return <><StructuredData data={data} />{children}</>;
}
