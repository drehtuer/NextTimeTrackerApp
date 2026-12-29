# Proposal

## Why

Switching the activity is what the user does most often, and it takes opening the app and going to "Track" each time. A widget makes it one tap on the home screen, and a second one shows where the day went without opening the app. Tracking and the day view were built with this in mind; only the widgets are missing.

## What Changes

- A widget "Activities" lists activities that the user has chosen for it. One tap starts, switches or stops an activity, by the same rules as in the app.
- The activities are chosen when the widget is placed, and can be changed later. Several such widgets can have different activities.
- After a selection, this widget offers "Undo" for the undo time that is set in the app.
- A widget "Day overview" shows today, either as entries in order or as totals. The user switches between the two in the widget.
- If a widget stops an activity whose record is open in the app, the form shows the real end instead of "Still running".
- Both follow every change in the app at once. The overview also moves on with the time, and says which minute it shows.

Not in this change: other days than today in the overview, opening a certain record from a widget, creating activities in a widget, widgets on the lock screen, and a tile in the quick settings.

## Capabilities

### New Capabilities

- `widgets`: the two home screen widgets, what they show and do, and how the activities of a widget are chosen.

### Modified Capabilities

- `record-editing`: what the form shows when its running record is stopped while it is open. Only a new requirement.
- `visual-design`: the look of the widgets and of the screen on which activities are chosen. Only new requirements; none of the existing ones changes.

## Impact

- `:app`: two widgets, the screen to choose activities, storage for what was chosen for each widget, keeping the widgets up to date, and the record form.
- `:domain` and `:data`: no change is expected. The database schema stays as it is.
- `docs/architecture.adoc` and `README.adoc`.
- No new dependency and no new permission (design D1).
