# activities Specification

## Purpose

The activities a user can track, such as work, sport or reading: how they are created, changed, archived and deleted without losing time that was already recorded.

## Requirements

### Requirement: Create activities
The user SHALL be able to create any number of activities, each with a name, a colour and an icon. The app SHALL NOT come with predefined activities.

#### Scenario: New activity
- **WHEN** the user creates an activity with the name "Work", a colour and an icon
- **THEN** "Work" can be selected for tracking

#### Scenario: First start
- **WHEN** the app is opened for the first time
- **THEN** there are no activities
- **AND** the day view shows "No activities yet", "Create what you want to track, such as Work, Lunch or Sleep." and "Create activity"

### Requirement: Activity names are unique
An activity's name SHALL be non-empty and unique among all activities, archived ones included. Spaces at the start and end are removed, and upper and lower case are not distinguished. "Untracked" SHALL be reserved.

#### Scenario: Empty name
- **WHEN** the user saves an activity whose name consists only of spaces
- **THEN** it is not saved and the app says "Enter a name."

#### Scenario: Name already used
- **WHEN** an activity "Work" exists and the user saves another one named " work"
- **THEN** it is not saved and the app says "There is already an activity with this name."

#### Scenario: Name used by an archived activity
- **WHEN** the user saves a new activity with the name of an archived one
- **THEN** it is not saved and the app says "An archived activity has this name. You can restore it under Activities."

#### Scenario: Reserved name
- **WHEN** the user saves an activity named "untracked"
- **THEN** it is not saved and the app says "“Untracked” is used for time without an activity. Choose another name."

### Requirement: Edit activities
The user SHALL be able to change the name, colour and icon of an activity at any time. The change SHALL apply to all its existing records.

#### Scenario: Rename an activity with records
- **WHEN** the user renames "Sport" to "Running"
- **THEN** every day that showed "Sport" shows "Running" with the same times

#### Scenario: Edit while running
- **WHEN** the user changes the colour of the running activity
- **THEN** it keeps running with its start time unchanged

### Requirement: Archive activities
The user SHALL be able to archive an activity and to restore it. An archived activity SHALL NOT be offered for tracking, and its records SHALL be kept and shown.

#### Scenario: Archive
- **WHEN** the user archives "Sport"
- **THEN** "Sport" is no longer offered for tracking
- **AND** past days still show its records

#### Scenario: Archive the running activity
- **WHEN** the user archives an activity that is running
- **THEN** it is stopped at the current minute and archived

#### Scenario: Restore
- **WHEN** the user restores an archived activity
- **THEN** it is offered for tracking again

### Requirement: Delete only unused activities
The user SHALL be able to delete an activity that has no records and is not running. For any other activity the app SHALL offer archiving instead, so that deleting an activity never removes recorded time.

#### Scenario: Unused activity
- **WHEN** the user deletes an activity without records and confirms
- **THEN** the activity is gone and its name can be used again

#### Scenario: Activity with records
- **WHEN** the user opens an activity that has records
- **THEN** it can be archived but not deleted
- **AND** the app says "Work has records, so it can be archived but not deleted.", with the name of the activity

### Requirement: Order of activities
Activities SHALL be listed by name, without distinguishing upper and lower case.

#### Scenario: Mixed case
- **WHEN** the activities "work", "Reading" and "Sport" exist
- **THEN** they are listed as "Reading", "Sport", "work"

### Requirement: List of activities
The view "Activities" SHALL list the activities that are not archived, followed by the archived ones under "Archived". Selecting one SHALL open it for editing, and "New", spoken as "New activity", SHALL create one.

#### Scenario: Archived activity
- **WHEN** "Garden" is archived
- **THEN** "Garden" is listed under "Archived"

#### Scenario: Nothing archived
- **WHEN** no activity is archived
- **THEN** "Archived" is not shown

### Requirement: Activity form
The form SHALL have the title "New activity" or "Edit activity", the field "Name" with the hint "Such as Work", the choices "Colour" and "Icon", and "Save". A new activity SHALL start with the colour `blue` and the icon `label`. An existing one SHALL also offer "Archive" or "Restore", and "Delete" if it can be deleted. The key of a colour or icon, as a word, SHALL be its spoken label.

#### Scenario: New activity
- **WHEN** the user opens the form for a new activity
- **THEN** the name is empty, the colour is `blue` and the icon is `label`

#### Scenario: Leave without saving
- **WHEN** the user changes the colour and goes back
- **THEN** the change is dropped without a question

### Requirement: Explain what an activity allows
The form SHALL say why an activity cannot be deleted, with the name of the activity:

| Activity | Text |
| --- | --- |
| Has records | "{name} has records, so it can be archived but not deleted." |
| Runs, without other records | "{name} is running, so it can be archived but not deleted." |
| Archived, with records | "{name} is archived. It has records, so it cannot be deleted." |
| Archived, without records | "{name} is archived." |

#### Scenario: First record is running
- **WHEN** the user opens "Sport", which is running and has no other record
- **THEN** the app says "Sport is running, so it can be archived but not deleted."

### Requirement: Wording for deleting an activity
Before an activity is deleted, the app SHALL ask "Delete {name}?" with the text "It has no records. This cannot be undone." and the choices "Cancel" and "Delete".

#### Scenario: Activity used in the meantime
- **WHEN** the user confirms deleting "Sport", but it is in use by then
- **THEN** it is not deleted and the app says "Sport was not deleted, because it is in use now. You can archive it instead."

#### Scenario: Activity deleted in the meantime
- **WHEN** the user opens or saves an activity that does not exist any more
- **THEN** the app shows "This activity is gone", "It was deleted in the meantime." and "Back"
