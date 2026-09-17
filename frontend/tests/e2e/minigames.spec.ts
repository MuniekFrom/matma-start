import { expect, test, type Page } from "@playwright/test";

type Round = { id: string; kind: string; question: string; options: string[]; answer: string; hint: string; visual: string };

const ids: Record<string, string> = {
  "Sklep matematyczny": "MATH_SHOP",
  "Wyścig po osi liczbowej": "NUMBER_RUNNER",
  "Fabryka ułamków": "FRACTION_FACTORY",
  "Detektyw błędów": "ERROR_DETECTIVE",
  "Mistrz geometrii": "GEOMETRY_MASTER",
  "Pojedynek proporcji": "PROPORTION_DUEL",
  "Szyfr rzymski": "ROMAN_CIPHER",
  "Laboratorium prawdopodobieństwa": "PROBABILITY_LAB",
  "Matematyczny escape room": "ESCAPE_ROOM",
};

async function visit(page: Page) {
  const ready = page.waitForResponse(response => response.url() === "http://localhost:18080/api/auth/me");
  await page.goto("/minigry");
  await ready;
}

async function openGame(page: Page, title: string): Promise<Round[]> {
  await visit(page);
  const response = page.waitForResponse(item => item.url().includes("/api/minigames/" + ids[title] + "/rounds") && item.ok());
  await page.locator(".edu-minigame-grid button").filter({ hasText: title }).click();
  const rounds = await (await response).json() as Round[];
  await expect(page.locator("section[aria-label='" + title + "']")).toBeVisible();
  return rounds;
}

async function complete(page: Page, title: string) {
  const stage = page.locator("section[aria-label='" + title + "']");
  await stage.getByRole("button", { name: "Zakończ grę" }).click();
  await expect(stage.getByRole("status")).toContainText("Minigra ukończona");
}

test("sklep losuje zakup i resztę, a każdą kwotę można ułożyć", async ({ page }) => {
  const title = "Sklep matematyczny";
  const rounds = await openGame(page, title);
  expect(rounds.map(round => round.kind).sort()).toEqual(["CHANGE", "EXACT"]);
  const stage = page.locator("section[aria-label='" + title + "']");
  const coins = stage.getByRole("group", { name: "Nominały do dodania" });
  for (const [index, round] of rounds.entries()) {
    const target = Number(round.answer);
    if (index === 0) {
      await coins.getByRole("button", { name: "+ 50 zł" }).click();
      await stage.getByRole("button", { name: "Usuń 50 zł" }).click();
      await expect(stage.getByText("0 zł", { exact: true })).toBeVisible();
    }
    let left = target;
    for (const value of [50, 20, 10, 5, 2, 1]) {
      while (left >= value) {
        await coins.getByRole("button", { name: "+ " + value + " zł" }).click();
        left -= value;
      }
    }
    await stage.getByRole("button", { name: "Sprawdź kwotę" }).click();
  }
  await complete(page, title);
  const nextResponse = page.waitForResponse(item => item.url().includes("/api/minigames/MATH_SHOP/rounds") && item.ok());
  await stage.getByRole("button", { name: "Zagraj ponownie" }).click();
  const next = await (await nextResponse).json() as Round[];
  expect(next.every(round => !rounds.some(old => old.id === round.id))).toBeTruthy();
});

test("wyścig losuje cztery typy działań i nie przesuwa pionka po błędzie", async ({ page }) => {
  const title = "Wyścig po osi liczbowej";
  const rounds = await openGame(page, title);
  expect(new Set(rounds.map(round => round.kind)).size).toBe(4);
  const stage = page.locator("section[aria-label='" + title + "']");
  const firstWrong = rounds[0].options.find(option => option !== rounds[0].answer)!;
  await stage.getByRole("group", { name: "Wyniki" }).getByRole("button", { name: firstWrong, exact: true }).click();
  await expect(stage.getByText("Etap 1/4")).toBeVisible();
  for (const round of rounds) {
    await stage.getByRole("group", { name: "Wyniki" }).getByRole("button", { name: round.answer, exact: true }).click();
  }
  await complete(page, title);
});

test("fabryka losuje dwie figury i porównanie ułamków", async ({ page }) => {
  const title = "Fabryka ułamków";
  const rounds = await openGame(page, title);
  expect(rounds.map(round => round.kind)).toEqual(["PAINT", "PAINT", "COMPARE"]);
  const stage = page.locator("section[aria-label='" + title + "']");
  for (const round of rounds) {
    if (round.kind === "PAINT") {
      const [numerator, denominator] = round.answer.split("/").map(Number);
      await stage.getByRole("button", { name: "Część " + denominator }).click();
      await stage.getByRole("button", { name: "Część " + denominator }).click();
      await expect(stage.getByText("Zamalowano 0 z " + denominator)).toBeVisible();
      for (let part = 1; part <= numerator; part++) await stage.getByRole("button", { name: "Część " + part }).click();
      await stage.getByRole("button", { name: "Sprawdź ułamek" }).click();
    } else {
      await stage.getByRole("group", { name: "Znaki porównania" }).getByRole("button", { name: round.answer, exact: true }).click();
    }
  }
  await complete(page, title);
});

for (const title of ["Detektyw błędów", "Mistrz geometrii", "Pojedynek proporcji", "Szyfr rzymski", "Matematyczny escape room"]) {
  test(title + ": losowane pytania, podpowiedzi i poprawny przebieg", async ({ page }) => {
    const rounds = await openGame(page, title);
    const stage = page.locator("section[aria-label='" + title + "']");
    if (title === "Mistrz geometrii") {
      await stage.getByRole("button", { name: "Sprawdź figurę" }).click();
      await expect(stage.getByText("Zaznacz cztery narożniki")).toBeVisible();
      for (const point of ["0,0", "3,0", "3,2", "0,2"]) await stage.getByRole("button", { name: "Punkt " + point }).click();
      await stage.getByRole("button", { name: "Sprawdź figurę" }).click();
    }
    if (title === "Szyfr rzymski") await expect(stage.getByLabel(/Pozostały czas/)).toBeVisible();
    if (title === "Matematyczny escape room") {
      await stage.getByRole("button", { name: "Pokaż podpowiedź" }).click();
      await expect(stage.getByText(rounds[0].hint)).toBeVisible();
    }
    const wrong = rounds[0].options.find(option => option !== rounds[0].answer)!;
    await stage.getByRole("group", { name: "Odpowiedzi" }).getByRole("button", { name: wrong, exact: true }).click();
    await expect(stage.getByText("To nie ten wynik. Spróbuj jeszcze raz.")).toBeVisible();
    for (const round of rounds) {
      await stage.getByRole("group", { name: "Odpowiedzi" }).getByRole("button", { name: round.answer, exact: true }).click();
    }
    await complete(page, title);
  });
}

test("laboratorium: losowane zdarzenie, dziesięć rzutów i częstość", async ({ page }) => {
  const title = "Laboratorium prawdopodobieństwa";
  const rounds = await openGame(page, title);
  expect(rounds).toHaveLength(1);
  const round = rounds[0];
  const winning = new Set(round.visual.split(",").map(Number));
  const stage = page.locator("section[aria-label='" + title + "']");
  const wrong = round.options.find(option => option !== round.answer)!;
  await stage.getByRole("button", { name: wrong, exact: true }).click();
  await expect(stage.getByRole("status")).toContainText("To jeszcze nie ta szansa");
  await stage.getByRole("button", { name: round.answer, exact: true }).click();
  for (let i = 0; i < 10; i++) await stage.getByRole("button", { name: "Rzuć kostką" }).click();
  const rolls = (await stage.locator(".edu-game-dice span").allTextContents()).map(Number);
  expect(rolls).toHaveLength(10);
  expect(rolls.every(value => value >= 1 && value <= 6)).toBeTruthy();
  const hits = rolls.filter(value => winning.has(value)).length;
  await stage.getByRole("group", { name: "Częstość wygrywających wyników" }).getByRole("button", { name: hits + "/10", exact: true }).click();
  await complete(page, title);
});
test("Łowca wyniku: różne działania i nowy zestaw przy powtórce", async ({ page }) => {
  const response = page.waitForResponse(item => item.url().includes("/api/minigames/RESULT_HUNTER/rounds") && item.ok());
  await visit(page);
  const rounds = await (await response).json() as Round[];
  expect(new Set(rounds.map(round => round.kind)).size).toBe(4);
  const hunter = page.locator("section[aria-label='Łowca wyniku']");
  for (const round of rounds) {
    await hunter.getByRole("group", { name: "Wyniki do wyboru" }).getByRole("button", { name: round.answer, exact: true }).click();
    await hunter.getByRole("button", { name: /Następna runda|Zobacz wynik/ }).click();
  }
  await expect(hunter.getByText("5/5 trafionych wyników")).toBeVisible();
  await complete(page, "Łowca wyniku");
  const nextResponse = page.waitForResponse(item => item.url().includes("/api/minigames/RESULT_HUNTER/rounds") && item.ok());
  await hunter.getByRole("button", { name: "Zagraj ponownie" }).click();
  const next = await (await nextResponse).json() as Round[];
  expect(next.every(round => !rounds.some(old => old.id === round.id))).toBeTruthy();
});

test("minigry mieszczą się na ekranie telefonu", async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await openGame(page, "Fabryka ułamków");
  const overflow = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth);
  expect(overflow).toBeLessThanOrEqual(1);
});
