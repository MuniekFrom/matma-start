export type Grade = { number: number; name: string };
export type Topic = { id: string; gradeNumber: number; title: string; description: string; lessonCount: number; exerciseCount: number };
export type KeyTerm = { term: string; definition: string };
export type Lesson = {
  id: string; topicId: string; title: string; introduction: string; steps: string[]; example: string; examples: string[];
  goal: string; remember: string; commonMistake: string; prerequisites: string[]; conceptExplanation: string;
  keyTerms: KeyTerm[]; realLifeContext: string; whyItWorks: string; quickCheck: { question: string; answer: string }; exerciseCount: number;
};
export type Exercise = {
  id: string; topicId: string; lessonId?: string; exerciseType?: "PRACTICE" | "TEST"; instruction: string; question: string;
  difficulty: "EASY" | "MEDIUM" | "HARD"; hint: string; answerType: "TEXT" | "FRACTION";
};
export type AnswerResult = { exerciseId: string; correct: boolean; message: string; explanation: string };
export type AuthUser = {
  id: number; email: string; nickname: string; gradeNumber: number | null; role: "STUDENT" | "PARENT" | "ADMIN" | "TUTOR";
  emailVerified: boolean; guardianManaged: boolean; parentalConsentStatus: "NOT_REQUIRED" | "PENDING" | "CONSENTED" | "WITHDRAWN";
  adminTwoFactorEnabled: boolean; publicProfileEnabled: boolean;
};
export type LearningReward = { pointsAwarded: number; totalPoints: number; level: number; levelUp: boolean; reasons: string[] };
export type LessonProgressItem = {
  lessonId: string; lessonTitle: string; topicId: string; latestDifficultyMode: "ADAPTIVE" | "EASY" | "MEDIUM" | "HARD";
  bestScorePercent: number; sessionsCompleted: number; updatedAt: string; reward?: LearningReward | null;
};
export type ProfileProgress = {
  user: AuthUser; completedLessons: number; totalLessons: number; exerciseAttempts: number; correctAttempts: number; completedTests: number;
  goldMedals: number; silverMedals: number; bronzeMedals: number;
  streak: { currentStreak: number; longestStreak: number; activeToday: boolean; todayExerciseAttempts: number; recentDays: unknown[] };
  resume: { lessonId: string; lessonTitle: string; topicId: string; exerciseId: string; exerciseNumber: number; totalExercises: number; difficultyMode: string; updatedAt: string } | null;
  topicMastery: unknown[]; recentLessons: LessonProgressItem[]; recentTests: unknown[];
};
export type AchievementTier = "BRONZE" | "SILVER" | "GOLD" | "DIAMOND";
export type Achievement = {
  id: string; series: string; seriesTitle: string; level: number; tier: AchievementTier; title: string; description: string; icon: string;
  requirement: number; currentValue: number; progressPercent: number; earned: boolean; selected: boolean;
};
export type AchievementCollection = { earnedCount: number; totalCount: number; collectionProgressPercent: number; selectedCount: number; selectionLimit: number; achievements: Achievement[] };
export type PointEvent = { id: number; type: string; sourceLabel: string; points: number; title: string; description: string; earnedAt: string };
export type PointSummary = { totalPoints: number; level: number; levelTitle: string; currentLevelStartPoints: number; nextLevelPoints: number; pointsIntoLevel: number; pointsToNextLevel: number; levelProgressPercent: number; sources: { type: string; label: string; points: number }[]; history: PointEvent[] };
export type MistakeNotebookEntry = {
  id: number; gradeNumber: number; topicId: string; topicTitle: string; lessonId: string | null; lessonTitle: string | null; exerciseId: string;
  instruction: string; question: string; difficulty: "EASY" | "MEDIUM" | "HARD"; answerType: "TEXT" | "FRACTION";
  submittedAnswer: string; correctAnswer: string; mistakeExplanation: string; solutionExplanation: string; mistakeCount: number;
  source: "PRACTICE" | "FINAL_TEST" | "DIAGNOSTIC"; firstMistakeAt: string; lastMistakeAt: string; resolved: boolean; resolvedAt: string | null;
  similarExerciseId: string | null; similarLessonId: string | null; similarExerciseNumber: number | null;
};
export type MistakeNotebook = { activeCount: number; resolvedCount: number; totalMistakes: number; recoveryRate: number; entries: MistakeNotebookEntry[] };
export type DailyPlanTask = {
  number: number; exerciseId: string; topicId: string; topicTitle: string; lessonId: string; lessonTitle: string; exerciseNumber: number;
  source: "MISTAKE" | "SPACED_REVIEW" | "DIAGNOSTIC" | "CURRENT" | "REVIEW"; sourceLabel: string; reason: string;
  instruction: string; question: string; difficulty: "EASY" | "MEDIUM" | "HARD"; answerType: "TEXT" | "FRACTION";
  reviewIntervalDays: number | null; nextReviewDate: string | null; completed: boolean; correctToday: boolean;
};
export type DailyPlan = { date: string; gradeNumber: number | null; requiresGrade: boolean; totalTasks: number; completedTasks: number; correctTasks: number; estimatedMinutes: number; summary: string; tasks: DailyPlanTask[] };
export type AppRoute =
  | { name: "home" }
  | { name: "grade"; gradeNumber: number }
  | { name: "topic"; topic: Topic }
  | { name: "lesson"; lessonId: string; topicTitle: string }
  | { name: "practice"; lessonId: string; lessonTitle: string; exerciseId?: string }
  | { name: "account" }
  | { name: "lab" }
  | { name: "mistakes" }
  | { name: "medals" }
  | { name: "points" }
  | { name: "today" };
