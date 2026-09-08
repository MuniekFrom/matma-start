import { getLessonBundle } from "../../../lib/curriculum-seo";
import { getSearchGuide } from "../../../lib/search-guides";
import { SearchGuideContent } from "../../../components/SearchGuideContent";
import LessonView from "./LessonView";

export default async function LessonPage({ params }: { params: Promise<{ lessonId: string }> }) {
  const { lessonId } = await params;
  const bundle = await getLessonBundle(lessonId);
  const guide = bundle ? getSearchGuide(`/lekcja/${lessonId}`) : undefined;
  return (
    <LessonView lesson={bundle?.lesson ?? null} topic={bundle?.topic ?? null}
      heading={guide?.heading} introduction={guide?.introduction}>
      {guide && <SearchGuideContent guide={guide} />}
    </LessonView>
  );
}
