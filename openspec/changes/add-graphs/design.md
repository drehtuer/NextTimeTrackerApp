# Design

## Context

See `proposal.md` for the motivation. What shapes the approach:

- `DayCalculator` already derives entries, untracked time and totals of a day, and handles clock changes, overlaps and the pending selection. It is limited to one date.
- `TrackerStore.observe` gives the records of any range, so a year needs no new query.
- `Navigation` holds the date of `Day` in the stack. "Today" is stored as such, so that it follows midnight.
- The look is open until Claude Design has answered `design-handover.md`. Everything here holds whatever the look is.

## Goals / Non-Goals

**Goals:**

- The statistics and the day view can never disagree about a day.
- All numbers and decisions are pure functions; the graph only draws a finished model.

**Non-Goals:**

- Storing or caching totals.
- A general chart component. The graph draws exactly what the spec asks for.

## Decisions

### D1: One calculation for days and steps

The body of `DayCalculator.day` moves to a function that takes any `MinuteRange`. The day view calls it with a day, the statistics once for each step. Totals come from the existing `totals()`.

*Alternatives:* adding up days would give the same numbers, but walks through all records 365 times for a year. A second calculation in SQL would be faster, but would have to repeat the rules for overlaps, untracked time and clock changes, and could disagree.

The totals of the period are the sum of its steps. Records of one activity that overlap after the clock was set back are counted once within a step, and steps do not overlap, so nothing is counted twice.

### D2: The period is a value in `:domain`

```mermaid
flowchart LR
    Choice["PeriodChoice<br/>week, month, year: date or current<br/>range: first and last day"] -->|today| Period["Period<br/>first and last day"]
    Period -->|zone| Steps["steps: date ranges<br/>and MinuteRanges"]
    Steps --> Calc["DayCalculator<br/>for each step"]
    Snapshot --> Calc
    Calc --> Stats["Statistics<br/>times per step, totals"]
    Stats --> Model["StatisticsModel in :app<br/>texts, hidden, selected"]
    Model --> Graph["graph and list"]
```

`PeriodChoice` is what the user chose. The current week, month or year has no date, like today in `Screen.Day`, and therefore follows midnight. Resolving it, moving on, going back and changing the length are pure functions of the choice and today.

### D3: The period is in the navigation stack, the view is not

`Screen.Statistics` holds the `PeriodChoice`, changed by an event `ChoosePeriod`, as `ChooseDate` does for `Day`. It is written to the saved stack. Bars or lines, the hidden activities and the selected step are saved state of the screen: no other screen needs them, and they end with it, as the spec asks.

Hidden activities are kept by ID, so renaming one does not show it again. "Untracked" has no ID and is a value of its own.

```mermaid
stateDiagram-v2
    Day --> Statistics: open statistics
    Statistics --> Statistics: choose another period
    Statistics --> Day: back
```

*Alternative:* storing what is hidden in the settings, so that it is still hidden the next time. That needs a new table and a migration, and a graph that silently leaves something out weeks later is misleading.

### D4: Drawn with Compose, without a chart library

The graph is drawn on a Compose `Canvas` from a model with finished heights between 0 and 1. The scale is a pure function. Each step is a semantics node of its own, above the canvas, for touch and for the screen reader.

*Alternative:* Vico, the usual library for Compose, is under Apache 2.0. It would bring its own model, theme and accessibility, which would have to be adapted to the spec, and a further dependency to verify, for two simple kinds of graph.

### D5: Scale with round numbers

The scale ends at the first multiple of a round interval that reaches the highest shown value. Intervals are 1, 5, 10, 15 and 30 minutes, then 1, 2, 3, 6, 12 and 24 hours, then 1, 2 or 5 times a power of ten in days. The interval is the smallest that needs at most four lines above 0. If all shown values are 0, the scale ends at 1 minute.

### D6: Calculating off the main thread

The current period is calculated anew every minute and after every change. A long range walks through all records once for each step, with at most 37 steps up to 3 years, and one for each year beyond. This runs on a background dispatcher, and the result comes together with the period it belongs to, so a new period is never shown with old numbers.

## Risks / Trade-offs

- [Up to 12 colours, and two activities can have the same one] → The handover asks for a way to tell them apart that does not depend on colour; selecting a step and showing a single activity help in any case.
- [31 steps in the width of a phone are about 10 dp each, less than a touch target of 48 dp] → The handover asks for a way to select a step that keeps to the 48 dp, such as dragging over the graph or arrows. The answer may need an exception in the spec, which is then stated there.
- [Many years of records] → D6, and a check on the phone with imported data.
- [The design changes the behaviour] → The specs are updated from the handoff before anything visible is built; the groups for `:domain` and navigation do not depend on it.
- [Incomplete steps look like a decline] → They are marked, see the spec.
