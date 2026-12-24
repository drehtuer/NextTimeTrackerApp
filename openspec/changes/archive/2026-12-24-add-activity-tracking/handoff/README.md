# Design handoff: activity tracking on Cloudsync

The visual design for tasks 6.3 and 7.1 to 7.8. It answers [the design handover](../../../../../docs/design-handover.adoc).

- **Mock-ups:** the [NextTimeTracker design](https://claude.ai/artifact/2VRUTbD1NCeieTyVDLwC4W) canvas shows every state in light and dark. Each frame is named after the ID of its state, such as `RECORD-9a`; a letter marks variants. Day, Track and the record form are also shown at a font size of 200 %.
- **Design system:** [Cloudsync](https://claude.ai/artifact/X3aFsDXLL1qTFopup2nsA4), without new colours apart from the activity colours below.
- **Files:** [`res/`](res/) can be copied into `app/src/main/res/`; [`svg/`](svg/) holds the app icon as SVG.

The canvas is private to its owner until it is shared. Where it and this document disagree, this document wins.

## Answers to the questions of the handover

| Question | Decision | Reason |
| --- | --- | --- |
| From a wrong time to a corrected one | Tap the entry, change the time with one of four buttons or by typing it, save. A shift of 5 or 15 minutes takes 3 taps, plus one if other records are affected. | Most corrections are small, so they need no dialog. |
| The usual case: "Work" runs at 13:10, lunch began at 12:00 | "Switch", "Lunch", back; then tap "Lunch", tap the start time, type 12:00, "Set time", "Save", "Save". 8 taps and the typing. | See [Open question](#open-question). |
| Entries and totals | Two views of the same day, behind a switch at the top: "Entries" and "Totals". The app always starts with "Entries". | Both are visible without scrolling past the other, and entries come first. |
| Height of an entry | Always the same, whatever its duration. | A record of 1 minute is as easy to tap as one of 8 hours. |
| Where undo is shown | In a bar of its own above the bottom of the screen. It takes its space from the list and covers nothing. | It is far from the back button and moves no control. |
| Entering a date and a time | Material's date picker, and Material's time input with the keyboard. Below each time are the buttons −15, −5, +5 and +15 minutes. | Quick for small shifts, exact for all others. |
| New record with free times | The dates are those of the day that is shown. The times are empty. | A guessed time is easily saved by mistake. |
| Archive, restore, delete | At the bottom of the activity form, with icon and text. "Save" is at the top right. | The keyboard covers the bottom while a name is typed. Rare actions are kept apart. |
| Colour and icon of a new activity | `blue` and `label`. | Neutral, and always the same. |

## Theme

`NextTimeTrackerTheme` builds a fixed light and a fixed dark scheme from the table "Cloudsync values" in the handover. There is no dynamic colour. `surfaceContainerLowest` and `surfaceContainerLow` are set to `surface`, `surfaceContainerHighest` to `surfaceContainerHigh`, so that no default of Material with a tint shows up.

| Typography slot | Size / line height in sp | Weight | Used for |
| --- | --- | --- | --- |
| `displaySmall` | 36 / 44 | 400 | time input |
| `headlineSmall` | 24 / 32 | 400 | dialogs, empty screens |
| `titleLarge` | 18 / 24 | 500 | top bar, bottom sheet |
| `titleMedium` | 16 / 24 | 500 | names and durations in lists |
| `bodyLarge` | 16 / 24 | 400 | fields, settings |
| `bodyMedium` | 14 / 20 | 400 | times, explanations, errors |
| `labelLarge` | 14 / 20 | 500 | buttons |
| `labelMedium` | 12 / 16 | 500 | labels of fields and sections, "Running" |

Times and durations use tabular figures (`tnum`).

| Shape slot | Radius | Used for |
| --- | --- | --- |
| `small` | 8 dp | fields, time buttons, undo, "Running" |
| `medium` | 12 dp | entries, activities, notes |
| `extraLarge` | 28 dp | dialogs, top of the bottom sheet |
| full | round | buttons, activity symbols |

Spacing is on a grid of 4 dp, with 16 dp at the sides of a screen.

## Activity colours

The app stores the key. The icon on a colour is `#FFFFFF` in light and `#1B1B1B` in dark. These colours are only used for the symbol of an activity and its bar in the totals, never for text.

| Key | Light | Dark |
| --- | --- | --- |
| `blue` | `#1276C7` | `#5595EE` |
| `cyan` | `#02546D` | `#48A6C7` |
| `teal` | `#00655E` | `#74E3C8` |
| `green` | `#2A8449` | `#97EAA1` |
| `olive` | `#3E450D` | `#A1AC4B` |
| `gold` | `#8D7118` | `#E2BF49` |
| `orange` | `#9C4300` | `#D87D2C` |
| `brown` | `#6E4A3A` | `#BA8A5E` |
| `pink` | `#B8437F` | `#E3729C` |
| `plum` | `#9B5CA0` | `#EEBAFB` |
| `violet` | `#5C4295` | `#B6ACFE` |
| `slate` | `#31383F` | `#9FBACB` |

Checked: the icon has a contrast of at least 4.5:1 on its colour, and each colour at least 3:1 on every surface it is used on. The shades were chosen so that no two look the same with a red, green or blue vision deficiency; some are still similar, which is why the name is always shown next to them. There is no red, so that no activity looks like an error.

## Icons

Material Symbols Rounded, weight 400, unfilled, 24 dp, white, under the Apache License 2.0. They get their colour from the `tint` of the `Icon` that shows them. Only copy the ones that are used, so that lint does not report the others.

### Activity icons

The app stores the key. The drawable is `ic_activity_<key>`.

| Key | Material Symbol | Spoken label |
| --- | --- | --- |
| `label` | `label` | Label |
| `work` | `work` | Work |
| `computer` | `computer` | Computer |
| `meeting` | `groups` | Meeting |
| `call` | `call` | Call |
| `mail` | `mail` | Mail |
| `study` | `school` | Study |
| `reading` | `menu_book` | Reading |
| `writing` | `edit_note` | Writing |
| `planning` | `event_note` | Planning |
| `sleep` | `bedtime` | Sleep |
| `restaurant` | `restaurant` | Restaurant |
| `cooking` | `skillet` | Cooking |
| `coffee` | `coffee` | Coffee |
| `housework` | `cleaning_services` | Housework |
| `laundry` | `local_laundry_service` | Laundry |
| `shopping` | `shopping_cart` | Shopping |
| `repairs` | `handyman` | Repairs |
| `money` | `payments` | Money |
| `walking` | `directions_walk` | Walking |
| `cycling` | `directions_bike` | Cycling |
| `car` | `directions_car` | Car |
| `train` | `train` | Train |
| `flight` | `flight` | Flight |
| `gym` | `fitness_center` | Gym |
| `running` | `directions_run` | Running |
| `swimming` | `pool` | Swimming |
| `meditation` | `self_improvement` | Meditation |
| `music` | `music_note` | Music |
| `podcast` | `headphones` | Podcast |
| `film` | `movie` | Film |
| `games` | `sports_esports` | Games |
| `art` | `palette` | Art |
| `photos` | `photo_camera` | Photos |
| `family` | `family_restroom` | Family |
| `child` | `child_care` | Child |
| `friends` | `diversity_3` | Friends |
| `health` | `medical_services` | Health |
| `shower` | `shower` | Shower |
| `garden` | `potted_plant` | Garden |
| `pets` | `pets` | Pets |
| `nature` | `park` | Nature |

### Icons of the app

| Drawable | Material Symbol |
| --- | --- |
| `ic_arrow_back` | `arrow_back` |
| `ic_chevron_left` | `chevron_left` |
| `ic_chevron_right` | `chevron_right` |
| `ic_settings` | `settings` |
| `ic_activities` | `category` |
| `ic_add` | `add` |
| `ic_undo` | `undo` |
| `ic_play` | `play_arrow` |
| `ic_stop` | `stop` |
| `ic_delete` | `delete` |
| `ic_archive` | `archive` |
| `ic_unarchive` | `unarchive` |
| `ic_error` | `error` |
| `ic_calendar` | `calendar_today` |
| `ic_clock` | `schedule` |
| `ic_check` | `check` |
| `ic_expand` | `expand_more` |
| `ic_info` | `info` |
| `ic_untracked` | `more_time` |
| `ic_arrow_forward` | `arrow_forward` |
| `ic_day_before` | `first_page` |
| `ic_day_after` | `last_page` |

## Components

Every touch target is at least 48 dp. Heights are minimums; with a larger font everything grows.

| Part | Specification |
| --- | --- |
| Activity symbol | Circle in the activity colour with its icon at 60 % of the size: 40 dp in lists, 32 dp in totals, fields and effects, 56 dp in the activity form. |
| Symbol of "Untracked" | Circle of the same size, transparent, with a dashed 2 dp edge in `outline` and `ic_untracked` in `onSurfaceVariant`. |
| Top bar of Day | 64 dp: previous day, the day with its date below, next day, activities, settings. Tapping the day opens the date picker. The day is "Today", "Yesterday" or the weekday; for another year, the date contains the year. |
| Top bar of the others | 64 dp: back, title in `titleLarge`, one text button at the right ("New" with `ic_add`, or "Save"). |
| "Entries" and "Totals" | Material's segmented buttons, 48 dp, selected in `primaryContainer` with a check mark. "Add" with `ic_add` is a text button at the right of the same row. |
| Entry | 64 dp, `medium`, `surfaceContainer`, 4 dp apart, padding 12 dp. Symbol, 12 dp, name in `titleMedium` and times in `bodyMedium` `onSurfaceVariant`, duration in `titleMedium` at the right. A note about midnight is a third line with `ic_day_before` or `ic_day_after` at 16 dp. |
| Running entry | As above with a 2 dp edge in `primary`, "Running" with `ic_play` after the name in `onPrimaryContainer` on `primaryContainer`, and "now" as its end. |
| "Untracked" entry | Transparent with a dashed 2 dp edge in `outline`, all text in `onSurfaceVariant`, `ic_add` at the right. |
| Order and position | From the start of the day downwards. Today opens at the end of the list, so that the current entry is visible. |
| Totals row | 40 dp: symbol, name in `bodyLarge`, duration in `titleMedium`, and below a bar of 6 dp on `surfaceContainerHigh`. Its length is relative to the longest total. The bar of "Untracked" has a dashed edge and no colour. |
| Bar for what is running | At the bottom of Day, on every date, `surfaceContainer`, padding 12 × 16 dp: symbol, name, since when and how long, and the filled button "Switch". Without a running activity: "Nothing is running" and "Start". With several: the name of the last one "and 1 more", and "Track". It is missing only while there is no activity. |
| Undo | `inverseSurface`, `small`, 16 dp from the sides, directly above the bar for what is running or above the bottom edge. Text in `inverseOnSurface`, "Undo" with `ic_undo` in `inversePrimary`. A line of 3 dp in `inversePrimary` gets shorter until the undo time is over; if animations are turned off, it is left out. |
| Activity on Track | As an entry. At the right `ic_play`, or while it is running `ic_stop` and "Stop", with the row in `primaryContainer` and `onPrimaryContainer`. Names take at most 2 lines and are then cut off with "…". |
| Field | `OutlinedTextField` look, 56 dp, `small`, edge in `outline`. Date and time are buttons that open a dialog. |
| Time buttons | Four of the same width, 48 dp, 8 dp apart, `small`, 1 dp edge in `outline`, label in `primary`. They move date and time together over midnight. Disabled while there is no time. |
| Error | Edge of the field 2 dp in `error`; below it `ic_error` at 20 dp and the message in `bodyMedium` `error`. Errors appear after "Save" and disappear when the value is changed. "Save" is never disabled. |
| Bottom of the record form | "Delete" as a text button in `error` with `ic_delete`, and "Save" filled over the rest of the width. |
| Choosing an activity | Bottom sheet on `surfaceContainerHigh`, rows of 56 dp, a check mark for the current one, "Archived" below the name of an archived one. |
| Dialog | `AlertDialog` on `surfaceContainerHigh`, `extraLarge`, with text buttons at the right. Buttons that delete or discard are in `error`. |
| Effect on a record | Symbol, name, "Now" with the times as they are, and one line with `ic_arrow_forward` for each part that remains, or "Removed". The list scrolls if it is too long. |
| Empty screen | Centred: circle of 72 dp in `surfaceContainerHigh` with an icon of 36 dp, title in `headlineSmall`, text in `bodyLarge` `onSurfaceVariant`, and a filled button if there is something to do. |
| Activity form | Symbol of 56 dp that follows the selection, next to the name. Colours in 2 rows of 6, icons in rows of 7, each target at least 48 dp. The selected colour has a ring in `onSurface` and a check mark; the selected icon is on the activity colour. Everything but the actions scrolls. |
| Settings | Sections with a label in `labelMedium` `primary`. The switch for several activities with an explanation below; the undo time as radio buttons. |

*Large fonts:* the duration of an entry moves below its times, the switch between entries and totals gets a row of its own, date and time are one below the other, and buttons at the bottom use the full width. The time buttons show "−15" instead of "−15 min". This applies as soon as the text does not fit any more, not from a fixed font size.

*Animation:* apart from the line of the undo bar, only Material's defaults.

## Wording

`{…}` stands for a value. Durations are written "3 h", "45 min", "1 h 15 min" and "0 min", as the code does already. The repeated hour is written "02:30 summer time" and "02:30 standard time".

| Where | Text |
| --- | --- |
| Day | "Today", "Yesterday", "Entries", "Totals", "Add", "Untracked", "Running", "now" |
| Day, midnight | "Began the day before", "Continues the next day" |
| Day, no activity | "No activities yet" / "Create what you want to track, such as Work, Lunch or Sleep." / "Create activity" |
| Day, no record | "Nothing tracked yet" / "Start an activity, or add a record for something you did earlier." |
| Day, before the first record | "Before your first record" / "You started tracking on {date}." |
| Bar for what is running | "since {time} · {duration}", "{name} and {number} more", "Nothing is running", "Switch", "Start", "Track" |
| Date picker | "Choose a day", "Today", "Cancel", "Show day" |
| Undo | "Started {name}", "Switched to {name}", "Stopped {name}", "Undo" |
| Track | "Track", "New", "Running since {time} · {duration}", "Stop" |
| Track, all archived | "All activities are archived" / "Create a new one, or restore one under Activities." / "Create activity" |
| Record form | "New record", "Edit record", "Activity", "Start date", "Start time", "End date", "End time", "End", "Still running", "Set an end", "Duration", "{duration} so far", "Choose", "Save", "Delete" |
| Record form, choices | "Choose an activity", "Archived", "Start date", "End date", "Set date", "Start time", "End time", "Hour", "Minute", "Set time", "Cancel" |
| Time that occurs twice | "The clocks go back, so {time} occurs twice." / "{time} summer time" / "{time} standard time" |
| Effects | "Change other records?" / "Saving also changes these records. This cannot be undone." / "Now {times}" / "Removed" / "Cancel" / "Save" |
| Effects have changed | "Your records have changed in the meantime. Saving now does this:" |
| Discard | "Discard changes?" / "What you changed in this record is lost." / "Keep editing" / "Discard" |
| Delete a record | "Delete this record?" / "{name}, {times}, is removed from the day. This cannot be undone." / "Cancel" / "Delete" |
| Delete the running record | "Delete this record?" / "{name} has been running since {time}. Deleting the record also stops it. This cannot be undone." |
| Record is gone | "This record is gone" / "It was deleted or replaced in the meantime." / "Back to the day" |
| Activities | "Activities", "New", "Archived" |
| Activity form | "New activity", "Edit activity", "Name", "Such as Work", "Colour", "Icon", "Save", "Archive", "Restore", "Delete" |
| Activity form, in use | "{name} has records, so it can be archived but not deleted." or "{name} is running, so it can be archived but not deleted." |
| Activity form, archived | "{name} is archived." or "{name} is archived. It has records, so it cannot be deleted." |
| Delete an activity | "Delete {name}?" / "It has no records. This cannot be undone." / "Cancel" / "Delete" |
| Activity not deleted | "{name} was not deleted, because it is in use now. You can archive it instead." |
| Activity is gone | "This activity is gone" / "It was deleted in the meantime." / "Back" |
| Settings | "Settings", "Tracking", "Several activities at a time", "Time to undo", "How long you can undo after you start, switch or stop an activity.", "Off", "3 seconds", "5 seconds", "10 seconds" |
| Settings, several off | "Starting an activity stops the one that is running." |
| Settings, several on | "If you turn this off while several are running, only the one you started last keeps running." |

### Errors

| Problem | Text |
| --- | --- |
| No activity | "Choose an activity." |
| No start | "Choose a start time." |
| `END_MISSING` | "Choose an end time." |
| `END_NOT_AFTER_START` | "The end has to be after the start." |
| `START_IN_FUTURE` | "The start is in the future." |
| `END_IN_FUTURE` | "The end is in the future." |
| `START_DOES_NOT_EXIST`, `END_DOES_NOT_EXIST` | "{time} does not exist on this day. The clocks go from {time} to {time}." |
| `START_OCCURS_TWICE`, `END_OCCURS_TWICE` | "Choose which {time} you mean." Neither of the two is selected at first. |
| `EMPTY` | "Enter a name." |
| `TAKEN` | "There is already an activity with this name." |
| `TAKEN_BY_ARCHIVED` | "An archived activity has this name. You can restore it under Activities." |
| `RESERVED` | "“Untracked” is used for time without an activity. Choose another name." |

### Spoken labels

| Control | Label |
| --- | --- |
| Back | "Back" |
| Arrows on Day | "Previous day", "Next day" |
| Date on Day | "{day}, {date}. Choose a date" |
| Symbols on Day | "Activities", "Settings" |
| Entry | "{name}, {start} to {end}, {duration}", then "running", "began the day before" or "continues the next day" |
| "Untracked" entry | "Untracked, {start} to {end}, {duration}. Add a record" |
| Row on Track | "Start {name}" or "Stop {name}, running since {time}" |
| Time buttons | "Start 15 minutes earlier", "End 5 minutes later" and so on |
| "New" on Track and Activities | "New activity" |
| "Add" on Day | "Add a record" |
| Colour, icon | The key as a word, and "selected" |
| Undo bar | Announced when it appears, for example "Switched to Lunch. Undo" |

Symbols next to a name are not read out.

### Texts without a mock-up

These use the layout of a similar state: "{name} is running, so it can be archived but not deleted." looks like `ACTIVITY-2`, "This activity is gone" like `RECORD-13`, and "Choose which {time} you mean." is an error below the choice of `RECORD-8`, which shows the form after a choice was made.

## App icon

A clock face with the time that was tracked, white and orange on `primary`, in line with NextAlarm and NextRss. Everything is inside the safe zone of 66 dp. Copy `ic_launcher_background`, `ic_launcher_foreground` and `ic_launcher_monochrome` from [`res/drawable/`](res/drawable/), and [`ic_launcher.xml`](res/mipmap-anydpi/ic_launcher.xml). They replace the placeholder.

## Notes for the implementation

- The switch between entries and totals, the pickers and the bottom sheet belong to their screen and not to `Navigation`. Back closes an open picker or sheet first.
- Undo is not shown on the record form, because opening it commits the selection. It is shown on all other screens.
- The mock-ups leave out the status bar and the navigation bar. The app draws behind both.

## Open question

Should Track return to Day by itself after an activity was selected? It would save one tap in the usual case above. The design does not assume it, because it changes the screens and transitions that were agreed in `docs/architecture.adoc`.
