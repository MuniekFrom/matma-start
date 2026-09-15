export type DailyChallenge = {
  date: string;
  nextRefreshAt: string;
  gradeNumber: number | null;
  requiresGrade: boolean;
  completed: boolean;
  currentStreak: number;
  bestStreak: number;
  recentCompletedDates: string[];
  task: {
    exerciseId: string;
    lessonId: string;
    lessonTitle: string;
    instruction: string;
    question: string;
    hint: string;
    difficulty: string;
  } | null;
  explanation: string | null;
};

export type DailySubmission = { challenge: DailyChallenge; correct: boolean; message: string };
