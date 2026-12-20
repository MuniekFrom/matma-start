import { expect, Page, test } from "@playwright/test";

const BACKEND_URL = "http://localhost:18080";
const PASSWORD = "E2e-Test-123!";

type ScenarioExercise = {
  id: string;
  question: string;
  answerType: "TEXT" | "FRACTION";
  answer: string;
};

type E2eScenario = {
  gradeNumber: number;
  topicId: string;
  topicTitle: string;
  lessonId: string;
  lessonTitle: string;
  practiceExercises: ScenarioExercise[];
  testExercises: ScenarioExercise[];
};

type PointSummary = {
  totalPoints: number;
  history: Array<{ type: string; points: number; title: string }>;
};

type ProgressDashboard = {
  completedLessons: number;
  completedTests: number;
  goldMedals: number;
};

type MistakeEntry = {
  id: number;
  exerciseId: string;
  submittedAnswer: string;
  correctAnswer: string;
  resolved: boolean;
  similarExerciseId: string | null;
  similarLessonId: string | null;
  similarExerciseNumber: number | null;
};

type MistakeNotebook = {
  activeCount: number;
  resolvedCount: number;
  entries: MistakeEntry[];
};

function escapeRegExp(value: string) {
  return value.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
}

function identity(label: string) {
  const suffix = `${Date.now().toString(36)}${Math.random().toString(36).slice(2, 8)}`;
  return {
    email: `${label}-${suffix}@example.test`,
    nickname: `${label}${suffix}`.slice(0, 30),
  };
}

async function scenario(page: Page): Promise<E2eScenario> {
  const response = await page.request.get(`${BACKEND_URL}/api/e2e/scenario`);
  expect(response.ok()).toBeTruthy();
  return response.json();
}

async function sessionExercises(page: Page, lessonId: string): Promise<ScenarioExercise[]> {
  const session = new URL(page.url()).searchParams.get("sesja");
  if (!session) throw new Error("Brak identyfikatora sesji ćwiczeń.");
  const response = await page.request.get(`${BACKEND_URL}/api/lessons/${lessonId}/exercises?mode=ADAPTIVE&session=${encodeURIComponent(session)}`);
  expect(response.ok()).toBeTruthy();
  const exercises: Array<{ id: string }> = await response.json();
  return Promise.all(exercises.map(async ({ id }) => {
    const exerciseResponse = await page.request.get(`${BACKEND_URL}/api/e2e/exercise/${id}`);
    expect(exerciseResponse.ok()).toBeTruthy();
    return exerciseResponse.json() as Promise<ScenarioExercise>;
  }));
}

async function apiFromPage<T>(page: Page, path: string): Promise<T> {
  return page.evaluate(async ({ backendUrl, apiPath }) => {
    const response = await fetch(`${backendUrl}${apiPath}`, { credentials: "include" });
    if (!response.ok) throw new Error(`API ${apiPath} zwróciło ${response.status}`);
    return response.json();
  }, { backendUrl: BACKEND_URL, apiPath: path });
}

async function gotoAfterAuthInitialization(page: Page, path: string) {
  const authCheck = page.waitForResponse((response) =>
    response.url() === `${BACKEND_URL}/api/auth/me`,
  );
  await page.goto(path);
  await authCheck;
}

async function registerAndLogin(page: Page, label: string) {
  const account = identity(label);

  await gotoAfterAuthInitialization(page, "/rejestracja");
  await page.getByRole("radio", { name: /Tak, mam 16 lat lub więcej/ }).check();
  await page.getByRole("textbox", { name: /Twój adres e-mail/ }).fill(account.email);
  await page.getByLabel("Nick").fill(account.nickname);
  await page.getByLabel("Hasło").fill(PASSWORD);
  await page.getByLabel("Obecna klasa").selectOption("4");
  await page.getByRole("checkbox").nth(0).check();
  await page.getByRole("checkbox").nth(1).check();
  const registerButton = page.getByRole("button", { name: /Utwórz konto/ });
  await expect(registerButton).toBeEnabled();
  await registerButton.click();
  await expect(page).toHaveURL(/\/sprawdz-email\?/);
  await expect(page.getByRole("heading", { name: "Aktywuj konto z linku" })).toBeVisible();
  await expect(page.getByText(/wiadomość nie została wysłana|Wysyłka e-mail jest wyłączona/i)).toBeVisible();

  await gotoAfterAuthInitialization(page, "/logowanie");
  await page.getByLabel("E-mail lub nick").fill(account.email);
  await page.getByLabel("Hasło").fill(PASSWORD);
  await page.getByRole("button", { name: /^Zaloguj się/ }).click();
  await expect(page).toHaveURL(/\/profil$/);
  await expect(page.getByRole("button", { name: new RegExp(escapeRegExp(account.nickname), "i") })).toBeVisible();

  return account;
}

function parseFraction(value: string) {
  const match = value.trim().match(/^(?:(-?\d+)\s+)?(-?\d+)\/(-?\d+)$/);
  if (!match) throw new Error(`Nie można wpisać odpowiedzi ułamkowej: ${value}`);
  return { whole: match[1] ?? "", numerator: match[2], denominator: match[3] };
}

async function submitAnswer(page: Page, exercise: ScenarioExercise, shouldBeCorrect: boolean) {
  await expect(page.getByRole("heading", { name: exercise.question, exact: true })).toBeVisible();
  if (exercise.answerType === "FRACTION") {
    const fraction = parseFraction(exercise.answer);
    await page.getByLabel(/Część całkowita/).fill(fraction.whole);
    await page.getByLabel("Licznik").fill(fraction.numerator);
    await page.getByLabel("Mianownik").fill(fraction.denominator);
  } else {
    const answerInput = page.getByLabel("Twoja odpowiedź");
    await answerInput.fill(exercise.answer);
    await expect(answerInput).toHaveValue(exercise.answer);
  }

  await page.getByRole("button", { name: /Sprawdź odpowiedź|Sprawdź ponownie/ }).click();
  if (shouldBeCorrect) {
    const feedback = page.locator(".edu-feedback");
    await expect(feedback).toBeVisible();
    await expect(feedback).toContainText("Dobra odpowiedź");
  } else {
    await expect(page.getByRole("heading", { name: "Sprawdź jeden szczegół i spróbuj ponownie" })).toBeVisible();
  }
}

function wrongAnswerFor(exercise: ScenarioExercise): ScenarioExercise {
  return {
    ...exercise,
    answer: exercise.answerType === "FRACTION" ? "987/991" : "odpowiedz-e2e-na-pewno-bledna",
  };
}

test.describe.configure({ mode: "serial" });

test("rejestracja → klasa → lekcja → zadania → punkty → złoty medal → wylogowanie", async ({ page }) => {
  const material = await scenario(page);
  const account = await registerAndLogin(page, "sciezka");

  await page.goto(`/klasa/${material.gradeNumber}`);
  await expect(page.getByRole("heading", { name: `Działy w klasie ${material.gradeNumber}` })).toBeVisible();
  await page.getByRole("link", { name: new RegExp(escapeRegExp(material.topicTitle), "i") }).first().click();
  await expect(page.getByRole("heading", { name: material.topicTitle, exact: true })).toBeVisible();
  await page.getByRole("link", { name: new RegExp(escapeRegExp(material.lessonTitle), "i") }).first().click();
  await expect(page.getByRole("heading", { name: material.lessonTitle, exact: true })).toBeVisible();
  await page.getByRole("link", { name: /Rozpocznij ćwiczenia/ }).click();
  await page.getByRole("button", { name: /Pełna ścieżka/ }).click();
  await expect(page).toHaveURL(/sesja=/);
  const openedExercises = await sessionExercises(page, material.lessonId);

  for (let index = 0; index < openedExercises.length; index += 1) {
    await submitAnswer(page, openedExercises[index], true);
    const last = index === openedExercises.length - 1;
    await page.getByRole("button", { name: last ? /Zakończ sesję/ : /Następne ćwiczenie/ }).click();
    if (!last) await expect(page).toHaveURL(new RegExp(`nr=${index + 2}(?:&|$)`));
  }

  await expect(page.getByText("Podsumowanie lekcji", { exact: true })).toBeVisible();
  await expect(page.getByText("Złoty medal samodzielności", { exact: true })).toBeVisible();
  await expect(page.getByText("Wynik i ukończenie lekcji zapisaliśmy w Twoim profilu.")).toBeVisible();

  const afterLesson = await apiFromPage<PointSummary>(page, "/api/points");
  expect(afterLesson.totalPoints).toBeGreaterThan(0);
  expect(afterLesson.history.some((event) => event.type === "LESSON_COMPLETED")).toBeTruthy();

  await page.goto(`/dzial/${material.topicId}`);
  await page.getByRole("link", { name: /Rozpocznij test/ }).click();
  for (let index = 0; index < material.testExercises.length; index += 1) {
    await submitAnswer(page, material.testExercises[index], true);
    const last = index === material.testExercises.length - 1;
    await page.getByRole("button", { name: last ? /Zakończ i zobacz wynik/ : /Następne zadanie/ }).click();
  }

  await expect(page.getByRole("heading", { name: "Złoty medal", exact: true })).toBeVisible();
  await expect(page.getByText(`${material.testExercises.length}/${material.testExercises.length}`, { exact: true }).last()).toBeVisible();

  const afterTest = await apiFromPage<PointSummary>(page, "/api/points");
  const dashboard = await apiFromPage<ProgressDashboard>(page, "/api/progress/dashboard");
  expect(afterTest.totalPoints).toBeGreaterThan(afterLesson.totalPoints);
  expect(afterTest.history.some((event) => event.type === "TEST_MEDAL")).toBeTruthy();
  expect(dashboard.completedLessons).toBeGreaterThanOrEqual(1);
  expect(dashboard.completedTests).toBeGreaterThanOrEqual(1);
  expect(dashboard.goldMedals).toBeGreaterThanOrEqual(1);

  await page.getByRole("button", { name: new RegExp(escapeRegExp(account.nickname), "i") }).click();
  await page.getByRole("menuitem", { name: /Wyloguj się/ }).click();
  await expect(page).toHaveURL(/\/$/);
  await expect(page.getByRole("link", { name: /Zaloguj się/ })).toBeVisible();

  const authStatus = await page.evaluate(async (backendUrl) => {
    const response = await fetch(`${backendUrl}/api/auth/me`, { credentials: "include" });
    return response.status;
  }, BACKEND_URL);
  expect(authStatus).toBe(401);
});

test("błędna odpowiedź → Zeszyt błędów → podobne zadanie → punkty za poprawę", async ({ page }) => {
  const material = await scenario(page);
  await registerAndLogin(page, "zeszyt");

  const sourceExercise = material.practiceExercises[0];
  await page.goto(`/cwiczenia/${material.lessonId}?poziom=adaptive&nr=1`);
  await expect(page.getByRole("heading", { name: material.lessonTitle, exact: true })).toBeVisible();
  await submitAnswer(page, wrongAnswerFor(sourceExercise), false);

  const activeNotebook = await apiFromPage<MistakeNotebook>(page, "/api/mistake-notebook?status=ACTIVE");
  expect(activeNotebook.activeCount).toBe(1);
  expect(activeNotebook.entries).toHaveLength(1);
  expect(activeNotebook.entries[0].exerciseId).toBe(sourceExercise.id);
  expect(activeNotebook.entries[0].resolved).toBeFalsy();

  const entry = activeNotebook.entries[0];
  const pointsBeforeFix = await apiFromPage<PointSummary>(page, "/api/points");

  await page.goto("/zeszyt-bledow");
  await expect(page.getByText("1 zadanie", { exact: true })).toBeVisible();
  await expect(page.getByText(entry.submittedAnswer, { exact: true })).toBeVisible();
  await expect(page.getByText(entry.correctAnswer, { exact: true })).toBeVisible();
  await page.getByRole("link", { name: /Rozwiąż podobne zadanie/ }).click();

  expect(entry.similarExerciseId).not.toBeNull();
  expect(entry.similarLessonId).not.toBeNull();
  expect(entry.similarExerciseNumber).not.toBeNull();
  const similarIndex = (entry.similarExerciseNumber ?? 1) - 1;
  const similarExercise = material.practiceExercises[similarIndex];
  expect(similarExercise.id).toBe(entry.similarExerciseId);
  await expect(page).toHaveURL(new RegExp(`zeszyt=${entry.id}`));
  await submitAnswer(page, similarExercise, true);
  await expect(page.getByText("Powtórka zaliczona", { exact: true })).toBeVisible();

  const resolvedNotebook = await apiFromPage<MistakeNotebook>(page, "/api/mistake-notebook?status=RESOLVED");
  const pointsAfterFix = await apiFromPage<PointSummary>(page, "/api/points");
  expect(resolvedNotebook.activeCount).toBe(0);
  expect(resolvedNotebook.resolvedCount).toBe(1);
  expect(resolvedNotebook.entries[0].resolved).toBeTruthy();
  expect(pointsAfterFix.totalPoints).toBeGreaterThanOrEqual(pointsBeforeFix.totalPoints + 40);
  expect(pointsAfterFix.history.some((event) => event.type === "MISTAKE_CORRECTED" && event.points === 40)).toBeTruthy();

  await page.goto("/zeszyt-bledow?widok=opanowane");
  await expect(page.getByText("1 zadanie", { exact: true })).toBeVisible();
  await expect(page.getByText(/Opanowano/)).toBeVisible();
});

test("daily challenge: retry, one completion, reload and a second device view", async ({ page, context }, testInfo) => {
  await registerAndLogin(page, "daily");
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto("/zadanie-dnia");
  await expect(page.getByRole("heading", { name: "Twoje zadanie dnia" })).toBeVisible();
  const daily = await apiFromPage<{ task: { exerciseId: string }; completed: boolean; currentStreak: number }>(page, "/api/progress/daily-challenge");
  const source = await page.request.get(BACKEND_URL + "/api/e2e/exercise/" + encodeURIComponent(daily.task.exerciseId));
  expect(source.ok()).toBeTruthy();
  const exercise = await source.json() as ScenarioExercise;
  await page.getByLabel("Twoja odpowiedź", { exact: true }).fill("niepoprawna-odpowiedz");
  await page.getByRole("button", { name: "Sprawdź odpowiedź" }).click();
  await expect(page.getByRole("status")).toContainText("Spróbuj ponownie");
  expect((await apiFromPage<{currentStreak: number}>(page, "/api/progress/daily-challenge")).currentStreak).toBe(0);
  await page.getByRole("button", { name: "Podpowiedź", exact: true }).click();
  await expect(page.getByText("Mała wskazówka")).toBeVisible();
  await page.getByLabel("Twoja odpowiedź", { exact: true }).fill(exercise.answer);
  await page.getByRole("button", { name: "Sprawdź odpowiedź" }).click();
  await expect(page.getByRole("heading", { name: "Dzień zaliczony!" })).toBeVisible();
  await expect(page.getByRole("button", { name: "Sprawdź odpowiedź" })).toHaveCount(0);
  const completed = await apiFromPage<{completed: boolean; currentStreak: number}>(page, "/api/progress/daily-challenge");
  expect(completed.completed).toBe(true);
  expect(completed.currentStreak).toBe(1);
  await page.reload();
  await expect(page.getByRole("heading", { name: "Dzień zaliczony!" })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBe(true);
  await page.screenshot({ path: testInfo.outputPath("daily-challenge-iphone.png"), fullPage: true });
  const otherTab = await context.newPage();
  await otherTab.goto("/zadanie-dnia");
  await expect(otherTab.getByRole("heading", { name: "Dzień zaliczony!" })).toBeVisible();
  await otherTab.close();
});

test("strona główna pozwala poprawić odpowiedź i znaleźć lekcję po temacie z klasą", async ({ page }) => {
  const lesson = await scenario(page);
  await page.goto("/");
  const warmup = page.locator(".warmup");
  await warmup.getByRole("button", { name: "6", exact: true }).click();
  await expect(warmup).toContainText("Spróbuj jeszcze raz");
  for (const [index, answer] of ["9", "9", "15"].entries()) {
    if (index) await warmup.getByRole("button", { name: "Kolejne pytanie" }).click();
    await warmup.getByRole("button", { name: answer, exact: true }).click();
    await expect(warmup).toContainText("Brawo!");
  }
  await expect(warmup.getByRole("link", { name: "Zagraj w minigry" })).toHaveAttribute("href", "/minigry");
  await page.getByRole("button", { name: "Szukaj lekcji" }).click();
  const search = page.getByRole("dialog");
  await search.getByRole("searchbox").fill(lesson.lessonTitle + ", klasa " + lesson.gradeNumber);
  await search.getByRole("link", { name: new RegExp(escapeRegExp(lesson.lessonTitle)) }).click();
  await expect(page).toHaveURL("/lekcja/" + lesson.lessonId);
});

test("daily challenge explains sign-in requirement to guests", async ({ page }) => {
  await page.goto("/zadanie-dnia");
  await expect(page.getByRole("heading", { name: "Zadanie dnia", exact: true })).toBeVisible();
  await expect(page.getByRole("link", { name: "Zaloguj się i zacznij" })).toBeVisible();
  await expect(page.getByLabel("Twoja odpowiedź", { exact: true })).toHaveCount(0);
});

test("ćwiczenia pobierają zadania dopiero po wyborze trybu i nie czekają na listę lekcji", async ({ page }) => {
  const { lessonId, topicId } = await scenario(page);
  const lesson = `${BACKEND_URL}/api/lessons/${lessonId}`;
  const topic = `${BACKEND_URL}/api/topics/${topicId}`;
  const sessions: URL[] = [];
  let listRequests = 0;
  page.on("request", request => {
    if (request.url().startsWith(`${lesson}/exercises?`)) sessions.push(new URL(request.url()));
  });
  // A failure in the optional next-lesson suggestion must not block practice.
  await page.route(`${topic}/lessons`, route => {
    listRequests++;
    return route.abort();
  });
  await page.goto(`/cwiczenia/${lessonId}?nr=1`);
  const choose = page.getByRole("button", { name: /Pełna ścieżka/ });
  await expect(choose).toBeVisible();
  expect(sessions).toHaveLength(0);
  expect(listRequests).toBe(0);

  await choose.click();
  await expect(page.getByRole("button", { name: "Sprawdź odpowiedź" })).toBeVisible();
  await expect.poll(() => listRequests).toBeGreaterThan(0);
  expect(sessions.length).toBeGreaterThan(0);
  const sessionId = new URL(page.url()).searchParams.get("sesja");
  expect(sessionId).toBeTruthy();
  expect(sessions.every(url => url.searchParams.get("session") === sessionId)).toBe(true);
  const before = sessions.length;
  await page.getByRole("button", { name: "Zmień tryb" }).click();
  await expect(choose).toBeVisible();
  expect(sessions).toHaveLength(before);
});
