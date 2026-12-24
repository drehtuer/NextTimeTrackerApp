# Design

## Context

See proposal.md for the motivation. The repository holds no code yet. NextAlarm, NextGallery and NextRss set the conventions: Kotlin, Jetpack Compose, Room, a pure Kotlin domain module, builds in the shared BuildContainers image, GPL-3.0, no proprietary dependencies, and `minSdk`/`targetSdk` 37 for the Pixel 10a.

Only this phone writes the data. Nextcloud will later receive backups, so nothing here needs to support syncing or merging.

## Goals / Non-Goals

**Goals:**

- All rules about time live in plain Kotlin and are tested on the JVM with a fake clock and explicit time zones.
- Later changes (widget, statistics, goals, import, backup) build on the same data and use cases without reworking them.

**Non-Goals:**

- Preparing code for later changes beyond the data model: no empty modules, no build variants yet.
- A foreground service or a permanent notification. Nothing in the specs needs one.
- The look and wording of the screens. They were settled with Claude Design (task group 6) and are in the specs; `handoff/` holds the reasons and the drawables.

## Decisions

### D1: Three modules, as in NextAlarm

`:domain` (pure Kotlin) holds models, rules and interfaces. `:data` implements them with Room. `:app` holds the Compose screens and wiring with Hilt. The package and application ID are `de.drehtuer.nexttimetracker`.

```mermaid
flowchart LR
    app[":app<br/>Compose, Hilt"] --> domain[":domain<br/>rules, models, interfaces"]
    app --> data[":data<br/>Room"]
    data --> domain
```

*Alternatives:* NextGallery's many feature modules are more than this app needs. NextRss wires dependencies by hand, but two of the three apps use Hilt. The application ID has to be settled now, because changing it later separates users from their data; `de.drehtuer` is what NextAlarm and NextRss use.

### D2: Store epoch minutes plus a time zone

A record stores its start and end as whole minutes since the epoch (UTC), and the ID of the time zone it was started in. Durations are a subtraction, so midnight, clock changes and leap days need no special handling. Local dates appear only when a day is displayed.

The time zone is not used by this change. It is stored because it cannot be recovered later, and a later export may want to show the times as they were on the spot.

*Alternatives:* local date-times are ambiguous when the clocks go back. Milliseconds suggest an accuracy the app does not promise, and would allow overlaps and gaps of seconds.

### D3: Data model

```mermaid
erDiagram
    ACTIVITY ||--o{ RECORD : has
    ACTIVITY ||--o| PENDING_SELECTION : "selected in"
    ACTIVITY {
        long id PK
        string name
        string name_key UK "trimmed, lower case"
        string colour "palette key"
        string icon "icon key"
        boolean archived
    }
    RECORD {
        long id PK
        long activity_id FK "no cascade"
        long start_minute
        long end_minute "null while running"
        string zone_id
    }
    PENDING_SELECTION {
        int id PK "always 1"
        long activity_id FK
        string action "START or STOP"
        long selected_at_ms
        long expires_at_ms
        string zone_id
    }
    SETTINGS {
        int id PK "always 1"
        boolean several_activities
        int undo_seconds "0 is off"
    }
```

- A running activity is a record without an end. It needs no process, so closing the app or restarting the phone does not affect it.
- Settings are in Room rather than DataStore, so that a later backup is one consistent file.
- Untracked time is not stored. It is calculated from the gaps, so it cannot disagree with the records.
- Colour and icon are keys into a fixed set, not colour values, so that each theme can use its own tested shade.

### D4: A selection stays pending until its undo time is over

A selection is first written only to `PENDING_SELECTION`. The records do not change until it is committed.

The state machine, with every state and transition, is in `docs/architecture.adoc`, "Selecting and undoing".

- **Display:** a pure function applies the pending selection to the records. Every reader (track screen, day view, later the widget) uses it, so all show the selection at once.
- **Undo** deletes the pending row. The records were never touched, so there is nothing to restore.
- **Commit** changes the records in one transaction, with the time of the selection. It runs when the timer ends, before another selection if it has already expired, and before the actions listed in the `time-tracking` spec under "Other actions end the undo time". Other writes, such as renaming an activity or changing the undo time, leave it pending, because the spec promises undo for the whole undo time. If the app was ended in between, the next start commits. Because the selection's own time is stored, a late commit gives the same result.
- **Expiry** also applies if the clock now shows a time before the selection, so a clock change cannot keep undo open.

*Alternative:* write the switch at once and reverse it on undo. That needs a second code path which restores deleted records and earlier start times exactly, and which is rarely used and easy to get wrong.

### D5: What selecting an activity does within the undo time

The base is what the records say, without the pending selection.

| Pending | Selected | One at a time | Several at a time |
| --- | --- | --- | --- |
| Start B | B | ignore | ignore |
| Start B | A, running in the base | delete pending | commit, then pending stop of A |
| Start B | C, not running | replace by start of C | commit, then pending start of C |
| Stop A | A | delete pending | delete pending |
| Stop A | C, another activity | replace by start of C | commit, then pending start or stop of C |

The table assumes that undo is on. If undo was turned off in the meantime, the new selection is committed at once instead of becoming pending.

Replacing evaluates the new selection against the base, which is why the misclick leaves no record even when it crosses a minute.

### D6: Day view as a pure function

The day view is calculated from the records that touch the day, the start of the first record ever, the time zone and the current minute. A day runs from `LocalDate.atStartOfDay(zone)` to the same for the next date, which also covers time zones that skip midnight. Records are clipped to that range, their union gives the tracked time, and the rest is untracked.

The current minute comes from a clock interface that emits once a minute while a screen is visible. A change of time zone or date triggers a new calculation.

### D7: Rules enforced in the database where possible

`name_key` has a unique index, and the foreign key forbids deleting an activity with records. "At most one running" depends on a setting and is therefore enforced in the domain, inside the commit transaction.

When the setting is turned off, the running record with the latest start stays. If several started in the same minute, the one with the highest `id` stays, which is the one selected last.

### D8: Saving a record is a calculated plan

Saving works in two steps. A pure function takes the current records, the edited record, the setting for several activities and the current minute, and returns a plan: which records to insert, change and delete. The view shows the plan if it affects other records. After confirmation the plan is calculated again inside the write transaction; if it differs from what was shown, nothing is written and the new plan is shown.

A running record is treated as lasting until now. If a saved record splits it, the later part becomes the running one, or the running one starts later if its beginning is covered. The parts of a split record keep its time zone; a new record gets the current one.

Opening the view commits a pending selection first (D4), so every record in the day view has a row that can be edited.

*Alternatives:* refusing overlaps would make entering a forgotten lunch break three separate edits. Changing neighbours without showing it would alter recorded time unnoticed.

### D9: One store with transactions instead of a repository per table

`:domain` reads and writes through one interface, `TrackerStore`. It emits snapshots taken from a single state of the database, and runs a block of reads and writes as one transaction.

*Alternatives:* a repository per table, as in NextAlarm, would let a screen see the committed record while the pending selection is still there, or neither of them. It would also need a lock in `:domain` to keep reading, deciding and writing together, as NextAlarm's `AlarmEngine` does.

### D10: No Android cloud backup

`android:allowBackup` is `false`, as in the other Next apps, and the app does not request the network permission. The specs keep the data on the phone.

*Alternative:* Android's backup would protect against losing the phone until the Nextcloud backup exists, but it would copy the data to a Google account.

### D11: One home screen with a stack on top

`Day` is the home screen. Activities will mostly be switched with the later widget, so whoever opens the app usually wants to correct a time, for example after forgetting to switch, and the day view shows every record to do that. Tracking, activities and settings open from it. A class of its own, `Navigation`, holds the stack of screens as plain data, and one pure function changes it, similar to the stack in NextAlarm's `NextAlarmApp`. The map of screens and transitions is in `docs/architecture.adoc`, "Screens and navigation".

*Alternatives:* `Track` as home would save a tap when switching in the app, but add one to every correction. `navigation-compose`, as in NextGallery and NextRss, spreads the allowed transitions over the screens, so they cannot be tested as one map. Main screens that can all reach each other directly, as with a navigation bar, save a tap but give back no obvious target.

## Architecture

The lasting description is in `docs/architecture.adoc`, a new document. The implementation must follow it; a deviation is raised with the user first. All its sections are new:

- "Building blocks": the modules, the classes in `:domain` that others use, and the allowed dependencies.
- "Time": where minutes, time zones and local dates are used.
- "Stored data": rules that the schema does not show, and what enforces them.
- "Selecting and undoing": the state machine of the pending selection, and the rule for every reader. D5 explains the reasoning behind the selections within the undo time.
- "Screens and navigation": the screens, every transition between them, and the dialogs inside the forms.
- "Interfaces between the modules": guarantees of `TrackerStore`, `Clock` and `RecordEditing`.

### Settled after the implementation

Comparing the document with the code showed differences. In each case the owner decided to keep the code and to complete the document:

- `ScreenServices` stands between the screens and the use cases. It hides `TrackerStore`, so the rule that screens change data only through the use cases no longer depends on review, and it finishes what the user decided when the screen is left.
- `RecordEditor` holds the state of the record form, so that what follows from saving, confirming and deleting is tested without a screen. `RecordForm` is also opened with a date, so that a new record starts on the day that is shown.
- `AppScreens` keeps the state of a screen until it is closed, so that the day view keeps its place, but a form never shows earlier input.
- `ScreenServices` and `UndoTimer` observe `TrackerStore`, because both have to notice changes. Snapshots always contain the running records, because most screens show them without needing any others.
- `Clock` emits at once when it is collected, because a screen would otherwise stay empty until the next minute.
- A record or activity can be gone while its form is open, as the specs describe. This is a result, not another state of the navigation.
- The keys for colours and icons (D3) are part of the stored data and must not be renamed.
- Copying the data directly to a new phone is allowed. It does not pass through a cloud (D10), and until there is a backup it is the only way to take the data along.

## Input for the Nextcloud change

Not part of this change, which has no network. It is a requirement of the project owner for the later change that adds the Nextcloud login, and moves to `docs/architecture.adoc` with it.

The login happens in the system browser. While the browser is in front, the app sends nothing; it checks whether the login was successful only when it is back in the foreground.

```mermaid
stateDiagram-v2
    [*] --> EnteringUrl: open login
    EnteringUrl --> [*]: back
    EnteringUrl --> Initiating: submit a valid address
    Initiating --> EnteringUrl: failed, or cancelled
    Initiating --> WaitingForBrowser: login started / open browser
    WaitingForBrowser --> Checking: app is back in the foreground, or check again
    WaitingForBrowser --> WaitingForBrowser: open browser again
    WaitingForBrowser --> EnteringUrl: start over
    WaitingForBrowser --> Expired: back in the foreground after 20 minutes
    Checking --> [*]: granted / store app password
    Checking --> WaitingForBrowser: not granted yet, or check failed
    Checking --> Expired: not granted after 20 minutes
    Expired --> EnteringUrl: start over
```

- Reuse `LoginStateMachine` from NextRss (`de.drehtuer.nextrss.domain.login`), which already works this way.
- Only a return after the browser was opened counts as "back in the foreground". "Check again" is for a login that was not finished yet, and for split screen, where the app may never leave the foreground.
- `WaitingForBrowser` has to survive the end of the process, because Android may end the app while the browser is in front. `Navigation` (D11) already restores the screen; the login adds its own state, including the poll token.
- Nextcloud's documentation of Login Flow v2 suggests polling at once. Checking only on return is still compatible: the token is valid for 20 minutes, and the server answers 404 until access is granted. It returns the app password only once, so if that answer is lost, the user has to start over.

## Risks / Trade-offs

- [The data exists only on the phone until the backup change is done] → Do the Nextcloud backup or at least the CSV export before the app replaces SimpleTimeTracker.
- [Saving a record can shorten or remove others by mistake] → The effects are shown and confirmed first (D8). There is no undo after that.
- [Setting the clock back can make records overlap, or drop a record that would end before it starts] → Accepted. Automatic time corrections are only seconds; the display never shows negative times.
- [Travelling changes how past days are divided, because the current time zone is used] → Accepted. The stored time zone allows changing this later.
- [Changing the schema later needs migrations] → Export the Room schemas from the first version on and test every migration.
