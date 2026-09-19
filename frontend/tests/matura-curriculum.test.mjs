import assert from "node:assert/strict";
import test from "node:test";
import { lessonBySlug, lessonsForGrade, maturaGrades, maturaLessons } from "../lib/matura-curriculum.ts";

test("each high-school grade has a substantial basic and extended path", () => {
  assert.deepEqual([...maturaGrades], [1, 2, 3, 4]);
  assert.equal(maturaLessons.length, 64);
  assert.equal(new Set(maturaLessons.map((item) => item.slug)).size, maturaLessons.length);

  for (const grade of maturaGrades) {
    assert.equal(lessonsForGrade(grade, "podstawa").length, 10, `Klasa ${grade}: podstawa`);
    assert.equal(lessonsForGrade(grade, "rozszerzenie").length, 6, `Klasa ${grade}: rozszerzenie`);
    assert.equal(lessonsForGrade(grade).length, 16);
  }
});

test("every lesson has a worked example and three valid, distinct exercises", () => {
  let exerciseCount = 0;
  for (const item of maturaLessons) {
    assert.match(item.slug, /^[a-z0-9-]+$/);
    assert.equal(lessonBySlug(item.slug), item);
    assert.equal(item.example.steps.length, 2, item.slug);
    assert.equal(item.practices.length, 3, `${item.slug}: liczba ćwiczeń`);
    assert.equal(new Set(item.practices.map((practice) => practice.question)).size, 3, `${item.slug}: różne pytania`);
    for (const value of [item.title, item.intro, item.rule, item.example.task, item.example.answer, ...item.example.steps]) {
      assert.ok(value.trim(), `Brak treści: ${item.slug}`);
    }
    for (const practice of item.practices) {
      exerciseCount += 1;
      for (const value of [practice.question, practice.answer, practice.explanation]) {
        assert.ok(value.trim(), `Brak treści ćwiczenia: ${item.slug}`);
      }
      assert.equal(practice.options.length, 3, item.slug);
      assert.equal(new Set(practice.options).size, 3, item.slug);
      assert.equal(practice.options.filter((option) => option === practice.answer).length, 1, item.slug);
    }
  }
  assert.equal(exerciseCount, 192);
  assert.equal(lessonBySlug("nieistniejaca-lekcja"), undefined);
  assert.equal(lessonsForGrade(5).length, 0);
});

test("representative basic and extended answers are mathematically correct", () => {
  assert.equal(lessonBySlug("potegi-i-pierwiastki").practices[0].answer, String(3 ** 6));
  assert.equal(lessonBySlug("ciag-arytmetyczny").practices[0].answer, String(2 + 5 * 3));
  assert.equal(lessonBySlug("ciag-geometryczny").practices[0].answer, String(5 * 2 ** 3));
  assert.equal(lessonBySlug("kombinacje").practices[0].answer, String(6 * 5 / 2));
  assert.equal(lessonBySlug("pochodna-funkcji").practices[0].answer, String(2 * 2 + 3));
  assert.equal(lessonBySlug("suma-ciagu-arytmetycznego").practices[1].answer, String(5 * (3 + 15) / 2));
  assert.equal(lessonBySlug("permutacje-i-wariacje").practices[0].answer, String(5 * 4 * 3 * 2));
  assert.equal(lessonBySlug("twierdzenie-bayesa").practices[0].answer, "0,45");
});