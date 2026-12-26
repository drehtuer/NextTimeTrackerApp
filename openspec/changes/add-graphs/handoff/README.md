# Design handoff: statistics

The visual design for the change `add-graphs`. It answers [the design handover](../design-handover.md).

- **Mock-ups:** the [NextTimeTracker statistics](https://claude.ai/artifact/8EwqXmViGcq5AbRXkVkboE) canvas shows every state in light and dark. Each frame is named after the ID of its state; a letter marks variants, and `-200` a font size of 200 %.
- **Design system:** [Cloudsync](https://claude.ai/artifact/X3aFsDXLL1qTFopup2nsA4) and the existing [NextTimeTracker design](https://claude.ai/artifact/2VRUTbD1NCeieTyVDLwC4W). There are no new colours, text styles or shapes.
- **Files:** [`res/`](res/) can be copied into `app/src/main/res/`.

The canvas is private to its owner until it is shared. Where it and this document disagree, this document wins. The times in the mock-ups are examples.

## Answers to the questions of the handover

| No. | Question | Decision | Reason |
| --- | --- | --- | --- |
| 1 | Where the statistics are opened | With an icon button left of "Add", in both "Entries" and "Totals". | The top bar is full, and this row has room for 48 dp. It is next to "Totals", which answers the same question for one day. |
| 2 | Name of the screen | "Statistics" | Plain, and also right for the list, which is not a graph. |
| 3 | Same or similar colours | In bars, a gap of 1 dp separates the parts, and their order is that of the list. In lines, each ends in the symbol of its activity. In both, tapping a row shows only that activity. | Order, icon and showing one alone work without any colour. With twelve lines the graph is crowded; showing one alone is the way to read it. |
| 4 | "Untracked" | In bars, an empty part with a dashed edge; if bars are narrower than 12 dp, a dashed line in the middle with a solid line at its top. In lines, a dashed line. All in `outline`. | It looks like "Untracked" elsewhere. Dashed edges of 31 narrow bars would be noise. |
| 5 | Selecting a narrow step | The graph is one touch target: a tap selects the step nearest to the finger. Above the list, arrows of 48 dp then go to the previous and next step. This needs an [exception](#touch-targets). | A tap comes close, and the arrows correct it. |
| 6 | Incomplete steps | A ring below the label of the step, and "Not complete" with the same ring below the graph. In lines, the points of that step are also hollow. | It needs no pattern on the colours, and is explained where it is seen. |
| 7 | Hide, only one, all | The eye at the end of a row hides and shows it. A tap on the row shows only this activity, and on the only one shown, all. "Show all" is beside the switch while something is hidden. | The most useful action has the largest target. The way back is in sight. |
| 8 | Height of the graph | 224 dp for the plot, 260 dp from a font size of 150 % on. It stays while the list scrolls, as long as 144 dp (three rows) are left for the list. Otherwise everything below the top bar scrolls. | The effect of hiding is seen at once. With large fonts there is no room for both. |
| 9 | Labels of the axis | See [Labels of the axis](#labels-of-the-axis). | |
| 10 | Names of periods | See [Names of periods](#names-of-periods). | |
| 11 | Length and range | Four segments: "Week", "Month", "Year" and "Range". "Range" opens a dialog with the first and the last day. | All lengths are visible and one tap away. |

Large durations: hours have a comma from 1,000 on, as in "2,190 h" or "2,825 h 6 min". They are never written as days, so that they can be compared.

## Layout

From top to bottom, with 16 dp at the sides:

| Part | Size | Content |
| --- | --- | --- |
| Top bar | at least 64 dp high | Back, "Statistics" |
| Length | 48 dp high, whole width | Segmented buttons, the selected one with a check mark |
| Period | at least 56 dp high | Previous, name in `titleLarge` with a second line in `bodyMedium`, next. Looks like the day bar. An arrow that leads nowhere is disabled. |
| Graph | plot of 224 dp, and the labels | See below |
| Switch | 48 dp high, 4 dp above and below | "Bars" and "Lines" at the left, "Show all" at the right while something is hidden |
| Heading of the list | at least 48 dp high | "Whole week", or the selected step |
| List | rows of at least 48 dp | One row for each activity, "Untracked" last |

For a range, the period has no arrows. Its name is a button with `ic_expand` that opens the dialog again. Tapping "Range" once more does the same.

Below the list is the space of the navigation bar. The undo bar takes its space from the list (STATS-17).

### Graph

| Part | Value |
| --- | --- |
| Lines of the scale | 1 dp, `outlineVariant`; the one at 0 in `outline` |
| Labels | `labelMedium`, `onSurfaceVariant`; those of the scale are right-aligned, with 8 dp to the plot. The lowest is "0". |
| Width of a bar | 68 % of its step up to 12 steps, 76 % above that, at most 32 dp |
| Gap between the parts of a bar | 1 dp, taken from the top of each part that is at least 3 dp high |
| "Untracked" in a bar | edge of 1 dp, dashes of 3 dp with gaps of 2 dp; in narrow bars a line of 1.5 dp with dashes and gaps of 3 dp |
| Line | 2 dp, straight from point to point. "Untracked" has dashes of 5 dp with gaps of 4 dp. |
| Point | circle with a radius of 4 dp, with an edge of 1 dp in `surface`. Up to 12 steps at every step, above that only at incomplete and selected steps. |
| Hollow point | `surface` inside, edge of 2 dp in the colour of the line, radius of 4 dp, or 3 dp above 12 steps |
| Symbol at the end of a line | 20 dp, or 18 dp for more than 10 lines, joined to the last point by a line of 1 dp. Symbols are moved apart vertically so that they do not overlap. At most 13 are shown, for the longest totals. |
| Space for the symbols | 24 dp at the right of the plot, only for lines |
| Ring of an incomplete step | 6 dp across, edge of 1.5 dp in `onSurfaceVariant` |
| Selected step | behind the bars and lines, the step in `surfaceContainerHigh` with an edge of 2 dp in `primary` and corners of 4 dp; its label, if it has one, is in `primary` |

Lines of "Untracked" are drawn first, then the activities from the shortest total to the longest. A single step (STATS-14) is a bar of 32 dp in the middle, or one point for each activity.

If everything is hidden (STATS-9), "Everything is hidden" stands in the place of the graph, in `bodyLarge` and `onSurfaceVariant`. It has the height of the graph, so nothing moves.

### Row of the list

As the row of the totals: symbol of 32 dp, name, duration, and a bar of 6 dp relative to the longest one in the list. At its end is a button of 48 dp with `ic_visible`.

A hidden row has `ic_hidden` (a crossed-out eye), its symbol on `surfaceContainerHigh` with the icon in `onSurfaceVariant`, its text in `onSurfaceVariant` and its bar in `outline`. "Untracked" keeps its look, and only the eye changes.

An activity with 0 minutes in the selected step has an empty track.

### Heading of the list

- **Whole period:** "Whole week", "Whole month", "Whole year" or "Whole range" at the left.
- **Selected step:** previous step, its date in the middle, next step, and `ic_close`, which returns to the whole period. The arrows are disabled at the first step and at the last one that is not in the future.

### Dialog for a range

The dialog has the look of the date picker of the day view, with the title "Choose a range". Below the title are two fields, "First day" and "Last day", each at least 56 dp high, with corners of 8 dp. The active one has an edge of 2 dp in `primary`, the other one of 1 dp in `outline`. Below them is Material's `DatePicker` for the active field.

- It opens with "First day" active. The fields have the first day of the period that was shown, and its last day or today, whichever is earlier.
- After a first day is chosen, "Last day" becomes active. If it is now before the first day, it is empty and "Show range" is disabled.
- Days in the future are disabled, and for the last day also those before the first day.
- "Cancel" leaves everything as it was, also the length.

### Labels of the axis

The first step always has a label. After it, every n-th step has one, with the smallest n of the table at which neighbouring labels are at least 8 dp apart. A label is centred below its step. At the edges it is moved inwards.

| Steps | Text | n |
| --- | --- | --- |
| Days of a week | "Mon"; if not all seven fit, "M" | 1 |
| Days of a month | "1", "8", "15" | 1, 7, 14 |
| Days of a range | "14 Jan" | 1, 2, 7, 14 |
| Weeks | first day in the range, "10 Feb" | 1, 2, 4, 8, 16 |
| Months of a year | "Jan" | 1, 3, 6 |
| Months of a range | "Jan 26" | 1, 3, 6, 12, 24 |
| Years | "2026" | 1, 2, 5, 10 |

So a week has 7 labels, a year 12, a month 5 (3 at 200 %), and 37 months about 6. If even the largest n does not fit, only the first step has a label.

### Names of periods

The year is left out if it is the current one, as elsewhere in the app. Months are written in full if there is only one in the name, and with three letters if there are two.

| Period | Name | Second line |
| --- | --- | --- |
| Current, previous week | "1 – 7 March", "22 – 28 February" | "This week", "Last week" |
| Week over the turn of a month | "29 Mar – 4 Apr" | "Week 13" |
| Week over the turn of a year | "28 Dec 2026 – 3 Jan 2027" | "Week 53" |
| Week of another year | "5 – 11 January 2026" | "Week 2" |
| Month | "March", "December 2026" | "This month", "Last month", otherwise "31 days" |
| Year | "2027" | "This year", "Last year", otherwise "365 days" |
| Range | "10 Feb – 3 Jun 2026", "9 – 14 March" | "114 days" |
| Range over the turn of a year | "20 Dec 2026 – 10 Jan 2027" | "22 days" |
| Range of one day | "Thu, 14 January" | "1 day" |

Weeks are numbered as in ISO 8601. If only one year is named, it is at the end.

The heading of a selected step uses the same names: "Sat, 16 January" for a day, "10 – 15 February 2026" for a week, "March 2026" for a month and "2026" for a year. An incomplete step names only the days that are in the range.

## Large fonts

From a font size of 150 % on:

- The lengths are in two rows, "Week" and "Month" above "Year" and "Range", with 8 dp between them.
- "Show all" is below the switch.
- In the list, the duration is below the name.
- On the day view, the button is in the row of icons, between "Settings" and "Add" (DAY-16 at 200 %).

Symbols in the graph keep their size.

## Touch targets

Every control is at least 48 dp in both directions, with one exception: **a step in the graph** is as wide as the graph allows, which is 9 to 11 dp in a month. The whole height of the plot belongs to it, and the nearest step is selected. Everything it does can also be done with the arrows above the list, which have 48 dp.

## Animation

None. When the period, the switch or the hidden activities change, the graph is drawn anew at once.

## Icons

Material Symbols Rounded, weight 400, unfilled, 24 dp, white, under the Apache License 2.0.

| Drawable | Material Symbol | Used for |
| --- | --- | --- |
| `ic_statistics` | `bar_chart` | opening the statistics, "Nothing tracked yet" |
| `ic_visible` | `visibility` | a shown activity |
| `ic_hidden` | `visibility_off` | a hidden activity |
| `ic_close` | `close` | return to the whole period |

Already in the app: `ic_arrow_back`, `ic_chevron_left`, `ic_chevron_right`, `ic_expand`, `ic_check`, `ic_calendar`, `ic_untracked`, `ic_undo`.

## Wording

| Text | Where |
| --- | --- |
| "Statistics" | Title |
| "Week", "Month", "Year", "Range" | Lengths |
| "Bars", "Lines" | Switch |
| "Show all" | Shows everything that is hidden |
| "Not complete" | Below the graph, if a step is incomplete |
| "Everything is hidden" | In place of the graph |
| "Whole week", "Whole month", "Whole year", "Whole range" | Heading of the list |
| "Choose a range" | Title of the dialog |
| "First day", "Last day" | Fields of the dialog |
| "Cancel", "Show range" | Buttons of the dialog |
| "Before your first record" / "You started tracking on Mon, 1 March." | Period before the first record |
| "Nothing tracked yet" / "Once you track something, you see here how your time changes." | No record at all |

Before the first record (STATS-15), length and period stay, so that another one can be chosen. If nothing was tracked yet (STATS-16), only the top bar and the text are shown.

## Spoken labels

| Element | Spoken label |
| --- | --- |
| Button on the day view | "Statistics" |
| Back | "Back" |
| Lengths, switch | their text, and whether they are selected |
| Arrows of the period | "Previous week", "Next week"; also with "month" and "year" |
| Name of a period | a heading: "1 – 7 March, This week" |
| Name of a range | "10 Feb – 3 Jun 2026, 114 days. Choose a range" |
| Step of the graph | its name, "not complete" if it is, and each shown activity: "Wed, 3 March, not complete. Sleep 7 h 15 min, Work 4 h 2 min, Sport 0 min, Untracked 1 h". It is selectable, and says whether it is selected. |
| Step while everything is hidden | "Tue, 2 March. Everything is hidden", as in the graph |
| Scale, labels, symbols and rings in the graph | not read, because the steps say the same |
| Row of the list | "Sleep, 22 h, shown", or "Sleep, 22 h, hidden" |
| Tap on a row | "Show only this", or "Show all" if it is the only one shown |
| Eye | "Hide Sleep", "Show Sleep" |
| Arrows of a selected step | "Previous day", "Next day"; also with "week", "month" and "year" |
| Close | "Show the whole week"; also with "month", "year" and "range" |

Steps in the future are not read.

## Additions to the specs

The behaviour in the handover is kept. The design adds these controls, which the specs do not have yet:

1. Arrows that go to the previous and next step while one is selected.
2. A button that returns from a step to the whole period, besides selecting the step again.
3. A tap on the only shown activity shows all again, besides "Show all".

## Checked

- Every ID has a design in light and dark. STATS-2, STATS-5, STATS-10 and DAY-16 also have one at 200 %; for STATS-10 it is the bars. STATS-11 shows the lengths and the names of periods one below the other, without the graph.
- Every question has an answer.
- Text has a contrast of at least 5:1; disabled controls are exempt. Activity colours have at least 4.3:1 on `surface` and 3.6:1 on a selected step; the lowest is `gold` in light. `outline` has at least 3.5:1 on both.
- The mock-ups were rendered and looked at. They were not tried on the phone.
