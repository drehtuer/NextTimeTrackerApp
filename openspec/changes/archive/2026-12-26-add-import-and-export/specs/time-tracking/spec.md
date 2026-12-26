# Spec Delta

## MODIFIED Requirements

### Requirement: Other actions end the undo time
Changing whether several activities can be tracked, archiving or deleting an activity, opening the view for a record, or confirming an import SHALL first make an open selection count and then be carried out.

#### Scenario: Setting changed within the undo time
- **WHEN** the user selects "Work" and turns on tracking several activities within the undo time
- **THEN** "Work" is running and undo is no longer offered

#### Scenario: Record opened within the undo time
- **WHEN** the user selects "Work" and opens its record within the undo time
- **THEN** the record shows "Work", running, and undo is no longer offered

#### Scenario: Activity deleted within the undo time
- **WHEN** the user selects "Work" and deletes the unused activity "Sport" within the undo time
- **THEN** "Sport" is gone, "Work" is running and undo is no longer offered

#### Scenario: Selected activity deleted within the undo time
- **WHEN** the user selects "Sport", which has no records, and tries to delete it within the undo time
- **THEN** "Sport" is running and is not deleted, and the app offers archiving instead

#### Scenario: Import confirmed within the undo time
- **WHEN** the user selects "Work" and confirms an import within the undo time
- **THEN** "Work" is running since its selection, the import is carried out and undo is no longer offered
