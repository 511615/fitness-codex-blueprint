---
name: room-schema-migration
description: Use this skill when Android Room entities, DAOs, seed data, or database versions change. Ensure schema changes are intentional, migrations are handled safely, and persistence risks are reported.
---

# Purpose
Prevent accidental database breakage in the Android app.

# Use this skill when
- Room entities change
- DAO queries change in a way that affects schema expectations
- Database version changes
- Seed data or bootstrap persistence assumptions change

# Do not use this skill when
- The task has no persistence-layer impact
- Only UI wording changed

# Required workflow
1. Identify exactly what changed in persistence models.
2. Check whether schema version updates are needed.
3. Check whether a migration is required.
4. Update schema artifacts/config if the repo uses exported schemas.
5. Add or update migration tests when applicable.
6. Verify existing user data safety assumptions.

# Review checklist
- Are renamed columns/tables handled explicitly?
- Are default values and nullability changes safe?
- Are destructive migrations being introduced accidentally?
- Could old installs crash on upgrade?
- Does seed/bootstrap data still match the current schema?

# Completion report
Include:
- schema-impact summary
- migration decision
- tests updated
- upgrade risks, if any
