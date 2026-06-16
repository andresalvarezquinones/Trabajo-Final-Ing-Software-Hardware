/**
 * Test setup for vitest.
 *
 * Loads @testing-library/jest-dom matchers (toBeInTheDocument, toBeDisabled, etc.)
 * into vitest's `expect` so they are available in all test files without imports.
 *
 * Registers automatic DOM cleanup after each test so rendered components
 * do not leak between tests in the same file.
 */
import "@testing-library/jest-dom/vitest";
import { cleanup } from "@testing-library/react";
import { afterEach } from "vitest";

afterEach(() => {
  cleanup();
});
