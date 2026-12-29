# Spec Delta

## ADDED Requirements

### Requirement: Look of the widgets
Widgets SHALL use the colours, type and activity symbols of this specification, follow the light and dark setting of the system without the app running, and not use dynamic colour. Their background SHALL be `surface`, with the corners that the launcher gives to widgets and 12 dp padding.

#### Scenario: Change of theme
- **WHEN** the system changes from light to dark while the app is not running
- **THEN** the background of the widgets changes from `#F8F8F8` to `#121212`, and the symbols to their dark shades

### Requirement: Rows of the activity widget look like those of the track screen
A row of the widget "Activities" SHALL be at least 56 dp high, on `surfaceContainer` with `medium` corners, 4 dp apart. It has the symbol at 40 dp, the name in `titleMedium` on at most two lines, "since {time}" below it in `bodyMedium`, and a play symbol at the right. A running one SHALL be on `primaryContainer` with a stop symbol.

#### Scenario: Without colours
- **WHEN** the user cannot tell the colours apart
- **THEN** a running activity is recognised by "since {time}" and its stop symbol

### Requirement: Undo in a widget
Undo in the widget SHALL look like the undo bar, on `inverseSurface` with `small` corners and "Undo" in `inversePrimary`, but without the line that gets shorter. It SHALL be at the bottom edge and take its space from the list above. Its text SHALL have at most two lines, so that "Undo" is always visible.

#### Scenario: Undo offered
- **WHEN** undo is offered in the light theme
- **THEN** its background is `#303030`, and no row is covered or moved

#### Scenario: Long name in the smallest size
- **WHEN** the widget has 2 × 2 cells and an activity with a name of 80 characters was started
- **THEN** the end of the name is cut off, and "Undo" can be selected

### Requirement: Rows of the overview widget
The head of the overview SHALL have "Today" in `titleLarge` with "as of {time}" in `bodyMedium` below, and at the right the button in `primary`. Entries and totals SHALL be at least 48 dp high with symbols at 32 dp. A running entry SHALL be on `primaryContainer`. A total SHALL have a bar as in the day view. "Untracked" SHALL have its dashed symbol and `onSurfaceVariant`.

#### Scenario: Running entry
- **WHEN** "Work" is running
- **THEN** its entry is on `primaryContainer`, and its end is "now"

### Requirement: Low overview
If the overview is too low for a whole entry below its head, the head SHALL be one line instead: "as of {time}", spoken with "Today", and the button as an icon. An entry SHALL then have its name in one line beside the symbol, with the times and the duration below.

#### Scenario: Head at the largest font
- **WHEN** the overview has 3 × 2 cells and the font size of the system is 200 %
- **THEN** its head shows "as of 13:10" and an icon that is spoken as "Show totals"

### Requirement: Sizes of the widgets
The widget "Activities" SHALL be placed with 2 × 3 cells (width × height), and the overview with 4 × 3. Both SHALL be resizable down to 2 × 2 and 3 × 2 cells. At every size and at a font size of 200 %, no text SHALL be cut off except long names, and every control SHALL be at least 48 dp high and wide.

#### Scenario: Largest font in the smallest size
- **WHEN** the overview has 3 × 2 cells and the font size of the system is 200 %
- **THEN** the latest entry is visible as a whole, with its times and its duration below each other

### Requirement: Screen to choose activities
The screen "Choose activities" SHALL have back, its title and "Save" as a text button in the top bar. Its rows SHALL be at least 56 dp high with a checkbox, the symbol at 40 dp and the name in `bodyLarge`. The whole row SHALL switch the checkbox.

#### Scenario: Many activities
- **WHEN** there are more activities than fit on the screen
- **THEN** the rows scroll and "Save" stays visible
