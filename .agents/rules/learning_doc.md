# Learning Doc Workflow (`learning_doc`)

Applies whenever an agent works on the native Android learning track: [`docs/learning/`](../../docs/learning/README.md) and `docs/Learn Native Android.docx`.

---

## 1. Purpose

The developer has 4+ years of Flutter and is learning native Android to mid-to-senior level through this repo. In learning sessions the goal is **understanding, not shipping**: do not change app code unless the developer explicitly asks.

## 2. Files

* `docs/learning/learn-native.md` is the **only** place content is written or edited.
* `docs/Learn Native Android.docx` is **generated** by `docs/learning/build.js`. Never edit it by hand, and never edit it with Word tooling: the next build overwrites it.
* After any change to the Markdown, rebuild (`cd docs/learning && npm install && npm run build`) and commit the source and the `.docx` together.
* Use only the Markdown subset listed in `docs/learning/README.md`. Write file paths as inline code, not links.

## 3. Teaching cycle (one module at a time)

1. **Write the whole module** into `learn-native.md`, then rebuild.
2. **Teach lesson by lesson in conversation**, going deeper than the doc. Answer questions and discuss before moving on.
3. **When the module is finished**, update the Markdown with anything useful from the discussion (corrections, clearer explanations, new questions), then rebuild.
4. Update the status table in `docs/learning/README.md`, then start the next module.

### Teaching in conversation

* Start simple: one plain-language idea, an everyday analogy, the Flutter equivalent, one small real CoShare snippet, then a single check question. Internals come later, in a "going deeper" pass.
* After the check question is answered, confirm or correct the answer and **stop**. Never start the next lesson until the developer asks.
* Side topics that come up (for example Intents during Module 1) are taught briefly and recorded for the end-of-module doc update.
* At the end of each module, review everything with the developer (doc changes, improvements list, rule changes) before rebuilding and committing.

## 4. Lesson shape

Every lesson uses the same sections, in order:

1. **The one idea:** the concept in plain words, with an everyday analogy and the Flutter equivalent.
2. **How CoShare does it:** traced through real files, referenced by path and symbol (line numbers drift).
3. **Code sample:** the key snippet, trimmed, with short comments explaining *why*.
4. **Going deeper** (optional): internals, clearly marked as skippable on a first read.
5. **What goes wrong:** the failure mode, using real flaws in this repo where they exist.

Each module ends with **interview questions** (each with a short model answer) and **exercises** (hands-on, without changing the repo).

## 5. Accuracy

* Read the actual files before describing them. Never describe CoShare code from memory.
* Platform claims (lifecycle order, API-level behaviour, library defaults) must be correct. If unsure, verify against official Android documentation or leave the claim out.
* When the repo has a bug or deviation, teach it as a lesson. Don't fix it during a learning session.
* Record every such issue in `docs/learning/app-improvements.md` as soon as it comes up: where it is, why it matters, a fix idea, the lesson it came from, and its status (Confirmed / Needs device check / Decision). Move items to Done when they're fixed.

## 6. End state

Part 1 (the plan) becomes the document's table of contents. The "senior topics the repo doesn't cover yet" will be implemented in CoShare later (on `feat/*` branches, under `dev_workflow`) and folded into their modules.
