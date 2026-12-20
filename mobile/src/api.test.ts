import { afterEach, describe, expect, it, vi } from "vitest";
import { API_URL, authApi, curriculumApi, resetCsrfToken } from "./api";

function jsonResponse(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json" } });
}

describe("mobile API security contract", () => {
  afterEach(() => { vi.restoreAllMocks(); resetCsrfToken(); });

  it("logs in with the server CSRF token and form encoding", async () => {
    const fetchMock = vi.spyOn(globalThis, "fetch")
      .mockResolvedValueOnce(jsonResponse({ headerName: "X-XSRF-TOKEN", parameterName: "_csrf", token: "token-123" }))
      .mockResolvedValueOnce(jsonResponse({ authenticated: true, requiresAdminCode: false }));

    await authApi.login("uczen", "sekret");

    expect(fetchMock).toHaveBeenCalledTimes(2);
    expect(fetchMock.mock.calls[0][0]).toBe(`${API_URL}/api/auth/csrf`);
    const [url, options] = fetchMock.mock.calls[1];
    const headers = options?.headers as Headers;
    expect(url).toBe(`${API_URL}/api/auth/login`);
    expect(options?.credentials).toBe("include");
    expect(headers.get("X-XSRF-TOKEN")).toBe("token-123");
    expect(headers.get("Content-Type")).toBe("application/x-www-form-urlencoded");
    expect(options?.body).toBe("identifier=uczen&password=sekret");
  });

  it("sends a consistent lesson summary for account synchronization", async () => {
    const fetchMock = vi.spyOn(globalThis, "fetch")
      .mockResolvedValueOnce(jsonResponse({ headerName: "X-XSRF-TOKEN", parameterName: "_csrf", token: "token-456" }))
      .mockResolvedValueOnce(jsonResponse({ lessonId: "l2-tens-ones", bestScorePercent: 80, sessionsCompleted: 1 }));

    await curriculumApi.completeLesson("l2-tens-ones", {
      totalExercises: 10,
      correctAnswers: 8,
      firstTryAnswers: 6,
      assistedAnswers: 2,
      exerciseIds: Array.from({ length: 10 }, (_, index) => `exercise-${index}`),
    });

    const [url, options] = fetchMock.mock.calls[1];
    const headers = options?.headers as Headers;
    expect(url).toBe(`${API_URL}/api/progress/lessons/l2-tens-ones/complete`);
    expect(headers.get("X-XSRF-TOKEN")).toBe("token-456");
    expect(JSON.parse(String(options?.body))).toEqual({
      difficultyMode: "ADAPTIVE",
      reviewAnswers: 2,
      totalExercises: 10,
      correctAnswers: 8,
      firstTryAnswers: 6,
      assistedAnswers: 2,
      exerciseIds: Array.from({ length: 10 }, (_, index) => `exercise-${index}`),
    });
  });

  it("opens the exact exercise selected from the mistake notebook or daily plan", async () => {
    const fetchMock = vi.spyOn(globalThis, "fetch").mockResolvedValueOnce(jsonResponse([]));

    await curriculumApi.exercises("l2-tens-ones", "mobile session", undefined, "exercise/42");

    expect(fetchMock.mock.calls[0][0]).toBe(`${API_URL}/api/lessons/l2-tens-ones/exercises?mode=ADAPTIVE&session=mobile%20session&exerciseId=exercise%2F42`);
    expect(fetchMock.mock.calls[0][1]?.credentials).toBe("include");
  });

  it("resolves a notebook entry with CSRF protection", async () => {
    const fetchMock = vi.spyOn(globalThis, "fetch")
      .mockResolvedValueOnce(jsonResponse({ headerName: "X-XSRF-TOKEN", parameterName: "_csrf", token: "token-789" }))
      .mockResolvedValueOnce(new Response(null, { status: 204 }));

    await authApi.updateMistake(17, false);

    const [url, options] = fetchMock.mock.calls[1];
    const headers = options?.headers as Headers;
    expect(url).toBe(`${API_URL}/api/mistake-notebook/17/resolve`);
    expect(options?.method).toBe("POST");
    expect(headers.get("X-XSRF-TOKEN")).toBe("token-789");
    expect(options?.body).toBe("{}");
  });
});
