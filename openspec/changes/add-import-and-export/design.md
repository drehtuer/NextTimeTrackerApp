# Design

## Context

See proposal.md for the motivation. The import has to respect rules that already exist: names are unique, records of the same activity do not overlap, and records are whole minutes. `docs/architecture.adoc` describes how these are kept.

The formats were read from the source code of SimpleTimeTracker (`BackupRepoImpl.kt`, `CsvRepoImpl.kt`, `CsvCodec.kt` and `ColorMapper.kt`, state of 20 December 2026), not from files. Task 1.1 therefore compares them with real files first.

The formats are described in `docs/architecture.adoc`, "Files".

## Goals / Non-Goals

**Goals:**

- Everything that decides something, from the characters of a file to the list of records to insert, is a pure function in `:domain`.
- Years of records can be imported without blocking the screen.

**Non-Goals:**

- A general format for exchange, or restoring from our own CSV. The file is made for spreadsheets, and our import does not accept its time format.
- Undoing an import. The preview takes its place.

## Decisions

### D1: From file to store in four steps

```mermaid
flowchart LR
    F["File"] -->|"text"| P["read<br/>backup or CSV"]
    P -->|"ImportFile"| L["match looks<br/>(:app)"]
    L -->|"ImportData"| C["planImport"]
    S["TrackerStore"] -->|"snapshot"| C
    C -->|"ImportPlan"| V["preview"]
    V -->|"confirmed"| W["plan again,<br/>write if equal"]
    W --> S
```

A file that is no backup is read as CSV. If that finds neither the header nor a record that can be read, the file is of another kind; otherwise a photo would be shown as an import without records. A zero byte near the start means the same. No text file has one, and a video would otherwise be read into memory completely before it is refused.

Both readers give the same `ImportFile`: activities with their raw colour and icon, records, and counts of what was left out. Everything after that knows only one format.

The mapping of colours and icons is a pure function in `:app`, because the keys and shades are defined there and `:domain` treats them as opaque.

*Alternative:* passing the tables to `:domain` would keep the mapping next to the reader, but would give `:domain` a second list of keys to keep up to date.

### D2: `Importing` as the fourth use case that writes

`Importing` has `plan(data)` and `run(data, plan)`, like `RecordEditing` with its plan and save. `run` settles the pending selection, plans again inside the transaction, and writes only if the plan is the one the user saw. Screens still never reach `TrackerStore`.

`plan` reads with the pending selection applied, so it normally equals the plan after settling, and a selection made shortly before does not lead to a second preview.

*Alternative:* writing the plan without checking could create overlaps if something was tracked since the preview.

### D3: Imported records only take free time

`planImport` merges overlapping records of the same activity in the file, then cuts each record by the union of all existing records. A running record blocks everything from its start on. This does not depend on the setting for several activities, so a second import finds no free time as long as the records in the app stay. If one that was there before the first import is deleted or shortened, a second import fills the time that became free. That is the same rule, and the preview shows it; preventing it would mean storing what was imported before. A second import also needs the same times: a CSV file with local times gives others in another time zone (see Risks).

Imported records of different activities may overlap each other also while one activity is tracked at a time. Such records exist already after the setting was turned off, and every reader copes with them.

Because records are sorted by start, cutting is a single pass over both lists.

*Alternatives:* `planSave` for each record would let imported records win, which the owner decided against, and compares each one with all others. Importing only into an empty app would be simpler, but fails as soon as the app was tried out.

### D4: Local times in CSV

SimpleTimeTracker writes local times without a time zone by default. They are read in the phone's current zone, which the preview names. A repeated time takes the first occurrence, and an end the second if only that is after the start. Records in that hour can be an hour off, so the preview counts them; the backup does not have this problem.

*Alternative:* the column with the duration could decide between the two in many cases, but it is a second source of truth for an hour a year.

### D5: Files through the Storage Access Framework

`OpenDocument` with `*/*` and `CreateDocument` with `text/csv`. Backup files have no MIME type of their own, so a filter would hide them. A thin interface `Documents` in `:app` opens a stream for reading or writing, and is faked in tests. It truncates a file when writing (mode `wt`), because the user can choose to replace an existing one. No permission is needed, and the app does not keep access to the file.

`Documents` runs the code that uses the stream on a background dispatcher, because `ScreenServices` runs on the main thread. Reading and parsing are therefore one step, and no screen has to remember to change the thread. The export (`Exporting`) takes one snapshot, then writes the file outside of the transaction.

*Alternative:* `Documents` in `:domain`, with `Importing` reading the file itself, would hide the steps from the screen. But `:domain` cannot match the colours and icons that come between reading and planning (D1).

### D6: Inserting many records

`TrackerTransaction` gets `insertRecords(records)`, which Room carries out as one statement executed repeatedly. The single `insertRecord` would do as well, but switches between coroutines for each of tens of thousands of records. Existing records are read with `records(range)` over the whole time.

### D7: A screen for the import, none for the export

`Import` is a new screen on top of `Settings`, opened with the address of the chosen file. Its states are held by `ImportModel`, a class without Compose types, as `RecordEditor` does for the record form.

The states and transitions are in `docs/architecture.adoc`, "Inside the import screen". They are kept out of the navigation stack, because the stack is saved as text and a plan with thousands of records does not belong there. After the process ends, the file is read again. Android keeps the access to a chosen file until the phone restarts, so this normally works, and leads to `Failed` if not. `Done` is saved, because reading again after a finished import would say "Nothing to import".

*Alternative:* asking for lasting access to the file would make reading it again more reliable, but the app would keep access it does not need after the import.

The export has no choices, so its result is shown in the settings.

*Alternative:* a dialog for the preview is too small for a list of new activities and up to nine numbers.

### D8: CSV without a library

Reading and writing RFC 4180 takes about a hundred lines, and a dependency would need checksums and updates. The same codec serves import and export.

### D9: The time zone is fixed when the file is read

The time zone is read from `Clock` once, together with the file, and is part of its content from then on. If it were read again when importing, travelling between preview and import would move local times that the user has already seen.

## Architecture

The lasting description is in `docs/architecture.adoc`. The implementation must follow it; a deviation is raised with the user first. Affected sections:

- "Building blocks": `Importing`, `Exporting` and `Documents`, and where colours and icons are matched.
- "Time": the time zone of imported records, and local times in CSV files.
- "Stored data": overlaps that come from an import, and the CSV file as the only way for data to leave the app.
- "Selecting and undoing": carrying out an import sends _settle_. The states do not change.
- "Screens and navigation": the screen `Import` with the transitions 17 and 18.
- "Inside the import screen": new, the state machine of `ImportModel`.
- "Interfaces between the modules": new, the guarantees of `Importing` and `Documents`.
- "Files": new, the formats that are read and written.

## Risks / Trade-offs

- [The formats were taken from source code, and a later version may change them] → Unknown rows and additional columns are ignored, damaged rows are counted in the preview, task 1.1 compares the formats with real files before the readers are built, and task 6.1 checks the import itself.
- [An import cannot be undone, and activities with records cannot be deleted] → The preview shows every new activity and all numbers before anything is written.
- [After the import, gaps between old records are shown as untracked, because the first record is now years earlier] → This is what the day view specifies, and it is correct: nothing was tracked there.
- [A large file takes a noticeable time] → Progress is shown, and the import runs on if the user leaves the screen. Task 6.2 measures it on the phone.
- [If Android recreates the screen while an import is being written, the screen reads the file again and then says "Nothing to import" instead of "Import finished"] → Accepted. It is rare, the message is true, and the data is complete.
- [A CSV file with local times that is imported again in another time zone adds its records a second time, moved by the difference, wherever nothing was tracked] → Accepted. The preview names the time zone and the number of records before anything is written, and a backup has no local times.
- [A name that starts with `=` is a formula for a spreadsheet] → Accepted. The names come from the user, and a changed name would be wrong in every other program.
- [German spreadsheets may expect semicolons] → Commas are the standard, and LibreOffice and Excel let the user choose when importing.
