---
name: android-test
description: Use this skill to validate Android changes by running build, unit tests, lint, and related checks. Summarize failures clearly, identify likely root causes, and never hide failing verification.
---

# Purpose
Provide a consistent Android verification workflow.

# Use this skill when
- Any Android code was changed
- A task is about bug fixing, stabilization, regression prevention, or release readiness
- A task is marked complete and needs validation

# Default verification flow
Run these in order unless the repo's AGENTS.md specifies otherwise:
1. `./gradlew assembleDebug`
2. `./gradlew test`
3. `./gradlew lint`

# Additional checks
Add targeted checks when applicable:
- If Room entities, DAOs, or schema changed: run migration-related tests if available
- If navigation changed: verify startup path and destination flow
- If UI state changed: verify loading, empty, and error states still render cleanly
- If release config changed: run release-focused verification if requested

# Failure handling
- Do not claim success if any required command fails.
- Summarize:
  - command
  - failure surface
  - likely root cause
  - whether the fix is in scope
- If a fix is obvious and in scope, fix it and rerun verification.
- If not, report the blocker honestly.

# Completion report
Always include:
- commands run
- pass/fail result for each
- key warnings
- remaining risk
