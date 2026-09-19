import assert from "node:assert/strict";
import test from "node:test";
import { lessonBySlug, lessonsForGrade, maturaGrades } from "../lib/matura-curriculum.ts";
import { chaptersForGrade, maturaTableOfContents } from "../lib/matura-table-of-contents.ts";

test("the grade 1-4 table of contents assigns every lesson exactly once", () => {
  for (const grade of maturaGrades) {
    for (const level of ["podstawa", "rozszerzenie"]) {
      const chapters = chaptersForGrade(grade, level);
      assert.ok(chapters.length >= 3, `Klasa ${grade}, ${level}: za mało rozdziałów`);
      assert.equal(new Set(chapters.map((chapter) => chapter.id)).size, chapters.length);

      const assignedSlugs = chapters.flatMap((chapter) => {
        assert.ok(chapter.title.trim());
        assert.ok(chapter.description.trim());
        assert.ok(chapter.lessonSlugs.length > 0, chapter.id);
        return chapter.lessonSlugs;
      });
      assert.equal(new Set(assignedSlugs).size, assignedSlugs.length, `Powtórzona lekcja: klasa ${grade}, ${level}`);

      const expectedSlugs = lessonsForGrade(grade, level).map((lesson) => lesson.slug).sort();
      assert.deepEqual([...assignedSlugs].sort(), expectedSlugs, `Niepełny spis: klasa ${grade}, ${level}`);
      for (const slug of assignedSlugs) {
        const lesson = lessonBySlug(slug);
        assert.equal(lesson.grade, grade);
        assert.equal(lesson.level, level);
        assert.equal(lesson.practices.length, 3);
      }
    }
  }
});

test("unknown grades return no chapters", () => {
  assert.deepEqual(chaptersForGrade(0, "podstawa"), []);
  assert.deepEqual(chaptersForGrade(5, "rozszerzenie"), []);
  assert.deepEqual(Object.keys(maturaTableOfContents), ["1", "2", "3", "4"]);
});