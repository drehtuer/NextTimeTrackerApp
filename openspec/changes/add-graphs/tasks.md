# Tasks

Tasks marked "(device)" need the Pixel 10a. Tasks marked "(owner)" need the project owner. Groups 2 and 3 do not depend on the design.

## 1. Design

- [x] 1.1 (owner) Hand `design-handover.md` to Claude Design and put the result into `handoff/` in this change; verify that every ID and every question in the handover has an answer
- [x] 1.2 Add the handoff to the specs: components and values to `visual-design`, wording and spoken labels to `statistics`, the way to the statistics also to `day-view` and its table of spoken labels; verify with `openspec validate add-graphs --strict`, and that the specs are complete without the mock-ups

## 2. Calculation (`:domain`)

- [x] 2.1 Generalise `DayCalculator` to any `MinuteRange` (design D1); verify that the existing tests pass unchanged, with unit tests of a range of several days, and with a randomised test that the totals of a range equal the sum of its days, also with a clock change and overlapping activities
- [x] 2.2 Implement `PeriodChoice` and `Period` with resolving, previous, next and changing the length (design D2); verify with unit tests of every combination of length and event, at the turn of a year, in February of a leap year, and for the current period when midnight passes
- [x] 2.3 Implement dividing a period into steps; verify with unit tests of the limits of 31 and 32 days, 182 and 183 days, 3 years and a day more, of incomplete steps at both ends, and of clock changes in Europe/Berlin
- [x] 2.4 Implement `Statistics` with the times of each step, the totals and their order; verify with unit tests of the scenarios for records over midnight, untracked time, overlaps, archived and running activities, and a pending selection

## 3. Navigation (`:app`)

- [x] 3.1 Add `Screen.Statistics` with `ChoosePeriod` to `Navigation` and to the saved stack (design D3); verify with the existing tests of every event on every possible stack, and with a round trip of every kind of period through the saved text

## 4. Model of the screen (`:app`)

- [x] 4.1 Implement the scale (design D5); verify with unit tests of 0, 1 minute, both sides of every change of the interval, and several years
- [x] 4.2 Implement `StatisticsModel` with texts, hidden activities, the selected step and its neighbours, the labels of the steps and the empty states; verify with a test for every combination of shown, hidden and selected with every event, and that a selected step is dropped when the period changes

## 5. Screen (`:app`)

- [x] 5.1 Draw the bars and lines with an element for each step (design D4), and copy the icons from `handoff/`; verify with unit tests of the places of the symbols at the end of the lines, and with Compose tests of selecting a step, steps in the future, incomplete steps, and what the screen reader gets
- [x] 5.2 Implement the screen with the choice of the period and the dialog for a range, the graph and the list, calculated off the main thread (design D6), and the way to it from the day view; verify with Compose tests of the remaining scenarios of `statistics`, of the saved state, and with the existing layout tests at 200 % font size and for touch targets

## 6. Documentation

- [x] 6.1 Describe the statistics in `docs/architecture.adoc`: building blocks, the transitions and the period in the stack; verify that it renders without a warning and matches the tests of the transitions
- [x] 6.2 Remove statistics from the planned changes in `README.adoc` and name them in the status; verify that it renders without a warning

## 7. Checks on the phone

- [x] 7.1 (device) Compare a week with the totals of its seven days in the day view; verify that every time agrees
- [x] 7.2 (device) Show a range over all imported records; verify that the screen stays responsive, and note the time it takes (2,043 imported records from 17 months: the last frame is drawn about 0.25 s after the first, and no frame takes longer than 61 ms, in a debug build)
- [x] 7.3 (owner) (device) Compare a month with SimpleTimeTracker; verify that the totals agree (November 2026 agrees to the minute; in October, overlapping records of the same activity are counted once)
- [x] 7.4 (device) Use the screen with TalkBack and at a font size of 200 %; verify that every step and every activity can be reached

## 8. Architecture check

- [x] 8.1 Let a past period always hold its first day, as `docs/architecture.adoc` says; verify with unit tests of every way to reach a past period, and with a Compose test that choosing the same length again keeps the selected step

## Workflow follow-up

- Run openspec-verify-architecture before archiving.
- Archive the change once it is merged and checked on the phone (`openspec archive add-graphs`).
