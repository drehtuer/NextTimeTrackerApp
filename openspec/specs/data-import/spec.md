# data-import Specification

## Purpose

Taking over activities and recorded time from SimpleTimeTracker, so that switching apps loses no history, and without changing anything that was already tracked in this app.

## Requirements

### Requirement: Choose a file to import
The settings SHALL offer "Import from SimpleTimeTracker" with the text "Reads a backup or CSV file." under "Data". Selecting it SHALL open the system's file picker. The app SHALL NOT need a permission for this.

#### Scenario: File chosen
- **WHEN** the user selects "Import from SimpleTimeTracker" and chooses a file
- **THEN** the view "Import" opens and reads the file

#### Scenario: No file chosen
- **WHEN** the user leaves the file picker without choosing a file
- **THEN** the settings are shown and nothing has changed

### Requirement: Recognise the file format
The app SHALL recognise the format by the content, not by the name of the file. A file whose first line is `app simple time tracker` is a backup. Any other file SHALL be read as CSV.

#### Scenario: Renamed backup
- **WHEN** the user chooses a backup file that was renamed to "old.txt"
- **THEN** it is read as a backup

#### Scenario: Another kind of file
- **WHEN** the user chooses a photo
- **THEN** the app shows "This file cannot be imported", "Choose a backup or CSV file from SimpleTimeTracker." and "Back"

### Requirement: Read a backup file
From a backup the app SHALL read the activities, with name, colour, icon and whether they are archived, and the finished records. All other content SHALL be ignored, including kinds of rows it does not know.

#### Scenario: Activity without records
- **WHEN** the backup contains the activity "Garden" without records
- **THEN** "Garden" is imported

#### Scenario: Archived activity
- **WHEN** "Sport" is archived in SimpleTimeTracker and does not exist in this app
- **THEN** "Sport" is imported as an archived activity, with its records

#### Scenario: Newer version of SimpleTimeTracker
- **WHEN** the backup has rows of an unknown kind or additional columns
- **THEN** the activities and records are imported as usual

### Requirement: Read a CSV file
From a CSV file the app SHALL read the activity name, start and end in the first three columns, separated by commas. Values may be in double quotes, and then contain commas, line breaks and doubled quotes. A byte order mark and a header row SHALL be accepted. New activities SHALL get the colour `blue` and the icon `label`.

#### Scenario: Name with a comma
- **WHEN** a row starts with `"Work, office",2027-03-01 09:00:00,2027-03-01 12:00:00`
- **THEN** a record of "Work, office" from 09:00 to 12:00 is imported

#### Scenario: Header row
- **WHEN** the first row is `activity name,time started,time ended,comment,categories,record tags,duration,duration minutes`
- **THEN** it is not counted as a record that cannot be read

### Requirement: Times in a CSV file
The app SHALL accept the three time formats of SimpleTimeTracker: `2027-03-01 09:00:00`, `2027-03-01T08:00:00Z` and `2027-03-01T09:00:00+01:00`. The first SHALL be taken as local time in the phone's current time zone, and the preview SHALL then say "Times are read as local times in {time zone}."

#### Scenario: Time zone shown
- **WHEN** the phone's time zone is Europe/Berlin and the file has times without a time zone
- **THEN** the preview says "Times are read as local times in Europe/Berlin."

#### Scenario: Times with an offset
- **WHEN** the phone's time zone is Europe/Berlin and a record starts at `2027-03-01T08:00:00Z`
- **THEN** it is imported with a start of 09:00 on 1 March 2027

### Requirement: CSV times on days with a clock change
A local time that occurs twice SHALL be read as the first occurrence, or for an end as the second one if the record would otherwise not end after its start. The preview SHALL count these records. A record with a local time that does not exist SHALL count as one that cannot be read.

#### Scenario: Time occurs twice
- **WHEN** the time zone is Europe/Berlin and a record is from 01:30 to 02:30 on 31 October 2027
- **THEN** it is imported with a duration of 1 hour, and the preview shows "Time occurs twice, may be an hour off" with 1

#### Scenario: End only fits the second occurrence
- **WHEN** the time zone is Europe/Berlin and a record is from 02:45 to 02:15 on 31 October 2027
- **THEN** it is imported with a duration of 30 minutes

#### Scenario: Time does not exist
- **WHEN** the time zone is Europe/Berlin and a record starts at 02:30 on 28 March 2027
- **THEN** the preview counts it under "Cannot be read"

### Requirement: Imported times are kept to the minute
Seconds of imported starts and ends SHALL be cut off, as for tracked records. A record that then starts and ends in the same minute SHALL be left out and counted. Imported records SHALL get the phone's current time zone.

#### Scenario: Records that follow each other
- **WHEN** the file has "Work" from 09:00:20 to 12:00:40 and "Lunch" from 12:00:40 to 12:30:10
- **THEN** "Work" is imported from 09:00 to 12:00 and "Lunch" from 12:00 to 12:30

#### Scenario: Shorter than a minute
- **WHEN** the file has "Sport" from 10:00:05 to 10:00:50
- **THEN** it is not imported and the preview counts it under "Shorter than a minute"

### Requirement: Match activities by name
An imported activity SHALL be matched to an existing one by the rule for unique names, archived ones included. A matched activity SHALL keep its name, colour, icon and archived state. An activity named "Untracked" SHALL be imported as "Untracked (imported)".

#### Scenario: Activity exists
- **WHEN** "Work" exists in green and the file contains "work" in red
- **THEN** the records are added to "Work", which stays green

#### Scenario: Same name twice in the file
- **WHEN** the file contains the activities "Sport" and "sport", and neither exists in the app
- **THEN** one activity "Sport" is created with the records of both

#### Scenario: Reserved name
- **WHEN** the file contains an activity named "Untracked"
- **THEN** its records are imported under "Untracked (imported)"

### Requirement: Match colours
The number of a colour in a backup SHALL be matched by this table, and any other number SHALL become `blue`.

| Number | Key |
| --- | --- |
| 6 blue, 5 indigo | `blue` |
| 7 light blue, 8 cyan | `cyan` |
| 9 teal | `teal` |
| 10, 11 green | `green` |
| 12 lime | `olive` |
| 13 yellow, 14 amber | `gold` |
| 1 red, 15, 16 orange | `orange` |
| 17 brown | `brown` |
| 2 pink | `pink` |
| 3 purple | `plum` |
| 4 deep purple | `violet` |
| 0 black, 18 blue grey | `slate` |

#### Scenario: Colour from the palette
- **WHEN** an activity in the backup has colour number 9
- **THEN** it is imported with the colour `teal`

### Requirement: Match mixed colours
A colour that the user mixed in SimpleTimeTracker SHALL become the one of the 12 activity colours whose light shade is closest to it, measured as the distance in red, green and blue.

#### Scenario: Mixed colour
- **WHEN** an activity in the backup has the mixed colour `#0A7A70`
- **THEN** it is imported with the colour `teal`

### Requirement: Match icons
Icons of a backup SHALL be matched by the tables in the following requirements. The names in them stand for `ic_{name}_24px`. Any other icon, an emoji or a text SHALL become `label`.

#### Scenario: Known icon
- **WHEN** an activity in the backup has the icon `ic_directions_bike_24px`
- **THEN** it is imported with the icon `cycling`

#### Scenario: Emoji
- **WHEN** an activity in the backup has the emoji "🎸" as its icon
- **THEN** it is imported with the icon `label`

### Requirement: Match icons for communication and offices
These icons SHALL be matched as follows.

| Icons in SimpleTimeTracker | Key |
| --- | --- |
| `work`, `work_outline` | `work` |
| `computer`, `laptop`, `laptop_chromebook`, `laptop_mac`, `laptop_windows` | `computer` |
| `groups`, `group`, `people` | `meeting` |
| `phone`, `local_phone`, `phone_in_talk` | `call` |
| `mail`, `mail_outline`, `email` | `mail` |

#### Scenario: Icon `ic_mail_24px`
- **WHEN** an activity in the backup has the icon `ic_mail_24px`
- **THEN** it is imported with the icon `mail`

### Requirement: Match icons for learning and planning
These icons SHALL be matched as follows.

| Icons in SimpleTimeTracker | Key |
| --- | --- |
| `school` | `study` |
| `menu_book`, `book`, `chrome_reader_mode` | `reading` |
| `edit`, `create`, `mode_edit` | `writing` |
| `event_note`, `date_range`, `today`, `calendar_today` | `planning` |

#### Scenario: Icon `ic_school_24px`
- **WHEN** an activity in the backup has the icon `ic_school_24px`
- **THEN** it is imported with the icon `study`

### Requirement: Match icons for sleeping and eating
These icons SHALL be matched as follows.

| Icons in SimpleTimeTracker | Key |
| --- | --- |
| `king_bed`, `single_bed`, `hotel`, `local_hotel`, `nights_stay` | `sleep` |
| `restaurant`, `restaurant_menu`, `local_dining`, `lunch_dining`, `dinner_dining` | `restaurant` |
| `kitchen` | `cooking` |
| `local_cafe` | `coffee` |

#### Scenario: Icon `ic_hotel_24px`
- **WHEN** an activity in the backup has the icon `ic_hotel_24px`
- **THEN** it is imported with the icon `sleep`

### Requirement: Match icons for the household
These icons SHALL be matched as follows.

| Icons in SimpleTimeTracker | Key |
| --- | --- |
| `cleaning_services` | `housework` |
| `local_laundry_service` | `laundry` |
| `shopping_cart`, `shopping_bag`, `shopping_basket`, `local_grocery_store` | `shopping` |
| `handyman`, `build` | `repairs` |
| `payment`, `attach_money`, `money`, `euro_symbol` | `money` |

#### Scenario: Icon `ic_handyman_24px`
- **WHEN** an activity in the backup has the icon `ic_handyman_24px`
- **THEN** it is imported with the icon `repairs`

### Requirement: Match icons for travel
These icons SHALL be matched as follows.

| Icons in SimpleTimeTracker | Key |
| --- | --- |
| `directions_walk` | `walking` |
| `directions_bike`, `pedal_bike` | `cycling` |
| `directions_car`, `drive_eta` | `car` |
| `train`, `subway`, `directions_railway`, `directions_subway` | `train` |
| `flight`, `flight_takeoff`, `local_airport` | `flight` |

#### Scenario: Icon `ic_subway_24px`
- **WHEN** an activity in the backup has the icon `ic_subway_24px`
- **THEN** it is imported with the icon `train`

### Requirement: Match icons for sport
These icons SHALL be matched as follows.

| Icons in SimpleTimeTracker | Key |
| --- | --- |
| `fitness_center` | `gym` |
| `directions_run`, `run_circle` | `running` |
| `pool` | `swimming` |
| `self_improvement`, `spa` | `meditation` |

#### Scenario: Icon `ic_pool_24px`
- **WHEN** an activity in the backup has the icon `ic_pool_24px`
- **THEN** it is imported with the icon `swimming`

### Requirement: Match icons for leisure
These icons SHALL be matched as follows.

| Icons in SimpleTimeTracker | Key |
| --- | --- |
| `music_note`, `library_music`, `queue_music` | `music` |
| `headset`, `headset_mic` | `podcast` |
| `movie`, `local_movies`, `theaters` | `film` |
| `sports_esports`, `videogame_asset`, `games` | `games` |
| `palette`, `brush` | `art` |
| `photo_camera`, `camera_alt` | `photos` |

#### Scenario: Icon `ic_headset_24px`
- **WHEN** an activity in the backup has the icon `ic_headset_24px`
- **THEN** it is imported with the icon `podcast`

### Requirement: Match icons for people and nature
These icons SHALL be matched as follows.

| Icons in SimpleTimeTracker | Key |
| --- | --- |
| `family_restroom` | `family` |
| `child_care`, `child_friendly` | `child` |
| `medical_services`, `local_hospital`, `healing` | `health` |
| `bathtub` | `shower` |
| `local_florist`, `grass` | `garden` |
| `pets` | `pets` |
| `park`, `nature`, `nature_people` | `nature` |

#### Scenario: Icon `ic_local_hospital_24px`
- **WHEN** an activity in the backup has the icon `ic_local_hospital_24px`
- **THEN** it is imported with the icon `health`

### Requirement: Existing records stay as they are
An import SHALL NOT change or remove existing records. Imported records SHALL be shortened, split or left out so that they only take time in which nothing was tracked, whether or not several activities can be tracked at a time. A running activity SHALL count as tracked from its start on, without an end.

#### Scenario: Partly tracked
- **WHEN** "Lunch" was tracked in the app from 12:00 to 12:30 and the file has "Work" from 09:00 to 17:00 on that day
- **THEN** "Work" is imported from 09:00 to 12:00 and from 12:30 to 17:00
- **AND** "Lunch" is unchanged

#### Scenario: Completely tracked
- **WHEN** "Work" was tracked in the app from 09:00 to 12:00 and the file has "Reading" from 10:00 to 11:00 on that day
- **THEN** "Reading" is left out

#### Scenario: Import the same file again
- **WHEN** the user imports a file a second time in the same time zone, everything that the first import added is unchanged, no time that was tracked then has become free, and no record of the file was in the future then
- **THEN** no record and no activity is added

#### Scenario: Import again after deleting a record
- **WHEN** "Lunch" was tracked in the app from 12:00 to 12:30, a file with "Work" from 09:00 to 17:00 on that day was imported, and the user deletes "Lunch" and imports the file again
- **THEN** "Work" from 12:00 to 12:30 is added

### Requirement: Overlaps within the file
Imported records of different activities that overlap each other SHALL be kept, because SimpleTimeTracker can track several at a time. Records of the same activity that overlap SHALL become one record over the time of both.

#### Scenario: Different activities
- **WHEN** the file has "Travel" from 08:00 to 09:00 and "Reading" from 08:30 to 09:00
- **THEN** both are imported with these times

#### Scenario: Same activity
- **WHEN** the file has "Work" from 09:00 to 11:00 and "Work" from 10:00 to 12:00
- **THEN** one record of "Work" from 09:00 to 12:00 is imported

#### Scenario: One after the other
- **WHEN** the file has "Work" from 09:00 to 10:00 and "Work" from 10:00 to 11:00
- **THEN** both are imported as separate records

### Requirement: Records that cannot be imported
A record SHALL be left out and counted if its times cannot be read, its end is before its start, its activity is missing or has no name, or it ends in the future. One such record SHALL NOT prevent the import of the others.

#### Scenario: Damaged row
- **WHEN** one of 100 records has an unreadable start
- **THEN** 99 records can be imported, and the preview shows "Cannot be read" with 1

#### Scenario: End in the future
- **WHEN** a record in the file ends after the current minute
- **THEN** it is left out, and the preview shows "In the future" with 1

### Requirement: Preview before importing
Nothing SHALL be written before the user confirms. The preview SHALL show "Records to add" with their number, "From {date} to {date}", and the activities to add by name with their colour and icon under "New activities". The button SHALL be "Import".

#### Scenario: Preview
- **WHEN** a file with 1200 records from 1 March 2025 to 5 February 2027 is read and one of its activities is new
- **THEN** the preview shows "Records to add" with 1200, "From 1 March 2025 to 5 February 2027", the new activity, and "Import"

#### Scenario: Leave the preview
- **WHEN** the user goes back from the preview
- **THEN** the settings are shown and nothing was imported

#### Scenario: Nothing to add
- **WHEN** neither a record nor an activity of the file would be added
- **THEN** the view shows "Nothing to import", "Everything in this file is already in the app, or cannot be imported.", what is left out, and "Back"

### Requirement: Say which records change
Under "Not imported as they are" the preview SHALL show each of these and the following texts with its number of records, unless that is zero.

| Case | Text |
| --- | --- |
| Shortened or split | "Shortened, time partly tracked already" |
| Completely covered | "Left out, time tracked already" |
| Same activity overlaps | "Merged with a record of the same activity" |
| Repeated local time | "Time occurs twice, may be an hour off" |

#### Scenario: Record split
- **WHEN** one record of the file is split by a record in the app
- **THEN** the preview shows "Shortened, time partly tracked already" with 1

#### Scenario: Everything is taken over
- **WHEN** all numbers are zero
- **THEN** "Not imported as they are" is not shown

### Requirement: Say what is left out
These texts SHALL stand in the same list, in this order after the others.

| Case | Text |
| --- | --- |
| Same minute | "Shorter than a minute" |
| Ends later than now | "In the future" |
| Damaged | "Cannot be read" |
| Has a comment | "Comment is not imported" |
| Has tags | "Tags are not imported" |

#### Scenario: Comments and tags
- **WHEN** 12 records in the file have a comment and 30 have tags
- **THEN** the preview shows "Comment is not imported" with 12 and "Tags are not imported" with 30

### Requirement: Say what a file never contains
The preview SHALL always say "Categories, goals and settings are not imported. An activity that is still running in SimpleTimeTracker is not in its files."

#### Scenario: Preview of a backup
- **WHEN** the preview of a backup is shown
- **THEN** it contains this text

### Requirement: Import completely or not at all
After the user confirms, all activities and records of the preview SHALL be written together. If that fails, nothing SHALL be written, and the app SHALL say "The import failed. Nothing was changed." Leaving the view SHALL NOT interrupt an import.

#### Scenario: Import succeeds
- **WHEN** the user confirms a preview with 1200 records and 3 new activities
- **THEN** the view shows "Import finished", "Records added" with 1200, "Activities added" with 3, and "Done", which returns to the settings
- **AND** the day view shows the imported records on their days

#### Scenario: App ended during the import
- **WHEN** the system ends the app while the import is being written
- **THEN** either everything of the preview has been imported or nothing

### Requirement: Data changed since the preview
If the import would by now have another result than the one shown, nothing SHALL be written. The app SHALL show the new preview with "Your records have changed in the meantime. Importing now does this:"

#### Scenario: Selection undone after the preview
- **WHEN** the preview was calculated with an activity just started, and the user undoes that start and then confirms, and this frees time for an imported record
- **THEN** nothing is written and the new preview is shown

### Requirement: File cannot be read
If the file cannot be opened or read to its end, the app SHALL show "The file could not be read", "Choose it again in the settings." and "Back". Nothing SHALL be imported from a part of a file.

#### Scenario: File is gone
- **WHEN** the file was deleted before it is read
- **THEN** the app shows "The file could not be read"

#### Scenario: App restored after it was ended in the background
- **WHEN** Android ended the app during the preview and no longer allows it to read the file
- **THEN** the app shows "The file could not be read"
