---
name: android-compose-feature
description: Use this skill when building or polishing an Android feature implemented with Kotlin and Jetpack Compose. Follow repository architecture, keep business logic out of Composables, use ViewModel and UiState, provide loading/empty/error states, previews, and tests where appropriate.
---

# Purpose
Standardize Android feature work for this app.

# Use this skill when
- Implementing a new Android screen or feature
- Polishing an existing Compose screen
- Adding navigation, ViewModel, UiState, or feature-specific repository wiring

# Do not use this skill when
- The task is backend-only
- The task is purely documentation with no Android code changes

# Implementation rules
- Use Kotlin and Jetpack Compose.
- Preserve the repo's architecture and package conventions.
- Keep business logic out of Composable functions.
- Put state in ViewModel using UiState / event-driven updates.
- Prefer stateless reusable UI components where possible.
- Reuse design system components before inventing one-off styles.
- Provide visual handling for:
  - loading
  - empty
  - error
  - normal content
- Add `@Preview` where practical.

# UX rules
- Prioritize clarity and single-screen task completion.
- Make the primary action obvious.
- Keep text concise and scannable.
- Avoid cramped layouts and inconsistent spacing.
- Favor accessibility-friendly sizing and contrast.

# Testing expectations
When relevant, add or update:
- ViewModel tests
- repository tests
- navigation or smoke tests
- preview-ready fake state

# Completion report
Include:
- screens/components added or updated
- state/data flow changes
- tests added or updated
- any design-system impact
