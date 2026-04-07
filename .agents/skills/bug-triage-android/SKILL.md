---
name: bug-triage-android
description: Use this skill when diagnosing Android build failures, crashes, broken UI states, data bugs, or navigation regressions. Reproduce, classify, fix within scope when possible, and report root cause and verification.
---

# Purpose
Give Codex a disciplined bug-triage workflow.

# Use this skill when
- The user reports a bug or regression
- Build/test/lint failures appear
- A screen works incorrectly
- Data is not saved/restored as expected

# Triage workflow
1. Reproduce the issue from the report or available logs.
2. Classify it:
   - build
   - runtime crash
   - UI/state bug
   - navigation bug
   - persistence bug
   - test regression
3. Identify likely root cause.
4. Fix within the requested scope.
5. Re-run the relevant verification.
6. Report root cause, fix, and residual risk.

# Rules
- Do not patch blindly without a stated cause.
- Do not hide unreproduced uncertainty; state it.
- Prefer focused fixes over broad rewrites.
- Add regression protection where appropriate.

# Completion report
Include:
- bug summary
- reproduction evidence
- root cause
- fix
- verification
- residual risk
