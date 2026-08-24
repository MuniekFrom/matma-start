import type { Metadata } from "next";
import { StructuredData } from "../../../components/StructuredData";
import { getGradeTopics } from "../../../lib/curriculum-seo";
import { breadcrumbs, detailMetadata, organization, typicalAgeRange, unavailableMetadata } from "../../../lib/seo";
import { getSiteUrl } from "../../../lib/site-url";

type GradeLayoutProps = {
  children: React.ReactNode;
  params: Promise<{ gradeNumber: string }>;
};

function description(gradeNumber: number, topicCount: number, lessonCount: number) {
  return `Matematyka dla klasy ${gradeNumber}: ${topicCount} działów i ${lessonCount} lekcji z prostymi wyjaśnieniami, przykładami krok po kroku oraz ćwiczeniami.`;
}

export async function generateMetadata({ params }: GradeLayoutProps): Promise<Metadata> {
  const gradeNumber = Number((await params).gradeNumber);
  const topics = await getGradeTopics(gradeNumber);
  if (!topics) return unavailableMetadata(`Matematyka klasa ${gradeNumber} | Matma Start`);

  const lessonCount = topics.reduce((sum, topic) => sum + topic.lessonCount, 0);
  return detailMetadata(
    `Matematyka klasa ${gradeNumber} – lekcje i zadania | Matma Start`,
    description(gradeNumber, topics.length, lessonCount),
    `${await getSiteUrl()}/klasa/${gradeNumber}`,
  );
}

export default async function GradeLayout({ children, params }: GradeLayoutProps) {
  const gradeNumber = Number((await params).gradeNumber);
  const [topics, siteUrl] = await Promise.all([getGradeTopics(gradeNumber), getSiteUrl()]);
  if (!topics) return children;

  const canonicalUrl = `${siteUrl}/klasa/${gradeNumber}`;
  const lessonCount = topics.reduce((sum, topic) => sum + topic.lessonCount, 0);
  const data = {
    "@context": "https://schema.org",
    "@graph": [
      {
        "@type": ["CollectionPage", "LearningResource"],
        "@id": `${canonicalUrl}#program`,
        url: canonicalUrl,
        name: `Matematyka – klasa ${gradeNumber}`,
        description: description(gradeNumber, topics.length, lessonCount),
        inLanguage: "pl-PL",
        educationalLevel: `Klasa ${gradeNumber} szkoły podstawowej`,
        typicalAgeRange: typicalAgeRange(gradeNumber),
        learningResourceType: "Program nauczania",
        teaches: topics.map((topic) => topic.title),
        isAccessibleForFree: true,
        provider: organization(),
        hasPart: topics.map((topic) => ({
          "@type": "LearningResource",
          name: topic.title,
          url: `${siteUrl}/dzial/${topic.id}`,
        })),
      },
      breadcrumbs([
        { name: "Start", url: siteUrl },
        { name: `Klasa ${gradeNumber}`, url: canonicalUrl },
      ]),
    ],
  };

  return <><StructuredData data={data} />{children}</>;
}
