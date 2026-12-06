# Learning track: Learn Native Android

A curriculum for a Flutter developer (4+ years) learning native Android to mid-to-senior level, taught through this repo's real code.

| File | Role |
| --- | --- |
| `learn-native.md` | **Source of truth.** All content is written and edited here. |
| `build.js` | Converts the Markdown into the Word document. |
| `package.json` | Pins the `docx` library the build needs. |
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

Each module follows the same shape: Concept (bridged from Flutter) → How CoShare does it → Code sample → What goes wrong → Interview questions with model answers → Exercises.

**End state:** Part 1 (the plan) becomes the table of contents. By then, the "senior topics the repo doesn't cover yet" are implemented in CoShare and folded into their modules.

## Status

| Module | Status |
| --- | --- |
| 1. Process, lifecycle and startup | Written; teaching in progress |
| 2–12 | Not started |
