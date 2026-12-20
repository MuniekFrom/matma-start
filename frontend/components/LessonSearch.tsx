"use client";

import Link from "next/link";
import { useRef, useState } from "react";
import { api } from "../lib/api";
import type { SeoIndex } from "../lib/curriculum-seo";
import { StudyIcon } from "./StudyIcon";

function simplify(value: string) {
  return value.toLocaleLowerCase("pl").normalize("NFD").replace(/\p{M}/gu, "").replaceAll("ł", "l");
}

async function loadLessons() {
  const { lessons } = await api<SeoIndex>("/api/seo/index");
  return lessons.filter(item => item.title).map(({ id, title, gradeNumber }) => ({
    id, title, gradeNumber, keywords: simplify(title + " klasa " + gradeNumber),
  }));
}

type Lessons = Awaited<ReturnType<typeof loadLessons>>;

export function LessonSearch({ ready }: { ready: boolean }) {
  const dialog = useRef<HTMLDialogElement>(null);
  const [lessons, setLessons] = useState<Lessons>();
  const [query, setQuery] = useState("");
  const [failed, setFailed] = useState(false);
  const pending = useRef(false);

  async function load() {
    if (pending.current || lessons) return;
    pending.current = true;
    setFailed(false);
    try {
      const items = await loadLessons();
      if (items.length) setLessons(items);
      else setFailed(true);
    } catch {
      setFailed(true);
    } finally {
      pending.current = false;
    }
  }

  const words = simplify(query).split(/[\s,]+/).filter(Boolean);
  const matches = lessons?.filter(item => words.every(word => item.keywords.includes(word)));

  return <>
    <button className="study-search-trigger" type="button" disabled={!ready} aria-label="Szukaj lekcji" aria-haspopup="dialog"
      onClick={() => { dialog.current?.showModal(); void load(); }}>
      <StudyIcon name="search" size={21} />
    </button>
    <dialog ref={dialog} className="study-search" aria-labelledby="search-title"
      onClick={event => { if (event.target === event.currentTarget) dialog.current?.close(); }}>
      <div>
        <div className="study-search-top">
          <h2 id="search-title">Znajdź lekcję w klasach 1–8</h2>
          <button type="button" aria-label="Zamknij wyszukiwarkę" onClick={() => dialog.current?.close()}><StudyIcon name="close" /></button>
        </div>
        <label>
          <StudyIcon name="search" />
          <input type="search" autoFocus aria-label="Temat lub klasa" placeholder="Np. ułamki, klasa 5" value={query} onChange={event => setQuery(event.target.value)} />
        </label>
        {failed ? <p role="alert">Nie udało się pobrać lekcji. <button onClick={load}>Spróbuj ponownie</button></p> : (
          <p role="status">{!matches ? "Pobieram lekcje…" : !matches.length ? "Brak wyników. Spróbuj krótszego hasła." : "Znalezione lekcje (" + matches.length + ")"}</p>
        )}
        <div className="study-search-list">
          {matches?.slice(0, 20).map(item =>
            <Link href={"/lekcja/" + item.id} key={item.id} prefetch={false} onClick={() => dialog.current?.close()}>
              <span>Klasa {item.gradeNumber}</span>{item.title}<StudyIcon name="next" size={16} />
            </Link>
          )}
          {matches && matches.length > 20 && <p>Widać pierwsze 20 wyników. Dopisz temat lub numer klasy, aby zawęzić listę.</p>}
        </div>
      </div>
    </dialog>
  </>;
}
