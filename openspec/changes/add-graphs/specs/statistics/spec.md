# Spec Delta

## Purpose

How the time spent on each activity changes over weeks, months and years, and how much it was in total. It shows records and changes none of them.

## ADDED Requirements

### Requirement: Choose the length of the period
The statistics SHALL show one period at a time: a week from Monday to Sunday, a calendar month, a calendar year, or a range from one date to another, both included.

#### Scenario: Open the statistics
- **WHEN** the user opens the statistics from the day view on 3 March 2027
- **THEN** the week from 1 to 7 March 2027 is shown

#### Scenario: Range of dates
- **WHEN** the user chooses the range from 10 February to 3 March 2027
- **THEN** the time from the start of 10 February to the end of 3 March is shown

#### Scenario: Range of one day
- **WHEN** the user chooses 10 February 2027 as the first and the last day
- **THEN** only that day is shown

### Requirement: Limits of a range
The last day of a range SHALL NOT be before its first day, and neither SHALL be in the future. Such dates SHALL NOT be offered or accepted.

#### Scenario: Range in the future
- **WHEN** today is 3 March 2027 and the user chooses a range
- **THEN** 4 March 2027 cannot be chosen

#### Scenario: Last day before the first
- **WHEN** the user has chosen 10 February 2027 as the first day
- **THEN** a range that ends on 9 February 2027 cannot be shown

### Requirement: Move between periods
The user SHALL be able to move to the previous and the next week, month or year. Periods that begin in the future SHALL NOT be offered. A range of dates has no previous and next one.

#### Scenario: Previous month
- **WHEN** March 2027 is shown and the user moves to the previous period
- **THEN** February 2027 is shown

#### Scenario: Current period
- **WHEN** the current week is shown
- **THEN** moving to the next period is not possible

### Requirement: Keep the place when the length changes
When the user changes to a week, month or year, the app SHALL show the current one if today is in the period shown before, and otherwise the one that contains the first day of that period.

#### Scenario: From the current month to a week
- **WHEN** today is 17 March 2027, March 2027 is shown and the user changes to a week
- **THEN** the week from 15 to 21 March 2027 is shown

#### Scenario: From a past month to a week
- **WHEN** today is 17 March 2027, January 2027 is shown and the user changes to a week
- **THEN** the week from 28 December 2026 to 3 January 2027 is shown

### Requirement: The current period follows the date
While the current week, month or year is shown, it SHALL remain the current one when midnight passes. Any other period SHALL stay as it was chosen.

#### Scenario: A new week begins
- **WHEN** the current week is shown while midnight passes from Sunday, 7 March to Monday, 8 March 2027
- **THEN** the week from 8 to 14 March 2027 is shown

#### Scenario: Past period
- **WHEN** February 2027 is shown while midnight passes
- **THEN** February 2027 stays

### Requirement: Steps of the graph
The graph SHALL divide the period into steps: days for a week and a month, months for a year. A range SHALL have days up to 31 days, weeks up to 182 days, months up to 3 years, and years beyond that. Steps SHALL be calendar days, weeks, months and years.

#### Scenario: Month
- **WHEN** February 2027 is shown
- **THEN** the graph has 28 steps of one day

#### Scenario: Range of 32 days
- **WHEN** the range from 1 March to 1 April 2027 is shown, both in the past
- **THEN** the graph has 5 steps of one week

#### Scenario: Range of 183 days
- **WHEN** the range from 1 January to 2 July 2027 is shown, both in the past
- **THEN** the graph has 7 steps of one month

#### Scenario: Range of exactly 3 years
- **WHEN** the range from 1 January 2027 to 31 December 2029 is shown, both in the past
- **THEN** the graph has 36 steps of one month

#### Scenario: Range of more than 3 years
- **WHEN** the range from 1 January 2027 to 1 January 2030 is shown, both in the past
- **THEN** the graph has 4 steps of one year

### Requirement: Steps at the ends of a range
A step that is only partly in the range SHALL count only the time in the range, and SHALL be recognisable as incomplete. So SHALL a step that is not over yet.

#### Scenario: Range begins in the middle of a week
- **WHEN** a range with steps of a week begins on Wednesday, 3 March 2027
- **THEN** its first step counts the time from Wednesday to Sunday
- **AND** is marked as incomplete

#### Scenario: Today
- **WHEN** the current week is shown
- **THEN** the step of today counts the time up to the current minute
- **AND** is marked as incomplete

### Requirement: Time of an activity in a step
Each step SHALL count the time of each activity between its start and its end in the phone's current time zone. A record that goes on over the end of a step SHALL be divided there. Running activities SHALL count up to the current minute, and a selection that can still be undone SHALL count as made.

#### Scenario: Record over midnight
- **WHEN** "Sleep" was tracked from 23:00 on Monday to 07:00 on Tuesday
- **THEN** Monday has 1 hour of "Sleep" and Tuesday 7 hours

#### Scenario: Same times as the day view
- **WHEN** a step is one day
- **THEN** the time of each activity and of "Untracked" is the same as in the totals of the day view

#### Scenario: Clock change
- **WHEN** the time zone is Europe/Berlin, and "Sleep" was tracked for the whole of 31 October 2027
- **THEN** the step of that day has 25 hours of "Sleep"

### Requirement: Untracked time in the statistics
"Untracked" SHALL be shown in the graph and in the totals like an activity, under the rules of the day view: nothing before the first record, and nothing after the current minute. It SHALL look different from every activity.

#### Scenario: Week of the first record
- **WHEN** the very first record starts on Wednesday, 3 March 2027 at 14:00
- **THEN** that week has no "Untracked" before Wednesday, 14:00

### Requirement: Stacked bars
As bars, the graph SHALL show one bar for each step, divided into the shown activities, each as high as its time. The activities SHALL be in the same order in every bar, with the longest total of the period at the bottom and "Untracked" at the top.

#### Scenario: Work and sport
- **WHEN** a day has 8 hours of "Work" and 1 hour of "Sport", and only these two are shown
- **THEN** its bar is 9 hours high

#### Scenario: Overlapping activities
- **WHEN** "Travel" was tracked from 08:00 to 09:00 and "Reading" from 08:30 to 09:30, and only these two are shown
- **THEN** the bar of that day is 2 hours high

### Requirement: Lines
As lines, the graph SHALL show one line for each shown activity, with a point for each step at the height of its time, also if that is 0. Steps in the future and steps that end before the first record SHALL have no point.

#### Scenario: Day without sport
- **WHEN** "Sport" was tracked on Monday and Wednesday, but not on Tuesday
- **THEN** its line goes down to 0 on Tuesday

#### Scenario: Rest of the week
- **WHEN** the current week is shown on a Wednesday
- **THEN** the lines end on Wednesday

### Requirement: Switch between bars and lines
The user SHALL be able to switch between bars and lines. The graph SHALL begin with bars. Switching SHALL change neither the period, nor what is hidden, nor the selected step.

#### Scenario: Switch to lines
- **WHEN** "Sleep" is hidden in the bars of March 2027 and the user switches to lines
- **THEN** the lines of March 2027 are shown without "Sleep"

### Requirement: Scale of the graph
The scale SHALL begin at 0 and reach at least the highest bar or point that is shown. It SHALL have labels with durations.

#### Scenario: Hide the longest activity
- **WHEN** the user hides "Sleep", and the highest bar becomes 9 hours instead of 17
- **THEN** the scale becomes smaller, so that the rest uses the height of the graph

### Requirement: Totals of the period
The statistics SHALL show the total of each activity that has time in the period, longest first, and the total of "Untracked" last. Archived activities SHALL be included.

#### Scenario: Two weeks of work
- **WHEN** "Work" was tracked for 40 hours in each of two weeks and a range of these two weeks is shown
- **THEN** its total is 80 hours

#### Scenario: Archived activity
- **WHEN** an archived activity has records in the period
- **THEN** it is in the graph and in the totals

#### Scenario: Activity without time
- **WHEN** "Sport" has no time in the period
- **THEN** it is not in the totals

### Requirement: Hide and show activities
The user SHALL be able to hide each activity and "Untracked" from the graph and show it again. A hidden one SHALL stay in the list with its time, recognisable as hidden without its colour. All SHALL be shown at first.

#### Scenario: Hide an activity
- **WHEN** the user hides "Sleep"
- **THEN** the graph is drawn without "Sleep"
- **AND** "Sleep" is still in the list with its total

#### Scenario: Everything is hidden
- **WHEN** the user hides the last shown activity
- **THEN** the graph says that everything is hidden, and each activity can still be shown again

### Requirement: Show a single activity
The user SHALL be able to show only one activity in a single action, and to show all again in a single action.

#### Scenario: Only sport
- **WHEN** twelve activities are shown and the user chooses to show only "Sport"
- **THEN** the graph shows only "Sport"

#### Scenario: Show all
- **WHEN** some activities are hidden and the user chooses to show all
- **THEN** the graph shows every activity and "Untracked"

### Requirement: How long the view is kept
What is hidden and whether bars or lines are shown SHALL stay while the user changes the period, and when Android ends the app in the background. They SHALL be forgotten when the statistics are closed.

#### Scenario: Another month
- **WHEN** "Sleep" is hidden and the user moves to the previous month
- **THEN** "Sleep" is hidden there too

#### Scenario: Open again
- **WHEN** the user closes the statistics and opens them again
- **THEN** the current week is shown as bars with every activity

### Requirement: Details of a step
The user SHALL be able to select a step of the graph. The list SHALL then show the date or dates of the step, and its times instead of those of the period, in the same order. Selecting it again or changing the period SHALL return to the totals of the period.

#### Scenario: Select a day
- **WHEN** a month is shown and the user selects 10 March 2027
- **THEN** the list shows the time of each activity on 10 March

#### Scenario: Activity without time in the step
- **WHEN** "Sport" has time in the period, but none in the selected step
- **THEN** it is in the list with "0 min"

#### Scenario: Return to the period
- **WHEN** a step is selected and the user selects it again
- **THEN** the list shows the totals of the period

#### Scenario: Step in the future
- **WHEN** the current week is shown on a Wednesday
- **THEN** Thursday cannot be selected

### Requirement: Periods without data
A period that ends before the first record SHALL be shown as empty with the date of that record, and not as untracked. While there is no record at all, the statistics SHALL say that nothing was tracked yet.

#### Scenario: Before the first record
- **WHEN** the first record starts on 3 March 2027 and the user looks at February 2027
- **THEN** no graph is shown, and the date of the first record is

#### Scenario: Nothing tracked at all
- **WHEN** there is no record yet
- **THEN** the statistics say that nothing was tracked yet

### Requirement: Statistics stay up to date
The statistics SHALL follow the current minute and every change of records and activities while they are shown. They SHALL change no records, and opening them SHALL NOT end the undo time.

#### Scenario: Running activity
- **WHEN** "Work" is running and a minute passes
- **THEN** its time in the current step and its total grow by 1 minute

#### Scenario: Undo
- **WHEN** the user has just selected "Lunch", opens the statistics and undoes the selection
- **THEN** the statistics count no time for this selection

### Requirement: Statistics without seeing the graph
A screen reader SHALL read each step of the graph as one element, with its date or dates and the time of each shown activity, and SHALL be able to select it. The list SHALL say for each activity whether it is hidden.

#### Scenario: Step read aloud
- **WHEN** the screen reader reaches a day with 8 hours of "Work" and 1 hour of "Sport"
- **THEN** it reads the date, "Work" with 8 hours and "Sport" with 1 hour
