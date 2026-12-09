# Learning track: Learn Native Android

A curriculum for a Flutter developer (4+ years) learning native Android to mid-to-senior level, taught through this repo's real code.

| File | Role |
| --- | --- |
| `learn-native.md` | **Source of truth.** All content is written and edited here. |
| `build.js` | Converts the Markdown into the Word document. |
| `package.json` | Pins the `docx` library the build needs. |
| `app-improvements.md` | Running to-do list of issues in the CoShare app found while learning. Not part of the Word build. |
| `../Learn Native Android.docx` | **Generated output.** Never edit it by hand: it is overwritten on every build. |

## Build

Needs Node.js 18+.

```
cd docs/learning
npm install
npm run build
```

This writes `docs/Learn Native Android.docx`. Commit the Markdown source and the rebuilt `.docx` together. Close the `.docx` in Word first: an open file is locked, and the build fails with `EBUSY`.

## Markdown the build understands

`build.js` is a small converter, not a full Markdown engine. Stick to:

- `#` to `####` headings. The first `#` becomes the document title; later `#` headings start a new page, and so does any `## Module N:` heading that isn't marked *(not started)*.
- Paragraphs, `**bold**`, `*italic*`, `` `code` ``.
- `- ` bullets and `1. ` numbered lists (a list restarts at `1.`).
- Pipe tables with a `| --- |` separator row.
- Fenced code blocks.
- `> ` single-line quotes.

Links are flattened to plain text, so write file paths as `` `code` `` instead. Nested lists and images aren't supported.

## How the teaching works

1. **Write a whole module first.** Fill its section in `learn-native.md` and rebuild.
2. **Teach it lesson by lesson in conversation**, going deeper than the doc and using the real files. Questions and discussion happen here.
3. **After the module is finished**, fold anything useful from the discussion back into `learn-native.md`, then rebuild.
4. **Move to the next module.**

Each lesson follows the same shape: Real-life moment (a situation the lesson helps with) → The one idea (plain words, analogy, Flutter equivalent) → How CoShare does it → Code sample → Going deeper (optional) → What goes wrong. Each module ends with interview questions (with model answers) and exercises. The full teaching rules are in `.agents/rules/learning_doc.md`.

**End state:** Part 1 (the plan) becomes the table of contents. By then, the "senior topics the repo doesn't cover yet" are implemented in CoShare and folded into their modules.

## Status

| Module | Status |
| --- | --- |
| 1. Process, lifecycle and startup | Taught and reviewed (6 lessons, 2 side topics, 47 interview questions, 21 exercises). "Module 1 refresh" section added after the push/app-lock merge; not yet taught. |
| 2. Gradle and the build | Written (6 lessons, 41 interview questions, 20 exercises); teaching in progress |
| 3–12 | Not started |
