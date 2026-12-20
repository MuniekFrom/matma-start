import assert from "node:assert/strict";
import { access, readFile } from "node:fs/promises";
import test from "node:test";
import { detectMathLab } from "../lib/math-lab.ts";

test("dobiera laboratorium do tematu i nie myli dziesiątek z siatkami brył", () => {
  assert.equal(detectMathLab("l2-tens-ones", "g2-numbers", "Dziesiątki i jedności"), null);
  assert.equal(detectMathLab("l3-hundreds-tens-ones", "g3-numbers", "Setki, dziesiątki i jedności"), null);
  assert.equal(detectMathLab("l5", "g5", "Siatki brył"), "prism-net");
  assert.equal(detectMathLab("l4", "g4", "Ułamki zwykłe"), "fractions");
});

const templateRoot = new URL("../", import.meta.url);
const testApiUrl = process.env.NEXT_PUBLIC_API_URL;
const testSiteUrl = process.env.NEXT_PUBLIC_SITE_URL;

if (!testApiUrl || !testSiteUrl) {
  throw new Error("Testy renderowania wymagają NEXT_PUBLIC_API_URL i NEXT_PUBLIC_SITE_URL.");
}

const testApiOrigin = new URL(testApiUrl).origin;
const normalizedTestSiteUrl = testSiteUrl.replace(/\/+$/, "");

function escaped(value) {
  return value.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
}

async function render() {
  const workerUrl = new URL("../dist/server/index.js", import.meta.url);
  workerUrl.searchParams.set("test", `${process.pid}-${Date.now()}`);
  const { default: worker } = await import(workerUrl.href);

  return worker.fetch(
    new Request("http://localhost/", {
      headers: { accept: "text/html" },
    }),
    {
      ASSETS: {
        fetch: async () => new Response("Not found", { status: 404 }),
      },
    },
    {
      waitUntil() {},
      passThroughOnException() {},
    },
  );
}

async function renderPath(path) {
  const workerUrl = new URL("../dist/server/index.js", import.meta.url);
  workerUrl.searchParams.set("test", `${process.pid}-${Date.now()}-${path}`);
  const { default: worker } = await import(workerUrl.href);

  return worker.fetch(
    new Request(`http://localhost${path}`),
    { ASSETS: { fetch: async () => new Response("Not found", { status: 404 }) } },
    { waitUntil() {}, passThroughOnException() {} },
  );
}

const seoTopic = {
  id: "g4-fractions",
  gradeNumber: 4,
  title: "Ułamki zwykłe",
  description: "Poznaj ułamki zwykłe i naucz się wykonywać na nich działania.",
  lessonCount: 1,
  exerciseCount: 8,
};

const seoLesson = {
  id: "l4-fractions-basics",
  topicId: "g4-fractions",
  title: "Czym jest ułamek?",
  introduction: "Dowiedz się, jak ułamek opisuje część całości.",
  steps: ["Podziel całość", "Policz części", "Zapisz ułamek"],
  example: "1/2",
  examples: ["1/2", "2/3", "3/4"],
  goal: "Rozpoznawać i zapisywać ułamki zwykłe.",
  remember: "Mianownik opisuje liczbę równych części.",
  commonMistake: "Nie zamieniaj miejscami licznika i mianownika.",
  prerequisites: ["Dzielenie całości na równe części"],
  conceptExplanation: "Ułamek pokazuje, ile równych części całości bierzemy.",
  keyTerms: [{ term: "licznik", definition: "Liczba nad kreską ułamkową." }],
  realLifeContext: "Dzielenie pizzy na równe kawałki.",
  whyItWorks: "Każda część ma ten sam rozmiar.",
  quickCheck: { question: "Co oznacza mianownik?", answer: "Liczbę równych części." },
  exerciseCount: 10,
};

const editorialGuides = JSON.parse(await readFile(new URL("../content/search-guides.json", import.meta.url), "utf8"));
const searchOpportunities = JSON.parse(await readFile(new URL("../content/search-opportunities.json", import.meta.url), "utf8"));
const searchGuides = { ...editorialGuides, ...searchOpportunities };
const guideApiResponses = {};
for (const path of Object.keys(searchGuides)) {
  const id = path.split("/").at(-1);
  const gradeNumber = Number(id[1]);
  const topic = { ...seoTopic, id: path.startsWith("/dzial/") ? id : `g${gradeNumber}-guide-${id}`, gradeNumber };
  const lesson = { ...seoLesson, id, topicId: topic.id };
  guideApiResponses[`/api/topics/${topic.id}`] = topic;
  guideApiResponses[`/api/topics/${topic.id}/lessons`] = [lesson];
  if (path.startsWith("/lekcja/")) guideApiResponses[`/api/lessons/${id}`] = lesson;
}

async function withMockedPublicApi(action) {
  const originalFetch = globalThis.fetch;
  globalThis.fetch = async (input, init) => {
    const requestUrl = new URL(typeof input === "string" ? input : input.url);
    if (requestUrl.origin !== testApiOrigin) return originalFetch(input, init);

    const responses = {
      ...guideApiResponses,
      "/api/grades/4/topics": [seoTopic],
      "/api/topics/g4-fractions": seoTopic,
      "/api/topics/g4-fractions/lessons": [seoLesson],
      "/api/lessons/l4-fractions-basics": seoLesson,
      "/api/seo/index": {
        grades: [4],
        topics: [{ id: seoTopic.id, gradeNumber: 4 }],
        lessons: [{ id: seoLesson.id, topicId: seoTopic.id, gradeNumber: 4 }],
      },
    };
    const body = responses[requestUrl.pathname];
    return body
      ? Response.json(body)
      : new Response(JSON.stringify({ message: "Not found" }), { status: 404 });
  };

  try {
    return await action();
  } finally {
    globalThis.fetch = originalFetch;
  }
}

test("server-renders the Polish educational homepage", async () => {
  const response = await render();
  assert.equal(response.status, 200);
  assert.match(response.headers.get("content-type") ?? "", /^text\/html\b/i);
  const contentSecurityPolicy = response.headers.get("content-security-policy") ?? "";
  assert.match(contentSecurityPolicy, /default-src 'self'/i);
  assert.match(contentSecurityPolicy, /report-uri \/api\/csp-report/i);
  assert.match(contentSecurityPolicy, new RegExp(escaped(testApiOrigin), "i"));
  assert.doesNotMatch(contentSecurityPolicy, /localhost|127\.0\.0\.1/i);
  assert.equal(response.headers.get("content-security-policy-report-only"), null);
  assert.equal(response.headers.get("referrer-policy"), "strict-origin-when-cross-origin");
  assert.match(response.headers.get("permissions-policy") ?? "", /camera=\(\)/i);
  assert.equal(response.headers.get("x-content-type-options"), "nosniff");
  assert.equal(response.headers.get("x-frame-options"), "DENY");

  const html = await response.text();
  assert.match(html, /<html[^>]*lang="pl"/i);
  assert.match(html, /<title>Matma Start — matematyka od klasy 1 do 8<\/title>/i);
  assert.match(html, new RegExp(`<link[^>]+rel="canonical"[^>]+href="${escaped(normalizedTestSiteUrl)}"`, "i"));
  assert.match(html, /"@type":"WebSite"/);
  assert.match(html, /"name":"Matma Start"/);
  assert.match(html, /"alternateName":\["MatmaStart","matmastart\.pl"\]/);
  assert.match(html, /Zrozum matematykę/);
  assert.match(html, /Matematyka dla klas 1–8/);
  assert.match(html, /href="\/klasa\/1"/);
  assert.match(html, /href="\/diagnoza"/);
  assert.match(html, /href="\/laboratorium"/);
  assert.doesNotMatch(html, /codex-preview|Your site is taking shape|Building your site/i);
});

test("accepts bounded CSP violation reports without storing URL queries", async () => {
  const workerUrl = new URL("../dist/server/index.js", import.meta.url);
  workerUrl.searchParams.set("test", `${process.pid}-${Date.now()}-csp-report`);
  const { default: worker } = await import(workerUrl.href);
  const response = await worker.fetch(
    new Request("http://localhost/api/csp-report", {
      method: "POST",
      headers: { "content-type": "application/csp-report" },
      body: JSON.stringify({
        "csp-report": {
          "document-uri": "https://matmastart.pl/reset-hasla?token=sekret",
          "blocked-uri": "inline",
          "effective-directive": "script-src-elem",
          disposition: "report",
        },
      }),
    }),
    { ASSETS: { fetch: async () => new Response("Not found", { status: 404 }) } },
    { waitUntil() {}, passThroughOnException() {} },
  );

  assert.equal(response.status, 204);
  assert.equal(response.headers.get("cache-control"), "no-store");
});

test("serves robots.txt and sitemap.xml", async () => {
  const [robotsResponse, sitemapResponse] = await withMockedPublicApi(() => Promise.all([
    renderPath("/robots.txt"),
    renderPath("/sitemap.xml"),
  ]));

  assert.equal(robotsResponse.status, 200);
  const robots = await robotsResponse.text();
  assert.match(robots, /User-Agent: \*/i);
  assert.match(robots, /Disallow: \/admin\//i);
  assert.match(robots, new RegExp(`Sitemap: ${escaped(normalizedTestSiteUrl)}\\/sitemap\\.xml`, "i"));

  assert.equal(sitemapResponse.status, 200);
  const sitemap = await sitemapResponse.text();
  assert.match(sitemap, new RegExp(`<loc>${escaped(normalizedTestSiteUrl)}<\\/loc>`, "i"));
  assert.match(sitemap, new RegExp(`<loc>${escaped(normalizedTestSiteUrl)}\\/klasa\\/4<\\/loc>`, "i"));
  assert.match(sitemap, new RegExp(`<loc>${escaped(normalizedTestSiteUrl)}\\/dzial\\/g4-fractions<\\/loc>`, "i"));
  assert.match(sitemap, new RegExp(`<loc>${escaped(normalizedTestSiteUrl)}\\/lekcja\\/l4-fractions-basics<\\/loc>`, "i"));
  assert.match(sitemap, /\/matura\/klasa\/4/);
  assert.match(sitemap, /\/matura\/lekcja\/wartosc-bezwzgledna/);
});

test("renders unique metadata and educational structured data for detail routes", async () => {
  const [gradeResponse, topicResponse, lessonResponse] = await withMockedPublicApi(() => Promise.all([
    renderPath("/klasa/4"),
    renderPath("/dzial/g4-fractions"),
    renderPath("/lekcja/l4-fractions-basics"),
  ]));

  const [gradeHtml, topicHtml, lessonHtml] = await Promise.all([
    gradeResponse.text(),
    topicResponse.text(),
    lessonResponse.text(),
  ]);

  assert.match(gradeHtml, /<title>Matematyka klasa 4 – lekcje i zadania \| Matma Start<\/title>/i);
  assert.match(gradeHtml, /CollectionPage/);
  assert.match(gradeHtml, /Program nauczania/);

  assert.match(topicHtml, /<title>Ułamki zwykłe – matematyka klasa 4 \| Matma Start<\/title>/i);
  assert.match(topicHtml, /application\/ld\+json/i);
  assert.match(topicHtml, /BreadcrumbList/);
  assert.match(topicHtml, /l4-fractions-basics/);

  assert.match(lessonHtml, /<title>Czym jest ułamek\? – klasa 4 \| Matma Start<\/title>/i);
  assert.match(lessonHtml, /LearningResource/);
  assert.match(lessonHtml, /Rozpoznawać i zapisywać ułamki zwykłe/);
  assert.match(lessonHtml, /PT20M/);
  assert.doesNotMatch(`${gradeHtml}\n${topicHtml}\n${lessonHtml}`, /og\.png/i);
});

test("keeps starter preview code out of the finished product", async () => {
  const [page, layout, packageJson, todayPage, adminPage, adminContentPanel, learningHeader, authContext, loginPage, registerPage, forgotPasswordPage, resetPasswordPage, checkEmailPage, verifyEmailPage, redesignCss, progressMapPage, apiModule, lessonPage, mistakeNotebookPage, medalsPage, profilePage, lessonSummary, practicePage, pointsPage, testPage] = await Promise.all([
    readFile(new URL("../app/page.tsx", import.meta.url), "utf8"),
    readFile(new URL("../app/layout.tsx", import.meta.url), "utf8"),
    readFile(new URL("../package.json", import.meta.url), "utf8"),
    readFile(new URL("../app/dzisiaj/page.tsx", import.meta.url), "utf8"),
    readFile(new URL("../app/admin/page.tsx", import.meta.url), "utf8"),
    readFile(new URL("../components/AdminContentPanel.tsx", import.meta.url), "utf8"),
    readFile(new URL("../components/LearningHeader.tsx", import.meta.url), "utf8"),
    readFile(new URL("../components/AuthContext.tsx", import.meta.url), "utf8"),
    readFile(new URL("../app/logowanie/page.tsx", import.meta.url), "utf8"),
    readFile(new URL("../app/rejestracja/page.tsx", import.meta.url), "utf8"),
    readFile(new URL("../app/nie-pamietam-hasla/page.tsx", import.meta.url), "utf8"),
    readFile(new URL("../app/reset-hasla/page.tsx", import.meta.url), "utf8"),
    readFile(new URL("../app/sprawdz-email/page.tsx", import.meta.url), "utf8"),
    readFile(new URL("../app/weryfikacja-email/page.tsx", import.meta.url), "utf8"),
    readFile(new URL("../app/redesign.css", import.meta.url), "utf8"),
    readFile(new URL("../app/mapa-postepu/page.tsx", import.meta.url), "utf8"),
    readFile(new URL("../lib/api.ts", import.meta.url), "utf8"),
    readFile(new URL("../app/lekcja/[lessonId]/LessonView.tsx", import.meta.url), "utf8"),
    readFile(new URL("../app/zeszyt-bledow/page.tsx", import.meta.url), "utf8"),
    readFile(new URL("../app/medale/page.tsx", import.meta.url), "utf8"),
    readFile(new URL("../app/profil/page.tsx", import.meta.url), "utf8"),
    readFile(new URL("../components/LessonSummary.tsx", import.meta.url), "utf8"),
    readFile(new URL("../app/cwiczenia/[lessonId]/page.tsx", import.meta.url), "utf8"),
    readFile(new URL("../app/punkty/page.tsx", import.meta.url), "utf8"),
    readFile(new URL("../app/zadania/[topicId]/page.tsx", import.meta.url), "utf8"),
  ]);

  assert.match(page, /Zrozum matematykę/);
  assert.match(page, /href="#klasy"/);
  assert.match(layout, /const title = "Matma Start/);
  assert.match(layout, /<html lang="pl">/);
  assert.match(todayPage, /\/api\/progress\/today/);
  assert.match(todayPage, /plan=dzienny/);
  assert.match(todayPage, /Twój plan/);
  assert.match(todayPage, /Inteligentne powtórki/);
  assert.match(todayPage, /SPACED_REVIEW/);
  assert.match(adminPage, /Treści edukacyjne/);
  assert.match(adminPage, /Użytkownicy/);
  assert.match(adminContentPanel, /\/api\/admin\/content/);
  assert.match(adminContentPanel, /qualityStatus/);
  assert.match(adminContentPanel, /DRAFT/);
  assert.match(adminContentPanel, /VERIFIED/);
  assert.match(adminContentPanel, /PUBLISHED/);
  assert.match(adminContentPanel, /Dodaj nową lekcję/);
  assert.match(adminContentPanel, /Nowe zadanie/);
  assert.match(adminContentPanel, /<option value="DRAFT">Szkic<\/option>/);
  assert.match(adminContentPanel, /<option value="VERIFIED">Sprawdzone<\/option>/);
  assert.match(adminContentPanel, /<option value="PUBLISHED">Opublikowane<\/option>/);
  assert.match(adminContentPanel, /Niewidoczne dla uczni/);
  assert.doesNotMatch(adminContentPanel, /Szkic [—-] niewidoczny/);
  assert.match(redesignCss, /@media \(max-width: 1480px\)/);
  assert.match(redesignCss, /-webkit-line-clamp: 2/);
  assert.match(learningHeader, /edu-account-dropdown/);
  assert.match(learningHeader, /href="\/mapa-postepu"/);
  assert.match(learningHeader, /href="\/medale"/);
  assert.match(learningHeader, /href="\/punkty"/);
  assert.match(learningHeader, /signOut/);
  assert.match(learningHeader, /role="menu"/);
  assert.match(authContext, /resetCsrfToken\(\);/);
  assert.match(authContext, /requiresAdminCode/);
  assert.match(authContext, /\/api\/auth\/admin-code/);
  assert.match(loginPage, /href="\/nie-pamietam-hasla"/);
  assert.match(loginPage, /Ochrona administratora/);
  assert.doesNotMatch(loginPage, /placeholder=/);
  assert.doesNotMatch(registerPage, /placeholder=/);
  assert.match(registerPage, /\/sprawdz-email\?email=/);
  assert.match(forgotPasswordPage, /\/api\/auth\/password\/forgot/);
  assert.match(resetPasswordPage, /\/api\/auth\/password\/reset/);
  assert.match(checkEmailPage, /\/api\/auth\/verification\/resend/);
  assert.match(verifyEmailPage, /\/api\/auth\/verify-email/);
  assert.match(progressMapPage, /Mapa postępu/);
  assert.match(progressMapPage, /\/api\/progress\/map\?gradeNumber=/);
  assert.match(progressMapPage, /Najlepszy następny krok/);
  assert.match(progressMapPage, /STATUS_COPY/);
  assert.match(apiModule, /export type ProgressMap/);
  assert.match(redesignCss, /\.edu-map-roadmap/);
  assert.match(lessonPage, /edu-common-mistake-card/);
  assert.doesNotMatch(lessonPage, /className="edu-mistake-card"/);
  assert.match(mistakeNotebookPage, /className=\{`edu-mistake-card/);
  assert.match(redesignCss, /\.edu-mistake-card \{[^}]*display: block;[^}]*padding: 0;/);
  assert.match(medalsPage, /\/api\/achievements/);
  assert.match(medalsPage, /Wyróżniona trójka/);
  assert.match(medalsPage, /collection\.selectionLimit/);
  assert.match(profilePage, /edu-profile-achievement-showcase/);
  assert.match(profilePage, /edu-profile-points-card/);
  assert.match(apiModule, /export type AchievementCollection/);
  assert.match(redesignCss, /\.edu-achievement-grid/);
  assert.match(practicePage, /<LessonSummary/);
  assert.match(practicePage, /\/api\/topics\/\$\{lessonData\.topicId\}\/lessons/);
  assert.match(lessonSummary, /Czego się nauczyłeś/);
  assert.match(lessonSummary, /Z czym miałeś problem/);
  assert.match(lessonSummary, /Co powinieneś powtórzyć/);
  assert.match(lessonSummary, /Kontynuuj naukę/);
  assert.match(lessonSummary, /Złoty medal samodzielności/);
  assert.match(lessonSummary, /reward\?\.pointsAwarded/);
  assert.doesNotMatch(lessonSummary, /50 \+ firstTryCount/);
  assert.match(pointsPage, /\/api\/points/);
  assert.match(pointsPage, /Historia zdobywania punktów/);
  assert.match(pointsPage, /Punkty są chronione po stronie backendu/);
  assert.match(testPage, /testReward\.pointsAwarded/);
  assert.match(apiModule, /export type PointSummary/);
  assert.match(redesignCss, /\.edu-point-timeline/);
  assert.match(redesignCss, /\.edu-lesson-summary-hero/);
  assert.doesNotMatch(`${page}\n${layout}\n${packageJson}`, /codex-preview|_sites-preview|react-loading-skeleton|Starter Project/);

  await assert.rejects(access(new URL("app/_sites-preview/SkeletonPreview.tsx", templateRoot)));
  await assert.rejects(access(new URL("public/_sites-preview", templateRoot)));
});

function htmlText(value) {
  return value.replaceAll("&", "&amp;").replaceAll("<", "&lt;").replaceAll(">", "&gt;").replaceAll('"', "&quot;").replaceAll("'", "&#x27;");
}

// Inspect actual HTML, excluding scripts/RSC payloads: the crawler must receive visible content.
for (const [path, guide] of Object.entries(searchGuides)) {
  test(`renders Search Console content and metadata in initial HTML: ${path}`, async () => {
    await withMockedPublicApi(async () => {
      const response = await renderPath(path);
      assert.equal(response.status, 200);
      const html = await response.text();
      const visibleHtml = html.replace(/<script\b[^>]*>[\s\S]*?<\/script>/gi, "");
      assert.equal((visibleHtml.match(/<h1\b/g) ?? []).length, 1);
      assert.ok(visibleHtml.includes(`<h1>${guide.heading}</h1>`));
      assert.ok(visibleHtml.includes(guide.introduction));
      assert.ok(visibleHtml.includes(`<title>${guide.title}</title>`));
      assert.match(visibleHtml, new RegExp(`<meta[^>]+name="description"[^>]+content="${escaped(guide.description)}"`));
      assert.match(visibleHtml, new RegExp(`<link[^>]+rel="canonical"[^>]+href="${escaped(normalizedTestSiteUrl + path)}"`));
      assert.ok(visibleHtml.includes(`property="og:title" content="${guide.title}"`));
      assert.ok(visibleHtml.includes(`name="twitter:description" content="${guide.description}"`));
      for (const section of guide.sections) {
        assert.ok(visibleHtml.includes(section.heading));
        for (const paragraph of section.paragraphs) assert.ok(visibleHtml.includes(htmlText(paragraph)));
      }
      for (const exercise of guide.exercises) {
        assert.ok(visibleHtml.includes(htmlText(exercise.question)));
        assert.ok(visibleHtml.includes(htmlText(exercise.answer)));
        for (const step of exercise.steps) assert.ok(visibleHtml.includes(htmlText(step)));
      }
      for (const faq of guide.faq) {
        assert.ok(visibleHtml.includes(htmlText(faq.question)));
        assert.ok(visibleHtml.includes(htmlText(faq.answer)));
      }
      for (const link of guide.related) assert.ok(visibleHtml.includes(`href="${link.href}"`));
      const graph = [...html.matchAll(/<script[^>]+type="application\/ld\+json"[^>]*>([\s\S]*?)<\/script>/g)]
        .flatMap(match => JSON.parse(match[1])["@graph"] ?? []);
      const resource = graph.find(item => item.url === normalizedTestSiteUrl + path);
      assert.equal(resource?.name, guide.heading);
      assert.equal(resource?.description, guide.description);
      assert.doesNotMatch(visibleHtml, /Przygotowuję lekcję|Przygotowuję materiał|noindex/);
      if (path === "/lekcja/l2-tens-ones") {
        assert.ok(visibleHtml.includes("Ćwiczenie interaktywne"));
        assert.ok(visibleHtml.includes("Zobacz liczbę, a potem ją rozłóż"));
        assert.ok(visibleHtml.includes("Ile dziesiątek i jedności ma liczba 47?"));
        assert.ok(visibleHtml.includes("Klikaj kafelki i buduj własną liczbę"));
        assert.ok(visibleHtml.includes("Dodaj maksymalnie 10 dziesiątek i 10 jedności."));
      }
      if (path.startsWith("/lekcja/")) assert.ok(visibleHtml.includes(`href="/cwiczenia/${path.split("/").at(-1)}?nr=1"`));
    });
  });
}

test("preserves unavailable metadata and does not publish guides when the API has no lesson", async () => {
  const originalFetch = globalThis.fetch;
  globalThis.fetch = async () => new Response("Unavailable", { status: 503 });
  try {
    const response = await renderPath("/lekcja/l2-tens-ones");
    const html = await response.text();
    assert.match(html, /noindex/);
    assert.match(html, /Nie udało się otworzyć lekcji/);
    assert.doesNotMatch(html, /id="rozszerzenie"/);
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("covers the Search Console queries with existing curriculum routes and valid related links", async () => {
  const queries = Object.values(searchGuides).flatMap(guide => guide.queries);
  assert.equal(queries.length, 20);
  assert.equal(new Set(queries).size, 20);
  const curriculum = await readFile(new URL("../../backend/src/main/java/pl/matematykapodstawowka/curriculum/CurriculumService.java", import.meta.url), "utf8");
  for (const [path, guide] of Object.entries(searchGuides)) {
    for (const route of [path, ...guide.related.map(link => link.href)]) {
      assert.match(route, /^\/(lekcja|dzial)\/[a-z0-9-]+$/);
      assert.ok(curriculum.includes('"' + route.split("/").at(-1) + '"'), route);
    }
  }
});

test("renders the install page and includes a complete PWA package", async () => {
  const response = await renderPath("/aplikacja");
  assert.equal(response.status, 200);
  const html = await response.text();
  assert.match(html, /Matematyka zawsze pod ręką/);
  assert.match(html, /Dodaj do ekranu początkowego/);
  assert.match(html, /Zainstaluj MatmaStart/);
  assert.ok(html.includes(`rel="manifest" href="${normalizedTestSiteUrl}/manifest.webmanifest"`));
  assert.match(html, /apple-touch-icon/);

  const manifestSource = await readFile(new URL("../app/manifest.ts", import.meta.url), "utf8");
  const serviceWorker = await readFile(new URL("../public/sw.js", import.meta.url), "utf8");
  assert.match(manifestSource, /display: "standalone"/);
  assert.match(manifestSource, /purpose: "maskable"/);
  assert.match(serviceWorker, /url\.pathname\.startsWith\("\/api\/"\)\) return/);
  assert.match(serviceWorker, /url\.pathname\.startsWith\("\/_next\/static\/"\).*url\.pathname\.startsWith\("\/icons\/"\)/s);
  await Promise.all([
    access(new URL("../public/icons/apple-touch-icon.png", import.meta.url)),
    access(new URL("../public/icons/icon-192.png", import.meta.url)),
    access(new URL("../public/icons/icon-512.png", import.meta.url)),
  ]);
});



test("renders all matura paths with clear level labels and canonical metadata", async () => {
  const landing = await renderPath("/matura");
  assert.equal(landing.status, 200);
  const landingHtml = await landing.text();
  assert.match(landingHtml, /Matma Start Matura/);
  for (const grade of [1, 2, 3, 4]) {
    assert.match(landingHtml, new RegExp(`href="/matura/klasa/${grade}#podstawa"`));
    const response = await renderPath(`/matura/klasa/${grade}`);
    assert.equal(response.status, 200, `Klasa ${grade}`);
    const html = await response.text();
    assert.match(html, /Poziom podstawowy/);
    assert.match(html, /Poziom rozszerzony/);
    assert.match(html, new RegExp(`rel="canonical"[^>]+href="${escaped(normalizedTestSiteUrl)}/matura/klasa/${grade}"`));
  }

  const lesson = await renderPath("/matura/lekcja/wartosc-bezwzgledna");
  assert.equal(lesson.status, 200);
  const lessonHtml = await lesson.text();
  assert.match(lessonHtml, /Równania z wartością bezwzględną/);
  assert.match(lessonHtml, /Rozszerzenie/);
  assert.match(lessonHtml, /Przykład krok po kroku/);
  assert.match(lessonHtml, /Sprawdź się/);
  assert.match(lessonHtml, new RegExp(`rel="canonical"[^>]+href="${escaped(normalizedTestSiteUrl)}/matura/lekcja/wartosc-bezwzgledna"`));
});
