// Small, self-contained illustrations for the grade picker.
export function GradeArt({ grade }: { grade: number }) {
  const motifs = [
    <g key="blocks" transform="rotate(-8 44 38)">
      <rect x="10" y="34" width="31" height="31" rx="6" fill="#ffb331"/>
      <rect x="43" y="34" width="30" height="31" rx="6" fill="#ff8871"/>
      <rect x="26" y="2" width="31" height="30" rx="6" fill="#fff1cd"/>
      <path d="M37 14l5-4v14m-21 21c1-6 12-5 10 1l-9 10h10m21-12q10-6 10 2l-5 3q8 0 5 5t-10 1"/>
    </g>,
    <g key="abacus" transform="rotate(10 42 38)">
      <rect x="9" y="10" width="65" height="53" rx="6" fill="#a5eddc"/>
      <path fill="#fff" d="M16 17h51v39H16z"/>
      {[25,37,49].map((y,i) => <g key={y}><path d={`M16 ${y}h51`}/>{[19,28,37,46,55].slice(0, i+2).map(x => <rect key={x} x={i===1?x+18:x} y={y-5} width="8" height="10" rx="3" fill={i===1?"#ffbb4b":"#42c6a9"}/>)}</g>)}
    </g>,
    <g key="calc" transform="rotate(-14 42 38)">
      <rect x="19" y="6" width="47" height="60" rx="7" fill="#6c88ed"/>
      <rect x="19" y="3" width="47" height="59" rx="7" fill="#91b9ff"/>
      <rect x="26" y="10" width="33" height="14" rx="3" fill="white"/>
      {[31,42,53].map(x=><g key={x}><path d={`M${x-2} 33h4m-4 9h4`} strokeWidth="4"/><rect x={x-4} y="48" width="8" height="8" rx="2" fill={x===53?"#ffb632":"white"}/></g>)}
    </g>,
    <g key="pie" transform="rotate(10 42 38)">
      <path d="M39 11A27 27 0 1 0 66 38H39Z" fill="#ff9d87"/>
      <path d="M39 38H12M39 38v27M45 32V5a27 27 0 0 1 27 27Z" fill="#ffc956"/>
      <path d="M21 29l4-5m33 26-4 5m-32-7 6 6" stroke="white" strokeWidth="4"/>
    </g>,
    <g key="triangle" transform="rotate(-12 42 38)">
      <path fill="#bb9af8" fillRule="evenodd" d="M13 5v55h63ZM24 30v19h22Z"/>
      <path d="M19 54v6m12-6v6m12-6v6m12-6v6M47 6l-2 17 17-3Z" fill="#ffe17f"/>
    </g>,
    <g key="percent" transform="rotate(13 44 38)" fill="#6cdbe3">
      <path d="M24 61 57 7l7 5-33 53Z"/><circle cx="25" cy="21" r="13"/><circle cx="61" cy="51" r="13"/>
      <circle cx="25" cy="21" r="5" fill="#fff"/><circle cx="61" cy="51" r="5" fill="#fff"/>
    </g>,
    <g key="compass" transform="rotate(8 42 37)">
      <path d="M18 57a33 8 0 1 0 16-7" strokeDasharray="4 5"/>
      <path d="M20 58 38 14h10l19 43-7-2-17-31-16 31Z" fill="#ffbf3e"/>
      <path d="M43 32v10m-16-5h32M43 10V4"/>
      <circle cx="43" cy="16" r="9" fill="#fff6d8"/><circle cx="43" cy="16" r="3" fill="#f69736"/>
    </g>,
    <g key="cube" transform="translate(2 0)">
      <path d="M12 19 41 5l29 14v33L41 66 12 52Z" fill="#a5bbff"/>
      <path d="M12 19 41 5l29 14-29 15Z" fill="#e1eaff"/>
      <path d="M41 34 70 19v33L41 66Z" fill="#6589f8"/>
      <path d="M41 5v33L12 52m29-14 29 14" strokeDasharray="3 5" strokeWidth="1.6"/>
    </g>,
  ];
  return <svg viewBox="0 0 86 72" width="86" height="72" aria-hidden="true" fill="none" stroke="#1b3261" strokeWidth="2.5" strokeLinejoin="round" strokeLinecap="round">{motifs[grade - 1]}</svg>;
}
