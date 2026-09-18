import assert from "node:assert/strict";
import test from "node:test";
import { lessonBySlug, lessonsForGrade, maturaGrades, maturaLessons } from "../lib/matura-curriculum.ts";

test("each high-school grade has distinct basic and extended lessons", () => {
  assert.deepEqual([...maturaGrades], [1, 2, 3, 4]);
  assert.equal(maturaLessons.length, 32);
  assert.equal(new Set(maturaLessons.map((item) => item.slug)).size, maturaLessons.length);

  for (const grade of maturaGrades) {
    assert.equal(lessonsForGrade(grade, "podstawa").length, 5, `Klasa ${grade}: podstawa`);
    assert.equal(lessonsForGrade(grade, "rozszerzenie").length, 3, `Klasa ${grade}: rozszerzenie`);
    assert.equal(lessonsForGrade(grade).length, 8);
  }
});

test("every lesson has a complete worked example and one unambiguous correct answer", () => {
  for (const item of maturaLessons) {
    assert.match(item.slug, /^[a-z0-9-]+$/);
    assert.equal(lessonBySlug(item.slug), item);
    for (const value of [item.title, item.intro, item.rule, item.example.task, item.example.answer,
      item.practice.question, item.practice.answer, item.practice.explanation, ...item.example.steps]) {
      assert.ok(value.trim(), `Brak treści: ${item.slug}`);
    }
    assert.equal(item.example.steps.length, 2, item.slug);
    assert.equal(item.practice.options.length, 3, item.slug);
    assert.equal(new Set(item.practice.options).size, 3, item.slug);
    assert.equal(item.practice.options.filter((option) => option === item.practice.answer).length, 1, item.slug);
  }
  assert.equal(lessonBySlug("nieistniejaca-lekcja"), undefined);
  assert.equal(lessonsForGrade(5).length, 0);
});

test("representative basic and extended answers are mathematically correct", () => {
  assert.equal(lessonBySlug("potegi-i-pierwiastki").practice.answer, String(3 ** 6));
  assert.equal(lessonBySlug("ciag-arytmetyczny").practice.answer, String(2 + 5 * 3));
  assert.equal(lessonBySlug("ciag-geometryczny").practice.answer, String(5 * 2 ** 3));
  assert.equal(lessonBySlug("kombinacje").practice.answer, String(6 * 5 / 2));
  assert.equal(lessonBySlug("pochodna-funkcji").practice.answer, String(2 * 2 + 3));
});