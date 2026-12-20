const configuredApiUrl = process.env.NEXT_PUBLIC_API_URL?.trim();

if (!configuredApiUrl && process.env.NODE_ENV === "production") {
  throw new Error("Brakuje NEXT_PUBLIC_API_URL w produkcyjnej konfiguracji frontendu.");
}

export const API_URL = (configuredApiUrl ?? "http://localhost:8080").replace(/\/+$/, "");

export type Topic = {
  id: string;
  gradeNumber: number;
  title: string;
  description: string;
  lessonCount: number;
  exerciseCount: number;
};

export type Lesson = {
  id: string;
  topicId: string;
  title: string;
  introduction: string;
  steps: string[];
  example: string;
  examples: string[];
  goal: string;
  remember: string;
  commonMistake: string;
  prerequisites: string[];
  conceptExplanation: string;
  keyTerms: { term: string; definition: string }[];
  realLifeContext: string;
  whyItWorks: string;
  quickCheck: { question: string; answer: string };
  exerciseCount: number;
};

export type Exercise = {
  id: string;
  topicId: string;
  lessonId?: string;
  exerciseType?: "PRACTICE" | "TEST";
  instruction: string;
  question: string;
  difficulty: "EASY" | "MEDIUM" | "HARD";
  hint: string;
  answerType: "TEXT" | "FRACTION";
};

export type AnswerResult = {
  exerciseId: string;
  correct: boolean;
  message: string;
  explanation: string;
};

export type AuthUser = {
  id: number;
  email: string;
  nickname: string;
  gradeNumber: number | null;
  role: "STUDENT" | "PARENT" | "ADMIN" | "TUTOR";
  emailVerified: boolean;
  guardianManaged: boolean;
  parentalConsentStatus: "NOT_REQUIRED" | "PENDING" | "CONSENTED" | "WITHDRAWN";
  adminTwoFactorEnabled: boolean;
  publicProfileEnabled: boolean;
};

async function responseError(response: Response, fallback: string) {
  const body: unknown = await response.json().catch(() => null);
  const message = body && typeof body === "object" && "message" in body ? body.message : null;
  return new Error(typeof message === "string" && message.trim() ? message : fallback);
}

export async function downloadAccountData(): Promise<Blob> {
  const response = await fetch(`${API_URL}/api/profile/data-export`, { credentials: "include" });
  if (!response.ok) {
    throw await responseError(response, "Nie udało się przygotować danych.");
  }
  return response.blob();
}

export type LessonProgressItem = {
  lessonId: string;
  lessonTitle: string;
  topicId: string;
  latestDifficultyMode: "ADAPTIVE" | "EASY" | "MEDIUM" | "HARD" | "LIFE" | "ERROR";
  bestScorePercent: number;
  sessionsCompleted: number;
  updatedAt: string;
  reward?: LearningReward | null;
};

export type TopicResultItem = {
  topicId: string;
  topicTitle: string;
  gradeNumber: number;
  bestScorePercent: number;
  medal: "GOLD" | "SILVER" | "BRONZE" | "NONE";
  attempts: number;
  updatedAt: string;
  reward?: LearningReward | null;
};

export type LearningReward = {
  pointsAwarded: number;
  totalPoints: number;
  level: number;
  levelUp: boolean;
  reasons: string[];
};

export type PointEvent = {
  id: number;
  type: string;
  sourceLabel: string;
  points: number;
  title: string;
  description: string;
  earnedAt: string;
};

export type PointSourceSummary = {
  type: string;
  label: string;
  points: number;
};

export type PointSummary = {
  totalPoints: number;
  level: number;
  levelTitle: string;
  currentLevelStartPoints: number;
  nextLevelPoints: number;
  pointsIntoLevel: number;
  pointsToNextLevel: number;
  levelProgressPercent: number;
  sources: PointSourceSummary[];
  history: PointEvent[];
};

export type ActivityDay = {
  date: string;
  active: boolean;
  exerciseAttempts: number;
  correctAttempts: number;
  completedLessons: number;
  completedTests: number;
};

export type LearningStreak = {
  currentStreak: number;
  longestStreak: number;
  activeToday: boolean;
  todayExerciseAttempts: number;
  recentDays: ActivityDay[];
};

export type LearningResume = {
  lessonId: string;
  lessonTitle: string;
  topicId: string;
  exerciseId: string;
  exerciseNumber: number;
  totalExercises: number;
  difficultyMode: "ADAPTIVE" | "EASY" | "MEDIUM" | "HARD" | "LIFE" | "ERROR";
  updatedAt: string;
};

export type DailyPlanTask = {
  number: number;
  exerciseId: string;
  topicId: string;
  topicTitle: string;
  lessonId: string;
  lessonTitle: string;
  exerciseNumber: number;
  source: "MISTAKE" | "SPACED_REVIEW" | "DIAGNOSTIC" | "CURRENT" | "REVIEW";
  sourceLabel: string;
  reason: string;
  instruction: string;
  question: string;
  difficulty: "EASY" | "MEDIUM" | "HARD";
  answerType: "TEXT" | "FRACTION";
  reviewIntervalDays: number | null;
  nextReviewDate: string | null;
  completed: boolean;
  correctToday: boolean;
};

export type DailyPlan = {
  date: string;
  gradeNumber: number | null;
  requiresGrade: boolean;
  totalTasks: number;
  completedTasks: number;
  correctTasks: number;
  estimatedMinutes: number;
  summary: string;
  tasks: DailyPlanTask[];
};

export type TopicMastery = {
  topicId: string;
  topicTitle: string;
  gradeNumber: number;
  status: "MASTERED" | "PRACTICING" | "REVIEW" | "NOT_STARTED";
  masteryScore: number;
  completedLessons: number;
  totalLessons: number;
  lastPracticedAt: string | null;
};

export type ProfileProgress = {
  user: AuthUser;
  completedLessons: number;
  totalLessons: number;
  exerciseAttempts: number;
  correctAttempts: number;
  completedTests: number;
  goldMedals: number;
  silverMedals: number;
  bronzeMedals: number;
  streak: LearningStreak;
  resume: LearningResume | null;
  topicMastery: TopicMastery[];
  recentLessons: LessonProgressItem[];
  recentTests: TopicResultItem[];
};

export type ProgressMapStatus = "NOT_STARTED" | "LEARNING" | "REVIEW" | "MASTERED" | "EXPERT";

export type ProgressMapLesson = {
  lessonId: string;
  lessonTitle: string;
  lessonNumber: number;
  status: ProgressMapStatus;
  bestScorePercent: number;
  sessionsCompleted: number;
  lastPracticedAt: string | null;
};

export type ProgressMapTopic = {
  topicId: string;
  topicTitle: string;
  topicNumber: number;
  status: ProgressMapStatus;
  masteryScore: number;
  completedLessons: number;
  totalLessons: number;
  bestTestScorePercent: number | null;
  lessons: ProgressMapLesson[];
};

export type ProgressMap = {
  gradeNumber: number;
  progressPercent: number;
  completedLessons: number;
  totalLessons: number;
  notStartedLessons: number;
  learningLessons: number;
  reviewLessons: number;
  masteredLessons: number;
  expertLessons: number;
  recommendedTopicId: string | null;
  recommendedLessonId: string | null;
  recommendedLessonTitle: string | null;
  recommendation: string;
  topics: ProgressMapTopic[];
};

export type AchievementTier = "BRONZE" | "SILVER" | "GOLD" | "DIAMOND";

export type Achievement = {
  id: string;
  series: string;
  seriesTitle: string;
  level: number;
  tier: AchievementTier;
  title: string;
  description: string;
  icon: string;
  requirement: number;
  currentValue: number;
  progressPercent: number;
  earned: boolean;
  selected: boolean;
};

export type AchievementCollection = {
  earnedCount: number;
  totalCount: number;
  collectionProgressPercent: number;
  selectedCount: number;
  selectionLimit: number;
  achievements: Achievement[];
};

export type DiagnosticQuestion = {
  number: number;
  exerciseId: string;
  topicId: string;
  topicTitle: string;
  instruction: string;
  question: string;
  difficulty: "EASY" | "MEDIUM" | "HARD";
  answerType: "TEXT" | "FRACTION";
};

export type DiagnosticStart = {
  sessionId: number;
  gradeNumber: number;
  questionCount: number;
  estimatedMinutes: number;
  startedAt: string;
  questions: DiagnosticQuestion[];
};

export type DiagnosticTopicResult = {
  topicId: string;
  topicTitle: string;
  status: "STRONG" | "REVIEW" | "LEARN";
  masteryScore: number;
  correctAnswers: number;
  totalQuestions: number;
  confidence: "HIGH" | "MEDIUM" | "INITIAL";
  recommendedLessonId: string | null;
  recommendedLessonTitle: string | null;
};

export type DiagnosticAnswerReview = {
  number: number;
  exerciseId: string;
  topicId: string;
  topicTitle: string;
  lessonId: string | null;
  question: string;
  submittedAnswer: string;
  correct: boolean;
  explanation: string;
};

export type DiagnosticReport = {
  sessionId: number;
  gradeNumber: number;
  questionCount: number;
  correctAnswers: number;
  summary: string;
  firstStepTopicId: string | null;
  firstStepLessonId: string | null;
  firstStepLessonTitle: string | null;
  completedAt: string;
  topicResults: DiagnosticTopicResult[];
  answerReview: DiagnosticAnswerReview[];
};

export type MistakeNotebookEntry = {
  id: number;
  gradeNumber: number;
  topicId: string;
  topicTitle: string;
  lessonId: string | null;
  lessonTitle: string | null;
  exerciseId: string;
  instruction: string;
  question: string;
  difficulty: "EASY" | "MEDIUM" | "HARD";
  answerType: "TEXT" | "FRACTION";
  submittedAnswer: string;
  correctAnswer: string;
  mistakeExplanation: string;
  solutionExplanation: string;
  mistakeCount: number;
  source: "PRACTICE" | "FINAL_TEST" | "DIAGNOSTIC";
  firstMistakeAt: string;
  lastMistakeAt: string;
  resolved: boolean;
  resolvedAt: string | null;
  similarExerciseId: string | null;
  similarLessonId: string | null;
  similarExerciseNumber: number | null;
};

export type MistakeNotebook = {
  activeCount: number;
  resolvedCount: number;
  totalMistakes: number;
  recoveryRate: number;
  entries: MistakeNotebookEntry[];
};

export type AdminUser = AuthUser & {
  enabled: boolean;
  createdAt: string;
  updatedAt: string;
};

export type AdminUsersResponse = {
  users: AdminUser[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
};

export type AdminOverview = {
  totalUsers: number;
  activeUsers: number;
  students: number;
  admins: number;
  parents: number;
  tutors: number;
};

export type AdminMathHelpFeedback = {
  id: number;
  requestId: number;
  userId: number;
  nickname: string;
  email: string;
  type: "WRONG_ANSWER" | "UNCLEAR_EXPLANATION" | "UNSUPPORTED_TYPE";
  typeLabel: string;
  question: string;
  givenAnswer: string;
  comment: string | null;
  reportedAt: string;
  updatedAt: string;
};

export type AdminMathHelpFeedbackPage = {
  reports: AdminMathHelpFeedback[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  totalReports: number;
};

export type AdminContentOverview = {
  topics: number;
  lessons: number;
  exercises: number;
  draftExercises: number;
  verifiedExercises: number;
  publishedExercises: number;
  qualityIssues: number;
};

export type AdminLessonContent = {
  id: string;
  topicId: string;
  gradeNumber: number;
  sortOrder: number;
  title: string;
  introduction: string;
  steps: string[];
  examples: string[];
  prerequisites: string[];
  conceptExplanation: string;
  keyTerms: { term: string; definition: string }[];
  realLifeContext: string;
  whyItWorks: string;
  quickCheckQuestion: string;
  quickCheckAnswer: string;
  exerciseCount: number;
};

export type AdminExerciseContent = {
  id: string;
  topicId: string;
  lessonId: string;
  sortOrder: number;
  exerciseType: "PRACTICE" | "TEST";
  instruction: string;
  question: string;
  difficulty: "EASY" | "MEDIUM" | "HARD";
  hint: string;
  acceptedAnswers: string[];
  explanation: string;
  qualityStatus: "DRAFT" | "VERIFIED" | "PUBLISHED";
  qualityComplete: boolean;
  qualityIssues: string[];
};

type CsrfData = { headerName: string; parameterName: string; token: string };
let csrfData: CsrfData | null = null;

async function getCsrfData(): Promise<CsrfData> {
  if (csrfData) return csrfData;
  const response = await fetch(`${API_URL}/api/auth/csrf`, { credentials: "include" });
  if (!response.ok) throw new Error("Nie udało się przygotować bezpiecznego formularza.");
  csrfData = await response.json() as CsrfData;
  return csrfData;
}

export function resetCsrfToken() {
  csrfData = null;
}

export async function api<T>(path: string, options?: RequestInit): Promise<T> {
  const method = (options?.method ?? "GET").toUpperCase();
  const headers = new Headers(options?.headers);
  if (!["GET", "HEAD", "OPTIONS"].includes(method)) {
    const csrf = await getCsrfData();
    headers.set(csrf.headerName, csrf.token);
  }

  const response = await fetch(`${API_URL}${path}`, {
    ...options,
    method,
    headers,
    credentials: "include",
  });
  if (!response.ok) {
    throw await responseError(response, "Nie udało się wykonać operacji.");
  }
  if (response.status === 204) return undefined as T;
  return response.json() as Promise<T>;
}
