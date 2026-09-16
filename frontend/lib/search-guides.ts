import editorialGuides from "../content/search-guides.json";
import searchOpportunities from "../content/search-opportunities.json";

export type SearchGuide = {
  queries: string[];
  title: string;
  description: string;
  heading: string;
  introduction: string;
  sections: { heading: string; paragraphs: string[] }[];
  exercises: { question: string; steps: string[]; answer: string }[];
  faq: { question: string; answer: string }[];
  related: { href: string; label: string }[];
};

const guides: Record<string, SearchGuide> = {
  ...editorialGuides,
  ...searchOpportunities,
};

export function getSearchGuide(path: string): SearchGuide | undefined {
  // Only explicit curriculum paths have editorial additions; never match arbitrary object keys.
  return Object.hasOwn(guides, path) ? guides[path as keyof typeof guides] : undefined;
}
