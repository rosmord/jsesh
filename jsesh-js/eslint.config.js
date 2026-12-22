// ESLint configuration for the TypeScript port (flat config, ESLint 9+).
// Run with `npm run lint`. Vue single-file components are not linted yet
// (that would need eslint-plugin-vue).

import js from "@eslint/js";
import globals from "globals";
import tseslint from "typescript-eslint";

export default tseslint.config(
  {
    ignores: [
      "**/node_modules/",
      "**/dist/",
      "**/.tsbuild/",
      "web-dist/",
      "fixtures/generated/",
      "packages/glyphs/data/",
    ],
  },
  js.configs.recommended,
  ...tseslint.configs.recommended,
  {
    files: ["**/*.{ts,mts,js,mjs}"],
    languageOptions: {
      ecmaVersion: "latest",
      sourceType: "module",
      globals: { ...globals.browser, ...globals.node },
    },
    rules: {
      // A leading underscore marks a parameter or variable unused on purpose
      // (visitor methods, callbacks with a fixed signature...).
      "@typescript-eslint/no-unused-vars": [
        "error",
        { argsIgnorePattern: "^_", varsIgnorePattern: "^_", caughtErrorsIgnorePattern: "^_" },
      ],
    },
  },
);
