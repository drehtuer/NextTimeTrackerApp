# Spec Delta

## Purpose

Correcting what was recorded: adding a forgotten record, changing the activity or times of a record, and deleting one, in a view of its own.

## ADDED Requirements

### Requirement: Dedicated view for a record
The app SHALL have a separate view in which one record is added, changed or deleted. It SHALL show the record's activity, start date and time, end date and time, and the resulting duration. Nothing SHALL change until the user saves.

#### Scenario: Leave without saving
- **WHEN** the user changes the start time and leaves the view without saving
- **THEN** the app asks whether to discard the change
- **AND** after discarding, the record is as it was before

### Requirement: Add a record
The user SHALL be able to add a record by choosing an activity, a start and an end. Activities that are archived SHALL NOT be offered.

#### Scenario: Forgotten activity
- **WHEN** 18:00 to 19:00 is untracked and the user adds "Sport" from 18:00 to 19:00
- **THEN** the day shows "Sport" from 18:00 to 19:00 instead of untracked time

### Requirement: Change a record
The user SHALL be able to change the activity, the start and the end of any record, on any day.

#### Scenario: Wrong activity
- **WHEN** the user changes a record from "Work" to "Lunch"
- **THEN** its times stay the same and it counts towards "Lunch"

#### Scenario: Record of an archived activity
- **WHEN** the user changes only the times of a record whose activity is archived
- **THEN** the record keeps that activity

### Requirement: Delete a record
The user SHALL be able to delete a record after confirming it. Its time SHALL become untracked unless another activity covers it.

#### Scenario: Delete
- **WHEN** the user deletes "Sport" from 18:00 to 19:00 and confirms
- **THEN** 18:00 to 19:00 is untracked

#### Scenario: Delete the running record
- **WHEN** the user deletes the record of the running activity and confirms
- **THEN** the activity is no longer running and there is no record of it since its start

### Requirement: Valid times
A record SHALL end at least one minute after it starts, and neither its start nor its end SHALL be in the future. Invalid times SHALL NOT be saved, and the user SHALL be told what is wrong.

#### Scenario: End before start
- **WHEN** the user enters a start of 12:00 and an end of 11:30 on the same day
- **THEN** the record cannot be saved and the app says that the end must be after the start

#### Scenario: Future end
- **WHEN** it is 15:00 and the user enters an end of 16:00 today
- **THEN** the record cannot be saved and the app says that the end is in the future

#### Scenario: Record over midnight
- **WHEN** the user enters a start of 23:00 and an end of 07:00 on the next day
- **THEN** one record of 8 hours is saved, if the clocks did not change

### Requirement: Times on days with a clock change
Entered times SHALL be taken as local times in the phone's current time zone. If a time occurs twice, the user SHALL be able to choose which one is meant. A time that does not exist SHALL NOT be accepted.

#### Scenario: Time occurs twice
- **WHEN** the time zone is Europe/Berlin and the user enters 02:30 on 31 October 2027
- **THEN** the app lets the user choose between 02:30 summer time and 02:30 standard time

#### Scenario: Time does not exist
- **WHEN** the time zone is Europe/Berlin and the user enters 02:30 on 28 March 2027
- **THEN** the record cannot be saved and the app says that this time does not exist on that day

### Requirement: A saved record replaces what it overlaps
While one activity is tracked at a time, a saved record SHALL take the whole time from its start to its end. Records it overlaps SHALL be shortened, split in two, or removed if nothing is left of them.

#### Scenario: Forgotten lunch break
- **WHEN** "Work" was recorded from 09:00 to 17:00 and the user adds "Lunch" from 12:00 to 12:30
- **THEN** the day shows "Work" from 09:00 to 12:00, "Lunch" from 12:00 to 12:30 and "Work" from 12:30 to 17:00

#### Scenario: Move the point of a switch
- **WHEN** "Work" was recorded from 09:00 to 12:15 and "Lunch" from 12:15 to 13:00, and the user changes the start of "Lunch" to 12:00
- **THEN** "Work" ends at 12:00

#### Scenario: Record fully covered
- **WHEN** "Reading" was recorded from 10:00 to 10:20 and the user adds "Work" from 09:00 to 12:00
- **THEN** the record of "Reading" is removed

#### Scenario: Shortening leaves a gap
- **WHEN** "Work" from 09:00 to 12:00 is followed by "Lunch" and the user changes the end of "Work" to 11:30
- **THEN** 11:30 to 12:00 is untracked and "Lunch" is unchanged

### Requirement: Show effects on other records before saving
When saving would change or remove other records, the app SHALL first show which ones and how, and SHALL save only after the user confirms.

#### Scenario: Confirm
- **WHEN** adding "Lunch" would split a record of "Work"
- **THEN** the app shows the two parts of "Work" that would result before anything is saved

#### Scenario: Cancel
- **WHEN** the user does not confirm
- **THEN** no record is changed and the entered values are kept

### Requirement: Overlaps with several activities
While several activities can be tracked at a time, saving a record SHALL NOT change any record of another activity. Records of the same activity SHALL NOT overlap; what the saved record covers of them is replaced.

#### Scenario: Different activities
- **WHEN** the setting is on, "Travel" was recorded from 08:00 to 09:00 and the user adds "Reading" from 08:30 to 09:00
- **THEN** both records exist and "Travel" is unchanged

### Requirement: Correct the running activity
The user SHALL be able to change the activity and the start of a running record, or give it an end, which stops it.

#### Scenario: Started too late
- **WHEN** "Work" is running since 09:20 and the user changes its start to 09:00
- **THEN** "Work" is running since 09:00

#### Scenario: Forgot to stop
- **WHEN** it is 20:00, "Work" is running since 13:00 and the user enters an end of 17:00
- **THEN** a record of "Work" from 13:00 to 17:00 exists, nothing is running, and 17:00 to now is untracked

### Requirement: Insert a record into the running activity
While one activity is tracked at a time, a record saved within the time of the running activity SHALL split it. The running activity SHALL keep running from the end of the saved record.

#### Scenario: Lunch noticed in the afternoon
- **WHEN** it is 14:00, "Work" is running since 09:00 and the user adds "Lunch" from 12:00 to 12:30
- **THEN** there is a record of "Work" from 09:00 to 12:00 and one of "Lunch" from 12:00 to 12:30
- **AND** "Work" is running since 12:30
