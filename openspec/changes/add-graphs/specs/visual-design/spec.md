# Spec Delta

## ADDED Requirements

### Requirement: Layout of the statistics
From top to bottom, the statistics SHALL have the top bar, the lengths, the period, the graph, the switch with "Show all" at the right, and the list. Lengths and switch SHALL be segmented buttons like "Entries" and "Totals", the lengths over the whole width. The period SHALL look like the day on the day view, at least 56 dp high, with its name in `titleLarge`, the second line in `bodyMedium` and an arrow on each side. A range SHALL have the Material Symbol `expand_more` instead of the arrows.

#### Scenario: Current week
- **WHEN** the current week is shown
- **THEN** the arrow to the next week is there, but disabled

### Requirement: What scrolls in the statistics
Only the list SHALL scroll, so that the graph stays visible, as long as at least 144 dp are left for it. Otherwise everything below the top bar SHALL scroll.

#### Scenario: Twelve activities
- **WHEN** a month with twelve activities is shown at the normal font size and the user scrolls the list
- **THEN** the graph stays where it is

#### Scenario: Large font
- **WHEN** the font size is 200 % and the user scrolls
- **THEN** the graph moves with the list

### Requirement: Scale and labels of the graph
The plot SHALL be 224 dp high, and 260 dp from a font size of 150 % on. The scale SHALL have at most four lines above 0, 1 dp thick, in `outlineVariant`, and the line at 0 in `outline`. Labels SHALL be in `labelMedium` and `onSurfaceVariant`: those of the scale right-aligned, 8 dp from the plot, with "0" at the bottom; those of the steps centred below their step, moved inwards at the edges, and at least 8 dp apart.

#### Scenario: Day of 24 hours
- **WHEN** the highest bar is 24 hours
- **THEN** the lines are at 6, 12, 18 and 24 hours

### Requirement: Bars in the statistics
A bar SHALL take 68 % of the width of its step up to 12 steps and 76 % above that, but at most 32 dp. Its parts SHALL be in the activity colours, separated by a gap of 1 dp. "Untracked" SHALL have a 1 dp edge in `outline`, with dashes of 3 dp and gaps of 2 dp, and no colour. In bars narrower than 12 dp, it SHALL be a line of 1.5 dp in the middle instead, with dashes and gaps of 3 dp, and a solid line at its top.

#### Scenario: Two activities with the same colour
- **WHEN** two activities with the colour `blue` are next to each other in a bar
- **THEN** a gap separates them

### Requirement: Lines in the statistics
A line SHALL be 2 dp wide in the activity colour, straight from step to step; "Untracked" SHALL be in `outline`, with dashes of 5 dp and gaps of 4 dp. Longer totals SHALL be drawn over shorter ones, and "Untracked" below all. Points SHALL have a radius of 4 dp; with more than 12 steps, only incomplete and selected steps SHALL have one, incomplete ones with a radius of 3 dp. If only one step has a time that is counted, it SHALL have a point too, as there is no line.

#### Scenario: Single step
- **WHEN** a range of one day is shown as lines
- **THEN** each activity has one point

### Requirement: Symbols at the end of lines
Each line SHALL end with the symbol of its activity right after the last step that has a point, joined to this point by a line of 1 dp. At the right of the plot there SHALL be a space of 24 dp for them. Symbols SHALL have 20 dp, or 18 dp if there are more than 10 lines, and SHALL be moved apart so that they do not overlap. At most 13 SHALL be shown, for the longest totals.

#### Scenario: Two activities with the same colour
- **WHEN** two activities with the colour `blue` are shown as lines
- **THEN** each line is recognised by the icon at its end

#### Scenario: Current week
- **WHEN** the current week is shown as lines on a Wednesday
- **THEN** the symbols are beside Wednesday, where the lines end

### Requirement: Incomplete and selected steps
An incomplete step SHALL have a ring of 6 dp in `onSurfaceVariant` below its label, and hollow points with a 2 dp edge in the lines. "Not complete" SHALL be below the graph with the same ring, in `labelMedium` and `onSurfaceVariant`. A selected step SHALL be on `surfaceContainerHigh` behind the bars or lines, with a 2 dp edge in `primary` and corners of 4 dp, and its label in `primary`.

#### Scenario: Without colours
- **WHEN** the user cannot tell the colours apart
- **THEN** an incomplete step is recognised by its ring, and the selected one by its edge

### Requirement: List of the statistics
Rows SHALL look like those of the totals and be at least 48 dp high, with an icon button of 48 dp at the right. It SHALL have the Material Symbol `visibility`, and `visibility_off` for a hidden activity. A hidden activity SHALL have its symbol on `surfaceContainerHigh`, icon and text in `onSurfaceVariant` and its bar in `outline`. The bars SHALL be relative to the longest time in the list; with 0 minutes there is no bar.

#### Scenario: Without colours
- **WHEN** the user cannot tell the colours apart
- **THEN** a hidden activity is recognised by the crossed-out eye

### Requirement: Heading of the list
Above the list, "Whole week" or the selected step SHALL be in `titleMedium`, at least 48 dp high. A selected step SHALL be in the middle, with an arrow on each side and the Material Symbol `close` at the right.

#### Scenario: First step
- **WHEN** the first day of a month is selected
- **THEN** the arrow to the day before is there, but disabled

### Requirement: Dialog for a range
"Choose a range" SHALL look like the date picker of the day view, with two fields above the calendar. They SHALL be at least 56 dp high with `small` corners; the active one has a 2 dp edge in `primary`, the other one 1 dp in `outline`. Days that cannot be chosen SHALL be disabled in the calendar. Content that does not fit SHALL scroll while the buttons stay visible.

#### Scenario: Choose the last day
- **WHEN** today is 17 March 2027, the first day is 9 March and "Last day" is active
- **THEN** only the days from 9 to 17 March can be chosen in March

### Requirement: Graph without content
If everything is hidden, "Everything is hidden" SHALL be centred in the place of the graph, in `bodyLarge` and `onSurfaceVariant`, with the height of the graph. The empty states of the statistics SHALL look like an empty screen, with the Material Symbol `calendar_today` before the first record and `bar_chart` when nothing was tracked.

#### Scenario: Hide the last activity
- **WHEN** the user hides the last shown activity
- **THEN** the list stays where it is

### Requirement: No animation of the graph
The graph SHALL change at once when the period, the switch or what is hidden changes.

#### Scenario: Switch to lines
- **WHEN** the user switches from bars to lines
- **THEN** the lines are shown without a transition

## MODIFIED Requirements

### Requirement: Use of activity colours
Activity colours SHALL only be used for the symbol of an activity, its bar in the totals, its part of the graph in the statistics and the choices in the activity form, never for text. The icon on a colour SHALL be `#FFFFFF` in light and `#1B1B1B` in dark. The name SHALL be shown next to the symbol, because some colours look similar with a colour vision deficiency.

#### Scenario: Entry of an activity
- **WHEN** an entry of "Sleep" is shown
- **THEN** its symbol has the colour of "Sleep", and its name has `onSurface`

#### Scenario: Graph
- **WHEN** "Sleep" is shown in the graph of the statistics
- **THEN** its part of each bar, or its line, has the colour of "Sleep"

### Requirement: Activity symbol
An activity SHALL be shown as a circle in its colour with its icon at 60 % of the size: 40 dp in lists, 32 dp in totals, fields and effects, 56 dp in the activity form, and 18 or 20 dp at the end of a line in the statistics. "Untracked" SHALL have a transparent circle with a dashed 2 dp edge in `outline` and an icon in `onSurfaceVariant`.

#### Scenario: Untracked time
- **WHEN** untracked time is shown next to activities
- **THEN** its symbol has a dashed edge and none of the activity colours

### Requirement: Entries and totals switch
"Entries" and "Totals" SHALL be segmented buttons 48 dp high, the selected one in `primaryContainer` with a check mark. "Add" SHALL be a text button at the right of the same row, and left of it the statistics an icon button of 48 dp with the Material Symbol `bar_chart`.

#### Scenario: Totals selected
- **WHEN** the totals are shown
- **THEN** "Totals" has a check mark and "Entries" has none

### Requirement: Touch targets
Every touch target SHALL be at least 48 dp high and wide. The only exception is a step in the graph of the statistics: it SHALL have the whole height of the graph and may be narrower, because the arrows above the list reach every step too.

#### Scenario: Icon in the activity form
- **WHEN** the icons are shown in the activity form
- **THEN** each of them can be touched on an area of at least 48 × 48 dp

#### Scenario: Month in the statistics
- **WHEN** a day of a month is selected in the graph, where a day is about 10 dp wide
- **THEN** the arrows to the day before and after it are at least 48 × 48 dp

### Requirement: Large fonts
Every screen SHALL work at a font size of 200 %: content that does not fit scrolls, and no text is cut off except long names. When texts do not fit side by side, durations SHALL move below the times, dates and times one below the other, and buttons at the bottom SHALL use the full width. In the statistics, the lengths then are in two rows, "Show all" is below the switch, and symbols in the graph keep their size. The time buttons then show "−15", "−5", "+5" and "+15" without "min".

#### Scenario: Largest font
- **WHEN** the font size of the system is 200 %
- **THEN** name, times and duration of every entry can be read completely
