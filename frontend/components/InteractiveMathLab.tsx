"use client";

import { CSSProperties, PointerEvent as ReactPointerEvent, useRef, useState } from "react";

export type MathLabKind = "fractions" | "number-line" | "coordinates" | "figures" | "area-perimeter" | "clock" | "money" | "graph" | "prism-net";

export const LAB_OPTIONS: { kind: MathLabKind; label: string; short: string }[] = [
  { kind: "fractions", label: "Kolorowe ułamki", short: "Ułamki" },
  { kind: "number-line", label: "Interaktywna oś liczbowa", short: "Oś liczbowa" },
  { kind: "coordinates", label: "Punkty i współrzędne", short: "Współrzędne" },
  { kind: "figures", label: "Budowanie figur", short: "Figury" },
  { kind: "area-perimeter", label: "Pole i obwód", short: "Pole i obwód" },
  { kind: "clock", label: "Zegar ze wskazówkami", short: "Zegar" },
  { kind: "money", label: "Monety i banknoty", short: "Pieniądze" },
  { kind: "graph", label: "Animowane wykresy", short: "Wykresy" },
  { kind: "prism-net", label: "Siatki brył", short: "Bryły" },
];

const LAB_COPY: Record<MathLabKind, { eyebrow: string; title: string; description: string }> = {
  fractions: { eyebrow: "Zobacz część całości", title: "Zbuduj własny ułamek", description: "Klikaj kolorowe części i obserwuj, jak obraz zamienia się w licznik oraz mianownik." },
  "number-line": { eyebrow: "Przesuwaj i porównuj", title: "Znajdź liczbę na osi", description: "Przesuń punkt. Położenie na lewo oznacza liczbę mniejszą, a na prawo — większą." },
  coordinates: { eyebrow: "Ruch na dwóch osiach", title: "Przesuń punkt w układzie współrzędnych", description: "Najpierw wybierz położenie na osi x, potem wysokość na osi y. Możesz również przeciągać punkt." },
  figures: { eyebrow: "Geometria w ruchu", title: "Zbuduj figurę i zmieniaj jej wymiary", description: "Zmieniaj boki oraz wysokość. Figura i jej wynik przeliczają się natychmiast." },
  "area-perimeter": { eyebrow: "Wnętrze czy brzeg?", title: "Odkryj różnicę między polem a obwodem", description: "Przełącz widok: pole koloruje całe wnętrze, a obwód wskazuje wyłącznie brzeg figury." },
  clock: { eyebrow: "Czas bez zgadywania", title: "Ustaw wskazówki zegara", description: "Zmieniaj godzinę i minuty. Krótka wskazówka pokazuje godziny, długa — minuty." },
  money: { eyebrow: "Matematyka na zakupach", title: "Ułóż dokładną kwotę", description: "Dodawaj monety i banknoty, aż otrzymasz wskazaną kwotę. Każde kliknięcie zmienia sumę." },
  graph: { eyebrow: "Od wzoru do obrazu", title: "Zmieniaj wzór i obserwuj wykres", description: "Suwaki zmieniają nachylenie i położenie prostej. Punkt pokazuje konkretną parę x oraz y." },
  "prism-net": { eyebrow: "Od płaskiej siatki do bryły", title: "Złóż siatkę graniastosłupa", description: "Rozłóż bryłę na ściany, policz je, a następnie uruchom składanie." },
};

function normalize(value: string) {
  return value.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase();
}

export function detectMathLab(lessonId: string, topicId: string, lessonTitle: string): MathLabKind | null {
  const source = normalize(`${lessonId} ${topicId} ${lessonTitle}`);
  if (/(siatk|graniast|prostopadlosc|szescian|ostroslup|bryl|solid|prism)/.test(source)) return "prism-net";
  if (/(wspolrzed|coordinate|punkt.*uklad)/.test(source)) return "coordinates";
  if (/(wykres|diagram|funkcj|statyst|graph)/.test(source)) return "graph";
  if (/(monet|banknot|pieniadz|zakup|money)/.test(source)) return "money";
  if (/(zegar|godzin|czas|clock)/.test(source)) return "clock";
  if (/(obwod|pole figur|pole prost|pole kwadrat|area|perimeter)/.test(source)) return "area-perimeter";
  if (/(os liczbow|number.line|liczb.*osi|porownywanie liczb calkow)/.test(source)) return "number-line";
  if (/(ulam|fraction)/.test(source)) return "fractions";
  if (/(figur|trojkat|czworokat|wielokat|prostokat|kwadrat|geometry)/.test(source)) return "figures";
  return null;
}

function FractionValue({ numerator, denominator }: { numerator: number; denominator: number }) {
  return <span className="edu-lab-fraction" aria-label={`${numerator} przez ${denominator}`}><b>{numerator}</b><i /><b>{denominator}</b></span>;
}

function FractionLab() {
  const [denominator, setDenominator] = useState(4);
  const [numerator, setNumerator] = useState(1);
  const changeDenominator = (value: number) => {
    setDenominator(value);
    setNumerator((current) => Math.min(current, value));
  };
  return (
    <div className="edu-lab-workspace edu-fraction-lab">
      <div className="edu-fraction-visual" style={{ "--parts": denominator } as CSSProperties}>
        {Array.from({ length: denominator }, (_, index) => <button type="button" className={index < numerator ? "selected" : ""} key={index} onClick={() => setNumerator(index + 1 === numerator ? index : index + 1)} aria-label={`${index < numerator ? "Odznacz" : "Zaznacz"} część ${index + 1}`} />)}
      </div>
      <div className="edu-lab-result"><span>Zaznaczona część</span><strong><FractionValue numerator={numerator} denominator={denominator} /></strong><p>{numerator} z {denominator} równych części</p></div>
      <div className="edu-lab-controls two">
        <label><span>Liczba wszystkich części <b>{denominator}</b></span><input type="range" min="2" max="12" value={denominator} onChange={(event) => changeDenominator(Number(event.target.value))} /></label>
        <label><span>Liczba kolorowych części <b>{numerator}</b></span><input type="range" min="0" max={denominator} value={numerator} onChange={(event) => setNumerator(Number(event.target.value))} /></label>
      </div>
    </div>
  );
}

function NumberLineLab() {
  const [value, setValue] = useState(0);
  const ticks = Array.from({ length: 21 }, (_, index) => index - 10);
  return (
    <div className="edu-lab-workspace edu-number-line-lab">
      <div className="edu-number-line" role="img" aria-label={`Punkt znajduje się na liczbie ${value}`}>
        <div className="edu-number-line-track" />
        <div className="edu-number-line-point" style={{ left: `${(value + 10) * 5}%` }}><b>{value}</b><span /></div>
        <div className="edu-number-line-ticks">{ticks.map((tick) => <button type="button" className={tick === value ? "current" : ""} key={tick} onClick={() => setValue(tick)}><i />{tick % 2 === 0 && <span>{tick}</span>}</button>)}</div>
      </div>
      <label className="edu-lab-range"><span>Przesuń punkt <b>{value}</b></span><input type="range" min="-10" max="10" value={value} onChange={(event) => setValue(Number(event.target.value))} /></label>
      <p className="edu-lab-observation">{value < 0 ? `${value} leży po lewej stronie zera, więc jest liczbą ujemną.` : value > 0 ? `${value} leży po prawej stronie zera, więc jest liczbą dodatnią.` : "Zero oddziela liczby ujemne od dodatnich."}</p>
    </div>
  );
}

function CoordinateLab() {
  const [point, setPoint] = useState({ x: 2, y: 3 });
  const dragging = useRef(false);
  const updateFromPointer = (event: ReactPointerEvent<SVGSVGElement>) => {
    if (!dragging.current) return;
    const rect = event.currentTarget.getBoundingClientRect();
    const rawX = ((event.clientX - rect.left) / rect.width * 360 - 30) / 30 - 5;
    const rawY = 5 - ((event.clientY - rect.top) / rect.height * 360 - 30) / 30;
    setPoint({ x: Math.max(-5, Math.min(5, Math.round(rawX))), y: Math.max(-5, Math.min(5, Math.round(rawY))) });
  };
  const grid = Array.from({ length: 11 }, (_, index) => 30 + index * 30);
  return (
    <div className="edu-lab-workspace edu-coordinate-lab">
      <svg viewBox="0 0 360 360" className="edu-coordinate-plane" aria-label={`Punkt ma współrzędne ${point.x}, ${point.y}`} onPointerDown={(event) => { dragging.current = true; event.currentTarget.setPointerCapture(event.pointerId); updateFromPointer(event); }} onPointerMove={updateFromPointer} onPointerUp={() => { dragging.current = false; }} onPointerCancel={() => { dragging.current = false; }}>
        <title>Interaktywny układ współrzędnych</title><desc>Przeciągaj punkt lub użyj suwaków pod wykresem.</desc>
        {grid.map((position) => <g key={position}><line x1={position} y1="30" x2={position} y2="330" className="grid" /><line x1="30" y1={position} x2="330" y2={position} className="grid" /></g>)}
        <line x1="30" y1="180" x2="330" y2="180" className="axis" /><line x1="180" y1="30" x2="180" y2="330" className="axis" />
        <text x="337" y="174">x</text><text x="188" y="25">y</text>
        <line x1="180" y1={180 - point.y * 30} x2={180 + point.x * 30} y2={180 - point.y * 30} className="guide" /><line x1={180 + point.x * 30} y1="180" x2={180 + point.x * 30} y2={180 - point.y * 30} className="guide" />
        <circle cx={180 + point.x * 30} cy={180 - point.y * 30} r="13" className="point" /><text x={192 + point.x * 30} y={166 - point.y * 30} className="point-label">P({point.x}, {point.y})</text>
      </svg>
      <div className="edu-lab-controls two"><label><span>Współrzędna x <b>{point.x}</b></span><input type="range" min="-5" max="5" value={point.x} onChange={(event) => setPoint((current) => ({ ...current, x: Number(event.target.value) }))} /></label><label><span>Współrzędna y <b>{point.y}</b></span><input type="range" min="-5" max="5" value={point.y} onChange={(event) => setPoint((current) => ({ ...current, y: Number(event.target.value) }))} /></label></div>
    </div>
  );
}

function FigureLab() {
  const [shape, setShape] = useState<"rectangle" | "triangle">("rectangle");
  const [width, setWidth] = useState(5);
  const [height, setHeight] = useState(3);
  const area = shape === "rectangle" ? width * height : width * height / 2;
  return (
    <div className="edu-lab-workspace edu-figure-lab">
      <div className="edu-lab-switch"><button type="button" className={shape === "rectangle" ? "active" : ""} onClick={() => setShape("rectangle")}>Prostokąt</button><button type="button" className={shape === "triangle" ? "active" : ""} onClick={() => setShape("triangle")}>Trójkąt</button></div>
      <svg viewBox="0 0 420 250" className="edu-figure-builder" aria-label={`${shape === "rectangle" ? "Prostokąt" : "Trójkąt"} o podstawie ${width} i wysokości ${height}`}>
        <title>Figura o zmiennych wymiarach</title>
        {shape === "rectangle" ? <rect x={210 - width * 25} y={125 - height * 25} width={width * 50} height={height * 50} /> : <polygon points={`210,${125 - height * 25} ${210 - width * 25},${125 + height * 25} ${210 + width * 25},${125 + height * 25}`} />}
        <text x="210" y="235" textAnchor="middle">podstawa = {width}</text><text x="14" y="128">h = {height}</text>
      </svg>
      <div className="edu-lab-equation"><span>Pole figury</span><strong>{shape === "rectangle" ? `${width} · ${height}` : `(${width} · ${height}) : 2`} = {area}</strong><small>jednostek kwadratowych</small></div>
      <div className="edu-lab-controls two"><label><span>Podstawa <b>{width}</b></span><input type="range" min="2" max="7" value={width} onChange={(event) => setWidth(Number(event.target.value))} /></label><label><span>Wysokość <b>{height}</b></span><input type="range" min="2" max="4" value={height} onChange={(event) => setHeight(Number(event.target.value))} /></label></div>
    </div>
  );
}

function AreaPerimeterLab() {
  const [mode, setMode] = useState<"area" | "perimeter">("area");
  const [columns, setColumns] = useState(6);
  const [rows, setRows] = useState(4);
  return (
    <div className="edu-lab-workspace edu-area-lab">
      <div className="edu-lab-switch"><button type="button" className={mode === "area" ? "active" : ""} onClick={() => setMode("area")}>Zaznacz pole</button><button type="button" className={mode === "perimeter" ? "active" : ""} onClick={() => setMode("perimeter")}>Zaznacz obwód</button></div>
      <div className={`edu-area-grid mode-${mode}`} style={{ gridTemplateColumns: `repeat(${columns}, 1fr)`, "--columns": columns } as CSSProperties} aria-label={mode === "area" ? `Pole wynosi ${columns * rows}` : `Obwód wynosi ${2 * (columns + rows)}`}>
        {Array.from({ length: columns * rows }, (_, index) => { const row = Math.floor(index / columns); const column = index % columns; const edge = row === 0 || row === rows - 1 || column === 0 || column === columns - 1; return <span className={edge ? "edge" : ""} key={index} />; })}
      </div>
      <div className="edu-lab-equation"><span>{mode === "area" ? "Pole liczy kratki wewnątrz" : "Obwód mierzy długość brzegu"}</span><strong>{mode === "area" ? `${columns} · ${rows} = ${columns * rows}` : `2 · (${columns} + ${rows}) = ${2 * (columns + rows)}`}</strong><small>{mode === "area" ? "jednostek kwadratowych" : "jednostek długości"}</small></div>
      <div className="edu-lab-controls two"><label><span>Szerokość <b>{columns}</b></span><input type="range" min="2" max="10" value={columns} onChange={(event) => setColumns(Number(event.target.value))} /></label><label><span>Wysokość <b>{rows}</b></span><input type="range" min="2" max="7" value={rows} onChange={(event) => setRows(Number(event.target.value))} /></label></div>
    </div>
  );
}

function ClockLab() {
  const [hour, setHour] = useState(3);
  const [minute, setMinute] = useState(0);
  const hourAngle = (hour % 12) * 30 + minute * .5;
  const minuteAngle = minute * 6;
  return (
    <div className="edu-lab-workspace edu-clock-lab">
      <div className="edu-clock" role="img" aria-label={`Godzina ${hour}:${String(minute).padStart(2, "0")}`}>
        {Array.from({ length: 12 }, (_, index) => index + 1).map((number) => { const angle = number * 30 * Math.PI / 180; return <span key={number} style={{ left: `${50 + Math.sin(angle) * 41}%`, top: `${50 - Math.cos(angle) * 41}%` }}>{number}</span>; })}
        <i className="hour-hand" style={{ transform: `translateX(-50%) rotate(${hourAngle}deg)` }} /><i className="minute-hand" style={{ transform: `translateX(-50%) rotate(${minuteAngle}deg)` }} /><b />
      </div>
      <div className="edu-clock-digital">{String(hour).padStart(2, "0")}<span>:</span>{String(minute).padStart(2, "0")}</div>
      <div className="edu-lab-controls two"><label><span>Godzina <b>{hour}</b></span><input type="range" min="1" max="12" value={hour} onChange={(event) => setHour(Number(event.target.value))} /></label><label><span>Minuty <b>{minute}</b></span><input type="range" min="0" max="55" step="5" value={minute} onChange={(event) => setMinute(Number(event.target.value))} /></label></div>
    </div>
  );
}

const MONEY = [
  { value: 10, label: "10 gr", type: "coin" }, { value: 20, label: "20 gr", type: "coin" }, { value: 50, label: "50 gr", type: "coin" },
  { value: 100, label: "1 zł", type: "coin" }, { value: 200, label: "2 zł", type: "coin" }, { value: 500, label: "5 zł", type: "coin" },
  { value: 1000, label: "10 zł", type: "note" }, { value: 2000, label: "20 zł", type: "note" }, { value: 5000, label: "50 zł", type: "note" },
];

function formatMoney(value: number) { return `${(value / 100).toFixed(2).replace(".", ",")} zł`; }

function MoneyLab() {
  const target = 1250;
  const [pieces, setPieces] = useState<typeof MONEY>([]);
  const total = pieces.reduce((sum, piece) => sum + piece.value, 0);
  return (
    <div className="edu-lab-workspace edu-money-lab">
      <div className="edu-money-target"><span>Ułóż kwotę</span><strong>{formatMoney(target)}</strong><p className={total === target ? "success" : total > target ? "over" : ""}>{total === target ? "Dokładnie! Zadanie wykonane." : total > target ? `Za dużo o ${formatMoney(total - target)}` : `Brakuje ${formatMoney(target - total)}`}</p></div>
      <div className="edu-money-palette">{MONEY.map((piece) => <button type="button" className={piece.type} key={piece.value} onClick={() => setPieces((current) => [...current, piece])}>{piece.label}</button>)}</div>
      <div className="edu-money-wallet"><div>{pieces.length ? pieces.map((piece, index) => <button type="button" className={piece.type} key={`${piece.value}-${index}`} onClick={() => setPieces((current) => current.filter((_, itemIndex) => itemIndex !== index))} aria-label={`Usuń ${piece.label}`}>{piece.label}</button>) : <p>Kliknij monety lub banknoty powyżej.</p>}</div><strong>Suma: {formatMoney(total)}</strong></div>
      <button type="button" className="edu-lab-reset" onClick={() => setPieces([])} disabled={!pieces.length}>Wyczyść portfel</button>
    </div>
  );
}

function GraphLab() {
  const [slope, setSlope] = useState(1);
  const [intercept, setIntercept] = useState(0);
  const [selectedX, setSelectedX] = useState(2);
  const mapX = (x: number) => 180 + x * 30;
  const mapY = (y: number) => 150 - y * 25;
  const y = slope * selectedX + intercept;
  const gridX = Array.from({ length: 11 }, (_, index) => 30 + index * 30);
  const gridY = Array.from({ length: 11 }, (_, index) => 25 + index * 25);
  return (
    <div className="edu-lab-workspace edu-graph-lab">
      <svg viewBox="0 0 360 300" className="edu-animated-graph" aria-label={`Wykres funkcji y równa się ${slope}x plus ${intercept}`}>
        <title>Animowany wykres funkcji liniowej</title>
        <defs><clipPath id="edu-graph-clip"><rect x="30" y="25" width="300" height="250" /></clipPath></defs>
        {gridX.map((position) => <line key={`x-${position}`} x1={position} y1="25" x2={position} y2="275" className="grid" />)}{gridY.map((position) => <line key={`y-${position}`} x1="30" y1={position} x2="330" y2={position} className="grid" />)}
        <line x1="30" y1="150" x2="330" y2="150" className="axis" /><line x1="180" y1="25" x2="180" y2="275" className="axis" />
        <g clipPath="url(#edu-graph-clip)"><line x1={mapX(-5)} y1={mapY(slope * -5 + intercept)} x2={mapX(5)} y2={mapY(slope * 5 + intercept)} className="function-line" /><circle cx={mapX(selectedX)} cy={mapY(y)} r="8" className="graph-point" /></g>
        <text x={Math.min(306, Math.max(35, mapX(selectedX) + 10))} y={Math.min(270, Math.max(35, mapY(y) - 12))}>({selectedX}, {y})</text>
      </svg>
      <div className="edu-lab-equation"><span>Wzór prostej</span><strong>y = {slope === -1 ? "−x" : slope === 1 ? "x" : `${slope}x`} {intercept > 0 ? `+ ${intercept}` : intercept < 0 ? `− ${Math.abs(intercept)}` : ""}</strong><small>Dla x = {selectedX} otrzymujemy y = {y}</small></div>
      <div className="edu-lab-controls three"><label><span>Nachylenie a <b>{slope}</b></span><input type="range" min="-3" max="3" value={slope} onChange={(event) => setSlope(Number(event.target.value))} /></label><label><span>Przesunięcie b <b>{intercept}</b></span><input type="range" min="-4" max="4" value={intercept} onChange={(event) => setIntercept(Number(event.target.value))} /></label><label><span>Wybrany x <b>{selectedX}</b></span><input type="range" min="-4" max="4" value={selectedX} onChange={(event) => setSelectedX(Number(event.target.value))} /></label></div>
    </div>
  );
}

function PrismNetLab() {
  const [folded, setFolded] = useState(false);
  const [shape, setShape] = useState<"cube" | "cuboid">("cube");
  return (
    <div className="edu-lab-workspace edu-prism-lab">
      <div className="edu-lab-switch"><button type="button" className={shape === "cube" ? "active" : ""} onClick={() => { setShape("cube"); setFolded(false); }}>Sześcian</button><button type="button" className={shape === "cuboid" ? "active" : ""} onClick={() => { setShape("cuboid"); setFolded(false); }}>Prostopadłościan</button></div>
      <div className={`edu-prism-stage ${folded ? "is-folded" : ""} shape-${shape}`} role="img" aria-label={folded ? "Złożona bryła" : "Rozłożona siatka bryły"}>
        {(["front", "left", "right", "back", "top", "bottom"] as const).map((face, index) => <span className={`face face-${face}`} key={face}><b>{index + 1}</b></span>)}
      </div>
      <div className="edu-prism-copy"><strong>{folded ? "Bryła jest złożona" : "To jest płaska siatka"}</strong><p>Ma 6 ścian. {shape === "cube" ? "W sześcianie wszystkie są kwadratami." : "W prostopadłościanie przeciwległe ściany są jednakowe."}</p></div>
      <button type="button" className="edu-lab-fold" onClick={() => setFolded((current) => !current)}>{folded ? "Rozłóż siatkę" : "Złóż bryłę"}</button>
    </div>
  );
}

function LabView({ kind }: { kind: MathLabKind }) {
  if (kind === "fractions") return <FractionLab />;
  if (kind === "number-line") return <NumberLineLab />;
  if (kind === "coordinates") return <CoordinateLab />;
  if (kind === "figures") return <FigureLab />;
  if (kind === "area-perimeter") return <AreaPerimeterLab />;
  if (kind === "clock") return <ClockLab />;
  if (kind === "money") return <MoneyLab />;
  if (kind === "graph") return <GraphLab />;
  return <PrismNetLab />;
}

function LabShell({ kind, compact = false }: { kind: MathLabKind; compact?: boolean }) {
  const copy = LAB_COPY[kind];
  return (
    <section className={`edu-math-lab lab-${kind} ${compact ? "compact" : ""}`} id={compact ? "laboratorium" : undefined}>
      <header><span>{copy.eyebrow}</span><h2>{copy.title}</h2><p>{copy.description}</p></header>
      <LabView kind={kind} />
      <footer><span>1</span><p><strong>Najpierw zobacz i poruszaj.</strong> Potem nazwij to, co się zmieniło. Dopiero na końcu zapisz działanie matematyczne.</p></footer>
    </section>
  );
}

export function InteractiveMathLab({ lessonId, topicId, lessonTitle }: { lessonId: string; topicId: string; lessonTitle: string }) {
  const kind = detectMathLab(lessonId, topicId, lessonTitle);
  return kind ? <LabShell kind={kind} compact /> : null;
}

export function MathLabGallery() {
  const [selected, setSelected] = useState<MathLabKind>("fractions");
  return (
    <>
      <nav className="edu-lab-picker" aria-label="Wybierz pomoc matematyczną">{LAB_OPTIONS.map((option, index) => <button type="button" key={option.kind} className={selected === option.kind ? "active" : ""} onClick={() => setSelected(option.kind)}><span>{String(index + 1).padStart(2, "0")}</span>{option.short}</button>)}</nav>
      <LabShell kind={selected} />
    </>
  );
}
