import { maturaLessons, type MaturaLesson, type MaturaLevel } from "./matura-curriculum.ts";
import { maturaTableOfContents } from "./matura-table-of-contents.ts";

export type MaturaTaskDifficulty = "łatwe" | "średnie" | "trudne";
export type MaturaTrainingMode = "plan" | "diagnoza" | "arkusz" | "zestaw" | "powtórka";
export type MistakeCategory = "RACHUNEK" | "WZOR" | "METODA" | "POLECENIE" | "UZASADNIENIE";

export type MaturaTask = {
  id: string;
  lessonSlug: string;
  lessonTitle: string;
  grade: 1 | 2 | 3 | 4;
  level: MaturaLevel;
  chapterId: string;
  chapterTitle: string;
  question: string;
  options: string[];
  answer: string;
  explanation: string;
  difficulty: MaturaTaskDifficulty;
  points: number;
  hints: [string, string, string];
};

export type MaturaAttempt = {
  taskId: string;
  selected: string;
  correct: boolean;
  mode: MaturaTrainingMode;
  hintsUsed: number;
  answeredAt: string;
};

export type MaturaMistake = {
  taskId: string;
  category: MistakeCategory;
  createdAt: string;
  reviewAfter: string;
  resolvedAt: string | null;
};

export type MaturaDiagnosticResult = {
  completedAt: string;
  level: MaturaLevel;
  correct: number;
  total: number;
  percent: number;
  taskIds: string[];
  answers: Record<string, string>;
  weakestChapterIds: string[];
};

export type MaturaExamResult = {
  completedAt: string;
  level: MaturaLevel;
  correct: number;
  total: number;
  points: number;
  maxPoints: number;
  percent: number;
  durationSeconds: number;
};

export type MaturaTrainingState = {
  version: 1;
  updatedAt: string;
  level: MaturaLevel;
  examDate: string;
  studyDays: number[];
  revisionMode: "regular" | "30dni" | "7dni" | "ostatni-dzien" | "pulapki";
  attempts: MaturaAttempt[];
  mistakes: MaturaMistake[];
  diagnostics: MaturaDiagnosticResult[];
  exams: MaturaExamResult[];
  activityDates: string[];
  reasoningCompleted: string[];
  formulasMastered: string[];
  learnedLessonSlugs: string[];
};

export type MaturaDomain = {
  id: string;
  title: string;
  level: MaturaLevel;
  grade: 1 | 2 | 3 | 4;
  taskCount: number;
};

export type MaturaDomainProgress = MaturaDomain & {
  attempts: number;
  correct: number;
  uniqueTasks: number;
  mastery: number;
};

const chapterByLesson = new Map<string, { id: string; title: string }>();
for (const grade of [1, 2, 3, 4] as const) {
  for (const level of ["podstawa", "rozszerzenie"] as const) {
    for (const chapter of maturaTableOfContents[grade][level]) {
      for (const slug of chapter.lessonSlugs) {
        chapterByLesson.set(slug, {
          id: `${level}-${grade}-${chapter.id}`,
          title: chapter.title,
        });
      }
    }
  }
}

export type MaturaLearningLesson = MaturaLesson & { chapterId: string; chapterTitle: string };

export const maturaLearningLessons: MaturaLearningLesson[] = maturaLessons.map((lesson) => {
  const chapter = chapterByLesson.get(lesson.slug);
  if (!chapter) throw new Error(`Lekcja ${lesson.slug} nie ma działu maturalnego.`);
  return { ...lesson, chapterId: chapter.id, chapterTitle: chapter.title };
});

export function learningLessonsForLevel(level: MaturaLevel) {
  return maturaLearningLessons.filter((lesson) => level === "rozszerzenie" || lesson.level === "podstawa");
}

export const maturaTaskBank: MaturaTask[] = maturaLessons.flatMap((lesson) => {
  const chapter = chapterByLesson.get(lesson.slug);
  if (!chapter) throw new Error(`Lekcja ${lesson.slug} nie ma działu maturalnego.`);
  return lesson.practices.map((practice, index) => ({
    id: `${lesson.slug}-${index + 1}`,
    lessonSlug: lesson.slug,
    lessonTitle: lesson.title,
    grade: lesson.grade,
    level: lesson.level,
    chapterId: chapter.id,
    chapterTitle: chapter.title,
    question: practice.question,
    options: practice.options,
    answer: practice.answer,
    explanation: practice.explanation,
    difficulty: (["łatwe", "średnie", "trudne"] as const)[index],
    points: index === 2 ? 2 : 1,
    hints: [lesson.intro, lesson.rule, lesson.example.steps[0]],
  }));
});

export const formulaCards = [
  { id: "kwadrat-sumy", group: "Algebra", title: "Kwadrat sumy", formula: "(a + b)² = a² + 2ab + b²", usage: "Rozwijanie wyrażeń i rozkład na czynniki." },
  { id: "roznica-kwadratow", group: "Algebra", title: "Różnica kwadratów", formula: "a² − b² = (a − b)(a + b)", usage: "Równania i upraszczanie wyrażeń." },
  { id: "delta", group: "Funkcja kwadratowa", title: "Wyróżnik", formula: "Δ = b² − 4ac", usage: "Liczba i wartości miejsc zerowych trójmianu." },
  { id: "wierzcholek", group: "Funkcja kwadratowa", title: "Wierzchołek paraboli", formula: "p = −b/(2a), q = −Δ/(4a)", usage: "Największa i najmniejsza wartość funkcji." },
  { id: "ciag-arytmetyczny", group: "Ciągi", title: "Ciąg arytmetyczny", formula: "aₙ = a₁ + (n − 1)r", usage: "Wyznaczanie dowolnego wyrazu ciągu." },
  { id: "suma-arytmetycznego", group: "Ciągi", title: "Suma ciągu arytmetycznego", formula: "Sₙ = n(a₁ + aₙ)/2", usage: "Suma pierwszych n wyrazów." },
  { id: "ciag-geometryczny", group: "Ciągi", title: "Ciąg geometryczny", formula: "aₙ = a₁ · qⁿ⁻¹", usage: "Procent składany i zmiany wykładnicze." },
  { id: "pitagoras", group: "Geometria", title: "Twierdzenie Pitagorasa", formula: "a² + b² = c²", usage: "Trójkąt prostokątny i odległość punktów." },
  { id: "pole-trojkata", group: "Geometria", title: "Pole z sinusem", formula: "P = ½ab · sin γ", usage: "Dwa boki i kąt między nimi." },
  { id: "sinusy", group: "Trygonometria", title: "Twierdzenie sinusów", formula: "a/sin α = b/sin β = c/sin γ", usage: "Rozwiązywanie dowolnych trójkątów." },
  { id: "odleglosc", group: "Geometria analityczna", title: "Odległość punktów", formula: "d = √((x₂−x₁)² + (y₂−y₁)²)", usage: "Długość odcinka w układzie współrzędnych." },
  { id: "walec", group: "Stereometria", title: "Objętość walca", formula: "V = πr²h", usage: "Objętość bryły o podstawie koła." },
  { id: "kombinacje", group: "Kombinatoryka", title: "Kombinacje", formula: "C(n,k) = n!/(k!(n−k)!)", usage: "Wybór bez uwzględniania kolejności." },
  { id: "prawdopodobienstwo", group: "Prawdopodobieństwo", title: "Model klasyczny", formula: "P(A) = |A|/|Ω|", usage: "Jednakowo prawdopodobne wyniki." },
  { id: "warunkowe", group: "Prawdopodobieństwo", title: "Prawdopodobieństwo warunkowe", formula: "P(A|B) = P(A∩B)/P(B)", usage: "Gdy wiadomo, że zaszło zdarzenie B." },
  { id: "pochodna", group: "Analiza", title: "Pochodna potęgi", formula: "(xⁿ)' = n·xⁿ⁻¹", usage: "Monotoniczność i optymalizacja na rozszerzeniu." },
] as const;

export const reasoningChallenges = [
  { id: "dowod-parzystosc", level: "podstawa", title: "Uzasadnij parzystość", task: "Wykaż, że suma dwóch kolejnych liczb nieparzystych jest parzysta.", steps: ["Zapisz liczby jako 2k+1 oraz 2k+3.", "Dodaj: 4k+4.", "Wyłącz 2 przed nawias: 2(2k+2).", "Liczba ma postać 2n, więc jest parzysta."] },
  { id: "funkcja-parametr", level: "rozszerzenie", title: "Warunek z parametrem", task: "Uzasadnij, kiedy równanie kwadratowe ma dwa różne pierwiastki.", steps: ["Zapisz równanie w postaci ax²+bx+c=0, a≠0.", "Oblicz Δ=b²−4ac.", "Zażądaj warunku Δ>0.", "Rozwiąż otrzymaną nierówność względem parametru."] },
  { id: "geometria-pole", level: "podstawa", title: "Dobierz metodę", task: "Wyjaśnij, jak policzyć pole trójkąta, gdy znasz dwa boki i kąt między nimi.", steps: ["Oznacz znane boki przez a i b.", "Oznacz kąt między nimi przez γ.", "Zastosuj P=½ab·sinγ.", "Podstaw dane i podaj jednostkę kwadratową."] },
  { id: "optymalizacja", level: "rozszerzenie", title: "Schemat optymalizacji", task: "Ułóż poprawny tok rozwiązania zadania o największym polu prostokąta.", steps: ["Zapisz ograniczenie i wyraź jeden bok przez drugi.", "Utwórz funkcję pola jednej zmiennej.", "Wyznacz dziedzinę i punkt krytyczny.", "Porównaj wartości i sformułuj odpowiedź w kontekście."] },
] as const;

export const mistakeCategoryLabels: Record<MistakeCategory, string> = {
  RACHUNEK: "Błąd rachunkowy",
  WZOR: "Zły lub brakujący wzór",
  METODA: "Niewłaściwa metoda",
  POLECENIE: "Niezrozumienie polecenia",
  UZASADNIENIE: "Brak uzasadnienia",
};

export function initialMaturaState(now = new Date()): MaturaTrainingState {
  const examDate = new Date(now.getFullYear() + (now.getMonth() > 4 ? 1 : 0), 4, 5);
  return {
    version: 1,
    updatedAt: now.toISOString(),
    level: "podstawa",
    examDate: localDate(examDate),
    studyDays: [1, 2, 4, 6],
    revisionMode: "regular",
    attempts: [],
    mistakes: [],
    diagnostics: [],
    exams: [],
    activityDates: [],
    reasoningCompleted: [],
    formulasMastered: [],
    learnedLessonSlugs: [],
  };
}

export function normalizeMaturaState(value: unknown, now = new Date()): MaturaTrainingState {
  const fallback = initialMaturaState(now);
  if (!value || typeof value !== "object") return fallback;
  const source = value as Partial<MaturaTrainingState>;
  const studyDays = Array.isArray(source.studyDays)
    ? [...new Set(source.studyDays.filter((day) => Number.isInteger(day) && day >= 0 && day <= 6))]
    : fallback.studyDays;
  const revisionModes = new Set(["regular", "30dni", "7dni", "ostatni-dzien", "pulapki"]);
  return {
    ...fallback,
    ...source,
    version: 1,
    level: source.level === "rozszerzenie" ? "rozszerzenie" : "podstawa",
    examDate: typeof source.examDate === "string" && /^\d{4}-\d{2}-\d{2}$/.test(source.examDate) ? source.examDate : fallback.examDate,
    studyDays: studyDays.length ? studyDays : fallback.studyDays,
    revisionMode: revisionModes.has(source.revisionMode ?? "") ? source.revisionMode as MaturaTrainingState["revisionMode"] : "regular",
    attempts: Array.isArray(source.attempts) ? source.attempts.slice(-600) : [],
    mistakes: Array.isArray(source.mistakes) ? source.mistakes.slice(-200) : [],
    diagnostics: Array.isArray(source.diagnostics) ? source.diagnostics.slice(-10) : [],
    exams: Array.isArray(source.exams) ? source.exams.slice(-20) : [],
    activityDates: Array.isArray(source.activityDates) ? [...new Set(source.activityDates)].slice(-90) : [],
    reasoningCompleted: Array.isArray(source.reasoningCompleted) ? [...new Set(source.reasoningCompleted)] : [],
    formulasMastered: Array.isArray(source.formulasMastered) ? [...new Set(source.formulasMastered)] : [],
    learnedLessonSlugs: Array.isArray(source.learnedLessonSlugs) ? [...new Set(source.learnedLessonSlugs.filter((slug): slug is string => typeof slug === "string" && maturaLearningLessons.some((lesson) => lesson.slug === slug)))] : [],
  };
}

export function availableTasks(level: MaturaLevel) {
  return maturaTaskBank.filter((task) => level === "rozszerzenie" || task.level === "podstawa");
}

export function domainsForLevel(level: MaturaLevel): MaturaDomain[] {
  const tasks = availableTasks(level);
  const map = new Map<string, MaturaDomain>();
  for (const task of tasks) {
    const current = map.get(task.chapterId);
    if (current) current.taskCount += 1;
    else map.set(task.chapterId, { id: task.chapterId, title: task.chapterTitle, level: task.level, grade: task.grade, taskCount: 1 });
  }
  return [...map.values()].sort((a, b) => a.grade - b.grade || a.level.localeCompare(b.level));
}

export function selectBalancedTasks(level: MaturaLevel, count: number, seed: string, chapterIds?: string[]) {
  const allowed = chapterIds?.length ? new Set(chapterIds) : null;
  const pool = availableTasks(level).filter((task) => !allowed || allowed.has(task.chapterId));
  const groups = new Map<string, MaturaTask[]>();
  for (const task of seededShuffle(pool, seed)) {
    const items = groups.get(task.chapterId) ?? [];
    items.push(task);
    groups.set(task.chapterId, items);
  }
  const result: MaturaTask[] = [];
  const keys = seededShuffle([...groups.keys()], seed + "-dzialy");
  let round = 0;
  while (result.length < Math.min(count, pool.length)) {
    let added = false;
    for (const key of keys) {
      const task = groups.get(key)?.[round];
      if (task) { result.push(task); added = true; }
      if (result.length >= count) break;
    }
    if (!added) break;
    round += 1;
  }
  return result;
}

export function domainProgress(state: MaturaTrainingState): MaturaDomainProgress[] {
  const tasks = availableTasks(state.level);
  const tasksByDomain = new Map<string, MaturaTask[]>();
  for (const task of tasks) tasksByDomain.set(task.chapterId, [...(tasksByDomain.get(task.chapterId) ?? []), task]);
  return domainsForLevel(state.level).map((domain) => {
    const ids = new Set((tasksByDomain.get(domain.id) ?? []).map((task) => task.id));
    const attempts = state.attempts.filter((attempt) => ids.has(attempt.taskId));
    const correct = attempts.filter((attempt) => attempt.correct).length;
    const uniqueTasks = new Set(attempts.map((attempt) => attempt.taskId)).size;
    const accuracy = attempts.length ? correct / attempts.length : 0;
    const exposure = domain.taskCount ? Math.min(1, uniqueTasks / Math.min(6, domain.taskCount)) : 0;
    const independence = attempts.length ? attempts.reduce((sum, item) => sum + (item.correct ? Math.max(0.55, 1 - item.hintsUsed * 0.15) : 0), 0) / attempts.length : 0;
    return { ...domain, attempts: attempts.length, correct, uniqueTasks, mastery: Math.round((accuracy * .5 + exposure * .3 + independence * .2) * 100) };
  });
}

export function readinessScore(state: MaturaTrainingState) {
  const progress = domainProgress(state);
  return progress.length ? Math.round(progress.reduce((sum, item) => sum + item.mastery, 0) / progress.length) : 0;
}

export function todayPlan(state: MaturaTrainingState, date = localDate(new Date())) {
  const openMistakes = state.mistakes.filter((item) => !item.resolvedAt && item.reviewAfter <= date);
  const mistakeTasks = openMistakes.map((item) => taskById(item.taskId)).filter(Boolean) as MaturaTask[];
  const weak = domainProgress(state).sort((a, b) => a.mastery - b.mastery).slice(0, 4).map((item) => item.id);
  const regularCount = state.studyDays.length <= 3 ? 5 : state.studyDays.length >= 6 ? 3 : 4;
  const count = state.revisionMode === "7dni" ? 8
    : state.revisionMode === "30dni" ? 5
      : state.revisionMode === "ostatni-dzien" || state.revisionMode === "pulapki" ? 6
        : regularCount;
  const chapterIds = state.revisionMode === "pulapki" && openMistakes.length
    ? [...new Set(mistakeTasks.map((task) => task.chapterId))]
    : weak;
  const selected = selectBalancedTasks(state.level, count * 2, `${date}-${state.revisionMode}`, chapterIds);
  const unique = new Map<string, MaturaTask>();
  for (const item of [...mistakeTasks, ...selected, ...selectBalancedTasks(state.level, count, date)]) unique.set(item.id, item);
  return [...unique.values()].slice(0, count);
}

export function taskById(id: string) {
  return maturaTaskBank.find((task) => task.id === id);
}

export function scoreAnswers(tasks: MaturaTask[], answers: Record<string, string>) {
  const correct = tasks.filter((task) => answers[task.id] === task.answer);
  const points = correct.reduce((sum, task) => sum + task.points, 0);
  const maxPoints = tasks.reduce((sum, task) => sum + task.points, 0);
  return { correct: correct.length, total: tasks.length, points, maxPoints, percent: maxPoints ? Math.round(points * 100 / maxPoints) : 0 };
}

export function weakestChapters(tasks: MaturaTask[], answers: Record<string, string>, limit = 4) {
  const groups = new Map<string, { correct: number; total: number }>();
  for (const task of tasks) {
    const current = groups.get(task.chapterId) ?? { correct: 0, total: 0 };
    current.total += 1;
    if (answers[task.id] === task.answer) current.correct += 1;
    groups.set(task.chapterId, current);
  }
  return [...groups.entries()].sort((a, b) => a[1].correct / a[1].total - b[1].correct / b[1].total).slice(0, limit).map(([id]) => id);
}

export function medalCollection(state: MaturaTrainingState) {
  const readiness = readinessScore(state);
  const bestExam = Math.max(0, ...state.exams.map((exam) => exam.percent));
  const streak = currentStreak(state.activityDates);
  const mastered = domainProgress(state).filter((item) => item.mastery >= 90).length;
  return [
    { id: "start", icon: "◆", title: "Pierwszy krok", description: "Rozwiąż pierwsze zadanie", earned: state.attempts.length >= 1 },
    { id: "diagnosis", icon: "◎", title: "Znam swój plan", description: "Ukończ diagnozę maturalną", earned: state.diagnostics.length >= 1 },
    { id: "learning", icon: "◈", title: "Świadoma nauka", description: "Ukończ 5 lekcji przed ćwiczeniami", earned: state.learnedLessonSlugs.length >= 5 },
    { id: "streak", icon: "🔥", title: "Tydzień systematyczności", description: "Ucz się przez 7 dni z rzędu", earned: streak >= 7 },
    { id: "mistakes", icon: "↻", title: "Łowca błędów", description: "Popraw 5 błędnych zadań", earned: state.mistakes.filter((item) => item.resolvedAt).length >= 5 },
    { id: "exam50", icon: "★", title: "Matura 50%", description: "Zdobądź co najmniej 50% z arkusza", earned: bestExam >= 50 },
    { id: "exam70", icon: "★", title: "Matura 70%", description: "Zdobądź co najmniej 70% z arkusza", earned: bestExam >= 70 },
    { id: "master", icon: "♛", title: "Mistrz działu", description: "Osiągnij 90% opanowania działu", earned: mastered >= 1 },
    { id: "ready", icon: "◇", title: "Gotowość do matury", description: "Osiągnij 75% ogólnej gotowości", earned: readiness >= 75 },
  ];
}

export function currentStreak(dates: string[], today = localDate(new Date())) {
  const set = new Set(dates);
  const cursor = new Date(`${today}T12:00:00`);
  if (!set.has(today)) cursor.setDate(cursor.getDate() - 1);
  let count = 0;
  while (set.has(localDate(cursor))) { count += 1; cursor.setDate(cursor.getDate() - 1); }
  return count;
}

export function daysUntil(date: string, now = new Date()) {
  const target = new Date(`${date}T12:00:00`);
  const start = new Date(now.getFullYear(), now.getMonth(), now.getDate(), 12);
  return Math.max(0, Math.ceil((target.getTime() - start.getTime()) / 86_400_000));
}

export function nextReviewDate(date = new Date()) {
  const next = new Date(date);
  next.setDate(next.getDate() + 2);
  return localDate(next);
}

export function localDate(date: Date) {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${year}-${month}-${day}`;
}

function hashSeed(seed: string) {
  let hash = 2166136261;
  for (const char of seed) { hash ^= char.charCodeAt(0); hash = Math.imul(hash, 16777619); }
  return hash >>> 0;
}

function seededShuffle<T>(items: T[], seed: string) {
  const result = [...items];
  let state = hashSeed(seed) || 1;
  const random = () => { state = (Math.imul(state, 1664525) + 1013904223) >>> 0; return state / 4294967296; };
  for (let index = result.length - 1; index > 0; index -= 1) {
    const swap = Math.floor(random() * (index + 1));
    [result[index], result[swap]] = [result[swap], result[index]];
  }
  return result;
}
