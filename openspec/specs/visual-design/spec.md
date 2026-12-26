# visual-design Specification

## Purpose

The look of every screen: themes, colours, type, shapes, activity colours and icons, components and the app icon. It is based on Cloudsync, the design system the other Next apps use. The mock-ups are at https://claude.ai/artifact/2VRUTbD1NCeieTyVDLwC4W (private to the project owner); this specification is complete without them.

## Requirements

### Requirement: Light and dark theme
The app SHALL follow the light and dark setting of the system. It SHALL use exactly the colours of this specification and SHALL NOT use dynamic colour.

#### Scenario: Dark system setting
- **WHEN** the system is set to dark
- **THEN** the background of every screen is `#121212`

#### Scenario: Other wallpaper
- **WHEN** the user changes the wallpaper
- **THEN** every colour in the app stays the same

### Requirement: Accent colour roles
The accent roles SHALL have these values.

| Role | Light | Dark |
| --- | --- | --- |
| `primary` | `#00639B` | `#99CBFF` |
| `onPrimary` | `#FFFFFF` | `#003354` |
| `primaryContainer` | `#CFE5FF` | `#004A76` |
| `onPrimaryContainer` | `#001D33` | `#CFE5FF` |
| `secondary` | `#8A5100` | `#FFB870` |
| `onSecondary` | `#FFFFFF` | `#4A2800` |
| `secondaryContainer` | `#FFDCBE` | `#693C00` |
| `onSecondaryContainer` | `#2C1600` | `#FFDCBE` |

#### Scenario: Filled button in light
- **WHEN** "Save" is shown on the record form in the light theme
- **THEN** its fill is `#00639B` and its label `#FFFFFF`

### Requirement: Surface colour roles
The surface roles SHALL have these values.

| Role | Light | Dark |
| --- | --- | --- |
| `background`, `surface` | `#F8F8F8` | `#121212` |
| `onBackground`, `onSurface` | `#1B1B1B` | `#E6E6E6` |
| `surfaceContainer` | `#EDEDED` | `#1E1E1E` |
| `surfaceContainerHigh` | `#E4E4E4` | `#2A2A2A` |
| `surfaceVariant` | `#E2E2E2` | `#303030` |
| `onSurfaceVariant` | `#474747` | `#C6C6C6` |

#### Scenario: Entry in light
- **WHEN** an entry of the day is shown in the light theme
- **THEN** its background is `#EDEDED`

### Requirement: No tinted surfaces
`surfaceContainerLowest` and `surfaceContainerLow` SHALL equal `surface`, and `surfaceContainerHighest` SHALL equal `surfaceContainerHigh`, so that no tinted default of Material shows up.

#### Scenario: Component with a default surface
- **WHEN** a Material component uses `surfaceContainerLow` in the light theme
- **THEN** its background is `#F8F8F8`

### Requirement: Outline and inverse colour roles
The outline and inverse roles SHALL have these values.

| Role | Light | Dark |
| --- | --- | --- |
| `outline` | `#767676` | `#929292` |
| `outlineVariant` | `#C6C6C6` | `#474747` |
| `inverseSurface` | `#303030` | `#E6E6E6` |
| `inverseOnSurface` | `#F1F1F1` | `#303030` |
| `inversePrimary` | `#99CBFF` | `#00639B` |

#### Scenario: Undo in light
- **WHEN** undo is offered in the light theme
- **THEN** its background is `#303030`, its text `#F1F1F1` and "Undo" `#99CBFF`

### Requirement: Error colour roles
The error roles SHALL have these values.

| Role | Light | Dark |
| --- | --- | --- |
| `error` | `#A3161A` | `#FF8E84` |
| `onError` | `#FFFFFF` | `#690005` |
| `errorContainer` | `#FFDAD6` | `#93000A` |
| `onErrorContainer` | `#410002` | `#FFDAD6` |

#### Scenario: Error in dark
- **WHEN** a form shows an error in the dark theme
- **THEN** the message is `#FF8E84`

### Requirement: Values come from the theme
Screens SHALL take colours, type and shapes only from the theme, never from values of their own.

#### Scenario: Error message
- **WHEN** a screen shows an error
- **THEN** its colour is `error` of the current theme

### Requirement: Title styles
The app SHALL use the system font, with sizes in sp. Titles SHALL have these styles.

| Typography slot | Size / line height in sp | Weight | Used for |
| --- | --- | --- | --- |
| `displaySmall` | 36 / 44 | 400 | time input |
| `headlineSmall` | 24 / 32 | 400 | dialogs, empty screens |
| `titleLarge` | 18 / 24 | 500 | top bar, bottom sheet |
| `titleMedium` | 16 / 24 | 500 | names and durations in lists |

#### Scenario: Dialog title
- **WHEN** a dialog is shown
- **THEN** its title is 24 / 32 at weight 400

### Requirement: Text and label styles
Text and labels SHALL have these styles.

| Typography slot | Size / line height in sp | Weight | Used for |
| --- | --- | --- | --- |
| `bodyLarge` | 16 / 24 | 400 | fields, settings |
| `bodyMedium` | 14 / 20 | 400 | times, explanations, errors |
| `labelLarge` | 14 / 20 | 500 | buttons |
| `labelMedium` | 12 / 16 | 500 | labels of fields and sections, "Running" |

#### Scenario: Times of an entry
- **WHEN** the start and end of an entry are shown
- **THEN** they are 14 / 20 at weight 400

### Requirement: Tabular figures
Times and durations SHALL use tabular figures (`tnum`).

#### Scenario: Durations in a list
- **WHEN** two entries last "1 h 11 min" and "4 h 44 min"
- **THEN** their digits have the same width

### Requirement: Shapes and spacing
Corners SHALL have these radii. Spacing SHALL be on a grid of 4 dp, with 16 dp at the sides of a screen.

| Shape slot | Radius | Used for |
| --- | --- | --- |
| `small` | 8 dp | fields, time buttons, undo, "Running" |
| `medium` | 12 dp | entries, activities, notes |
| `extraLarge` | 28 dp | dialogs, top of the bottom sheet |
| full | round | buttons, activity symbols |

#### Scenario: Dialog
- **WHEN** a dialog is shown
- **THEN** its corners have a radius of 28 dp

### Requirement: Contrast
Text SHALL have a contrast of at least 4.5:1 on its background, and edges of controls and activity colours at least 3:1. Disabled controls are exempt.

#### Scenario: Activity colours
- **WHEN** the icon of an activity is shown on any activity colour, in light or dark
- **THEN** the icon has a contrast of at least 4.5:1 on the colour
- **AND** the colour has a contrast of at least 3:1 on every surface it is used on

### Requirement: Activity colours, first row
The first six colours a user can choose for an activity SHALL be these, in this order.

| Key | Light | Dark |
| --- | --- | --- |
| `blue` | `#1276C7` | `#5595EE` |
| `cyan` | `#02546D` | `#48A6C7` |
| `teal` | `#00655E` | `#74E3C8` |
| `green` | `#2A8449` | `#97EAA1` |
| `olive` | `#3E450D` | `#A1AC4B` |
| `gold` | `#8D7118` | `#E2BF49` |

#### Scenario: Change of theme
- **WHEN** an activity has the colour `teal` and the system changes from light to dark
- **THEN** its symbol changes from `#00655E` to `#74E3C8`

### Requirement: Activity colours, second row
The other six colours a user can choose for an activity SHALL be these, in this order.

| Key | Light | Dark |
| --- | --- | --- |
| `orange` | `#9C4300` | `#D87D2C` |
| `brown` | `#6E4A3A` | `#BA8A5E` |
| `pink` | `#B8437F` | `#E3729C` |
| `plum` | `#9B5CA0` | `#EEBAFB` |
| `violet` | `#5C4295` | `#B6ACFE` |
| `slate` | `#31383F` | `#9FBACB` |

#### Scenario: Number of colours
- **WHEN** the user opens the form for an activity
- **THEN** exactly 12 colours are offered

### Requirement: Use of activity colours
Activity colours SHALL only be used for the symbol of an activity, its bar in the totals and the choices in the activity form, never for text. The icon on a colour SHALL be `#FFFFFF` in light and `#1B1B1B` in dark. The name SHALL be shown next to the symbol, because some colours look similar with a colour vision deficiency.

#### Scenario: Entry of an activity
- **WHEN** an entry of "Sleep" is shown
- **THEN** its symbol has the colour of "Sleep", and its name has `onSurface`

### Requirement: Keys of colours and icons are permanent
The app stores the key of a colour or icon with each activity. A key SHALL NOT be renamed or removed.

#### Scenario: Later version of the app
- **WHEN** a later version changes the shade of `blue`
- **THEN** activities with the key `blue` show the new shade

### Requirement: Activity icons
The user SHALL be able to choose one of 42 icons for an activity, in the order of the following requirements. They are Material Symbols Rounded, weight 400, unfilled, 24 dp.

#### Scenario: Number of icons
- **WHEN** the user opens the form for an activity
- **THEN** exactly 42 icons are offered, starting with `label` and ending with `nature`

### Requirement: Activity icons for work
The first icons SHALL be these.

| Key | Material Symbol |
| --- | --- |
| `label` | `label` |
| `work` | `work` |
| `computer` | `computer` |
| `meeting` | `groups` |
| `call` | `call` |
| `mail` | `mail` |
| `study` | `school` |
| `reading` | `menu_book` |
| `writing` | `edit_note` |
| `planning` | `event_note` |

#### Scenario: Meetings
- **WHEN** the user chooses the icon `meeting`
- **THEN** the activity shows the symbol `groups`

### Requirement: Activity icons for home
The next icons SHALL be these.

| Key | Material Symbol |
| --- | --- |
| `sleep` | `bedtime` |
| `restaurant` | `restaurant` |
| `cooking` | `skillet` |
| `coffee` | `coffee` |
| `housework` | `cleaning_services` |
| `laundry` | `local_laundry_service` |
| `shopping` | `shopping_cart` |
| `repairs` | `handyman` |
| `money` | `payments` |

#### Scenario: Sleep
- **WHEN** the user chooses the icon `sleep`
- **THEN** the activity shows the symbol `bedtime`

### Requirement: Activity icons for travel and sport
The next icons SHALL be these.

| Key | Material Symbol |
| --- | --- |
| `walking` | `directions_walk` |
| `cycling` | `directions_bike` |
| `car` | `directions_car` |
| `train` | `train` |
| `flight` | `flight` |
| `gym` | `fitness_center` |
| `running` | `directions_run` |
| `swimming` | `pool` |
| `meditation` | `self_improvement` |

#### Scenario: Cycling
- **WHEN** the user chooses the icon `cycling`
- **THEN** the activity shows the symbol `directions_bike`

### Requirement: Activity icons for leisure and people
The last icons SHALL be these.

| Key | Material Symbol |
| --- | --- |
| `music` | `music_note` |
| `podcast` | `headphones` |
| `film` | `movie` |
| `games` | `sports_esports` |
| `art` | `palette` |
| `photos` | `photo_camera` |
| `family` | `family_restroom` |
| `child` | `child_care` |
| `friends` | `diversity_3` |
| `health` | `medical_services` |
| `shower` | `shower` |
| `garden` | `potted_plant` |
| `pets` | `pets` |
| `nature` | `park` |

#### Scenario: Garden
- **WHEN** the user chooses the icon `garden`
- **THEN** the activity shows the symbol `potted_plant`

### Requirement: Activity symbol
An activity SHALL be shown as a circle in its colour with its icon at 60 % of the size: 40 dp in lists, 32 dp in totals, fields and effects, and 56 dp in the activity form. "Untracked" SHALL have a transparent circle with a dashed 2 dp edge in `outline` and an icon in `onSurfaceVariant`.

#### Scenario: Untracked time
- **WHEN** untracked time is shown next to activities
- **THEN** its symbol has a dashed edge and none of the activity colours

### Requirement: Top bars
Top bars SHALL be at least 64 dp high. On the day view, the bar has the previous day, the day with its date below, the next day, activities and settings. On the other screens, it has back, the title in `titleLarge`, and at the right "New" or "Save" as a text button where the screen has it.

#### Scenario: Activity form
- **WHEN** the activity form is shown
- **THEN** "Save" is at the right of the top bar

### Requirement: Entries
Entries SHALL be at least 64 dp high whatever their duration, on `surfaceContainer` with `medium` corners, 4 dp apart. They show the symbol, the name in `titleMedium` with the times in `bodyMedium` below, and the duration in `titleMedium` at the right. A note about midnight is a third line.

#### Scenario: Entry of one minute
- **WHEN** one entry lasts 1 minute and another one 8 hours
- **THEN** both have the same height

### Requirement: Running and untracked entries
A running entry SHALL have a 2 dp edge in `primary` and "Running" in `onPrimaryContainer` on `primaryContainer`. An "Untracked" entry SHALL be transparent, with a dashed 2 dp edge in `outline`, text in `onSurfaceVariant` and a plus sign at the right.

#### Scenario: Without colours
- **WHEN** the user cannot tell the colours apart
- **THEN** a running entry is recognised by "Running", and untracked time by its dashed edge and its name

### Requirement: Entries and totals switch
"Entries" and "Totals" SHALL be segmented buttons 48 dp high, the selected one in `primaryContainer` with a check mark. "Add" SHALL be a text button at the right of the same row.

#### Scenario: Totals selected
- **WHEN** the totals are shown
- **THEN** "Totals" has a check mark and "Entries" has none

### Requirement: Rows of the totals
A total SHALL show the symbol, the name in `bodyLarge`, the duration in `titleMedium` and a bar 6 dp high in the activity colour on `surfaceContainerHigh`, with a length relative to the longest total. The bar of "Untracked" SHALL have a dashed edge and no colour.

#### Scenario: Half as long
- **WHEN** "Work" has 8 hours, the longest total, and "Sleep" 4 hours
- **THEN** the bar of "Sleep" is half as long as the one of "Work"

### Requirement: Undo bar
Undo SHALL be offered in a bar on `inverseSurface` with `small` corners, above the bottom edge of the screen or the bar that shows what is running. It SHALL take its space from the content above and cover nothing. A line 3 dp high in `inversePrimary` SHALL get shorter until the undo time is over.

#### Scenario: Undo on the day view
- **WHEN** undo is offered on the day view
- **THEN** it is above the bar that shows what is running, and covers neither this bar nor an entry

#### Scenario: Animations turned off
- **WHEN** animations are turned off in the system
- **THEN** the undo bar has no line

### Requirement: Rows of the track screen
Activities on the track screen SHALL look like entries, with a play symbol at the right. A running one SHALL be on `primaryContainer`, with a stop symbol and "Stop". Names SHALL take at most two lines.

#### Scenario: Long name
- **WHEN** the name of an activity needs more than two lines
- **THEN** two lines are shown and the rest is cut off with "…"

### Requirement: Fields and errors
Fields SHALL be outlined, 56 dp high, with `small` corners and their label in the edge. A field with an error SHALL have a 2 dp edge in `error`, and below it an error symbol and the message in `bodyMedium`, both in `error`.

#### Scenario: Error without colours
- **WHEN** the user cannot tell the colours apart
- **THEN** an error is recognised by its symbol and its message

### Requirement: Controls of the record form
The four time buttons SHALL have the same width, 48 dp height, an edge in `outline` and labels in `primary`. At the bottom of the form, "Delete" SHALL be a text button in `error`, with "Save" as a filled button over the rest of the width.

#### Scenario: New record
- **WHEN** the form shows a new record
- **THEN** "Save" takes the whole width

### Requirement: Dialogs and activity chooser
Dialogs SHALL be on `surfaceContainerHigh`, with text buttons at the right; those that delete or discard SHALL be in `error`. An activity for a record SHALL be chosen in a bottom sheet with rows 56 dp high and a check mark for the current one. In the list of effects, an arrow SHALL be in front of what remains of a record.

#### Scenario: Many effects
- **WHEN** a dialog shows more effects than fit on the screen
- **THEN** the effects scroll, and the buttons stay visible

### Requirement: Empty screens
A screen without content SHALL show, centred, a symbol in a circle of 72 dp on `surfaceContainerHigh`, a title in `headlineSmall`, a text in `bodyLarge`, and a filled button if there is something to do.

#### Scenario: No activities yet
- **WHEN** the day view is shown without any activity
- **THEN** "Create activity" is a filled button below the text

### Requirement: Choices in the activity form
The activity form SHALL show the symbol with the chosen colour and icon next to the name, the colours in 2 rows of 6 and the icons in rows of 7. The chosen colour SHALL have a ring in `onSurface` and a check mark; the chosen icon SHALL be on the chosen colour. "Archive", "Restore" and "Delete" SHALL stay at the bottom while the rest scrolls.

#### Scenario: Other colour
- **WHEN** the user chooses `green`
- **THEN** the symbol next to the name and the chosen icon become green at once

### Requirement: Touch targets
Every touch target SHALL be at least 48 dp high and wide.

#### Scenario: Icon in the activity form
- **WHEN** the icons are shown in the activity form
- **THEN** each of them can be touched on an area of at least 48 × 48 dp

### Requirement: Large fonts
Every screen SHALL work at a font size of 200 %: content that does not fit scrolls, and no text is cut off except long names. When texts do not fit side by side, durations SHALL move below the times, dates and times one below the other, and buttons at the bottom SHALL use the full width. The time buttons then show "−15", "−5", "+5" and "+15" without "min".

#### Scenario: Largest font
- **WHEN** the font size of the system is 200 %
- **THEN** name, times and duration of every entry can be read completely

### Requirement: App icon
The app icon SHALL be an adaptive icon: a white clock face on `#00639B` with hands in `#00639B`, and the time from 12 to 4 in `#FFB870`. Everything SHALL be inside the safe zone of 66 dp. It SHALL have a monochrome layer for themed icons.

#### Scenario: Themed icons
- **WHEN** themed icons are turned on in the launcher
- **THEN** the app icon is shown in the colours of the launcher

### Requirement: Rows for import and export
In the settings, "Data" SHALL follow "Time to undo" after a divider. Its rows SHALL look like the row "Several activities at a time", without a switch: at least 72 dp high, the name in `bodyLarge` and the text below it in `bodyMedium` and `onSurfaceVariant`. A disabled row SHALL have both at 38 % opacity. The message of a failed export SHALL look like an error of a field.

#### Scenario: Export failed
- **WHEN** a file could not be written
- **THEN** the message below "Export as CSV" has an error symbol and is in `error`

### Requirement: Import screen
The import screen SHALL have the title "Import". Numbers SHALL stand at the right of their text, in `bodyLarge` with tabular figures. New activities SHALL have their symbol at 32 dp. "Import" and "Done" SHALL be filled buttons over the whole width that stay at the bottom while the rest scrolls. Errors and "Nothing to import" SHALL look like an empty screen.

#### Scenario: Many new activities
- **WHEN** the preview has more new activities than fit on the screen
- **THEN** the list scrolls and "Import" stays visible

#### Scenario: File is being read or imported
- **WHEN** reading or importing takes longer than half a second
- **THEN** a circular progress indicator in `primary` is shown, with "Reading the file" or "Importing"
