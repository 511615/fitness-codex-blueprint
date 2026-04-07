# Fitness Codex Blueprint

This repository now contains the stage 08 Android implementation for `Workout App`.
The app includes the multi-module shell from earlier stages plus onboarding, exercise library,
planner, workout execution, reporting, nutrition guidance, and the new data/device management flow.

## Current modules

```text
app/                    Application entry, Hilt setup, navigation, WorkManager configuration
core/common/            Shared lightweight types such as UiText and AppError
core/model/             Stable models, routes, repository contracts, sync/data-device types
core/designsystem/      Theme tokens, app theme, reusable state containers
core/database/          Room schema, local repositories, sync queue/export persistence
core/datastore/         Theme, language, and onboarding draft DataStore repos
sync/                   WorkManager sync worker, Health Connect preview gateway, export writer
feature/onboarding/     Splash, welcome, multi-step onboarding, summary flow
feature/home/           Home tab with welcome, planner, workout, and nutrition entry points
feature/planner/        Weekly planner, day detail, templates, and add-to-plan flow
feature/exercise/       Exercise library, filters, detail, favorites, recent usage
feature/workout/        Today workout hub, session flow, completion summary
feature/report/         Weekly/monthly reporting, trends, day detail
feature/profile/        Profile settings, nutrition entry, data & device center
feature/nutrition/      Nutrition overview, rule-based recommendations, preference editor
specs/                  Stage specifications
prompts/                Stage prompts
```

## Stage 08 highlights

- Added `:sync` with a Room-backed sync queue, export job history, and WorkManager retry flow
- Added `AppRoute.DataAndDevice` and `AppRoute.HealthPermission` as non-bottom-bar profile flows
- Added `DataAndDeviceRepository`, `SyncState`, `SyncQueueItem`, `HealthDataPreview`, `ExportJob`, and release checklist models
- Added manual sync seeding for pre-stage-08 local data and automatic enqueue hooks from profile, nutrition, body weight, and workout completion writes
- Added Health Connect read-only preview for body weight and workout sessions
- Added SAF-based single-file JSON export with persisted export history
- Disabled Android system backup and removed the default WorkManager initializer for on-demand configuration
- Added Profile -> Data & Device entry and in-app release readiness checklist

## Catalog seed notes

- Exercise seed `v3` now carries `139` curated movements with stronger coverage for `MOBILITY`, `CARDIO_MACHINE`, `RESISTANCE_BAND`, anti-rotation, and power work.
- Food seed `v3` now carries `30` curated foods and ready meals with consistent `tags` plus `recommendedMealSlots` metadata for filtering and future recommendation templates.
- Catalog parsing supports structured localized payloads for new seed entries while keeping legacy raw strings backward-compatible.
- Seed quality tests now validate counts, category/pattern coverage, supported enums, and basic reference integrity instead of only checking raw string presence.

## Verification

Verified locally with:

```powershell
.\gradlew.bat --no-daemon :app:assembleDebug
.\gradlew.bat --no-daemon :sync:testDebugUnitTest
.\gradlew.bat --no-daemon testDebugUnitTest
.\gradlew.bat --no-daemon ktlintCheck
.\gradlew.bat --no-daemon lint
```
