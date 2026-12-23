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
- The look and wording of the screens. They are settled with Claude Design (task group 6).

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

```mermaid
stateDiagram-v2
    [*] --> Settled
    Settled --> Pending: select (undo time on)
    Settled --> Settled: select (undo off), commit at once
    Pending --> Settled: undo, delete the pending row
    Pending --> Settled: undo time over, commit
    Pending --> Pending: select another activity
    Pending --> Settled: selection that returns to the state before
```

- **Display:** a pure function applies the pending selection to the records. Every reader (track screen, day view, later the widget) uses it, so all show the selection at once.
- **Undo** deletes the pending row. The records were never touched, so there is nothing to restore.
- **Commit** changes the records in one transaction, with the time of the selection. It runs when the timer ends and before every other write. If the app was ended in between, the next start commits. Because the selection's own time is stored, a late commit gives the same result.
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

## Risks / Trade-offs

- [The data exists only on the phone until the backup change is done] → Do the Nextcloud backup or at least the CSV export before the app replaces SimpleTimeTracker.
- [Saving a record can shorten or remove others by mistake] → The effects are shown and confirmed first (D8). There is no undo after that.
- [Setting the clock back can make records overlap, or drop a record that would end before it starts] → Accepted. Automatic time corrections are only seconds; the display never shows negative times.
- [Travelling changes how past days are divided, because the current time zone is used] → Accepted. The stored time zone allows changing this later.
- [Changing the schema later needs migrations] → Export the Room schemas from the first version on and test every migration.

## Open Questions

- Which colours and icons are in the fixed sets? Claude Design decides this; the data model only stores their keys.
