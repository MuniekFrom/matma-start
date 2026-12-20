import { API_URL } from "./api";

export type PublicStatistics = {
  grades: number;
  topics: number;
  lessons: number;
  exercises: number;
};

export async function getPublicStatistics(): Promise<PublicStatistics | null> {
  try {
    const response = await fetch(`${API_URL}/api/statistics`, {
      cache: "no-store", signal: AbortSignal.timeout(1200),
    });
    if (!response.ok) return null;

    return await response.json() as PublicStatistics;
  } catch {
    return null;
  }
}
