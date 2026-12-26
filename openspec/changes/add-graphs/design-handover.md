# Design handover: statistics

The handover to Claude Design for one new screen of NextTimeTracker. It contains everything that is needed; no other file of the repository has to be read. The result goes into `openspec/changes/add-graphs/handoff/`. Its wording and values are then moved to the specs, which are what counts from then on.

## Where the project stands

- **Built:** tracking, correcting records, the day view, activities, settings, import and export. All of it follows the [NextTimeTracker design](https://claude.ai/artifact/2VRUTbD1NCeieTyVDLwC4W) on the design system [Cloudsync](https://claude.ai/artifact/X3aFsDXLL1qTFopup2nsA4). The new screen has to look as if it had always been part of it.
- **Fixed:** what the screen does, as described below. If the design needs a change there, please propose it as a question instead of drawing it, because it changes the specs.
- **Open, for the design to decide:** layout, wording, gestures and controls, and everything in [Questions](#questions-for-the-design).

## The app and the new screen

A time tracker for one person on one phone, the Google Pixel 10a (6.3 inches, 1080 × 2424, portrait only). The user selects what they are doing, such as "Work", "Lunch" or "Sleep". Time without an activity is "Untracked", and is shown and counted too.

The day view shows one day. The new screen answers what it cannot, in this order:

1. How does the time for an activity change over weeks and months? Does work grow, does sport get lost?
2. How much time did each activity take in this week, month or year?
3. What was different on that one day, or in that one month?

It only shows; nothing can be changed there. It will be opened now and then, not many times a day.

## What is given

- **Platform:** Android 17, Jetpack Compose, Material 3. English only, times with 24 hours.
- **Light and dark**, following the system, with the fixed palette below. No dynamic colour.
- **Accessibility:** text has a contrast of at least 4.5:1, icons, edges and parts of the graph 3:1. Touch targets are at least 48 dp. The screen works at a font size of 200 %. Colour is never the only sign. Every control that is only an icon needs a spoken label.
- **Drawn by the app itself**, without a chart library. Anything that can be drawn with rectangles, lines, circles, patterns and text is possible.
- **Animation** only where it explains something.

## What the screen does

**Period.** It shows one period at a time: a week (Monday to Sunday), a month, a year, or a range from one date to another. It opens with the current week. Arrows or something similar go to the previous and next period; a range has none. Nothing in the future can be chosen.

**Graph.** Stacked bars or lines, with a switch between them; it opens with bars. The period is divided into steps:

| Period | Steps | Number |
| --- | --- | --- |
| Week | days | 7 |
| Month | days | 28 to 31 |
| Year | months | 12 |
| Range up to 31 days | days | 1 to 31 |
| Range up to 182 days | weeks | 5 to 27 |
| Range up to 3 years | months | 6 to 37 |
| Longer range | years | 4 or more |

- *Bars:* one for each step, divided into the activities. The order is the same in each bar: the longest total of the period at the bottom, "Untracked" at the top. If activities overlapped, a bar can be higher than the day was long.
- *Lines:* one for each activity, with a point for each step, also at 0. No points in the future.
- The scale begins at 0 and has labels with durations. It adapts to what is shown.
- A step that is not over yet, or only partly in the range, is marked as incomplete, so that it does not look like a decline.

**List.** The total of each activity in the period, longest first, "Untracked" last. It is also the legend: from here each entry can be hidden from the graph and shown again. A hidden one stays in the list with its time. A single action shows only one activity, and another one shows all again.

**Selecting a step.** The list then shows the date of the step and its times, in the same order as before. Selecting it again returns to the whole period.

**Around it.** The screen is opened from the day view and goes back to it. The undo bar can appear at the bottom, as on every screen, and takes its space from the content.

## States

Each needs a design in light and dark. The IDs are for reference in the handoff.

| ID | State | What it shows |
| --- | --- | --- |
| STATS-1 | Current week, bars | A Wednesday: three steps with data, the third incomplete, four in the future. Sleep, Work, Lunch, Sport, Reading and "Untracked". |
| STATS-2 | Past month, bars | 31 steps, with the same activities. |
| STATS-3 | Past year, bars | 12 steps, with bars of up to 744 hours. |
| STATS-4 | Week, lines | As STATS-1. |
| STATS-5 | Month, lines | As STATS-2. Lines cross each other, and Sport is often at 0. |
| STATS-6 | Twelve activities | A month in bars and in lines. Two of the activities have the same colour. |
| STATS-7 | Some hidden | Sleep and "Untracked" are hidden, and the scale has adapted. |
| STATS-8 | Only one activity | Sport over a year, in bars and in lines. Shows how to get all of them back. |
| STATS-9 | All hidden | The graph says so. |
| STATS-10 | Step selected | One day of a month, in bars and in lines. One activity has 0 minutes on that day. |
| STATS-11 | Choosing the length | Week, month, year and range. |
| STATS-12 | Choosing a range | First and last day, with days in the future disabled. |
| STATS-13 | Range | 10 February to 3 June 2026, in weeks. The first and the last step are incomplete. |
| STATS-14 | Range of one day | A single step, in bars and in lines. |
| STATS-15 | Before the first record | No graph, with the date of the first record. The next period can be reached. |
| STATS-16 | Nothing tracked yet | There is no record at all. |
| STATS-17 | Undo is offered | STATS-1 with the undo bar. |
| DAY-16 | Way to the statistics | The day view with whatever opens the statistics, on today and in the totals. |

Also at a font size of 200 %: STATS-2, STATS-5, STATS-10 and DAY-16.

## Questions for the design

The handoff should answer each of these, with a short reason:

1. Where on the day view are the statistics opened? Its top bar already has previous day, date, next day, "Activities" and "Settings", and hardly any space left. Below it are the switch between "Entries" and "Totals", and "Add".
2. What is the screen called?
3. How are two activities told apart that have the same colour, or colours that look similar with a colour vision deficiency? In the bars they can touch each other, in the lines they cross.
4. How is "Untracked" drawn in bars and in lines? Elsewhere it has a dashed edge and no colour.
5. How is a step selected in a month? A step is only about 10 dp wide, but a touch target needs 48 dp. If this needs an exception, please say so.
6. How is an incomplete step marked, in bars and in lines?
7. How are hiding, showing only one, and showing all offered? Which of them is a tap on the row in the list?
8. How much height does the graph get, and does it stay visible while the list scrolls?
9. Which steps have a label on the axis with 7, 12, 31 and 37 steps, and at a font size of 200 %?
10. How is a period named: a week, also over the turn of a year, a month, a year and a range?
11. How is the length chosen, and how is a range entered?

## Values of the app

### Colours

| Role | Light | Dark | Used for |
| --- | --- | --- | --- |
| `primary` | `#00639B` | `#99CBFF` | text buttons, running |
| `onPrimary` | `#FFFFFF` | `#003354` | |
| `primaryContainer` | `#CFE5FF` | `#004A76` | selected segment |
| `onPrimaryContainer` | `#001D33` | `#CFE5FF` | |
| `background`, `surface` | `#F8F8F8` | `#121212` | screens |
| `onSurface` | `#1B1B1B` | `#E6E6E6` | text |
| `surfaceContainer` | `#EDEDED` | `#1E1E1E` | entries, bar at the bottom |
| `surfaceContainerHigh` | `#E4E4E4` | `#2A2A2A` | dialogs, track of a bar |
| `onSurfaceVariant` | `#474747` | `#C6C6C6` | secondary text |
| `outline` | `#767676` | `#929292` | edges of controls, "Untracked" |
| `outlineVariant` | `#C6C6C6` | `#474747` | decorative lines |
| `inverseSurface` | `#303030` | `#E6E6E6` | undo bar |
| `inverseOnSurface` | `#F1F1F1` | `#303030` | |
| `inversePrimary` | `#99CBFF` | `#00639B` | |

### Activity colours

Used only for symbols, bars and now the graph, never for text. The icon on them is `#FFFFFF` in light and `#1B1B1B` in dark.

| Key | Light | Dark | Key | Light | Dark |
| --- | --- | --- | --- | --- | --- |
| `blue` | `#1276C7` | `#5595EE` | `orange` | `#9C4300` | `#D87D2C` |
| `cyan` | `#02546D` | `#48A6C7` | `brown` | `#6E4A3A` | `#BA8A5E` |
| `teal` | `#00655E` | `#74E3C8` | `pink` | `#B8437F` | `#E3729C` |
| `green` | `#2A8449` | `#97EAA1` | `plum` | `#9B5CA0` | `#EEBAFB` |
| `olive` | `#3E450D` | `#A1AC4B` | `violet` | `#5C4295` | `#B6ACFE` |
| `gold` | `#8D7118` | `#E2BF49` | `slate` | `#31383F` | `#9FBACB` |

### Type, shapes and spacing

System font. Times and durations have tabular figures.

| Style | Size / line height in sp | Weight | Used for |
| --- | --- | --- | --- |
| `headlineSmall` | 24 / 32 | 400 | dialogs, empty screens |
| `titleLarge` | 18 / 24 | 500 | top bar |
| `titleMedium` | 16 / 24 | 500 | names and durations in lists |
| `bodyLarge` | 16 / 24 | 400 | fields, settings, names in the totals |
| `bodyMedium` | 14 / 20 | 400 | times, explanations |
| `labelLarge` | 14 / 20 | 500 | buttons |
| `labelMedium` | 12 / 16 | 500 | small labels |

Corners: 8 dp for fields and the undo bar, 12 dp for entries, 28 dp for dialogs, round for buttons. Spacing is on a grid of 4 dp, with 16 dp at the sides.

### Components to reuse

- **Top bar:** at least 64 dp high, with back, the title, and at most one text button at the right.
- **Day bar:** previous day, the day with its date below, next day. Selecting the day opens a date picker.
- **Segmented buttons:** 48 dp high, the selected one in `primaryContainer` with a check mark.
- **Row of the totals:** symbol of 32 dp, name, duration at the right, and below them a bar 6 dp high on `surfaceContainerHigh`, relative to the longest total. The bar of "Untracked" has a dashed edge and no colour.
- **Activity symbol:** a circle in the activity colour with the icon at 60 % of its size. "Untracked" has a dashed edge and no colour.
- **Empty screen:** centred, a symbol in a circle of 72 dp, a title, a text, and a button if there is something to do.
- **Date picker:** Material's, with "Today", "Cancel" and "Show day".
- **At 200 %:** what does not fit side by side moves below each other, and the screen scrolls.

## Wording so far

All other texts are for the design to write: short and plain, in sentence case.

| Text | Where |
| --- | --- |
| "Untracked" | Time without an activity |
| "Totals", "Entries" | The two views of a day |
| "3 h", "45 min", "1 h 15 min", "0 min" | Durations. There are no days: a year can have "2190 h"; please decide how such numbers are written. |
| "Mon, 1 March", "Thu, 1 January 2026" | Dates, with the year if it is not the current one |
| "Nothing tracked yet" | Title when there is no record |
| "Before your first record", "You started tracking on Mon, 1 March." | Title and text for a time before the first record |

## What the handoff contains

- A `README.md` with the answers to the questions, components with their sizes, new tokens if there are any, all wording, and the spoken labels, also of a step in the graph and of a hidden activity.
- Mock-ups of every state above, with the IDs as captions.
- New icons as Android vector drawables, white, 24 dp, from Material Symbols Rounded (Apache 2.0), weight 400, unfilled.

**Before it is handed back, please check:**

- Every ID has a design in light and dark, or a note why it needs none.
- Every question has an answer.
- Text has a contrast of at least 4.5:1; every activity colour has 3:1 on what is behind the graph.
- Everything that can be touched is at least 48 dp, or the exception is explained.
- Nothing can be told apart only by its colour.
