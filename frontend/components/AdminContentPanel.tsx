"use client";

import { FormEvent, useEffect, useState } from "react";
import {
  AdminContentOverview,
  AdminExerciseContent,
  AdminLessonContent,
  api,
  Lesson,
  Topic,
} from "../lib/api";

type LessonDraft = Omit<AdminLessonContent, "id" | "topicId" | "gradeNumber" | "sortOrder" | "exerciseCount">;
type ExerciseDraft = Omit<
  AdminExerciseContent,
  "id" | "topicId" | "lessonId" | "sortOrder" | "qualityComplete" | "qualityIssues"
>;

const EMPTY_LESSON: LessonDraft = {
  title: "",
  introduction: "",
  steps: [""],
  examples: [""],
  prerequisites: [],
  conceptExplanation: "",
  keyTerms: [],
  realLifeContext: "",
  whyItWorks: "",
  quickCheckQuestion: "",
  quickCheckAnswer: "",
};

const EMPTY_EXERCISE: ExerciseDraft = {
  exerciseType: "PRACTICE",
  instruction: "Oblicz.",
  question: "",
  difficulty: "EASY",
  hint: "",
  acceptedAnswers: [""],
  explanation: "",
  qualityStatus: "DRAFT",
};

const lines = (value: string) => value.split("\n").map((item) => item.trim()).filter(Boolean);
const keyTerms = (value: string) => lines(value).map((item) => {
  const [term, ...definition] = item.split("|");
  return { term: term.trim(), definition: definition.join("|").trim() };
}).filter((item) => item.term && item.definition);

export function AdminContentPanel() {
  const [overview, setOverview] = useState<AdminContentOverview | null>(null);
  const [grade, setGrade] = useState(4);
  const [topics, setTopics] = useState<Topic[]>([]);
  const [topicId, setTopicId] = useState("");
  const [lessons, setLessons] = useState<Lesson[]>([]);
  const [lessonId, setLessonId] = useState("");
  const [lesson, setLesson] = useState<AdminLessonContent | null>(null);
  const [lessonDraft, setLessonDraft] = useState<LessonDraft>(EMPTY_LESSON);
  const [creatingLesson, setCreatingLesson] = useState(false);
  const [exercises, setExercises] = useState<AdminExerciseContent[]>([]);
  const [exerciseId, setExerciseId] = useState("");
  const [exerciseDraft, setExerciseDraft] = useState<ExerciseDraft>(EMPTY_EXERCISE);
  const [creatingExercise, setCreatingExercise] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);

  useEffect(() => {
    api<AdminContentOverview>("/api/admin/content/overview").then(setOverview).catch(() => undefined);
  }, []);

  useEffect(() => {
    api<Topic[]>(`/api/grades/${grade}/topics`).then((data) => {
      setTopics(data);
      setTopicId(data[0]?.id ?? "");
    }).catch((reason) => setError(reason instanceof Error ? reason.message : "Nie udało się pobrać działów."));
  }, [grade]);

  useEffect(() => {
    if (!topicId) return;
    api<Lesson[]>(`/api/topics/${topicId}/lessons`).then((data) => {
      setLessons(data);
      setLessonId(data[0]?.id ?? "");
    }).catch((reason) => setError(reason instanceof Error ? reason.message : "Nie udało się pobrać lekcji."));
  }, [topicId]);

  useEffect(() => {
    if (!lessonId || creatingLesson) return;
    Promise.all([
      api<AdminLessonContent>(`/api/admin/content/lessons/${lessonId}`),
      api<AdminExerciseContent[]>(`/api/admin/content/lessons/${lessonId}/exercises`),
    ]).then(([content, tasks]) => {
      setError(null);
      setLesson(content);
      setLessonDraft(content);
      setExercises(tasks);
      setExerciseId(tasks[0]?.id ?? "");
      setExerciseDraft(tasks[0] ?? EMPTY_EXERCISE);
      setCreatingExercise(false);
    }).catch((reason) => {
      setError(reason instanceof Error ? reason.message : "Nie udało się otworzyć lekcji.");
    });
  }, [lessonId, creatingLesson]);

  const selectExercise = (id: string) => {
    setExerciseId(id);
    setCreatingExercise(false);
    setExerciseDraft(exercises.find((item) => item.id === id) ?? EMPTY_EXERCISE);
  };

  const saveLesson = async (event: FormEvent) => {
    event.preventDefault();
    if (!topicId) return;
    setSaving(true); setError(null); setMessage(null);
    try {
      const saved = await api<AdminLessonContent>(creatingLesson
        ? `/api/admin/content/topics/${topicId}/lessons`
        : `/api/admin/content/lessons/${lessonId}`, {
        method: creatingLesson ? "POST" : "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(lessonDraft),
      });
      setCreatingLesson(false);
      setLessonId(saved.id);
      setLesson(saved);
      setMessage(creatingLesson ? "Nowa lekcja została dodana." : "Treść lekcji została zapisana.");
      const updatedLessons = await api<Lesson[]>(`/api/topics/${topicId}/lessons`);
      setLessons(updatedLessons);
      setOverview(await api<AdminContentOverview>("/api/admin/content/overview"));
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Nie udało się zapisać lekcji.");
    } finally { setSaving(false); }
  };

  const saveExercise = async (event: FormEvent) => {
    event.preventDefault();
    if (!lessonId) return;
    setSaving(true); setError(null); setMessage(null);
    try {
      const saved = await api<AdminExerciseContent>(creatingExercise
        ? `/api/admin/content/lessons/${lessonId}/exercises`
        : `/api/admin/content/exercises/${exerciseId}`, {
        method: creatingExercise ? "POST" : "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(exerciseDraft),
      });
      const tasks = await api<AdminExerciseContent[]>(`/api/admin/content/lessons/${lessonId}/exercises`);
      setExercises(tasks); setExerciseId(saved.id); setExerciseDraft(saved); setCreatingExercise(false);
      setMessage(creatingExercise ? "Nowe zadanie zostało dodane." : "Zadanie zostało zapisane.");
      setOverview(await api<AdminContentOverview>("/api/admin/content/overview"));
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Nie udało się zapisać zadania.");
    } finally { setSaving(false); }
  };

  const editList = (field: "steps" | "examples" | "prerequisites", value: string) =>
    setLessonDraft((current) => ({ ...current, [field]: lines(value) }));

  const qualityChecks = [
    { label: "Klasa", ready: Boolean(grade) },
    { label: "Dział", ready: Boolean(topicId) },
    { label: "Lekcja", ready: Boolean(lessonId) },
    { label: "Poziom trudności", ready: Boolean(exerciseDraft.difficulty) },
    { label: "Poprawna odpowiedź", ready: exerciseDraft.acceptedAnswers.some((answer) => answer.trim()) },
    { label: "Podpowiedź", ready: Boolean(exerciseDraft.hint.trim()) },
    { label: "Rozwiązanie krok po kroku", ready: Boolean(exerciseDraft.explanation.trim()) },
  ];
  const qualityReady = qualityChecks.every((check) => check.ready);

  return (
    <section className="edu-admin-content-manager">
      <div className="edu-admin-content-stats">
        <article><small>Działy</small><strong>{overview?.topics ?? "—"}</strong></article>
        <article><small>Lekcje</small><strong>{overview?.lessons ?? "—"}</strong></article>
        <article><small>Zadania</small><strong>{overview?.exercises ?? "—"}</strong></article>
      </div>

      <section className="edu-admin-quality-summary">
        <div><small>Kontrola jakości</small><h2>Obieg publikacji zadań</h2><p>Tylko opublikowane i kompletne zadania są widoczne dla uczniów.</p></div>
        <article className="draft"><span>Szkice</span><strong>{overview?.draftExercises ?? "—"}</strong></article>
        <article className="verified"><span>Sprawdzone</span><strong>{overview?.verifiedExercises ?? "—"}</strong></article>
        <article className="published"><span>Opublikowane</span><strong>{overview?.publishedExercises ?? "—"}</strong></article>
        <article className={overview?.qualityIssues ? "issues warning" : "issues"}><span>Braki danych</span><strong>{overview?.qualityIssues ?? "—"}</strong></article>
      </section>

      {message && <div className="edu-profile-message">✓ {message}</div>}
      {error && <div className="edu-form-error"><span>!</span><p>{error}</p></div>}

      <div className="edu-admin-content-picker">
        <div><small>1</small><label>Klasa<select value={grade} onChange={(event) => { setGrade(Number(event.target.value)); setTopicId(""); setLessonId(""); setLesson(null); setExercises([]); }}>{Array.from({ length: 8 }, (_, index) => <option key={index + 1} value={index + 1}>Klasa {index + 1}</option>)}</select></label></div>
        <div><small>2</small><label>Dział<select value={topicId} onChange={(event) => { setTopicId(event.target.value); setLessonId(""); setLesson(null); setExercises([]); setCreatingLesson(false); }}>{topics.map((topic) => <option key={topic.id} value={topic.id}>{topic.title}</option>)}</select></label></div>
        <div><small>3</small><label>Lekcja<select value={creatingLesson ? "new" : lessonId} onChange={(event) => {
          if (event.target.value === "new") { setCreatingLesson(true); setLessonDraft(EMPTY_LESSON); setLesson(null); setExercises([]); }
          else { setCreatingLesson(false); setLessonId(event.target.value); }
        }}><option value="new">＋ Dodaj nową lekcję</option>{lessons.map((item) => <option key={item.id} value={item.id}>{item.title}</option>)}</select></label></div>
      </div>

      {(lesson || creatingLesson) && <div className="edu-admin-editor-grid">
        <form className="edu-admin-editor" onSubmit={saveLesson}>
          <header><div><small>{creatingLesson ? "Nowy materiał" : `Lekcja · ${lesson?.id}`}</small><h2>{creatingLesson ? "Dodaj lekcję" : "Edytuj lekcję"}</h2></div><button disabled={saving}>{saving ? "Zapisuję…" : "Zapisz lekcję"}</button></header>
          <label>Tytuł<input required maxLength={255} value={lessonDraft.title} onChange={(e) => setLessonDraft({ ...lessonDraft, title: e.target.value })} /></label>
          <label>Wprowadzenie<textarea required rows={4} value={lessonDraft.introduction} onChange={(e) => setLessonDraft({ ...lessonDraft, introduction: e.target.value })} /></label>
          <label>Kroki rozwiązania <small>Każdy krok w nowej linii</small><textarea required rows={6} value={lessonDraft.steps.join("\n")} onChange={(e) => editList("steps", e.target.value)} /></label>
          <label>Przykłady <small>Każdy przykład w nowej linii</small><textarea required rows={5} value={lessonDraft.examples.join("\n")} onChange={(e) => editList("examples", e.target.value)} /></label>
          <label>Co trzeba już umieć <small>Każdy punkt w nowej linii</small><textarea rows={3} value={lessonDraft.prerequisites.join("\n")} onChange={(e) => editList("prerequisites", e.target.value)} /></label>
          <label>Wyjaśnienie pojęcia<textarea required rows={5} value={lessonDraft.conceptExplanation} onChange={(e) => setLessonDraft({ ...lessonDraft, conceptExplanation: e.target.value })} /></label>
          <label>Słowniczek <small>Format: pojęcie | wyjaśnienie</small><textarea rows={4} value={lessonDraft.keyTerms.map((item) => `${item.term} | ${item.definition}`).join("\n")} onChange={(e) => setLessonDraft({ ...lessonDraft, keyTerms: keyTerms(e.target.value) })} /></label>
          <label>Przykład z życia<textarea required rows={3} value={lessonDraft.realLifeContext} onChange={(e) => setLessonDraft({ ...lessonDraft, realLifeContext: e.target.value })} /></label>
          <label>Dlaczego ta metoda działa?<textarea required rows={4} value={lessonDraft.whyItWorks} onChange={(e) => setLessonDraft({ ...lessonDraft, whyItWorks: e.target.value })} /></label>
          <div className="edu-admin-editor-pair"><label>Szybkie pytanie<textarea required rows={3} value={lessonDraft.quickCheckQuestion} onChange={(e) => setLessonDraft({ ...lessonDraft, quickCheckQuestion: e.target.value })} /></label><label>Odpowiedź i wyjaśnienie<textarea required rows={3} value={lessonDraft.quickCheckAnswer} onChange={(e) => setLessonDraft({ ...lessonDraft, quickCheckAnswer: e.target.value })} /></label></div>
        </form>

        {!creatingLesson && <aside className="edu-admin-exercise-manager">
          <header><div><small>Bank ćwiczeń</small><h2>Zadania lekcji</h2></div><button type="button" onClick={() => { setCreatingExercise(true); setExerciseId(""); setExerciseDraft(EMPTY_EXERCISE); }}>＋ Nowe zadanie</button></header>
          <nav>{exercises.map((item, index) => <button type="button" className={item.id === exerciseId && !creatingExercise ? "active" : ""} key={item.id} onClick={() => selectExercise(item.id)}><span>{index + 1}</span><div><strong>{item.question}</strong><small>{item.difficulty} · {item.exerciseType} <i className={`quality-${item.qualityStatus.toLowerCase()}`}>{item.qualityStatus === "DRAFT" ? "Szkic" : item.qualityStatus === "VERIFIED" ? "Sprawdzone" : "Opublikowane"}</i></small></div></button>)}</nav>
          {(exerciseId || creatingExercise) && <form onSubmit={saveExercise}>
            <h3>{creatingExercise ? "Dodaj zadanie" : "Edytuj zadanie"}</h3>
            <div className="edu-admin-editor-pair"><label>Rodzaj<select value={exerciseDraft.exerciseType} onChange={(e) => setExerciseDraft({ ...exerciseDraft, exerciseType: e.target.value as ExerciseDraft["exerciseType"] })}><option value="PRACTICE">Ćwiczenie</option><option value="TEST">Test końcowy</option></select></label><label>Trudność<select value={exerciseDraft.difficulty} onChange={(e) => setExerciseDraft({ ...exerciseDraft, difficulty: e.target.value as ExerciseDraft["difficulty"] })}><option value="EASY">Łatwe</option><option value="MEDIUM">Średnie</option><option value="HARD">Trudne</option></select></label></div>
            <label className="edu-admin-quality-status">Status jakości<select value={exerciseDraft.qualityStatus} onChange={(e) => setExerciseDraft({ ...exerciseDraft, qualityStatus: e.target.value as ExerciseDraft["qualityStatus"] })}><option value="DRAFT">Szkic</option><option value="VERIFIED">Sprawdzone</option><option value="PUBLISHED">Opublikowane</option></select><small>{exerciseDraft.qualityStatus === "DRAFT" ? "Niewidoczne dla uczniów." : exerciseDraft.qualityStatus === "VERIFIED" ? "Gotowe do końcowej publikacji." : "Widoczne dla uczniów."}</small></label>
            <label>Polecenie<input required value={exerciseDraft.instruction} onChange={(e) => setExerciseDraft({ ...exerciseDraft, instruction: e.target.value })} /></label>
            <label>Treść zadania<textarea required rows={4} value={exerciseDraft.question} onChange={(e) => setExerciseDraft({ ...exerciseDraft, question: e.target.value })} /></label>
            <label>Akceptowane odpowiedzi <small>Każda wersja w nowej linii</small><textarea required rows={3} value={exerciseDraft.acceptedAnswers.join("\n")} onChange={(e) => setExerciseDraft({ ...exerciseDraft, acceptedAnswers: lines(e.target.value) })} /></label>
            <label>Podpowiedź<textarea required rows={3} value={exerciseDraft.hint} onChange={(e) => setExerciseDraft({ ...exerciseDraft, hint: e.target.value })} /></label>
            <label>Wyjaśnienie krok po kroku<textarea required rows={5} value={exerciseDraft.explanation} onChange={(e) => setExerciseDraft({ ...exerciseDraft, explanation: e.target.value })} /></label>
            <section className={`edu-admin-quality-checklist ${qualityReady ? "ready" : "incomplete"}`}>
              <header><span>{qualityReady ? "✓" : "!"}</span><div><strong>{qualityReady ? "Zadanie kompletne" : "Uzupełnij wymagane informacje"}</strong><small>{qualityReady ? "Można je sprawdzić lub opublikować." : "Nie publikuj zadania, dopóki wszystkie punkty nie będą gotowe."}</small></div></header>
              <ul>{qualityChecks.map((check) => <li className={check.ready ? "done" : "missing"} key={check.label}><span>{check.ready ? "✓" : "—"}</span>{check.label}</li>)}</ul>
            </section>
            <button className="edu-admin-save-exercise" disabled={saving}>{saving ? "Zapisuję…" : creatingExercise ? "Dodaj zadanie" : "Zapisz zadanie"}</button>
          </form>}
        </aside>}
      </div>}
    </section>
  );
}
