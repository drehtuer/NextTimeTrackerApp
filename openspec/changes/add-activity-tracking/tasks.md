# Tasks

Tasks marked "(device)" need the Pixel 10a. Tasks marked "(owner)" need the project owner.

## 1. Project setup

- [x] 1.1 Create the Gradle project with `:domain`, `:data` and `:app`, the version catalog and the development container, following NextAlarm (design D1), with Android backup off and no network permission (design D10); verify that `./gradlew :app:assembleDebug` succeeds in the development container and that the merged manifest shows both
- [x] 1.2 Set up ktlint, detekt, Android lint and coverage reports as in NextAlarm; verify that `./gradlew ktlintCheck detekt lint` passes
- [x] 1.3 Add a CI workflow for build, checks and tests (the existing `docs-check` workflow already validates OpenSpec); verify that both pass on a pull request
- [x] 1.4 Add the project rules in `.claude/CLAUDE.adoc`, the project context in `openspec/config.yaml`, and a `README.adoc` with overview, build instructions, a link to `docs/architecture.adoc` and the license (GPL-3.0); verify that the AsciiDoc files render without warnings and the build commands work as written

## 2. Time and tracking rules (`:domain`)

- [x] 2.1 Add the models for activities, records, the pending selection and settings, and the interfaces `TrackerStore` and `Clock` with fakes (`docs/architecture.adoc`, "Interfaces between the modules"); verify with unit tests that times are cut to the minute (design D2)
- [x] 2.2 Implement applying a pending selection to the records, including dropping records shorter than a minute; verify with unit tests of start, stop and switch from the `time-tracking` spec
- [x] 2.3 Implement selecting, undoing and committing; verify with a test for every combination of state, event and condition in the transition table of `docs/architecture.adoc`, that every state can be reached and left, and that an expired selection is committed before the next one
- [x] 2.4 Implement the settings for several activities and undo time, including turning the first off while several are running, also when they started in the same minute; verify with unit tests of the matching scenarios
- [x] 2.5 Verify durations with unit tests of every scenario under "Durations are elapsed time", with explicit time zones
- [x] 2.6 Implement creating, editing, archiving, restoring and deleting activities with the name rules; verify with unit tests of every scenario in the `activities` spec

## 3. Day view rules (`:domain`)

- [x] 3.1 Implement the day calculation: clipping, continuation marks and untracked time (design D6); verify with unit tests of the `day-view` scenarios, including days of 23 and 25 hours and a time zone that skips midnight
- [x] 3.2 Implement the totals with overlapping activities; verify with unit tests, including a randomised test that the totals add up to the length of the day when nothing overlaps
- [x] 3.3 Format times and durations, marking the repeated hour; verify with unit tests for 31 October 2027 in Europe/Berlin

## 4. Record editing rules (`:domain`)

- [x] 4.1 Implement checking entered times, including local times that occur twice or do not exist; verify with unit tests of the matching `record-editing` scenarios
- [x] 4.2 Implement the plan for adding, changing and deleting a record, for one and for several activities at a time (design D8); verify with unit tests of the scenarios and with a randomised test that records never overlap afterwards while one activity is tracked at a time
- [x] 4.3 Implement the plan for the running activity: changed start, given end, split, covered beginning and deletion; verify with unit tests of each case

## 5. Storage (`:data`)

- [x] 5.1 Create the Room database with the tables, indices and foreign keys from design D3 and exported schemas; verify with Robolectric tests that duplicate names and deleting an activity with records are rejected
- [x] 5.2 Implement `RoomTrackerStore` (design D9); verify with Robolectric tests that a failure in the middle of a transaction changes nothing, and that no snapshot during a commit lacks the selection or contains it twice
- [x] 5.3 Add `UndoTimer` in `:app`, which commits when the undo time is over and at app start, and commit before the actions that end the undo time (design D4); verify with a test that reopens the database after the undo time and finds the start time of the selection, and with a test that renaming an activity leaves the selection pending
- [x] 5.4 Write an edit plan in one transaction, and refuse it if the records changed since it was shown; verify with Robolectric tests of both cases

## 6. Visual design

- [x] 6.1 Write the handover to Claude Design in `docs/design-handover.adoc`: the screens and all their states from the specs, the transitions from `docs/architecture.adoc`, "Screens and navigation", with correcting a time as the main reason to open the app, light and dark, the Cloudsync tokens, activity colours and icons, and the app icon; verify that every requirement with something to show is covered
- [x] 6.2 (owner) Have the design made with Claude Design on Cloudsync, and add the result to this change as `handoff/`; verify that every state in the handover has a design
- [x] 6.3 Add the wording and visual values from the design to the specs of this change; verify with `openspec validate add-activity-tracking --strict`

## 7. Screens (`:app`)

- [x] 7.1 Implement the theme with the Cloudsync tokens, activity colours and icons; verify with unit tests of the contrast of every activity colour in light and dark
- [x] 7.2 Implement `Navigation` with the stack of screens and the dialog states of the forms (design D11); verify with a unit test of every event on every possible stack, that every screen and dialog can be reached and left, and that the stack survives the end of the process
- [x] 7.3 Implement `AndroidClock`, and the track screen with running activities, selection and undo; verify with a Robolectric test that the clock emits when the minute or the time zone changes, and with Compose tests of start, switch, stop, undo, the end of the undo time and creating an activity when there is none
- [x] 7.4 Implement creating, editing, archiving, restoring and deleting activities; verify with Compose tests, including every rejected name
- [x] 7.5 Implement the day view with day selection, untracked time and totals; verify with Compose tests of the start of the app, the first start without activities, a past day, today, an empty day and midnight passing
- [x] 7.6 Implement the view for a record, opened from a record, from untracked time and for a new record; verify with Compose tests of saving, every invalid time, confirming and cancelling effects on other records, deleting, and leaving without saving
- [x] 7.7 Implement the settings screen and connect all screens to `Navigation`; verify with Compose tests that settings take effect and survive a restart
- [ ] 7.8 Verify with Compose tests that every screen works at 200 % font size and that touch targets are at least 48 dp

## 8. Checks on the phone

- [ ] 8.1 (device) Track through a restart, over midnight and in flight mode; verify the resulting day views
- [ ] 8.2 (device) Select an activity and end the app within the undo time; verify that the activity is running with the right start time
- [ ] 8.3 (device) Change the time zone while an activity is running; verify that its duration does not jump
- [ ] 8.4 (device) Enter a forgotten lunch break while "Work" is running; verify the day view and that "Work" keeps running

## Workflow follow-up

- Run openspec-verify-architecture before archiving.
- Archive the change once it is merged and checked on the phone (`openspec archive add-activity-tracking`).
