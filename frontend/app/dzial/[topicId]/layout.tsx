import type { Metadata } from "next";
import { StructuredData } from "../../../components/StructuredData";
import { getTopicBundle } from "../../../lib/curriculum-seo";
import { breadcrumbs, detailMetadata, organization, typicalAgeRange, unavailableMetadata } from "../../../lib/seo";
import { getSearchGuide } from "../../../lib/search-guides";
import { getSiteUrl } from "../../../lib/site-url";

type TopicLayoutProps = {
  children: React.ReactNode;
  params: Promise<{ topicId: string }>;
};

function description(title: string, gradeNumber: number, lessonCount: number) {
  return `${title} – matematyka, klasa ${gradeNumber}. ${lessonCount} lekcji z wyjaśnieniami, przykładami krok po kroku, ćwiczeniami i testem działu.`;
}

export async function generateMetadata({ params }: TopicLayoutProps): Promise<Metadata> {
  const topicId = (await params).topicId;
  const bundle = await getTopicBundle(topicId);
  if (!bundle) return unavailableMetadata("Dział matematyki | Matma Start");

  const { topic, lessons } = bundle;
  const guide = getSearchGuide(`/dzial/${topicId}`);
  return detailMetadata(
    guide?.title ?? `${topic.title} – matematyka klasa ${topic.gradeNumber} | Matma Start`,
    guide?.description ?? description(topic.title, topic.gradeNumber, lessons.length),
    `${await getSiteUrl()}/dzial/${topic.id}`,
  );
}

export default async function TopicLayout({ children, params }: TopicLayoutProps) {
  const topicId = (await params).topicId;
  const [bundle, siteUrl] = await Promise.all([getTopicBundle(topicId), getSiteUrl()]);
  if (!bundle) return children;

  const { topic, lessons } = bundle;
  const canonicalUrl = `${siteUrl}/dzial/${topic.id}`;
  const guide = getSearchGuide(`/dzial/${topicId}`);
  const data = {
    "@context": "https://schema.org",
    "@graph": [
      {
        "@type": ["CollectionPage", "LearningResource"],
        "@id": `${canonicalUrl}#dzial`,
        url: canonicalUrl,
        name: guide?.heading ?? topic.title,
        description: guide?.description ?? topic.description,
        inLanguage: "pl-PL",
        educationalLevel: `Klasa ${topic.gradeNumber} szkoły podstawowej`,
        typicalAgeRange: typicalAgeRange(topic.gradeNumber),
        learningResourceType: "Dział matematyki",
        teaches: topic.title,
        isAccessibleForFree: true,
        provider: organization(),
        hasPart: lessons.map((lesson) => ({
          "@type": "LearningResource",
          name: lesson.title,
          description: lesson.introduction,
          url: `${siteUrl}/lekcja/${lesson.id}`,
        })),
      },
      breadcrumbs([
        { name: "Start", url: siteUrl },
        { name: `Klasa ${topic.gradeNumber}`, url: `${siteUrl}/klasa/${topic.gradeNumber}` },
        { name: topic.title, url: canonicalUrl },
      ]),
    ],
  };

  return <><StructuredData data={data} />{children}</>;
}
