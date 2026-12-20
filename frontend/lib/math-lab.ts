export type MathLabKind = "fractions" | "number-line" | "coordinates" | "figures" | "area-perimeter" | "clock" | "money" | "graph" | "prism-net";

function normalize(value: string) {
  return value.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase().replaceAll("ł", "l");
}

export function detectMathLab(lessonId: string, topicId: string, lessonTitle: string): MathLabKind | null {
  const source = normalize(`${lessonId} ${topicId} ${lessonTitle}`);
  if (/(\bsiatk|graniast|prostopadlosc|szescian|ostroslup|bryl|solid|prism)/.test(source)) return "prism-net";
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
