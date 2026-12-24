# Proposal

## Why

SimpleTimeTracker covers everyday time tracking well, but it does not fit the user's Nextcloud setup: targets ignore the holidays and vacations in the user's calendars, and there is no Nextcloud backup. NextTimeTracker is a new app that will close those gaps. This first change builds what everything else stands on: activities, reliable tracking and a view of the day.

## What Changes

- Create, edit and archive any number of activities.
- Track an activity by selecting it. By default only one runs at a time, and selecting another one switches to it.
- Undo a selection for a few seconds (5 by default) before it is counted, to catch misclicks.
- Optionally track several activities at the same time.
- Keep times to the minute, and keep them correct over midnight, clock changes, leap days, restarts and time zone changes.
- Show the activities of a day with their totals. Time in which nothing was tracked is shown and counted as "Untracked".
- Add, change and delete records by hand in a view of their own, for example to enter a forgotten lunch break afterwards.
- Set up the Android project itself, which does not exist yet.

Not in this change, each planned as a change of its own: import from SimpleTimeTracker and CSV export, widgets, statistics over longer periods, goals with badges and notifications, days off from calendars, Nextcloud backup, graphs, recorded events with break detection, and the second app version with Google Play Services.

## Capabilities

### New Capabilities

- `activities`: the activities a user can track: creating, editing, archiving and deleting them.
- `time-tracking`: starting, switching and stopping activities, undo, tracking several at once, and how times are recorded.
- `day-view`: the records and totals of one day, including untracked time.
- `record-editing`: adding, changing and deleting records by hand, and what happens to records they overlap.
- `visual-design`: the themes, activity colours and icons, components and app icon.

### Modified Capabilities

None. The project has no specs yet.

## Impact

- New Android project: Gradle build, modules, development container and CI, following NextAlarm.
- New local Room database, the only place where data is stored. This change uses no network.
- Target device: Pixel 10a with Android 17. No proprietary dependencies.
- The look of the screens comes from Claude Design, based on the design system Cloudsync that the other Next apps use. Cloudsync needs an addition for activity colours.
