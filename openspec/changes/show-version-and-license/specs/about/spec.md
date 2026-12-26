# Spec Delta

## ADDED Requirements

### Requirement: About section
The settings SHALL always end with a section "About", with the rows "Version" and "Source code".

#### Scenario: First start
- **WHEN** the settings are opened and nothing has been tracked yet
- **THEN** they end with "About", "Version" and "Source code"

### Requirement: Version and license
The row "Version" SHALL show the version name of the installed app followed by its build number, and the license as "Free software, GPL-3.0".

#### Scenario: First release
- **WHEN** the installed app has the version name 0.1.0 and the build number 1
- **THEN** the row shows "0.1.0 (build 1)" and "Free software, GPL-3.0"

### Requirement: Link to the source code
The row "Source code" SHALL show "github.com/drehtuer/NextTimeTrackerApp". Selecting it SHALL open https://github.com/drehtuer/NextTimeTrackerApp in the browser. The app SHALL NOT need a permission for this.

#### Scenario: Source code selected
- **WHEN** the user selects "Source code"
- **THEN** https://github.com/drehtuer/NextTimeTrackerApp opens in the browser

#### Scenario: No browser
- **WHEN** the user selects "Source code" and no app on the phone can open links
- **THEN** the settings show "There is no app that can open the link." below the row until they are closed or the link opens
