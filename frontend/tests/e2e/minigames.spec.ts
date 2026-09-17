import { expect, test, type Page } from "@playwright/test";

async function openGame(page: Page, title: string) {
  const authReady = page.waitForResponse(response => response.url() === "http://localhost:18080/api/auth/me");
  await page.goto("/minigry");
  await authReady;
  await page.locator(".edu-minigame-grid button").filter({ hasText: title }).click();
  await expect(page.locator("section[aria-label='" + title + "']")).toBeVisible();
}

async function finishAsGuest(page: Page, title: string) {
  const stage = page.locator("section[aria-label='" + title + "']");
  await stage.getByRole("button", { name: "Zakończ grę" }).click();
  await expect(stage.getByRole("status")).toContainText("Minigra ukończona");
  await stage.getByRole("button", { name: "Zagraj ponownie" }).click();
  await expect(stage.getByText(/Runda 1\/|Zakup 1\/|Etap 1\/|Figura 1\/|Drzwi 1\/|Zaznacz cztery/).first()).toBeVisible();
}

test("sklep: dokładna kwota, usuwanie nominału i reszta", async ({ page }) => {
  const title = "Sklep matematyczny";
  await openGame(page, title);
  const stage = page.locator("section[aria-label='" + title + "']");
  const coins = stage.getByRole("group", { name: "Nominały do dodania" });
  await coins.getByRole("button", { name: "+ 50 zł" }).click();
  await stage.getByRole("button", { name: "Sprawdź kwotę" }).click();
  await expect(stage.getByRole("status")).toContainText("Za dużo");
  await stage.getByRole("button", { name: "Usuń 50 zł" }).click();
  for (const amount of [20, 5, 2]) await coins.getByRole("button", { name: "+ " + amount + " zł" }).click();
  await stage.getByRole("button", { name: "Sprawdź kwotę" }).click();
  await expect(stage.getByText("Zakup 2/2")).toBeVisible();
  for (const amount of [10, 5, 1]) await coins.getByRole("button", { name: "+ " + amount + " zł" }).click();
  await stage.getByRole("button", { name: "Sprawdź kwotę" }).click();
  await finishAsGuest(page, title);
});

test("wyścig: błędny wynik nie przesuwa pionka, pełny przebieg nie wywołuje błędu", async ({ page }) => {
  const title = "Wyścig po osi liczbowej";
  await openGame(page, title);
  const stage = page.locator("section[aria-label='" + title + "']");
  await stage.getByRole("button", { name: "18", exact: true }).click();
  await expect(stage.getByText("Etap 1/4")).toBeVisible();
  for (const answer of ["20", "26", "42", "8"]) await stage.getByRole("button", { name: answer, exact: true }).click();
  await finishAsGuest(page, title);
});

test("fabryka: dowolne części można zaznaczać i odznaczać", async ({ page }) => {
  const title = "Fabryka ułamków";
  await openGame(page, title);
  const stage = page.locator("section[aria-label='" + title + "']");
  await stage.getByRole("button", { name: "Część 4" }).click();
  await stage.getByRole("button", { name: "Część 4" }).click();
  await expect(stage.getByText("Zamalowano 0 z 4")).toBeVisible();
  for (const part of [1, 2, 4]) await stage.getByRole("button", { name: "Część " + part }).click();
  await stage.getByRole("button", { name: "Sprawdź ułamek" }).click();
  for (const part of [1, 3]) await stage.getByRole("button", { name: "Część " + part }).click();
  await stage.getByRole("button", { name: "Sprawdź ułamek" }).click();
  await stage.getByRole("group", { name: "Znaki porównania" }).getByRole("button", { name: "=", exact: true }).click();
  await finishAsGuest(page, title);
});

for (const item of [
  { title: "Detektyw błędów", answers: ["Krok 2", "Krok 3", "Krok 2"], wrong: "Krok 1" },
  { title: "Mistrz geometrii", answers: ["24 cm²", "20 cm", "16 cm²"], wrong: "10 cm²" },
  { title: "Pojedynek proporcji", answers: ["450 g", "12 km", "18 zł"], wrong: "400 g" },
  { title: "Szyfr rzymski", answers: ["44", "XIX", "90", "XLVIII"], wrong: "34" },
  { title: "Matematyczny escape room", answers: ["8", "42", "12"], wrong: "7" },
]) {
  test(item.title + ": błędna próba i wszystkie etapy", async ({ page }) => {
    await openGame(page, item.title);
    const stage = page.locator("section[aria-label='" + item.title + "']");
    if (item.title === "Mistrz geometrii") {
      await stage.getByRole("button", { name: "Sprawdź figurę" }).click();
      await expect(stage.getByText("Zaznacz cztery narożniki")).toBeVisible();
      for (const point of ["0,0", "3,0", "3,2", "0,2"]) await stage.getByRole("button", { name: "Punkt " + point }).click();
      await stage.getByRole("button", { name: "Sprawdź figurę" }).click();
    }
    if (item.title === "Szyfr rzymski") await expect(stage.getByLabel(/Pozostały czas/)).toBeVisible();
    if (item.title === "Matematyczny escape room") {
      await stage.getByRole("button", { name: "Pokaż podpowiedź" }).click();
      await expect(stage.getByText("policz wszystkie klucze")).toBeVisible();
    }
    await stage.getByRole("group", { name: "Odpowiedzi" }).getByRole("button", { name: item.wrong, exact: true }).click();
    await expect(stage.getByText("To nie ten wynik. Spróbuj jeszcze raz.")).toBeVisible();
    for (const answer of item.answers) await stage.getByRole("group", { name: "Odpowiedzi" }).getByRole("button", { name: answer, exact: true }).click();
    await finishAsGuest(page, item.title);
  });
}

test("laboratorium: prognoza, dokładnie dziesięć rzutów i częstość empiryczna", async ({ page }) => {
  const title = "Laboratorium prawdopodobieństwa";
  await openGame(page, title);
  const stage = page.locator("section[aria-label='" + title + "']");
  await stage.getByRole("button", { name: "1/6" }).click();
  await expect(stage.getByText("Zła prognoza")).toBeVisible();
  await stage.getByRole("button", { name: "1/2" }).click();
  for (let i = 0; i < 10; i++) await stage.getByRole("button", { name: "Rzuć kostką" }).click();
  await expect(stage.getByRole("button", { name: "Rzuć kostką" })).toHaveCount(0);
  const rolls = (await stage.locator(".edu-game-dice span").allTextContents()).map(Number);
  expect(rolls).toHaveLength(10);
  expect(rolls.every(value => value >= 1 && value <= 6)).toBeTruthy();
  const even = rolls.filter(value => value % 2 === 0).length;
  await stage.getByRole("group", { name: "Częstość parzystych wyników" }).getByRole("button", { name: even + "/10", exact: true }).click();
  await stage.getByRole("button", { name: "Zakończ grę" }).click();
  await expect(stage.getByRole("status")).toContainText("Minigra ukończona");
});

test("liczba 110 i Łowca wyniku: poprawna droga i ponowna próba", async ({ page }) => {
  const authReady = page.waitForResponse(response => response.url() === "http://localhost:18080/api/auth/me");
  await page.goto("/minigry");
  await authReady;
  const builder = page.locator("section[aria-label='Zbuduj liczbę 110']");
  for (let i = 0; i < 10; i++) {
    await builder.locator(".edu-builder-shelves > div").nth(0).getByRole("button", { name: "+ Dodaj" }).click();
    await builder.locator(".edu-builder-shelves > div").nth(1).getByRole("button", { name: "+ Dodaj" }).click();
  }
  await expect(builder.getByText("10 dziesiątek + 10 jedności = 110")).toBeVisible();
  await builder.getByRole("button", { name: "Sprawdź liczbę 110" }).click();
  await builder.getByRole("button", { name: "Zakończ grę" }).click();
  await expect(builder.getByRole("status")).toContainText("Minigra ukończona");

  const hunter = page.locator("section[aria-label='Łowca wyniku']");
  for (const correct of ["63", "55", "56", "8", "200"]) {
    await hunter.getByRole("group", { name: "Wyniki do wyboru" }).getByRole("button", { name: correct, exact: true }).click();
    await hunter.getByRole("button", { name: /Następna runda|Zobacz wynik/ }).click();
  }
  await expect(hunter.getByText("5/5 trafionych wyników")).toBeVisible();
  await hunter.getByRole("button", { name: "Zakończ grę" }).click();
  await expect(hunter.getByRole("status")).toContainText("Minigra ukończona");
});



test("minigry mieszczą się na ekranie telefonu", async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await openGame(page, "Fabryka ułamków");
  await expect(page.getByRole("heading", { name: "Fabryka ułamków" })).toBeVisible();
  const overflow = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth);
  expect(overflow).toBeLessThanOrEqual(1);
});
