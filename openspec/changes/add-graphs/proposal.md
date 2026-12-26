# Proposal

## Why

The day view shows where one day went, but not how time changes over weeks and months, for example whether work grows or sport gets lost. With years of records imported from SimpleTimeTracker, the data for this is there and the app does not show it.

## What Changes

- A new screen, opened from the day view, shows the tracked time of a week, a month, a year or any range of dates.
- A graph shows how the time of each activity changes within the period. The user switches between stacked bars and lines.
- Below it, the total of each activity for the period. Selecting a bar or a point shows the times of that day, week, month or year instead.
- Each activity can be hidden from the graph and shown again. "Untracked" is treated the same way.
- The user moves to the previous and next period, as on the day view.

The look and the wording come from the design in `handoff/`, which answers `design-handover.md`. Both are in the specs of this change.

Not in this change: targets and badges, subtracting holidays and vacations, averages, comparing two periods in one graph, exporting a graph, and a widget.

## Capabilities

### New Capabilities

- `statistics`: the time of each activity over a week, month, year or range of dates, as a graph and as totals.

### Modified Capabilities

- `visual-design`: activity colours are also used in the graph. The components of the new screen are added, with an exception from the size of touch targets for the steps of the graph.
- `day-view`: a way to the statistics.

## Impact

- `:domain`: totals for any stretch of time, dividing a period into bars, and moving between periods. `DayCalculator` is generalised for this.
- `:app`: a new screen with its transitions and saved state, and a way to it from the day view.
- `:data`: no change. The database schema stays the same, and nothing new is stored.
- `docs/architecture.adoc` and `README.adoc`.
- No new dependency and no new permission.
