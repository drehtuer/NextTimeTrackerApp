# Spec Delta

## Purpose

The activities a user can track, such as work, sport or reading: how they are created, changed, archived and deleted without losing time that was already recorded.

## ADDED Requirements

### Requirement: Create activities
The user SHALL be able to create any number of activities, each with a name, a colour and an icon. The app SHALL NOT come with predefined activities.

#### Scenario: New activity
- **WHEN** the user creates an activity with the name "Work", a colour and an icon
- **THEN** "Work" can be selected for tracking

#### Scenario: First start
- **WHEN** the app is opened for the first time
- **THEN** there are no activities
- **AND** the app offers to create one

### Requirement: Activity names are unique
An activity's name SHALL be non-empty and unique among all activities, archived ones included. Spaces at the start and end are removed, and upper and lower case are not distinguished. "Untracked" SHALL be reserved.

#### Scenario: Empty name
- **WHEN** the user saves an activity whose name consists only of spaces
- **THEN** it is not saved and the user is told that a name is needed

#### Scenario: Name already used
- **WHEN** an activity "Work" exists and the user saves another one named " work"
- **THEN** it is not saved and the user is told that the name is taken

#### Scenario: Name used by an archived activity
- **WHEN** the user saves a new activity with the name of an archived one
- **THEN** it is not saved and the user is told that an archived activity has this name

#### Scenario: Reserved name
- **WHEN** the user saves an activity named "untracked"
- **THEN** it is not saved and the user is told that the name is reserved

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

### Requirement: Order of activities
Activities SHALL be listed by name, without distinguishing upper and lower case.

#### Scenario: Mixed case
- **WHEN** the activities "work", "Reading" and "Sport" exist
- **THEN** they are listed as "Reading", "Sport", "work"
