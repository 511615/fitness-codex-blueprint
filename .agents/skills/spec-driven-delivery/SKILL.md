---
name: spec-driven-delivery
description: Use this skill when implementing or modifying a project that is governed by AGENTS.md and stage SPEC files. Read the relevant AGENTS.md and SPEC first, plan before coding, stay within In Scope, avoid Out of Scope, and report completion in a structured way.
---

# Purpose
Keep Codex aligned with the repo's delivery process.

# Use this skill when
- A task references `AGENTS.md`
- A task references one or more `specs/*.md` files
- The work is part of a staged roadmap
- The user wants a bounded implementation, audit, polish pass, or bugfix pass

# Do not use this skill when
- The task is a tiny one-file edit with no spec dependency
- The user is asking a pure question without code changes

# Required workflow
1. Read the nearest relevant `AGENTS.md` before doing work.
2. Read the SPEC(s) named by the user. If none are named, infer the most relevant SPEC from the task.
3. Extract and restate:
   - objective
   - In Scope
   - Out of Scope
   - acceptance criteria
   - required verification
4. Produce a short implementation plan before editing code.
5. Implement only the scoped work.
6. Avoid accidental feature creep.
7. Run the required verification steps.
8. Report results in a structured format.

# Scope control rules
- Do not add new features outside the requested stage.
- Do not silently change architecture rules from `AGENTS.md`.
- If a blocker requires stepping outside scope, stop and report the blocker clearly.
- Prefer the smallest change that satisfies the SPEC.

# Completion report format
Always report:
- what was completed
- files changed
- verification commands run
- verification results
- known limitations or follow-up items
