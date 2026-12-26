# data-export Specification

## Purpose

Writing the recorded time to a CSV file, so that the user can evaluate it in a spreadsheet or keep it outside of the app.

## Requirements

### Requirement: Export all finished records
The settings SHALL offer "Export as CSV" with the text "All finished records, for a spreadsheet." under "Data". The user SHALL choose where the file is saved with the system's file picker, which suggests the name `NextTimeTracker-{date}.csv` with the current date. The app SHALL NOT need a permission for this.

#### Scenario: Suggested name
- **WHEN** the user selects "Export as CSV" on 1 March 2027
- **THEN** the file picker suggests `NextTimeTracker-2027-03-01.csv`

#### Scenario: Picker left
- **WHEN** the user leaves the file picker without saving
- **THEN** no file is written and no message is shown

### Requirement: Content of the file
The file SHALL have the header `Activity,Start,End,Minutes` and one row for each finished record, in order of the start and then by the name of the activity. Records of archived activities SHALL be included. Running activities and untracked time SHALL NOT be.

#### Scenario: Records of a morning
- **WHEN** "Work" was recorded from 09:00 to 12:00 and "Lunch" from 12:00 to 12:30 on 1 March 2027, and "Work" is running since 12:30
- **THEN** the rows are `Work,2027-03-01 09:00,2027-03-01 12:00,180` and `Lunch,2027-03-01 12:00,2027-03-01 12:30,30`

#### Scenario: Record over midnight
- **WHEN** "Sleep" was recorded from 23:00 on 1 March 2027 to 07:00 on 2 March 2027
- **THEN** it is one row with 480 minutes

### Requirement: Times in the file
Starts and ends SHALL be local times in the phone's current time zone, as the app shows them. "Minutes" SHALL be the time that actually passed.

#### Scenario: Clocks go back
- **WHEN** in Europe/Berlin "Sleep" was recorded from 23:00 on 30 October 2027 to 07:00 on 31 October 2027
- **THEN** its row is `Sleep,2027-10-30 23:00,2027-10-31 07:00,540`

### Requirement: Format of the file
The file SHALL be UTF-8 with a byte order mark, with commas between the values and CR LF after each row. A value with a comma, a double quote or a line break SHALL be put in double quotes, with double quotes inside it doubled.

#### Scenario: Name with special characters
- **WHEN** an activity is named `Work, "office"`
- **THEN** it is written as `"Work, ""office"""`

#### Scenario: Umlauts
- **WHEN** an activity is named "Gärtnern"
- **THEN** a spreadsheet that recognises the byte order mark shows "Gärtnern"

### Requirement: Selection that can still be undone
An export SHALL contain what the app shows, with a selection that can still be undone taken into account. It SHALL NOT end the undo time.

#### Scenario: Export right after stopping
- **WHEN** the user stops "Work", running since 09:00, at 12:00 and exports within the undo time
- **THEN** the file contains "Work" from 09:00 to 12:00, and the stop can still be undone if the undo time is not over

### Requirement: Result of an export
Below "Export as CSV" the settings SHALL show the result until they are closed: "Exported. Records: {number}", or "The file could not be written. It may be incomplete."

#### Scenario: Export finished
- **WHEN** 1200 records were written
- **THEN** the settings show "Exported. Records: 1200"

#### Scenario: No space left
- **WHEN** writing the file fails
- **THEN** the settings show "The file could not be written. It may be incomplete."

### Requirement: Nothing to export
While there is no finished record, "Export as CSV" SHALL be disabled, with the text "There are no finished records yet."

#### Scenario: First start
- **WHEN** nothing has been recorded yet
- **THEN** "Export as CSV" cannot be selected
