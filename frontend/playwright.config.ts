import { defineConfig, devices } from "@playwright/test";

const frontendUrl = "http://localhost:15173";
const backendUrl = "http://localhost:18080";
const backendCommand = process.platform === "win32"
  ? "mvnw.cmd spring-boot:test-run -Dspring-boot.run.profiles=e2e"
  : "./mvnw spring-boot:test-run -Dspring-boot.run.profiles=e2e";

export default defineConfig({
  testDir: "./tests/e2e",
  fullyParallel: false,
  workers: 1,
  timeout: 180_000,
  expect: { timeout: 10_000 },
  forbidOnly: Boolean(process.env.CI),
  retries: process.env.CI ? 1 : 0,
  reporter: [["list"], ["html", { open: "never" }]],
  use: {
    baseURL: frontendUrl,
    trace: "retain-on-failure",
    screenshot: "only-on-failure",
    video: "retain-on-failure",
  },
  projects: [
    {
      name: "chromium",
      use: { ...devices["Desktop Chrome"] },
    },
  ],
  webServer: [
    {
      name: "backend-e2e",
      command: backendCommand,
      cwd: "../backend",
      url: `${backendUrl}/api/grades`,
      timeout: 180_000,
      reuseExistingServer: false,
      stdout: "ignore",
      stderr: "pipe",
    },
    {
      name: "frontend-e2e",
      command: "npm run dev -- --hostname localhost --port 15173",
      cwd: ".",
      env: { NEXT_PUBLIC_API_URL: backendUrl },
      url: frontendUrl,
      timeout: 180_000,
      reuseExistingServer: false,
      stdout: "ignore",
      stderr: "pipe",
    },
  ],
});
