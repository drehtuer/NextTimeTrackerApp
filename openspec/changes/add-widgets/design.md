# Design

## Context

See proposal.md for the motivation. What shapes the approach:

- A widget is drawn by the launcher, from a description that the app sends (`RemoteViews`). It keeps showing the last one while the app is not running, and nothing in it can calculate.
- A running activity has no process, service or alarm. A selection is stored as pending, and nothing depends on it being committed punctually (`docs/architecture.adoc`, "Selecting and undoing").
- `ManifestTest` checks that the app requests no Android permission at all.
- `trackRows`, `dayModel` and `undoOffer` already turn a snapshot into texts, without Compose types.

## Goals / Non-Goals

**Goals:**

- Widgets decide nothing about tracking. They send the same `select` and `undo` as the screens.
- What a widget shows is a pure function of snapshot, choice and clock.
- No permission, no dependency, no change of the database.

**Non-Goals:**

- Opening a certain record or screen from a widget. This needs a new way into `Navigation`, and an answer for forms with unsaved changes.
- Undo in the overview. It selects nothing.

## Decisions

### D1: `RemoteViews` instead of Jetpack Glance

The widgets are XML layouts, filled through `RemoteViews`.

Glance 1.2.0 would fit the Compose code better, but it depends on WorkManager, whose manifest (checked in 2.12.0) adds four permissions: `WAKE_LOCK`, `ACCESS_NETWORK_STATE`, `RECEIVE_BOOT_COMPLETED` and `FOREGROUND_SERVICE`. The project promises an app without them. They could be removed when the manifests are merged, but then WorkManager runs in a way it is not made for, and each update of it can break the widgets unnoticed.

The costs are layouts in XML and a second place for some values. `res/values` and `res/values-night` get the colour roles that the widgets use, and a test compares them with the tables of the spec, as for the theme. Activity colours are set in code with a light and a dark value (`setColorInt`), so they stay defined only in `ActivityColour`.

*Alternative:* Remote Compose, the engine Google announced for widgets, only has alpha releases of Glance on top of it (1.3.0-alpha02).

### D2: From store to widget

```mermaid
flowchart LR
    ST["TrackerStore<br/>changed"] --> U
    W["widget placed,<br/>choice changed"] --> U
    T["time, time zone,<br/>refresh alarm, restart"] --> U
    U["WidgetUpdater"] -->|"snapshot, choices, clock"| M["activityWidget,<br/>overviewWidget<br/>(pure)"]
    M --> R["RemoteViews"]
    R --> L["launcher"]
    U --> A["next refresh (D5)"]
```

`WidgetUpdater.update()` commits an expired selection, reads the current state once, draws every widget and sets the next refresh. It is the only way in which a widget is drawn, and one update runs at a time (`Mutex`), so an older state can never replace a newer one. Without a widget it does nothing.

While the process lives, the updater observes the store directly, like `UndoTimer`, and updates after each change. `ScreenServices` is made for screens, and observing through it would also keep the clock busy for as long as the process lives, even without a widget. A store only reports changes of the range it is asked for, so the updater observes today and follows the day with each update. All changes are made in this process, so none is missed. Everything else reaches it through broadcasts.

The models reuse the existing functions: `activityWidget` takes the rows of `trackRows`, and `overviewWidget` takes `dayModel`. Placing the rows for running but not chosen activities is part of `activityWidget`.

*Alternative:* each widget observing on its own would need a living process.

### D3: Taps are explicit broadcasts

A tap sends a broadcast to `WidgetActionReceiver`, which is not exported: select an activity, undo, or switch the overview. What the intent means is parsed by a pure function; anything unknown is ignored. The receiver uses `goAsync()`, calls `Tracking`, and waits for the update, so that the widget has changed before Android may stop the process.

Rows of a list share one `PendingIntent` and only add their activity to it. It must be mutable for that, so it names the receiver explicitly, and nobody but the launcher gets it.

The tapped view is inside the item of the list, not the item itself. A launcher takes a widget from the page and puts it back when it is pressed for long. After that, a `ListView` ignores taps on its items until the widget is drawn again, which for "Activities" can take hours. A view inside the item gets its taps always.

The time of a selection is the time at which `Tracking` runs. Starting the process takes well under a second, so it is the time of the tap for the user.

### D4: The choice per widget is kept in `:app`

`WidgetChoices` is an interface in `:app` with an implementation on `SharedPreferences`: for each widget ID, the IDs of the chosen activities, or whether the overview shows entries or totals. It is removed when the widget is removed, and moved to the new ID when a launcher restores a widget. Android tells each provider separately about its restored widgets, and a new ID can be the old one of a widget of the other kind. Each provider therefore moves only its own kind of choice.

IDs of activities that are archived or unknown are skipped when drawing and kept when saving, so restoring an activity brings it back. The database never gives an ID twice (`AUTOINCREMENT`), so a deleted activity cannot turn into another one.

This is not tracked data: it belongs to one launcher on one phone. The rule that screens change data only through the use cases therefore does not apply, and `TrackerStore` does not change. The files are excluded from the cloud backup already.

*Alternative:* tables in Room would need the first migration of the database and a new part of `TrackerStore`, for data that no rule in `:domain` uses.

### D5: One inexact alarm for the next refresh

The widget "Activities" shows "since 12:30" and no duration, so it is never out of date while nothing changes. Two things do change with time alone: the overview every minute, and "Undo" when its time is over.

`nextRefresh` is a pure function: the end of the undo time if a selection is pending, or the start of the next minute if there is an overview, whichever is first, or nothing. `WidgetUpdater` sets one alarm for it with `AlarmManager.set` and the type `RTC`. This needs no permission, does not wake the phone, and is made up for when it wakes. The alarm replaces the one before, and is cancelled when nothing is due.

Android only promises inexact alarms within an hour. For one so near, it normally delays them by less than a minute, which task 5.2 measures. The overview says "as of {time}", so a delay is visible and never wrong. While the process lives, `UndoTimer` normally removes "Undo" on time, and the alarm is for when Android has frozen or ended it.

*Alternatives:* exact alarms need a permission, and `updatePeriodMillis` is at least 30 minutes and wakes the phone. A foreground service would be punctual, but shows a permanent notification. `Chronometer` counts without the app, but only in seconds and for one record, not for totals.

### D6: What starts an update without the app

| Cause | How it arrives |
| --- | --- |
| Widget placed, phone restarted, app updated | `APPWIDGET_UPDATE`, sent by Android to the provider |
| Time or time zone changed | receiver in the manifest; both are exempt from the limits for implicit broadcasts |
| Refresh due | the alarm of D5 |

A change of the font size reaches only a living process, through `onConfigurationChanged` of the application. Android has no broadcast for it that starts one. Otherwise the widget keeps its layout until the next update, which for an overview is the next minute.

Android documents that `APPWIDGET_UPDATE` can also be sent when the system boots. Task 3.4 checks it on the phone before the rest is built on it, because the alternative needs a permission.

Android sends no update after the choice of an existing widget was changed, so whoever writes to `WidgetChoices` asks `WidgetUpdater` for one.

### D7: Choosing activities is an activity of its own

`WidgetChoiceActivity` is started by the launcher, for a new widget and to change one (`reconfigurable`). It uses the theme and components of the app, but is not part of `Navigation`: it has one screen, is opened from outside, and ends with a result for the launcher. The choice so far is kept in its saved state. Until it is saved, the result is "cancelled", so the launcher places no widget.

The button "Choose activities" of an empty widget opens it too. It has a task of its own, so that it returns to the home screen and not to the app. It is not exported: Android opens it on behalf of the launcher. Task 5.1 checks this with the launcher that is used.

Android sends no first update for a widget that is configured, so saving asks `WidgetUpdater` for one.

It reads through `ScreenServices` and writes only to `WidgetChoices`.

### D8: Lists

Rows are passed to a `ListView` with `RemoteCollectionItems`, which needs no `RemoteViewsService`. They contain only texts, colours and resource IDs, no bitmaps, so that even a day with a hundred entries stays small.

The list of entries has `stackFromBottom`, so it starts at the latest entry without scrolling by code, which would interrupt the user at every update. Its `transcriptMode` is `normal`: if the latest entry was visible, the list follows when one is added; if the user has scrolled, it stays. Each widget is sent in a wide layout and a narrow one in which the texts are below each other, and the launcher takes the one that fits. The overview has a third one for low widgets, with a head of one line, because at 200 % and 3 × 2 cells the normal head leaves no space for an entry. All rows are sent once for each layout, about 270 kB for a day with 100 entries. Android takes only about 1 MB, so only the latest 100 entries are sent. If a widget still cannot be drawn, `AndroidWidgets` logs it and goes on, because an exception would end the app, again at each start. The width from which the wide layout fits grows with the font size of the system (D6).

The launcher uses the view of a row again for another one, so drawing a row has to set everything that another row may have changed. Robolectric always makes new views, so a test applies one row on top of another.

The undo bar is below the list and shortens it, so rows do not move under the finger.

Both widgets have the categories `home_screen` and `not_keyguard`, because names of activities are private and a tap on the lock screen is easily made by mistake. The system's lock screen has to respect the second one; the widget cannot enforce it, so task 5.1 checks it.

### D9: The record form follows a record that is stopped

Until now nothing could stop a record while its form was open. A widget can, and the form would then say "Still running" and refuse to save without a visible reason, because `END_MISSING` is only shown next to an end that is set.

The end that comes from the record is not written into the draft. A pure function combines the draft with the record as it is now: if the draft has no end and the record has one, that one is shown, saved and named when deleting. The draft stays as the user left it, so undoing the stop, "Discard changes?" and the saved state after the end of the process need nothing of their own. As soon as the user changes the end that is shown, it is part of the draft.

The form observes the record with the pending selection applied, by asking `ScreenServices` for the days around its start, which also contain it after a change of the time zone. Without a range, a snapshot only holds running records, so a stopped one would disappear. `RecordEditing.open` cannot be used for this, because it settles and would end the undo time.

*Alternatives:* copying the end into the draft once could not be undone, and would count as a change by the user. Only showing the message was rejected by the project owner, because the end is known.

A record that was stopped within its first minute is not kept. The form then says "This record is gone" when the user saves, as for every deleted record.

## Architecture

The lasting description is in `docs/architecture.adoc`. The implementation must follow it; a deviation is raised with the user first. Affected sections:

- "Widgets": new, with `WidgetUpdater`, `WidgetActionReceiver`, `WidgetChoiceActivity`, the path of a tap, and the rules for updates and the alarm.
- "Building blocks": the widgets and what they depend on.
- "Stored data": what a widget shows is handed to the launcher.
- "Selecting and undoing": select and undo also come from a widget. The states do not change.
- "Screens and navigation": a selection can now be made while any screen is open.
- "Inside the forms": the record form follows a record that is stopped.
- "Interfaces between the modules": new, the guarantees of `WidgetChoices`; `TrackerStore` and `Clock` have one more user.

## Risks / Trade-offs

- [Android delays the refresh longer than expected] → The overview shows "as of {time}". Task 5.2 measures it. If it is regularly more than about two minutes while the phone is in use, this goes back to the project owner before the change is finished.
- [A refresh every minute costs battery] → Only with an overview on the home screen, and never while the phone sleeps. Task 5.2 measures it.
- [The process is frozen before the undo time is over, and "Undo" stays visible] → The alarm removes it. Selecting it late changes nothing, because `Tracking` commits an expired selection first.
- [Launchers differ in how they show lists, sizes and the settings of a widget] → Only the launcher of the Pixel 10a counts. Tasks 5.1 to 5.4 check it there.
- [After an update of a list, the launcher may lose the position to which the user has scrolled] → Task 5.3 checks it. If so, the project owner decides whether an update every minute is worth it.
- [`stackFromBottom` puts a few entries at the bottom of a tall widget] → Accepted, as the latest entry is then always at the same place.
- [If the app is stopped by force, its widgets do not react until it is opened] → Android does this on purpose.
