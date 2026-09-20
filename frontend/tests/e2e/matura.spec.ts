import { expect, test } from "@playwright/test";

test("matura offers four grades with distinct basic and extended paths", async ({ page }) => {
  await page.goto("/matura");
  await expect(page.getByRole("heading", { name: "Matma Start Matura" })).toBeVisible();
  for (const grade of [1, 2, 3, 4]) {
    await expect(page.locator(`a[href="/matura/klasa/${grade}#podstawa"]`)).toBeVisible();
    await expect(page.locator(`a[href="/matura/klasa/${grade}#rozszerzenie"]`)).toBeVisible();
  }
  for (const grade of [1, 2, 3, 4]) {
    await page.goto(`/matura/klasa/${grade}`);
    await expect(page.getByRole("heading", { name: `Spis treści klasy ${grade}` })).toBeVisible();
    await expect(page.locator("section[aria-labelledby='toc-heading'] a[href^='#']")).toHaveCount(6);
    await expect(page.locator("#podstawa a[href^='/matura/lekcja/']")).toHaveCount(10);
    await expect(page.locator("#rozszerzenie a[href^='/matura/lekcja/']")).toHaveCount(6);
    await expect(page.locator("#rozszerzenie").getByRole("heading", { name: "Rozszerzenie" })).toBeVisible();
  }
  await page.goto("/matura/lekcja/twierdzenie-bayesa");
  await expect(page.getByRole("heading", { name: "Twierdzenie Bayesa" })).toBeVisible();
  await expect(page.getByText("1 z 3", { exact: true })).toBeVisible();
});

test("an extended lesson explains the answer and lets the student retry", async ({ page }) => {
  await page.goto("/matura/lekcja/wartosc-bezwzgledna");
  await expect(page.getByRole("heading", { name: "Równania z wartością bezwzględną" })).toBeVisible();
  await expect(page.getByText("Rozszerzenie", { exact: true }).first()).toBeVisible();
  await expect(page.getByRole("heading", { name: "Sprawdź się" })).toBeVisible();
  await page.getByRole("button", { name: "x = 2 lub x = 6" }).click();
  await expect(page.getByRole("status")).toContainText("Jeszcze nie");
  await page.getByRole("button", { name: "x = −2 lub x = 6" }).click();
  await expect(page.getByRole("status")).toContainText("Dobrze!");
  await expect(page.getByRole("status")).toContainText("x − 2 = 4");
  await page.getByRole("button", { name: "Następne ćwiczenie" }).click();
  await expect(page.getByText("2 z 3", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: "x = −4 lub x = 4" }).click();
  await page.getByRole("button", { name: "Następne ćwiczenie" }).click();
  await expect(page.getByText("3 z 3", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: "0", exact: true }).click();
  await expect(page.getByRole("status")).toContainText("Ukończono wszystkie ćwiczenia");
});

test("matura landing and class pages fit an iPhone-sized screen", async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 });
  for (const path of ["/matura", "/matura/klasa/1", "/matura/lekcja/wartosc-bezwzgledna"]) {
    await page.goto(path);
    await expect(page.locator("main")).toBeVisible();
    const scrollWidth = await page.evaluate(() => document.documentElement.scrollWidth);
    expect(scrollWidth, `${path} has horizontal overflow`).toBeLessThanOrEqual(390);
  }
});
test("matura training center offers a daily plan, formulas and persistent level choice", async ({ page }) => {
  await page.goto("/matura/trening");
  await expect(page.getByRole("heading", { name: /Twój trening do matury/ })).toBeVisible();
  await expect(page.getByText("gotowości", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Poziom rozszerzony" }).click();
  await page.getByRole("button", { name: /Plan na dziś/ }).click();
  await expect(page.getByRole("heading", { name: /zadań na około/ })).toBeVisible();
  await page.getByRole("button", { name: /Zacznij dzisiejszy trening/ }).click();
  await expect(page.getByRole("heading", { name: "Zadanie 1 z 4" })).toBeVisible();
  await page.locator("article").filter({ has: page.getByRole("heading", { level: 3 }) }).getByRole("button").first().click();
  await expect(page.getByText(/Dobrze!|Jeszcze nie\./)).toBeVisible();
  await page.getByRole("button", { name: "Przerwij" }).click();
  await page.getByRole("button", { name: "Wzory" }).click();
  await expect(page.getByRole("heading", { name: "Znajdź wzór i naucz się go używać" })).toBeVisible();
  await expect(page.getByText("Twierdzenie Pitagorasa", { exact: true })).toBeVisible();

  await page.setViewportSize({ width: 390, height: 844 });
  await page.reload();
  await expect(page.getByRole("button", { name: "Poziom rozszerzony" })).toHaveClass(/active/);
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(390);
});
test("matura training teaches the topic before starting exercises", async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto("/matura/trening");
  await page.getByRole("button", { name: "Nauka", exact: true }).click();
  await expect(page.getByRole("heading", { name: "Najpierw nauka, potem ćwiczenia" })).toBeVisible();
  await expect(page.getByText("poznanych lekcji", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: /Rozpocznij naukę/ }).first().click();
  await expect(page.getByRole("heading", { name: "Co trzeba zrozumieć?" })).toBeVisible();
  await expect(page.getByRole("button", { name: "Ćwicz ten temat" })).toBeDisabled();
  await page.getByRole("button", { name: "Pokaż pierwszy krok" }).click();
  await page.getByRole("button", { name: "Pokaż kolejny krok" }).click();
  await expect(page.getByText("Odpowiedź", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Oznacz lekcję jako poznaną" }).click();
  await page.getByRole("button", { name: "Ćwicz ten temat" }).click();
  await expect(page.getByRole("heading", { name: "Zadanie 1 z 3" })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(390);
});
