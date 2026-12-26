# Spec Delta

## ADDED Requirements

### Requirement: Way to the statistics
Once there is an activity, the day view SHALL offer to open the statistics on every day, with entries and with totals. Going back from there SHALL return to the day that was shown.

#### Scenario: From a past day
- **WHEN** the user looks at the totals of 28 February 2027, opens the statistics and goes back
- **THEN** 28 February 2027 is shown

#### Scenario: Nothing tracked yet
- **WHEN** there is an activity, but no record yet
- **THEN** the statistics can be opened too

## MODIFIED Requirements

### Requirement: Spoken labels of the day view
A screen reader SHALL read each entry as one element, and every symbol without a text SHALL have a label:

| Control | Label |
| --- | --- |
| Arrows | "Previous day", "Next day" |
| Date | "{day}, {date}. Choose a date" |
| Symbols | "Activities", "Settings", "Statistics" |
| "Add" | "Add a record" |
| Entry | "{name}, {start} to {end}, {duration}", then "running", "began the day before" or "continues the next day" |
| "Untracked" entry | "Untracked, {start} to {end}, {duration}. Add a record" |

#### Scenario: Entry read aloud
- **WHEN** the screen reader reaches "Lunch" from 12:00 to 12:30
- **THEN** it reads "Lunch, 12:00 to 12:30, 30 min"
