# Spec Delta

## Purpose

How the time spent on each activity changes over weeks, months and years, and how much it was in total. It shows records and changes none of them.

## ADDED Requirements

### Requirement: Choose the length of the period
The statistics SHALL show one period at a time: a week from Monday to Sunday, a calendar month, a calendar year, or a range from one date to another, both included. "Week", "Month", "Year" and "Range" SHALL all be visible, with the chosen one marked.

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

### Requirement: Choose a range
Selecting "Range", or the name of the range that is shown, SHALL open "Choose a range" with "First day" and "Last day", "Cancel" and "Show range". It SHALL begin with the first day of the period that is shown, and with its last day or today, whichever is earlier. After the first day is chosen, the last day SHALL be next; if it is now before the first day, it SHALL be empty.

#### Scenario: From the current month to a range
- **WHEN** today is 17 March 2027, March 2027 is shown and the user selects "Range"
- **THEN** the first day is 1 March and the last day 17 March

#### Scenario: First day after the last
- **WHEN** the range is 1 to 17 February 2027 and the user chooses 20 February as the first day
- **THEN** the last day is empty and "Show range" is not possible

#### Scenario: Cancel
- **WHEN** February 2027 is shown, the user selects "Range" and then "Cancel"
- **THEN** February 2027 is still shown, with "Month" chosen

### Requirement: Move between periods
The user SHALL be able to move to the previous and the next week, month or year. Periods that begin in the future SHALL NOT be offered. A range of dates has no previous and next one.

#### Scenario: Previous month
- **WHEN** March 2027 is shown and the user moves to the previous period
- **THEN** February 2027 is shown

#### Scenario: Current period
- **WHEN** the current week is shown
- **THEN** moving to the next period is not possible

### Requirement: Names of periods
Each period SHALL have a name and a second line below it. The current year SHALL be left out of the name, except for a year itself and for weeks and ranges in two years. Months SHALL be written in full if the name has only one, and with three letters if it has two.

#### Scenario: Range in two months
- **WHEN** today is in 2027 and the range from 10 February to 3 June 2026 is shown
- **THEN** it is called "10 Feb – 3 Jun 2026", with "114 days" below

### Requirement: Names of weeks
Weeks SHALL be named as in this table and numbered as in ISO 8601.

| Period | Name | Second line |
| --- | --- | --- |
| Current week, week before | "1 – 7 March", "22 – 28 February" | "This week", "Last week" |
| Other week | "5 – 11 January 2026", "29 Mar – 4 Apr" | "Week 2", "Week 13" |
| Week in two years | "28 Dec 2026 – 3 Jan 2027" | "Week 53" |

#### Scenario: Current week
- **WHEN** today is 3 March 2027 and the statistics are opened
- **THEN** the period is called "1 – 7 March", with "This week" below

#### Scenario: Week over the turn of the year
- **WHEN** today is 3 March 2027 and the week from 28 December 2026 to 3 January 2027 is shown
- **THEN** it is called "28 Dec 2026 – 3 Jan 2027", with "Week 53" below

### Requirement: Names of months, years and ranges
Months, years and ranges SHALL be named as in this table.

| Period | Name | Second line |
| --- | --- | --- |
| Month | "March", "December 2026" | "This month", "Last month", otherwise "31 days" |
| Year | "2027" | "This year", "Last year", otherwise "365 days" |
| Range | "9 – 14 March", "10 Feb – 3 Jun 2026" | "6 days", "114 days" |
| Range in two years | "20 Dec 2026 – 10 Jan 2027" | "22 days" |
| Range of one day | "Thu, 14 January" | "1 day" |

#### Scenario: Month of another year
- **WHEN** today is 3 March 2027 and December 2026 is shown
- **THEN** it is called "December 2026", with "31 days" below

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

### Requirement: Labels of the steps
The first step SHALL have a label, and after it every n-th step, with the smallest n of the following tables at which the labels do not touch. If none fits, only the first step SHALL have a label.

#### Scenario: Month
- **WHEN** January 2027 is shown and not every day has room for a label
- **THEN** the days 1, 8, 15, 22 and 29 have one

### Requirement: Labels of days
Days SHALL have these labels.

| Steps | Label | n |
| --- | --- | --- |
| Days of a week | "Mon", or "M" if not all seven fit | 1 |
| Days of a month | "8" | 1, 7, 14 |
| Days of a range | "14 Jan" | 1, 2, 7, 14 |

#### Scenario: Week at a large font size
- **WHEN** a week is shown and "Mon" to "Sun" do not all fit
- **THEN** the labels are "M", "T", "W", "T", "F", "S" and "S"

### Requirement: Labels of weeks, months and years
Weeks, months and years SHALL have these labels.

| Steps | Label | n |
| --- | --- | --- |
| Weeks | first day in the range, "10 Feb" | 1, 2, 4, 8, 16 |
| Months of a year | "Jan" | 1, 3, 6 |
| Months of a range | "Jan 26" | 1, 3, 6, 12, 24 |
| Years | "2026" | 1, 2, 5, 10 |

#### Scenario: First week of a range
- **WHEN** a range with steps of a week begins on Wednesday, 3 March 2027
- **THEN** its first label is "3 Mar"

### Requirement: Steps at the ends of a range
A step that is only partly in the range SHALL count only the time in the range, and SHALL be marked as incomplete. So SHALL the step that contains the current minute, but not the steps after it. While a step is marked, "Not complete" SHALL explain the mark below the graph.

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
The statistics SHALL show the total of each activity that has time in the period, longest first, and the total of "Untracked" last. Archived activities SHALL be included. Durations SHALL be written as on the day view, never in days, and with a comma from 1,000 hours on, such as "2,190 h".

#### Scenario: Two weeks of work
- **WHEN** "Work" was tracked for 40 hours in each of two weeks and a range of these two weeks is shown
- **THEN** its total is 80 hours

#### Scenario: Year of work
- **WHEN** "Work" has 2,019 hours and 44 minutes in a year
- **THEN** its total is shown as "2,019 h 44 min"

#### Scenario: Archived activity
- **WHEN** an archived activity has records in the period
- **THEN** it is in the graph and in the totals

#### Scenario: Activity without time
- **WHEN** "Sport" has no time in the period
- **THEN** it is not in the totals

### Requirement: Hide and show activities
Each activity and "Untracked" SHALL have a button in the list that hides it from the graph and shows it again. A hidden one SHALL stay in the list with its time, recognisable as hidden without its colour. All SHALL be shown at first.

#### Scenario: Hide an activity
- **WHEN** the user hides "Sleep"
- **THEN** the graph is drawn without "Sleep"
- **AND** "Sleep" is still in the list with its total

#### Scenario: Everything is hidden
- **WHEN** the user hides the last shown activity
- **THEN** "Everything is hidden" is in the place of the graph, and each activity can still be shown again

### Requirement: Show a single activity
Selecting an activity or "Untracked" in the list, outside of its button, SHALL show only this one in the graph. Selecting it again while it is the only one shown SHALL show all. While anything is hidden, "Show all" SHALL be offered too.

#### Scenario: Only sport
- **WHEN** twelve activities are shown and the user chooses to show only "Sport"
- **THEN** the graph shows only "Sport"

#### Scenario: Only a hidden one
- **WHEN** "Sleep" is hidden and the user selects it in the list
- **THEN** the graph shows only "Sleep"

#### Scenario: Select the only one again
- **WHEN** only "Sport" is shown and the user selects it in the list
- **THEN** the graph shows every activity and "Untracked"

#### Scenario: Nothing is hidden
- **WHEN** every activity and "Untracked" are shown
- **THEN** "Show all" is not offered

#### Scenario: Show all
- **WHEN** some activities are hidden and the user selects "Show all"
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
Touching the graph SHALL select the step nearest to the finger. The list SHALL then show the date or dates of the step instead of "Whole week", "Whole month", "Whole year" or "Whole range", and its times instead of those of the period, in the same order. Selecting the step again, closing it or changing the period SHALL return to the totals of the period. Steps in the future and steps that end before the first record SHALL NOT be selectable.

#### Scenario: Select a day
- **WHEN** a month is shown and the user selects 10 March 2027
- **THEN** the list is called "Wed, 10 March" and shows the time of each activity on that day

#### Scenario: Activity without time in the step
- **WHEN** "Sport" has time in the period, but none in the selected step
- **THEN** it is in the list with "0 min"

#### Scenario: Return to the period
- **WHEN** a step is selected and the user selects it again
- **THEN** the list shows the totals of the period

#### Scenario: Step in the future
- **WHEN** the current week is shown on a Wednesday
- **THEN** Thursday cannot be selected

### Requirement: Move between steps
While a step is selected, the user SHALL be able to go to the step before and after it, and to close it, with buttons above the list. The buttons SHALL lead only to steps that can be selected.

#### Scenario: Next day
- **WHEN** 10 March 2027 is selected in a past month and the user goes to the next step
- **THEN** 11 March is selected

#### Scenario: Last step
- **WHEN** today is Wednesday, 3 March 2027 and this day is selected in the current week
- **THEN** going to the next step is not possible

#### Scenario: Close the step
- **WHEN** a step is selected and the user closes it
- **THEN** the list shows the totals of the period

### Requirement: Names of steps
The list SHALL call a selected step by its name: a day "Sat, 16 January", a week "9 – 15 March", a month "March" and a year "2026", with the year of a day, week or month if it is not the current one. A step that is only partly in the range SHALL be called by its days in the range.

#### Scenario: Part of a week
- **WHEN** today is in 2027 and the first step of a range that begins on Tuesday, 10 February 2026 is a week and selected
- **THEN** the list is called "10 – 15 February 2026"

#### Scenario: Part of a month
- **WHEN** today is in 2027 and a range with steps of a month begins on 10 February 2026
- **THEN** its first step is called "10 – 28 February 2026"

### Requirement: Periods without data
A period that ends before the first record SHALL be shown without graph, switch and list, with the date of that record. Another period and another length can still be chosen. While there is no record at all, only the text for this SHALL be shown.

#### Scenario: Before the first record
- **WHEN** the first record starts on 3 March 2027 and the user looks at February 2027
- **THEN** "Before your first record" and "You started tracking on Wed, 3 March." are shown
- **AND** the next month can be reached

#### Scenario: Nothing tracked at all
- **WHEN** there is no record yet
- **THEN** the statistics show "Nothing tracked yet" and "Once you track something, you see here how your time changes."
- **AND** no period can be chosen

### Requirement: Statistics stay up to date
The statistics SHALL follow the current minute and every change of records and activities while they are shown. They SHALL change no records, and opening them SHALL NOT end the undo time.

#### Scenario: Running activity
- **WHEN** "Work" is running and a minute passes
- **THEN** its time in the current step and its total grow by 1 minute

#### Scenario: Undo
- **WHEN** the user has just selected "Lunch", opens the statistics and undoes the selection
- **THEN** the statistics count no time for this selection

### Requirement: Wording of the statistics
The screen SHALL be called "Statistics". The switch of the graph SHALL have "Bars" and "Lines".

#### Scenario: Open the statistics
- **WHEN** the user opens the statistics
- **THEN** the title is "Statistics", "Week" and "Bars" are chosen, and the list is called "Whole week"

### Requirement: Statistics without seeing the graph
A screen reader SHALL read each step that can be selected as one element, with its name, the time of each shown activity, also if it is 0, and whether it is selected. It SHALL be able to select it, and find it by touch where it is drawn. Scale, labels and marks SHALL NOT be read, as the steps say the same.

#### Scenario: Step read aloud
- **WHEN** the screen reader reaches Tuesday, 2 March 2027 with 8 hours of "Work" and 1 hour of "Sport", and only these two are shown
- **THEN** it reads "Tue, 2 March. Work 8 h, Sport 1 h"

#### Scenario: Explore a month by touch
- **WHEN** a month is shown and a finger explores the bar of the 10th
- **THEN** the 10th is read, although its bar is narrower than a usual touch target

#### Scenario: Incomplete step
- **WHEN** the screen reader reaches today, Wednesday, 3 March 2027, with 4 hours of "Work", and only "Work" is shown
- **THEN** it reads "Wed, 3 March, not complete. Work 4 h"

#### Scenario: Step in the future
- **WHEN** the current week is shown on a Wednesday
- **THEN** the screen reader does not reach Thursday

### Requirement: Spoken labels of the period and its steps
Symbols without a text SHALL have these labels.

| Control | Label |
| --- | --- |
| Back | "Back" |
| Arrows of the period | "Previous week", "Next week", or with "month" or "year" |
| Name of a range | "{name}, {second line}. Choose a range" |
| Arrows of a step | "Previous day", "Next day", or with "week", "month" or "year" |
| Close a step | "Show the whole week", or with "month", "year" or "range" |

#### Scenario: Arrows in a year
- **WHEN** March 2026 is selected in the year 2026
- **THEN** the arrows above the list are read as "Previous month" and "Next month"

### Requirement: Spoken labels of the list
A screen reader SHALL read each row of the list as one element and its button as another.

| Control | Label |
| --- | --- |
| Row of the list | "{name}, {duration}, shown" or "{name}, {duration}, hidden" |
| Selecting a row | "Show only this", or "Show all" if it is the only one shown |
| Button of a row | "Hide {name}" or "Show {name}" |

#### Scenario: Hidden activity
- **WHEN** "Sleep" is hidden and has 22 hours in the period
- **THEN** its row is read as "Sleep, 22 h, hidden", and its button as "Show Sleep"
