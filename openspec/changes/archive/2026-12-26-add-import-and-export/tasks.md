# Tasks

Tasks marked "(device)" need the Pixel 10a. Tasks marked "(owner)" need the project owner.

## 1. File formats

- [x] 1.1 (owner) (device) Write a backup and a CSV file with SimpleTimeTracker; verify that their structure matches `docs/architecture.adoc`, "Files", also for an archived activity, a mixed colour, an emoji as icon, a comment and a tag, and correct the document if it does not. The files hold private data and are not added to the repository. Checked with files of version 1.62: everything matches, also a mixed colour (as the start of a gradient), a comment and a tag. An archived activity and an emoji as icon of an activity were in no real file; the owner accepted a comparison with the source code of version 1.63 instead, which matches

## 2. Reading and writing files (`:domain`)

- [x] 2.1 Implement the CSV codec (design D8); verify with unit tests of quotes, commas, line breaks in values, byte order mark, all three line endings, an unclosed quote, and a round trip of special characters
- [x] 2.2 Implement reading a backup into `ImportFile` (design D1), including unknown rows, additional and missing columns, records without an activity, and counts of comments and tags, also tags of old files; verify with unit tests of the `data-import` scenarios for backups
- [x] 2.3 Implement reading a CSV file into `ImportFile`, with the three time formats, clock changes (design D4) and the time zone as a parameter (design D9); verify with unit tests of the matching scenarios in Europe/Berlin
- [x] 2.4 Implement recognising the format; verify with unit tests of a backup, a CSV file with and without a header, an empty file and binary data
- [x] 2.5 Implement writing the records as CSV; verify with unit tests of the `data-export` scenarios for content, times and format

## 3. Importing and exporting (`:domain`, `:data`)

- [x] 3.1 Implement `planImport`: matching activities, merging, cutting and all numbers of the preview (design D3); verify with unit tests of the scenarios, and with a randomised test that no existing record changes, that records of the same activity never overlap, and that a second import adds nothing
- [x] 3.2 Add `insertRecords` to `TrackerTransaction`, `RoomTrackerStore` and the fake (design D6); verify with a Robolectric test that a failure in the middle writes nothing
- [x] 3.3 Implement `Importing` with `plan` and `run` (design D2); verify with unit tests that it settles a pending selection, also when it refuses the plan, refuses a plan that is out of date, and writes activities and records together
- [x] 3.4 Implement `Exporting`, with the pending selection applied; verify with unit tests that it leaves the selection pending and leaves out running records

## 4. Import screen (`:app`)

- [x] 4.1 Implement the mapping of colours and icons; verify with unit tests of every row in the tables of the `data-import` spec, mixed colours, unknown numbers, unknown icons and emoji, and that every result is a key of the app
- [x] 4.2 Add `Documents` for reading and writing files, with a fake (design D5), and add it with `Importing` and `Exporting` to `ScreenServices`; verify with a Robolectric test of reading, writing, replacing a longer file, a file that cannot be opened, and that streams are used off the main thread
- [x] 4.3 Implement `ImportModel` (design D7); verify with a test for every combination of state, event and condition, that every state can be reached and left, and that only `Done` survives the end of the process
- [x] 4.4 Add `Import` to `Navigation` and to the saved stack; verify with the existing tests of every event on every possible stack
- [x] 4.5 Implement the import screen; verify with Compose tests of the preview, nothing to add, changed data, success and both failures, and with the existing layout tests at 200 % font size and for touch targets

## 5. Settings (`:app`)

- [x] 5.1 Add the section "Data" with import and export, the file pickers and the result of the export; verify with Compose tests of choosing a file, leaving the picker, the suggested name, success, failure, and no finished records
- [x] 5.2 Remove import and export from the planned changes in `README.adoc` and name them in the status; verify that it renders without a warning

## 6. Checks with real data

- [x] 6.1 (owner) (device) Export a backup and a CSV file from SimpleTimeTracker and import each into an app without records; verify that the numbers of records and activities match and that some days agree in both apps. The files hold private data and are not added to the repository
- [x] 6.2 (device) Import the largest file available; verify that the screen stays responsive, and note the time it takes. Measured with a CSV file of 2053 records (127 KiB), debug build: about 0.65 s until the preview, about 0.55 s for the import, main thread never busy for more than 50 ms at once
- [x] 6.3 (device) Import the same file again after tracking for a while; verify that nothing is added and nothing has changed
- [x] 6.4 (device) Export and open the file in a spreadsheet; verify umlauts, dates and the sum of the minutes for one day. Checked with 2049 records in LibreOffice Calc 24.2 and 26.2: everything is correct, but Calc reads the times as text unless "Detect special numbers" is ticked in its import dialog, which `README.adoc` says. Not checked in Excel

## Workflow follow-up

- Run openspec-verify-architecture before archiving.
- Archive the change once it is merged and checked on the phone (`openspec archive add-import-and-export`).
