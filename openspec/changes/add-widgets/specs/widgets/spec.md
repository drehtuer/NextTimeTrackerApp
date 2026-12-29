# Spec Delta

## Purpose

Tracking and seeing the day from the home screen, without opening the app: one widget that starts, switches and stops chosen activities, and one that shows what was tracked today.

## ADDED Requirements

### Requirement: Two widgets
The app SHALL offer the widgets "Activities", described as "Start, switch and stop activities", and "Day overview", described as "What you tracked today". Each SHALL be available more than once, and its size SHALL be changeable. They SHALL only be offered for the home screen, not for the lock screen.

#### Scenario: Add a widget
- **WHEN** the user opens the widgets of NextTimeTracker in the launcher
- **THEN** "Activities" and "Day overview" are offered, each with a preview

### Requirement: Choose the activities of a widget
When the user places the widget "Activities", the app SHALL ask which activities it offers, among all that are not archived. The widget SHALL be placed only once at least one is chosen and saved. The choice SHALL belong to this widget alone and SHALL be changeable later from the launcher.

#### Scenario: Place a widget
- **WHEN** the user places the widget, chooses "Work" and "Lunch" and saves
- **THEN** the widget shows "Work" and "Lunch" and no other activity

#### Scenario: Choice abandoned
- **WHEN** the user places the widget and goes back without saving
- **THEN** no widget is placed

#### Scenario: Change the choice
- **WHEN** the user changes the settings of a widget with "Work" and "Lunch" and adds "Sport"
- **THEN** the widget shows all three
- **AND** other widgets are unchanged

#### Scenario: Change abandoned
- **WHEN** the user changes the choice of an existing widget and goes back without saving
- **THEN** the widget shows the same activities as before

#### Scenario: New activity
- **WHEN** the user creates an activity in the app
- **THEN** no widget shows it until it is chosen there or is running

### Requirement: Wording of the choice
The screen for the choice SHALL have the title "Choose activities", one row with a checkbox for each activity, and "Save". No activity SHALL be chosen in a new widget. "Save" SHALL be disabled while none is chosen.

#### Scenario: Nothing chosen
- **WHEN** the screen opens for a new widget
- **THEN** no activity is checked and "Save" is disabled

#### Scenario: No activity to choose
- **WHEN** there is no activity that is not archived
- **THEN** the screen shows "No activities to choose", "Create one in the app first, then add the widget again." and "Open the app"

### Requirement: Select in the widget
Selecting an activity in the widget SHALL do exactly what selecting it on the screen "Track" does, including switching, tracking several activities, selecting again within the undo time and times in full minutes. It SHALL work without opening the app, also when the app is not running. The time of the selection SHALL be that of the tap.

#### Scenario: Start
- **WHEN** nothing is running and the user selects "Work" in the widget at 09:00
- **THEN** "Work" is running since 09:00, and the app is not opened

#### Scenario: Switch
- **WHEN** "Work" is running since 09:00 and the user selects "Lunch" in the widget at 12:00
- **THEN** a record of "Work" from 09:00 to 12:00 exists and "Lunch" is running since 12:00

#### Scenario: Stop
- **WHEN** "Work" is running since 09:00 and the user selects it in the widget at 12:00
- **THEN** nothing is running and a record of "Work" from 09:00 to 12:00 exists

#### Scenario: Several activities
- **WHEN** several activities are allowed, "Travel" is running and the user selects "Reading" in the widget
- **THEN** both are running and shown as running

#### Scenario: Double tap
- **WHEN** the user taps "Work" twice in quick succession
- **THEN** "Work" is running since the first tap

### Requirement: Rows of the activity widget
The widget SHALL show the chosen activities in the order of the screen "Track", and SHALL scroll if they do not fit. A running one SHALL show "since {time}", but no duration. A screen reader SHALL read a row as "Start {name}" or "Stop {name}, running since {time}". Selecting an activity SHALL NOT change the order of the rows.

#### Scenario: Running activity
- **WHEN** "Work" is running since 12:30
- **THEN** its row shows "Work", "since 12:30" and a stop symbol

#### Scenario: Not running
- **WHEN** "Lunch" is not running
- **THEN** its row shows "Lunch" and a play symbol

### Requirement: Running activities are never hidden
The widget "Activities" SHALL also show each running activity that is not chosen for it, below the chosen ones and for as long as it runs.

#### Scenario: Started in the app
- **WHEN** a widget offers "Work" and "Lunch", and the user starts "Sleep" in the app
- **THEN** the widget shows "Work", "Lunch" and, below them, "Sleep" as running

#### Scenario: Stopped in the widget
- **WHEN** the user then selects "Sleep" in the widget
- **THEN** "Sleep" is stopped and is no longer shown, and undo is offered

### Requirement: Undo in the widget
While a selection can be undone, wherever it was made, the widget "Activities" SHALL show the same text as the app, such as "Switched to Lunch", with "Undo", below the activities. The rows SHALL NOT move because of it. It SHALL disappear when the undo time is over.

#### Scenario: Misclick undone
- **WHEN** "Work" is running since 09:00, the user selects "Sport" in the widget by mistake and then "Undo" within the undo time
- **THEN** "Work" is running since 09:00 and there is no record of "Sport"

#### Scenario: Selected in the widget, undone in the app
- **WHEN** the user selects "Lunch" in the widget and opens the app within the undo time
- **THEN** the app offers to undo it

#### Scenario: Undo turned off
- **WHEN** undo is off and the user selects an activity in the widget
- **THEN** the selection counts at once and the widget offers no undo

#### Scenario: Undo selected too late
- **WHEN** the undo time is over, but Android has not updated the widget yet and the user selects "Undo"
- **THEN** the selection counts, nothing else changes, and "Undo" disappears

### Requirement: Activity widget without activities
If the widget "Activities" has nothing to show, it SHALL say "No activities here" and offer "Choose activities", which opens the choice for this widget. Archived and deleted activities SHALL NOT be shown; an activity that is restored SHALL be shown again.

#### Scenario: All chosen activities archived
- **WHEN** the only activity of a widget is archived
- **THEN** the widget shows "No activities here" and "Choose activities"

#### Scenario: Archived activity restored
- **WHEN** a widget offers "Work" and "Sport", and "Sport" is archived and later restored
- **THEN** the widget shows "Sport" again

#### Scenario: New phone
- **WHEN** the launcher of a new phone restores the widget, but its choice was not taken over
- **THEN** the widget shows "No activities here" and "Choose activities"

### Requirement: Day overview
The widget "Day overview" SHALL show today up to the current minute, by the same rules as the day view: records, untracked time, running activities and a selection that can still be undone. Selecting anything in it except the switch between entries and totals SHALL open the app, as its icon does.

#### Scenario: Selection in the other widget
- **WHEN** the user selects "Lunch" in the widget "Activities"
- **THEN** the overview shows "Lunch" as running at once

#### Scenario: Open the app
- **WHEN** the user selects an entry and the app was not open before
- **THEN** the app opens with the day view of today

#### Scenario: Form left open
- **WHEN** the user selects an entry while the app has a form with changes in the background
- **THEN** the app shows this form, and nothing that was entered is lost

#### Scenario: Day with a clock change
- **WHEN** the time zone is Europe/Berlin and it is 23:59 on 31 October 2027, a day after the first record
- **THEN** the totals including "Untracked" add up to 24 hours and 59 minutes, if no activities overlapped

### Requirement: Entries and totals in the overview
The overview SHALL show either the entries of today or its totals, starting with the entries. A button SHALL switch to the other one, named "Totals" or "Entries", or an icon if there is not enough space, and spoken as "Show totals" or "Show entries". Each widget SHALL keep what was chosen, also after a restart. Whatever does not fit SHALL scroll, and the entries SHALL start with the latest one visible.

#### Scenario: Switch to the totals
- **WHEN** the entries are shown and the user selects "Totals"
- **THEN** the widget shows the time of each activity today, longest first, with "Untracked" last
- **AND** the button is now "Entries"

#### Scenario: Two overviews
- **WHEN** there are two overviews and the user switches one to the totals
- **THEN** the other one still shows the entries

#### Scenario: Long day
- **WHEN** today has more entries than fit in the widget
- **THEN** the latest entry is visible, and the user can scroll to the earlier ones

### Requirement: Latest entry stays visible
As long as the user has not scrolled away from it, the latest entry SHALL stay visible when an entry is added. If the widget is made smaller, it SHALL be visible again at the latest with the next update.

#### Scenario: Switch on a long day
- **WHEN** today has more entries than fit, the latest one is visible, and the user switches to another activity
- **THEN** the new entry is visible

#### Scenario: Update while scrolled
- **WHEN** the user has scrolled to an earlier entry and an entry is added
- **THEN** the list stays where it is

### Requirement: Very long days in the overview
The overview SHALL show at most the 100 latest entries of today, because Android limits the size of a widget. The totals SHALL always cover the whole day. A widget that cannot be drawn SHALL NOT keep the app or the other widgets from working.

#### Scenario: More than 100 entries
- **WHEN** today has 159 entries
- **THEN** the overview shows the latest 100, and its totals include all 159

### Requirement: Taps after a widget was pressed for long
A long press, which moves or resizes a widget in the launcher, SHALL NOT keep the next tap on a row from working.

#### Scenario: Long press, then a tap
- **WHEN** the user presses a row for long, leaves the launcher's frame and taps an activity
- **THEN** the activity starts with this first tap

### Requirement: Restored widgets keep their choice
When a launcher restores widgets, for example on a new phone, each SHALL keep its chosen activities, or whether it shows entries or totals, if the data of the app was taken over too.

#### Scenario: Numbers used again
- **WHEN** a widget "Activities" is restored under the number that an overview had before
- **THEN** both widgets keep their own choice

### Requirement: Wording of the overview
The overview SHALL show "Today" and "as of {time}". An entry SHALL show its name, "{start} – {end}" with "now" for the end of a running one, and its duration; a total its name and duration. A screen reader SHALL read an entry as in the day view, but without "Add a record".

#### Scenario: Running entry
- **WHEN** "Work" is running since 12:30 and it is 13:10
- **THEN** the overview shows "as of 13:10", and "Work" with "12:30 – now" and "40 min"

#### Scenario: Nothing tracked at all
- **WHEN** there are activities but no record yet
- **THEN** the overview shows "Nothing tracked yet", and neither entries nor the button

#### Scenario: No activities
- **WHEN** there is no activity at all
- **THEN** the overview shows "No activities yet", and neither entries nor the button

### Requirement: Widgets follow changes at once
Every change of activities, records or settings that affects what a widget shows SHALL appear in it at once, wherever the change was made. A change of the phone's time or time zone, a restart and an update of the app SHALL bring all widgets up to date.

#### Scenario: Record corrected
- **WHEN** the user changes a record of today in the app and goes to the home screen
- **THEN** the overview shows the corrected times

#### Scenario: Activity renamed
- **WHEN** the user renames "Sport" to "Running"
- **THEN** both widgets show "Running"

#### Scenario: Restart
- **WHEN** "Work" is running since 09:00 and the phone restarts
- **THEN** the widgets show "Work" as running since 09:00, without the app having been opened

#### Scenario: Travel
- **WHEN** "Work" is running since 10:00 in Europe/Berlin on 15 January 2027 and the phone changes to Europe/London
- **THEN** the widget "Activities" shows "since 09:00"

### Requirement: The overview moves on with the time
The overview SHALL be brought up to date about every minute while the phone is in use, and SHALL NOT wake a sleeping phone for it. Because Android can delay this, "as of {time}" SHALL always be the minute up to which the shown entries and totals reach.

#### Scenario: Time passes
- **WHEN** "Work" is running and the phone stays in use for ten minutes
- **THEN** the duration of "Work" in the overview grows without the user doing anything

#### Scenario: Update delayed
- **WHEN** Android has not updated the overview since 13:10 and it is 13:14
- **THEN** it shows "as of 13:10" with the durations of 13:10

#### Scenario: Midnight passes
- **WHEN** it becomes 00:00 while the phone sleeps and the user picks it up at 07:00
- **THEN** after the next update the overview shows only the new day

### Requirement: Widgets stay private
The widgets SHALL need no permission, neither for the network nor for alarms or starting with the phone. No other app SHALL be able to start or stop an activity through them.

#### Scenario: Permissions
- **WHEN** the app with its widgets is installed
- **THEN** it requests no Android permission
