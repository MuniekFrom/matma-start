const MAX_REPORT_BYTES = 16 * 1024;
const MAX_FIELD_LENGTH = 500;

type CspReportBody = {
  "csp-report"?: Record<string, unknown>;
};

function textField(report: Record<string, unknown>, name: string): string | undefined {
  const value = report[name];
  if (typeof value !== "string" || value.length === 0) return undefined;
  return value.slice(0, MAX_FIELD_LENGTH);
}

function safeUrl(value: string | undefined): string | undefined {
  if (!value) return undefined;
  try {
    const url = new URL(value);
    url.search = "";
    url.hash = "";
    return url.toString().slice(0, MAX_FIELD_LENGTH);
  } catch {
    return value.slice(0, MAX_FIELD_LENGTH);
  }
}

export async function POST(request: Request): Promise<Response> {
  const declaredLength = Number(request.headers.get("content-length") ?? "0");
  if (Number.isFinite(declaredLength) && declaredLength > MAX_REPORT_BYTES) {
    return new Response(null, { status: 413 });
  }

  const rawBody = await request.text();
  if (new TextEncoder().encode(rawBody).byteLength > MAX_REPORT_BYTES) {
    return new Response(null, { status: 413 });
  }

  try {
    const body = JSON.parse(rawBody) as CspReportBody;
    const report = body["csp-report"];
    if (report && typeof report === "object") {
      console.warn("[CSP report]", JSON.stringify({
        documentUri: safeUrl(textField(report, "document-uri")),
        blockedUri: safeUrl(textField(report, "blocked-uri")),
        sourceFile: safeUrl(textField(report, "source-file")),
        effectiveDirective: textField(report, "effective-directive"),
        violatedDirective: textField(report, "violated-directive"),
        disposition: textField(report, "disposition"),
        statusCode: typeof report["status-code"] === "number" ? report["status-code"] : undefined,
        lineNumber: typeof report["line-number"] === "number" ? report["line-number"] : undefined,
        columnNumber: typeof report["column-number"] === "number" ? report["column-number"] : undefined,
      }));
    }
  } catch {
    return new Response(null, { status: 400 });
  }

  return new Response(null, {
    status: 204,
    headers: { "Cache-Control": "no-store" },
  });
}
