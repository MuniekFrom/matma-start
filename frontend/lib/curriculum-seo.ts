import { cache } from "react";
import { API_URL, Lesson, Topic } from "./api";

export type SeoIndex = {
  grades: number[];
  topics: { id: string; gradeNumber: number }[];
  lessons: { id: string; topicId: string; gradeNumber: number; title: string }[];
};

async function publicApi<T>(path: string): Promise<T | null> {
  try {
    const response = await fetch(`${API_URL}${path}`, { cache: "no-store" });
    if (!response.ok) return null;
    return await response.json() as T;
  } catch {
    return null;
  }
}

export const getGradeTopics = cache((gradeNumber: number) =>
  publicApi<Topic[]>(`/api/grades/${gradeNumber}/topics`));

export const getTopicBundle = cache(async (topicId: string) => {
  const [topic, lessons] = await Promise.all([
    publicApi<Topic>(`/api/topics/${topicId}`),
    publicApi<Lesson[]>(`/api/topics/${topicId}/lessons`),
  ]);
  return topic && lessons ? { topic, lessons } : null;
});

export const getLessonBundle = cache(async (lessonId: string) => {
  const lesson = await publicApi<Lesson>(`/api/lessons/${lessonId}`);
  if (!lesson) return null;
  const topic = await publicApi<Topic>(`/api/topics/${lesson.topicId}`);
  return topic ? { lesson, topic } : null;
});

export const getSeoIndex = cache(() => publicApi<SeoIndex>("/api/seo/index"));
