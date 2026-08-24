import assert from "node:assert/strict";
import test from "node:test";

import { validateProductionPublicEnv } from "../build/validate-production-env.mjs";

test("rejects a production build without required public URLs", () => {
  assert.throws(
    () => validateProductionPublicEnv({}),
    /NEXT_PUBLIC_API_URL[\s\S]*NEXT_PUBLIC_SITE_URL/,
  );
});

test("rejects HTTP production URLs", () => {
  assert.throws(
    () => validateProductionPublicEnv({
      NEXT_PUBLIC_API_URL: "http://localhost:8080",
      NEXT_PUBLIC_SITE_URL: "http://localhost:3000",
    }),
    /HTTPS/i,
  );
});

test("rejects localhost even when it uses HTTPS", () => {
  assert.throws(
    () => validateProductionPublicEnv({
      NEXT_PUBLIC_API_URL: "https://localhost:8080",
      NEXT_PUBLIC_SITE_URL: "https://localhost:3000",
    }),
    /localhost/i,
  );
});

test("accepts complete HTTPS production URLs", () => {
  assert.doesNotThrow(() => validateProductionPublicEnv({
    NEXT_PUBLIC_API_URL: "https://api.matmastart.pl",
    NEXT_PUBLIC_SITE_URL: "https://matmastart.pl",
  }));
});
