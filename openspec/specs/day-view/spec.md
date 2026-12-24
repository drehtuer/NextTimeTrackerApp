# day-view Specification

## Purpose

What a single day looked like: which activities were tracked when, how much time each took, and how much time was not tracked at all.

## Requirements

### Requirement: Show the activities of a day
The app SHALL show the records of a day in order of their start, each with its activity, start, end and duration. A running activity SHALL be included up to the current minute and marked as running.

#### Scenario: Past day
- **WHEN** "Work" was tracked from 09:00 to 12:00 and "Lunch" from 12:00 to 12:30
- **THEN** the day shows "Work", 3 hours, followed by "Lunch", 30 minutes

#### Scenario: Running activity
- **WHEN** "Work" is running since 09:00 and it is 10:15
- **THEN** today shows "Work" from 09:00, running, with 1 hour 15 minutes

#### Scenario: Selection that can still be undone
- **WHEN** the user has just selected "Lunch" and undo is still offered
- **THEN** today shows "Lunch" as running

### Requirement: Choose the day
The app SHALL start with the day view of today and SHALL let the user move to the previous and next day and pick any date up to today. Days in the future SHALL NOT be offered.

#### Scenario: Start the app
- **WHEN** the user starts the app
- **THEN** the day view shows today, including a running activity

#### Scenario: Previous day
- **WHEN** today is shown and the user moves to the previous day
- **THEN** yesterday is shown

#### Scenario: No future days
- **WHEN** today is shown
- **THEN** moving to the next day is not possible

#### Scenario: Midnight passes
- **WHEN** today is shown while midnight passes
- **THEN** the day view shows the new day as today
- **AND** the day before can be reached as the previous day

### Requirement: Days follow local midnight
A day SHALL last from the start of its date to the start of the next date in the phone's current time zone. It therefore lasts 23 or 25 hours when the clocks change.

#### Scenario: Record over midnight
- **WHEN** "Sleep" was tracked from 23:00 to 07:00
- **THEN** the first day shows 1 hour of "Sleep" and says "Continues the next day"
- **AND** the second day shows 7 hours and says "Began the day before"

#### Scenario: Day with a clock change
- **WHEN** the time zone is Europe/Berlin and the day is 31 October 2027
- **THEN** the times of that day add up to 25 hours

#### Scenario: Repeated hour
- **WHEN** a record starts or ends in an hour that occurs twice because the clocks go back
- **THEN** its times show which of the two hours is meant

### Requirement: Untracked time is shown
Every stretch of a day in which no activity was running SHALL be shown as "Untracked", in order with the records, with its start, end and duration. "Untracked" SHALL look different from every activity.

#### Scenario: Gap between records
- **WHEN** "Work" was tracked from 09:00 to 12:00 and from 13:00 to 17:00
- **THEN** the day shows "Untracked" from 12:00 to 13:00 between them

#### Scenario: Day without records
- **WHEN** nothing was tracked on a day after the first record
- **THEN** the day shows "Untracked" for the whole day

#### Scenario: Nothing running now
- **WHEN** the last record of today ended at 17:00 and it is 18:00
- **THEN** today shows "Untracked" from 17:00 to now

### Requirement: Where untracked time begins and ends
Time before the start of the very first record and time after the current minute SHALL NOT count as untracked.

#### Scenario: Day of the first record
- **WHEN** the very first record starts at 14:00
- **THEN** that day shows nothing before 14:00

#### Scenario: Day before the first record
- **WHEN** the user opens a day before the very first record
- **THEN** the day is shown as empty, without untracked time
- **AND** it says "Before your first record" and "You started tracking on Mon, 1 March.", with the date of that record

### Requirement: Totals of the day
The app SHALL show the total time of each activity on the day and the total untracked time, longest first and untracked time last.

#### Scenario: Activity tracked twice
- **WHEN** "Work" was tracked from 09:00 to 12:00 and from 13:00 to 17:00
- **THEN** its total is 7 hours

#### Scenario: One activity at a time
- **WHEN** a past day after the first record contains no overlapping records
- **THEN** the totals including "Untracked" add up to the length of the day

### Requirement: Totals with overlapping activities
When activities overlap, each SHALL count in full towards its own total. Time SHALL be untracked only when no activity was running.

#### Scenario: Reading on the train
- **WHEN** "Travel" was tracked from 08:00 to 09:00 and "Reading" from 08:30 to 09:30
- **THEN** each has a total of 1 hour
- **AND** none of the time from 08:00 to 09:30 is untracked

### Requirement: Open records from the day
Selecting a record in the day view SHALL open it for editing, and selecting untracked time SHALL offer to add a record for exactly that time. The day view SHALL also offer to add a record with freely chosen times.

#### Scenario: Open a record
- **WHEN** the user selects "Work" from 09:00 to 12:00 in the day view
- **THEN** the view for this record opens

#### Scenario: Fill untracked time
- **WHEN** the user selects "Untracked" from 12:00 to 13:00
- **THEN** the view for a new record opens with a start of 12:00 and an end of 13:00

#### Scenario: Record over midnight
- **WHEN** the user selects a record that began on the previous day
- **THEN** the view shows the whole record with its real start and end, not only the part of this day

### Requirement: Entries and totals
The day view SHALL switch between "Entries" and "Totals" of the same day. It SHALL start with "Entries". Entries run from the start of the day downwards, and today SHALL open at the end of the list, so that the current entry is visible.

#### Scenario: Switch to the totals
- **WHEN** the user selects "Totals"
- **THEN** the totals of the shown day replace its entries

#### Scenario: Long day
- **WHEN** today has more entries than fit on the screen
- **THEN** it opens with the latest entry visible

### Requirement: What is running is always shown
The day view SHALL show at the bottom, on every day, what is running now, and SHALL open tracking from there. This bar SHALL be missing only while there is no activity.

| Running | Text | Button |
| --- | --- | --- |
| Nothing | "Nothing is running" | "Start" |
| One activity | "{name}", "since {time} · {duration}" | "Switch" |
| Several | "{name} and {number} more" with the one started last, "since {time} · {duration}" | "Track" |

#### Scenario: Past day
- **WHEN** "Work" is running since 12:30, it is 13:10 and the user looks at yesterday
- **THEN** the bar shows "Work", "since 12:30 · 40 min" and "Switch"

#### Scenario: Two activities
- **WHEN** "Travel" is running since 08:00 and "Reading" since 08:30
- **THEN** the bar shows "Reading and 1 more"

### Requirement: Names of days, times and durations
The shown day SHALL be called "Today", "Yesterday" or by its weekday, with its date, such as "Mon, 1 March", and with the year if it is not the current one. Times SHALL be shown with 24 hours, such as "09:00", and durations as "3 h", "45 min", "1 h 15 min" or "0 min". A time in an hour that occurs twice SHALL be followed by "summer time" or "standard time", or by its offset, such as "UTC+02:00", if the clocks go back for another reason.

#### Scenario: Two days ago
- **WHEN** today is Monday, 1 March 2027 and the user looks at 27 February
- **THEN** the day is called "Saturday", with the date "27 February"

#### Scenario: Another year
- **WHEN** today is 1 March 2027 and the user looks at 31 December 2026
- **THEN** the date contains "2026"

#### Scenario: Repeated hour in Europe/Berlin
- **WHEN** a record ends at 02:30 on 31 October 2027 in Europe/Berlin, before the clocks go back
- **THEN** its end is shown as "02:30 summer time"

### Requirement: Wording of the day view
The day view SHALL use "Add" for a record with free times, "Untracked", "Running" next to the name of a running activity, and "now" as its end. Selecting the date SHALL open "Choose a day" with "Today", "Cancel" and "Show day".

#### Scenario: Nothing tracked at all
- **WHEN** there are activities but no record yet
- **THEN** today shows "Nothing tracked yet" and "Start an activity, or add a record for something you did earlier."

#### Scenario: Running entry
- **WHEN** "Work" is running since 12:30 and it is 13:10
- **THEN** its entry shows "Work", "Running", "12:30 – now" and "40 min"

### Requirement: Spoken labels of the day view
A screen reader SHALL read each entry as one element, and every symbol without a text SHALL have a label:

| Control | Label |
| --- | --- |
| Arrows | "Previous day", "Next day" |
| Date | "{day}, {date}. Choose a date" |
| Symbols | "Activities", "Settings" |
| "Add" | "Add a record" |
| Entry | "{name}, {start} to {end}, {duration}", then "running", "began the day before" or "continues the next day" |
| "Untracked" entry | "Untracked, {start} to {end}, {duration}. Add a record" |

#### Scenario: Entry read aloud
- **WHEN** the screen reader reaches "Lunch" from 12:00 to 12:30
- **THEN** it reads "Lunch, 12:00 to 12:30, 30 min"
