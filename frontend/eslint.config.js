import js from "@eslint/js"
import globals from "globals"
import accessibility from "eslint-plugin-jsx-a11y"
import hooks from "eslint-plugin-react-hooks"

export default [
  { ignores: ["dist"] },
  js.configs.recommended,
  accessibility.flatConfigs.recommended,
  {
    files: ["**/*.{js,jsx}"],
    plugins: { "react-hooks": hooks },
    languageOptions: {
      globals: { ...globals.browser },
      parserOptions: { ecmaVersion: "latest", sourceType: "module", ecmaFeatures: { jsx: true } },
    },
    rules: {
      "react-hooks/rules-of-hooks": "error",
      "react-hooks/exhaustive-deps": "error",
      // JSX uses variables in a way the core rule does not see; components and icons start with a capital letter.
      "no-unused-vars": ["error", { varsIgnorePattern: "^[A-Z_]", argsIgnorePattern: "^[A-Z_]", destructuredArrayIgnorePattern: "^[A-Z_]" }],
      // Pressing beside a dialog closes it; Escape and a button do the same for the keyboard.
      "jsx-a11y/no-noninteractive-element-interactions": ["error", {
        handlers: ["onClick", "onMouseDown", "onMouseUp", "onKeyDown", "onKeyUp"],
        dialog: ["onMouseDown", "onKeyDown"],
      }],
      // Our field components connect labels by id; only one control is nested deeper than the rule looks.
      "jsx-a11y/label-has-associated-control": ["error", { assert: "either", depth: 4 }],
    },
  },
  { files: ["test/**", "e2e/**", "*.config.js"], languageOptions: { globals: { ...globals.node } } },
]
