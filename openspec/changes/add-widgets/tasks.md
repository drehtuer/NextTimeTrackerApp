# Tasks

Tasks marked "(device)" need the Pixel 10a. Tasks marked "(owner)" need the project owner.

## 1. What the widgets show (`:app`, pure functions)

- [x] 1.1 Implement `activityWidget`: rows for the chosen and the running activities, undo and the empty state (design D2); verify with unit tests of the `widgets` scenarios for rows, running activities that are not chosen, undo, archived, restored and unknown activities, and an unchanged order after a selection
- [x] 1.2 Implement `overviewWidget` on `dayModel`: head, entries, totals, spoken texts and both empty states; verify with unit tests of the scenarios in Europe/Berlin, including 31 October 2027, midnight, overlapping activities and a selection that can still be undone
- [x] 1.3 Implement `nextRefresh` (design D5); verify with unit tests of every combination of pending selection, expired selection and overview, also at a full minute and after the clock was set back
- [x] 1.4 Implement writing and reading the intents of taps (design D3); verify with unit tests of a round trip for each action and of unknown or incomplete intents

## 2. Drawing (`:app`)

- [x] 2.1 Add the colours to `res/values` and `res/values-night` (design D1); verify with a test that compares each with the tables of `visual-design`
- [x] 2.2 Add the layouts and the drawing of the widget "Activities"; verify with Robolectric tests that apply the `RemoteViews` in light and dark, at the smallest size, at 200 % font size and for touch targets, and that check texts, spoken texts and symbols
- [x] 2.3 Add the layouts and the drawing of the overview, with entries, totals and bars; verify with the same kinds of tests, and with a day of 100 entries

## 3. Keeping them up to date (`:app`)

- [x] 3.1 Implement `WidgetChoices` with a fake (design D4); verify with Robolectric tests of saving, reading after a restart, removing, moving to new IDs and an unknown widget
- [x] 3.2 Implement `WidgetUpdater` with the alarm behind a thin interface (design D2, D5), and start it in `NextTimeTrackerApplication`; verify with unit tests with a fake clock and store that every change leads to an update, an expired selection is committed first, updates never overlap, the alarm is set, replaced and cancelled, and nothing happens without a widget
- [x] 3.3 Add both widget providers with their previews and descriptions, and the receivers for taps, time, time zone and refresh (design D3, D6); verify with Robolectric tests of each broadcast, including select, undo and undo too late, and with `ManifestTest` that there is still no permission, none of the new receivers is exported, and both widgets have the categories `home_screen` and `not_keyguard`
- [x] 3.4 (device) Place an overview, restart the phone and do not open the app; verify that it is updated after the restart (design D6). If not, stop and raise it with the project owner
- [x] 3.5 Name the widgets in the status of `README.adoc` and remove them from the planned changes; verify that it renders without a warning

## 4. Screens (`:app`)

- [x] 4.1 Implement `WidgetChoiceActivity` and its screen (design D7), name it in the provider of "Activities" as its configuration (`reconfigurable`), and let the button "Choose activities" of an empty widget open it; verify with Compose tests of a new and an existing widget, saving, going back, nothing chosen, no activities, chosen but archived activities that are kept, and a restored process, and with the existing layout tests at 200 % font size and for touch targets
- [x] 4.2 Let the record form follow its record (design D9); verify with unit tests of the pure function for every combination of an end in the draft, a record that is running, stopped or missing, and a new record, and with Compose tests of the `record-editing` scenarios, also for a pending stop, a restored process and saving within the undo time

## 5. Checks on the phone

- [x] 5.1 (device) Place both widgets, choose and change activities, switch the theme and look for the widgets on the lock screen; verify the scenarios of `widgets`, and that the lock screen does not offer them
  - Verified. In the Pixel Launcher, placed widgets change between light and dark with the system. Nova is set to dark and keeps them dark
- [x] 5.2 (device) Leave an overview on the home screen for a day; note how late updates are while the phone is in use, whether the first one after a longer sleep comes promptly, and the battery use of the app
  - Measured on 2026-12-28 from 01:05 to 23:53, with a debug build that logs each update. With the screen on, 181 updates came 23 s after the full minute in the median and 44 s at most. The first one after the screen came on took 0.4 to 3.2 s, also after 3.5 hours of sleep. Android counts 0.3 mAh for the app in 22 h 39 min on battery, of 2251 mAh in total, without what the launcher needs to draw
- [x] 5.3 (device) Select and undo with an undo time of 3, 5 and 10 seconds, with the app running and ended; verify that "Undo" disappears, how fast the widget reacts, and that updates keep the position of a scrolled list. Also stop an activity in the widget while its record is open in the app; verify the end in the form
  - "Undo" disappears after 3.0, 5.0 and 10.0 s, and about 1 s late by the alarm if the process ends in between. The widget reacts within about 0.3 s, or about 1 s if the process has to start first
- [x] 5.4 (owner) (device) Look at both widgets in light and dark, in the smallest and a large size, at 100 % and 200 % font size and with TalkBack; confirm the look, or name what has to change
  - Seen in the Pixel Launcher in light and dark, at 100 % and 200 %, with 2 × 2, 2 × 3 and 4 × 2 cells ("Activities") and 3 × 2 and 4 × 3 cells (overview). Found:
    - Fixed and checked on the phone: after switching to another activity, or making the overview smaller, the latest entry was below the visible part of the list and stayed there (design D8)
    - Fixed and checked on the phone: with 3 × 2 cells and 200 %, less than one entry was visible, because the head took about half of the widget (design D8)
    - At 200 %, the narrow layout breaks names within a word, such as "House" and "work"; accepted by the owner
  - The owner confirmed the look and TalkBack on 2026-12-29

## 6. Findings of the code review

- [x] 6.1 Set the background and the tint of the symbol in every row (design D8); verify with a test that applies a tracked row on an untracked one and the other way round
- [x] 6.2 Move only the own kind of choice when widgets are restored (design D4); verify with tests of both broadcasts with an ID that is used again
- [x] 6.3 Limit the text of the undo bar to two lines; verify with tests at 2 × 2 cells, at 100 % and 200 % font size, with a short and a long name
- [x] 6.4 Send at most 100 entries, and go on if a widget cannot be drawn (design D8); verify with a day of 159 entries, and with a widget manager that always fails
- [x] 6.5 Update the widgets when the font size changes (design D6); verify with a test that the change leads to an update

- [x] 6.6 Let rows be tapped after a long press (design D3); verify with a test that takes the widget from its window and puts it back
- [x] 6.7 (device) Check the fixes in the Pixel Launcher with a copy of the app
  - Verified: symbols while scrolling; undo at 2 × 2 cells, at 100 % and 200 %, with a long name; a change of the font size with and without a process, beside an overview; the first tap after a long press in both widgets
  - Found and fixed there: the taps of 6.6, and the text of the undo bar touched its edge
  - Not checked on the phone: restoring to a new phone, a widget that cannot be drawn, and a change of the font size without a process and without an overview

## Workflow follow-up

- Run openspec-verify-architecture before archiving.
- Archive the change once it is merged and checked on the phone (`openspec archive add-widgets`).
