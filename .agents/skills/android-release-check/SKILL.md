---
name: android-release-check
description: Use this skill when preparing an Android app for QA, internal testing, or release. Audit build readiness, permissions, privacy, quality gates, and likely Play Store blockers, then report required fixes by priority.
---

# Purpose
Standardize release-readiness reviews for the Android app.

# Use this skill when
- The project is entering QA
- The user asks for launch or release preparation
- A release candidate needs auditing

# Review areas
- build readiness
- debug/release configuration
- targetSdk / compileSdk sanity
- permissions and user-facing rationale
- privacy and health-data disclosures
- stability risks from current known issues
- accessibility basics
- large-screen / device-size risks
- test and lint status

# Workflow
1. Audit current config and code paths.
2. Identify blockers vs recommendations.
3. Group findings by priority:
   - P0 release blocker
   - P1 high priority
   - P2 polish
4. Suggest the smallest realistic path to release readiness.

# Completion report
Include:
- release blockers
- recommended fixes
- non-blocking polish items
- confidence level for internal test / beta / store release
