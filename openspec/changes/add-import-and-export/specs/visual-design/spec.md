# Spec Delta

## ADDED Requirements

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
