# time-tracking Specification

## Purpose

How time is recorded: starting, switching and stopping activities, undoing a misclick, tracking several activities at once, and keeping times correct whatever the clock, the calendar or the phone does.

## Requirements

### Requirement: Start and stop an activity
Selecting an activity that is not running SHALL start it, and selecting a running activity SHALL stop it. The app SHALL show which activities are running and for how long.

#### Scenario: Start
- **WHEN** nothing is running and the user selects "Work" at 09:00
- **THEN** "Work" is running since 09:00

#### Scenario: Stop
- **WHEN** "Work" is running since 09:00 and the user selects it at 12:00
- **THEN** nothing is running
- **AND** a record of "Work" from 09:00 to 12:00 exists

### Requirement: One activity at a time by default
Unless tracking several activities is turned on, at most one activity SHALL be running. Selecting another activity SHALL stop the running one and start the selected one in the same minute.

#### Scenario: Switch
- **WHEN** "Work" is running since 09:00 and the user selects "Lunch" at 12:00
- **THEN** a record of "Work" from 09:00 to 12:00 exists
- **AND** "Lunch" is running since 12:00
- **AND** there is no untracked time between them

### Requirement: Several activities at a time
The user SHALL be able to turn on tracking several activities at a time. It SHALL be off by default. While it is on, selecting an activity SHALL NOT stop any other activity.

#### Scenario: Second activity
- **WHEN** the setting is on, "Travel" is running and the user selects "Reading"
- **THEN** both are running

#### Scenario: Turned off while several are running
- **WHEN** "Travel" is running since 08:00 and "Reading" since 08:30, and the user turns the setting off at 09:00
- **THEN** only "Reading", the one started last, keeps running
- **AND** a record of "Travel" from 08:00 to 09:00 exists

#### Scenario: Turned off when both started in the same minute
- **WHEN** the user selects "Travel" and then "Reading" within the same minute, and later turns the setting off
- **THEN** only "Reading", the one selected last, keeps running

### Requirement: Undo a selection
After every selection the app SHALL offer to undo it for the undo time. Undo SHALL restore exactly what was running before, with the original start times, and SHALL leave no trace of the selection in the records.

#### Scenario: Misclick undone
- **WHEN** "Work" is running since 09:00, the user selects "Sport" by mistake and undoes it within the undo time
- **THEN** "Work" is running since 09:00
- **AND** there is no record of "Sport"

#### Scenario: Stop undone
- **WHEN** "Work" is running since 09:00, the user stops it and undoes that within the undo time
- **THEN** "Work" is running since 09:00

#### Scenario: Undo time over
- **WHEN** the undo time has passed after a selection
- **THEN** undo is no longer offered and the selection counts

### Requirement: Undo time setting
The user SHALL be able to choose an undo time of 3, 5 or 10 seconds, or turn undo off. The default SHALL be 5 seconds. A change SHALL apply from the next selection on.

#### Scenario: Default
- **WHEN** the setting was never changed
- **THEN** undo is offered for 5 seconds after a selection

#### Scenario: Undo turned off
- **WHEN** undo is off and the user selects an activity
- **THEN** the selection counts at once and no undo is offered

### Requirement: A selection takes effect when it is made
A selection SHALL be shown at once and SHALL count from the moment of the selection, not from the end of the undo time.

#### Scenario: Undo time crosses the minute
- **WHEN** the user selects "Work" at 08:59:58 with an undo time of 5 seconds
- **THEN** "Work" is running since 08:59

### Requirement: Selecting again within the undo time
While a selection can still be undone and one activity is tracked at a time, selecting another activity SHALL replace that selection, as if it had never been made. The undo time SHALL start anew.

#### Scenario: Misclick corrected directly
- **WHEN** "Work" is running since 09:00, the user selects "Sport" at 11:59:59 and "Lunch" at 12:00:02
- **THEN** a record of "Work" from 09:00 to 12:00 exists and "Lunch" is running since 12:00
- **AND** there is no record of "Sport"
- **AND** undo restores "Work", running since 09:00

#### Scenario: Back to the previous activity
- **WHEN** "Work" is running since 09:00, the user selects "Sport" and, within the undo time, "Work"
- **THEN** "Work" is running since 09:00, as if the user had used undo

### Requirement: Double taps are harmless
Selecting an activity again within the undo time of its start SHALL change nothing. Selecting an activity again within the undo time of its stop SHALL undo the stop.

#### Scenario: Double tap on start
- **WHEN** the user selects "Work" twice within the undo time
- **THEN** "Work" is running since the first selection

#### Scenario: Selected again after a stop
- **WHEN** "Work" is running since 09:00, the user stops it and selects it again within the undo time
- **THEN** "Work" is running since 09:00

### Requirement: Undo with several activities
While several activities can be tracked at a time, selecting a different activity within the undo time SHALL make the earlier selection count. Undo SHALL then apply only to the latest selection.

#### Scenario: Two quick starts
- **WHEN** several activities are allowed, nothing is running, and the user selects "Travel" and then "Reading" within the undo time
- **THEN** both are running
- **AND** undo stops only "Reading", without a record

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

### Requirement: Times are kept to the minute
Every start and end SHALL be recorded as a full minute, with the seconds cut off. A record that would start and end in the same minute SHALL NOT be kept.

#### Scenario: Seconds are cut off
- **WHEN** the user starts "Work" at 09:00:40 and stops it at 09:30:10
- **THEN** the record is from 09:00 to 09:30 and lasts 30 minutes

#### Scenario: Shorter than a minute
- **WHEN** the user starts "Sport" at 10:00:05 and, after the undo time, selects "Work" at 10:00:50
- **THEN** there is no record of "Sport"
- **AND** "Work" is running since 10:00

### Requirement: Durations are elapsed time
The duration of a record SHALL be the time that actually passed between its start and end, whatever happens to the local clock in between. An activity SHALL keep running over midnight as one record.

#### Scenario: Over midnight
- **WHEN** "Sleep" runs from 23:00 to 07:00 the next day, without a clock change
- **THEN** it is one record of 8 hours

#### Scenario: Clocks go forward
- **WHEN** in Europe/Berlin "Sleep" runs from 23:00 on 27 March 2027 to 07:00 on 28 March 2027
- **THEN** it lasts 7 hours

#### Scenario: Clocks go back
- **WHEN** in Europe/Berlin "Sleep" runs from 23:00 on 30 October 2027 to 07:00 on 31 October 2027
- **THEN** it lasts 9 hours

#### Scenario: Leap day
- **WHEN** an activity runs from 23:00 on 28 February 2028 to 01:00 on 1 March 2028
- **THEN** it lasts 26 hours

#### Scenario: Time zone change while travelling
- **WHEN** an activity starts at 10:00 in Berlin and ends at 10:00 in London on the same day in January
- **THEN** it lasts 1 hour

### Requirement: Tracking survives interruptions
Running activities SHALL keep running when the app is closed, the app is updated or the phone restarts, without the app having to run in the background. A selection made just before SHALL NOT be lost.

#### Scenario: Restart
- **WHEN** "Work" is running since 09:00 and the phone is off from 10:00 to 10:30
- **THEN** at 11:00 "Work" is shown as running for 2 hours

#### Scenario: App ends within the undo time
- **WHEN** the user selects "Work" at 09:00 and the app is ended by the system one second later
- **THEN** the next time the app is opened, "Work" is running since 09:00

### Requirement: Clock set back
When the phone's clock is set to before the start of a running activity, the app SHALL show a running time of zero rather than a negative one.

#### Scenario: Clock corrected backwards
- **WHEN** "Work" was started at 10:00 and the clock is then set to 09:50
- **THEN** "Work" is shown as running for 0 minutes

### Requirement: Tracking works offline
Tracking and all data of this app SHALL be available without a network connection. The data SHALL be stored on the phone.

#### Scenario: Flight mode
- **WHEN** the phone is in flight mode
- **THEN** activities can be started, switched, stopped and viewed as usual

### Requirement: Track screen
The view "Track" SHALL list all activities that are not archived, and "New", spoken as "New activity", SHALL create one. A running activity SHALL show "Running since {time} · {duration}" and "Stop". The whole row SHALL start or stop its activity, spoken as "Start {name}" or "Stop {name}, running since {time}".

#### Scenario: Running activity
- **WHEN** "Work" is running since 12:30 and it is 13:10
- **THEN** its row shows "Work", "Running since 12:30 · 40 min" and "Stop"

#### Scenario: No activities yet
- **WHEN** there is no activity at all
- **THEN** the view shows "No activities yet", "Create what you want to track, such as Work, Lunch or Sleep." and "Create activity"

#### Scenario: All activities archived
- **WHEN** every activity is archived
- **THEN** the view shows "All activities are archived", "Create a new one, or restore one under Activities." and "Create activity"

### Requirement: Wording of undo
While a selection can be undone, every screen except the record form SHALL show "Started {name}", "Switched to {name}" or "Stopped {name}" with "Undo". A screen reader SHALL announce it when it appears.

#### Scenario: Switch
- **WHEN** "Work" is running and the user selects "Lunch"
- **THEN** the app shows "Switched to Lunch" and "Undo"

#### Scenario: Other screen within the undo time
- **WHEN** the user selects "Lunch" and goes back to the day view within the undo time
- **THEN** the day view shows "Switched to Lunch" and "Undo"

### Requirement: Wording of the settings
The view "Settings" SHALL have the switch "Several activities at a time" under "Tracking", and the choices "Off", "3 seconds", "5 seconds" and "10 seconds" under "Time to undo", with the text "How long you can undo after you start, switch or stop an activity."

#### Scenario: Several activities off
- **WHEN** the switch is off
- **THEN** below it is "Starting an activity stops the one that is running."

#### Scenario: Several activities on
- **WHEN** the switch is on
- **THEN** below it is "If you turn this off while several are running, only the one you started last keeps running."
