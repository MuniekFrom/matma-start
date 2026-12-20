const paths = {
  arrow: "M4 12h16m-7-7 7 7-7 7",
  next: "m9 6 6 6-6 6",
  down: "m6 9 6 6 6-6",
  search: "M18 10.5A7.5 7.5 0 1 1 3 10.5a7.5 7.5 0 0 1 15 0ZM16 16l5 5",
  close: "M5 5l14 14m0-14L5 19",
  book: "M12 6C9 4 5 4 2 5v14c3-1 7-1 10 1 3-2 7-2 10-1V5c-3-1-7-1-10 1v14",
  cap: "M2 9l10-5 10 5-10 5L2 9Zm4 2v6q6 5 12 0v-6m4-2v7",
  game: "M7 6h10c3 0 5 9 5 12 0 4-5 0-7-2H9c-2 2-7 6-7 2 0-3 2-12 5-12Zm1 4v4m-2-2h4m5 1h.1m2-2h.1",
  flask: "M8 3h8m-6 0v7L4 19q-1 2 2 2h12q3 0 2-2l-6-9V3M7 15c4-2 6 2 10 0",
  pen: "m4 15 12-12q1-1 2 0l3 3q1 1 0 2L9 20l-6 1 1-6Zm10-10 5 5M4 15l5 5",
  check: "m5 12 4 4 10-10",
  user: "M16 8a4 4 0 1 1-8 0 4 4 0 1 1 8 0ZM4 21a8 7 0 0 1 16 0",
  target: "M21 12a9 9 0 1 1-9-9m4 9a4 4 0 1 1-4-4m0 4 6-6m-2 2V5l4-4v3h3l-4 4h-3Z",
  flame: "M12 2c1 6-6 6-4 12-2-1-3-3-3-4C-1 24 20 26 20 14c0-6-5-10-8-12Zm0 19c-4-1-3-5 1-8 0 3 3 3 2 6",
};

export function StudyIcon({ name, size = 20 }: { name: keyof typeof paths; size?: number }) {
  return <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor"
    strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
    <path d={paths[name]} />
  </svg>;
}

export function Wordmark() {
  return <>
    <svg width="41" height="41" viewBox="0 0 42 42" aria-hidden="true" fill="none">
      <path d="M2 10q8-1 18 5v23Q12 33 2 33Z" fill="#3264f5"/>
      <path d="M40 10q-8-1-18 5v23q8-5 18-5Z" fill="#173ba6"/>
      <path d="M5 5q9 0 15 7-6-3-15-4Zm32 0q-9 0-15 7 6-3 15-4Z" fill="#6797ff"/>
      <path d="M8 21h6m-3-3v6m17-4h6m-6 4h6" stroke="white" strokeWidth="2.2" strokeLinecap="round"/>
      <path fill="#ffb629" d="M22 0q0 5 5 5-5 1-5 6-1-5-6-6 5 0 6-5Z"/>
    </svg>
    <span><strong>Matma</strong> Start</span>
  </>;
}
