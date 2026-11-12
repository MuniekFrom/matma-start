import assert from "node:assert/strict";
import test from "node:test";
import {
  availableTasks,
  domainsForLevel,
  initialMaturaState,
  learningLessonsForLevel,
  maturaTaskBank,
  medalCollection,
  normalizeMaturaState,
  scoreAnswers,
  selectBalancedTasks,
  todayPlan,
} from "../lib/matura-training.ts";

test("training bank exposes every verified matura practice with valid metadata", () => {
  assert.equal(maturaTaskBank.length, 192);
  assert.equal(new Set(maturaTaskBank.map((task) => task.id)).size, 192);
  const questionStructures = maturaTaskBank.map((task) => task.question.toLowerCase()
    .replace(/[-+]?\d+(?:[.,]\d+)?(?:\/\d+)?/g, "#")
    .replace(/\s+/g, " ")
    .trim());
  assert.equal(new Set(questionStructures).size, maturaTaskBank.length,
    "każde zadanie maturalne powinno mieć odrębną konstrukcję, nie tylko inne liczby");
  for (const task of maturaTaskBank) {
    assert.ok(task.chapterId);
    assert.ok(task.chapterTitle);
    assert.equal(task.options.filter((option) => option === task.answer).length, 1, task.id);
    assert.equal(task.hints.length, 3);
    assert.ok(task.hints.every(Boolean));
    assert.ok(task.points === 1 || task.points === 2);
    assert.match(task.question, /[.?:]$/);
    assert.match(task.explanation, /[.]$/);
    assert.doesNotMatch(`${task.question} ${task.explanation}`, /\b(?:Pp|Pc|H|V)=/);
  }
  assert.equal(availableTasks("podstawa").length, 120);
  assert.equal(availableTasks("rozszerzenie").length, 192);
  assert.equal(learningLessonsForLevel("podstawa").length, 40);
  assert.equal(learningLessonsForLevel("rozszerzenie").length, 64);
  for (const lesson of learningLessonsForLevel("rozszerzenie")) {
    assert.ok(lesson.intro);
    assert.ok(lesson.rule);
    assert.ok(lesson.example.task);
    assert.ok(lesson.example.steps.length >= 2);
    assert.ok(lesson.example.answer);
    assert.ok(lesson.chapterId);
  }
});

test("diagnostic selection is deterministic and balanced across curriculum domains", () => {
  assert.equal(domainsForLevel("podstawa").length, 12);
  assert.equal(domainsForLevel("rozszerzenie").length, 24);
  const first = selectBalancedTasks("podstawa", 24, "uczen-1");
  const repeated = selectBalancedTasks("podstawa", 24, "uczen-1");
  assert.deepEqual(first.map((task) => task.id), repeated.map((task) => task.id));
  assert.equal(first.length, 24);
  assert.equal(new Set(first.map((task) => task.id)).size, 24);
  assert.equal(new Set(first.map((task) => task.chapterId)).size, 12);
  const extended = selectBalancedTasks("rozszerzenie", 30, "uczen-2");
  assert.equal(new Set(extended.map((task) => task.chapterId)).size, 24);
});

test("scoring uses task points and the daily plan stays varied", () => {
  const tasks = selectBalancedTasks("podstawa", 8, "arkusz");
  const answers = Object.fromEntries(tasks.map((task) => [task.id, task.answer]));
  const result = scoreAnswers(tasks, answers);
  assert.equal(result.correct, 8);
  assert.equal(result.percent, 100);
  assert.equal(result.points, result.maxPoints);

  const state = initialMaturaState(new Date("2026-09-20T12:00:00"));
  const plan = todayPlan(state, "2026-09-20");
  assert.equal(plan.length, 4);
  assert.equal(new Set(plan.map((task) => task.id)).size, plan.length);
  assert.ok(new Set(plan.map((task) => task.chapterId)).size >= 3);
});

test("persisted state is bounded and medals are derived from real activity", () => {
  const initial = initialMaturaState(new Date("2026-09-20T12:00:00"));
  const attempts = Array.from({ length: 650 }, (_, index) => ({
    taskId: maturaTaskBank[index % maturaTaskBank.length].id,
    selected: "x",
    correct: index === 0,
    mode: "plan",
    hintsUsed: 0,
    answeredAt: new Date(2026, 8, 20, 12, 0, index).toISOString(),
  }));
  const normalized = normalizeMaturaState({ ...initial, attempts, learnedLessonSlugs: ["przedzialy-liczbowe", "nieistniejaca-lekcja"] });
  assert.equal(normalized.attempts.length, 600);
  assert.deepEqual(normalized.learnedLessonSlugs, ["przedzialy-liczbowe"]);
  const medals = medalCollection(normalized);
  assert.equal(medals.find((medal) => medal.id === "start")?.earned, true);
  assert.equal(medals.find((medal) => medal.id === "diagnosis")?.earned, false);
});
