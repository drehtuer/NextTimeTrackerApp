# Spec Delta

## ADDED Requirements

### Requirement: Rows about the app
In the settings, "About" SHALL follow "Data" after a divider. Its rows SHALL look like the rows for import and export. "Version" SHALL have the version at the right, in `bodyMedium` and `onSurfaceVariant`, or below the license if they do not fit side by side.

#### Scenario: Large font
- **WHEN** the version does not fit beside the license
- **THEN** it is below the license, and both can be read completely

### Requirement: Link in the settings
The address of "Source code" SHALL be in `primary` and underlined. At the right of the row SHALL be the Material Symbol `open_in_new` at 24 dp in `onSurfaceVariant`, which is read aloud as "Opens in the browser". The message that no app can open the link SHALL look like an error of a field.

#### Scenario: Link without colours
- **WHEN** the user cannot tell the colours apart
- **THEN** the link is recognised by its line and its symbol
