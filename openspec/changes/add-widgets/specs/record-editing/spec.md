# Spec Delta

## ADDED Requirements

### Requirement: Record stopped while its form is open
If a running record is stopped while its form is open, for example in a widget, the form SHALL show the real end in place of "Still running", unless the user has set an end there. Everything else that was entered SHALL stay. If the stop is undone, the form SHALL show "Still running" again. This alone SHALL NOT count as a change by the user.

#### Scenario: Switched in the widget
- **WHEN** the form shows "Work", running since 09:00, and the user selects "Lunch" in the widget at 12:00 and returns to the form
- **THEN** the form shows an end of 12:00 and a duration of "3 h"

#### Scenario: Save after the stop
- **WHEN** the user has changed the start to 08:30 before the activity was stopped at 12:00 in the widget, and then saves
- **THEN** a record of "Work" from 08:30 to 12:00 exists, and "Lunch" keeps running if it was selected

#### Scenario: End set before
- **WHEN** the user has set an end of 11:45 in the form before the activity was stopped at 12:00 in the widget
- **THEN** the form still shows 11:45

#### Scenario: Stop undone
- **WHEN** the form shows an end of 12:00 because of a selection in the widget, and the user undoes this selection
- **THEN** the form shows "Still running" again

#### Scenario: Leave without own changes
- **WHEN** the user has changed nothing in the form, the activity was stopped in the widget, and the user goes back
- **THEN** the form closes without asking "Discard changes?"

#### Scenario: Delete after the stop
- **WHEN** the activity was stopped at 12:00 in the widget and the user selects "Delete" in the form
- **THEN** the text names the times "09:00 – 12:00" and does not say that the activity is running
