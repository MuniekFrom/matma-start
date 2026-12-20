import { AchievementCollection, AnswerResult, AuthUser, DailyPlan, Exercise, Grade, Lesson, LessonProgressItem, MistakeNotebook, PointSummary, ProfileProgress, Topic } from "./types";

export const API_URL = (process.env.EXPO_PUBLIC_API_URL ?? "https://api.matmastart.pl").replace(/\/+$/, "");
type CsrfData = { headerName: string; parameterName: string; token: string };
let csrfData: CsrfData | null = null;

export class ApiError extends Error {
  constructor(message: string, readonly status: number) { super(message); this.name = "ApiError"; }
}
export function resetCsrfToken() { csrfData = null; }

async function getCsrfData(): Promise<CsrfData> {
  if (csrfData) return csrfData;
  const response = await fetch(`${API_URL}/api/auth/csrf`, { credentials: "include", headers: { Accept: "application/json" } });
  if (!response.ok) throw new ApiError("Nie udało się przygotować bezpiecznego połączenia.", response.status);
  csrfData = await response.json() as CsrfData;
  return csrfData;
}

export async function apiRequest<T>(path: string, options?: RequestInit): Promise<T> {
  const method = (options?.method ?? "GET").toUpperCase();
  const headers = new Headers(options?.headers);
  headers.set("Accept", "application/json");
  if (options?.body && !headers.has("Content-Type")) headers.set("Content-Type", "application/json");
  if (!["GET", "HEAD", "OPTIONS"].includes(method)) {
    const csrf = await getCsrfData();
    headers.set(csrf.headerName, csrf.token);
  }
  const response = await fetch(`${API_URL}${path}`, { ...options, method, headers, credentials: "include" });
  if (!response.ok) {
    const body = await response.json().catch(() => null) as { message?: string } | null;
    throw new ApiError(body?.message ?? `Serwer zwrócił błąd ${response.status}.`, response.status);
  }
  if (response.status === 204) return undefined as T;
  return response.json() as Promise<T>;
}

export const authApi = {
  me: () => apiRequest<AuthUser>("/api/auth/me"),
  login: async (identifier: string, password: string) => {
    const body = new URLSearchParams({ identifier, password }).toString();
    const result = await apiRequest<{ authenticated: boolean; requiresAdminCode?: boolean; challengeId?: string; maskedEmail?: string }>("/api/auth/login", {
      method: "POST", headers: { "Content-Type": "application/x-www-form-urlencoded" }, body,
    });
    resetCsrfToken();
    return result;
  },
  verifyAdminCode: async (challengeId: string, code: string) => {
    await apiRequest<{ message: string }>("/api/auth/admin-code", { method: "POST", body: JSON.stringify({ challengeId, code }) });
    resetCsrfToken();
    return authApi.me();
  },
  logout: async () => {
    resetCsrfToken();
    await apiRequest<{ authenticated: boolean }>("/api/auth/logout", { method: "POST" });
    resetCsrfToken();
  },
  dashboard: () => apiRequest<ProfileProgress>("/api/progress/dashboard"),
  achievements: () => apiRequest<AchievementCollection>("/api/achievements"),
  points: () => apiRequest<PointSummary>("/api/points"),
  today: () => apiRequest<DailyPlan>("/api/progress/today"),
  mistakes: (status: "ACTIVE" | "RESOLVED" | "ALL") => apiRequest<MistakeNotebook>(`/api/mistake-notebook?status=${status}`),
  updateMistake: (entryId: number, resolved: boolean) => apiRequest<void>(`/api/mistake-notebook/${entryId}/${resolved ? "reopen" : "resolve"}`, { method: "POST", ...(resolved ? {} : { body: "{}" }) }),
  updateShowcase: (achievementIds: string[]) => apiRequest<AchievementCollection>("/api/achievements/showcase", { method: "PUT", body: JSON.stringify({ achievementIds }) }),
  deleteAccount: async (currentPassword: string) => {
    await apiRequest<void>("/api/profile/account", { method: "DELETE", body: JSON.stringify({ currentPassword, confirmation: "USUŃ KONTO" }) });
    resetCsrfToken();
  },
};

export const curriculumApi = {
  grades: (signal?: AbortSignal) => apiRequest<Grade[]>("/api/grades", { signal }),
  topics: (gradeNumber: number, signal?: AbortSignal) => apiRequest<Topic[]>(`/api/grades/${gradeNumber}/topics`, { signal }),
  topic: (topicId: string, signal?: AbortSignal) => apiRequest<Topic>(`/api/topics/${encodeURIComponent(topicId)}`, { signal }),
  lessons: (topicId: string, signal?: AbortSignal) => apiRequest<Lesson[]>(`/api/topics/${encodeURIComponent(topicId)}/lessons`, { signal }),
  lesson: (lessonId: string, signal?: AbortSignal) => apiRequest<Lesson>(`/api/lessons/${encodeURIComponent(lessonId)}`, { signal }),
  exercises: (lessonId: string, session: string, signal?: AbortSignal, exerciseId?: string) => apiRequest<Exercise[]>(`/api/lessons/${encodeURIComponent(lessonId)}/exercises?mode=ADAPTIVE&session=${encodeURIComponent(session)}${exerciseId ? `&exerciseId=${encodeURIComponent(exerciseId)}` : ""}`, { signal }),
  checkAnswer: (exerciseId: string, answer: string, attemptNumber: number, hintUsed: boolean) => apiRequest<AnswerResult>(`/api/exercises/${encodeURIComponent(exerciseId)}/check`, { method: "POST", body: JSON.stringify({ answer, attemptNumber, hintUsed, solutionRevealed: false }) }),
  saveResume: (lessonId: string, exercise: Exercise, exerciseNumber: number, totalExercises: number) => apiRequest(`/api/progress/resume/lessons/${encodeURIComponent(lessonId)}`, { method: "PUT", body: JSON.stringify({ exerciseId: exercise.id, exerciseNumber, totalExercises, difficultyMode: "ADAPTIVE" }) }),
  completeLesson: (lessonId: string, data: { totalExercises: number; correctAnswers: number; firstTryAnswers: number; assistedAnswers: number; exerciseIds: string[] }) => apiRequest<LessonProgressItem>(`/api/progress/lessons/${encodeURIComponent(lessonId)}/complete`, { method: "POST", body: JSON.stringify({ difficultyMode: "ADAPTIVE", reviewAnswers: data.totalExercises - data.correctAnswers, ...data }) }),
};

export function friendlyError(reason: unknown): string {
  if (reason instanceof ApiError) return reason.message;
  if (reason instanceof Error && reason.name === "AbortError") return "";
  return "Nie udało się połączyć z MatmaStart. Sprawdź internet i spróbuj ponownie.";
}


