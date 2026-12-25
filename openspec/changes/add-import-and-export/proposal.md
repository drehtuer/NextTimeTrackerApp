# Proposal

## Why

NextTimeTracker replaces SimpleTimeTracker, but it starts empty, so years of recorded time stay behind in the old app. The recorded time also cannot leave the app, for example to evaluate it in a spreadsheet.

## What Changes

- Import activities and finished records from a file written by SimpleTimeTracker: its backup file, or its CSV file.
- Show what an import would do before anything is written: how many records and which activities are added, and everything that is changed, left out or not supported.
- Existing records are never changed by an import. Imported records only fill time in which nothing was tracked, so importing the same file twice adds nothing, unless what it added was changed, time that was tracked before has become free, some of its records were in the future, or local times are read in another time zone.
- Take over the colour, icon and archived state of activities from a backup file, matched to the app's own colours and icons.
- Export all finished records as a CSV file for spreadsheets.
- Both are opened from the settings and use Android's file picker. The app still needs no permission for the network or for storage.

Not in this change: comments, tags, categories, goals and settings of SimpleTimeTracker, which the app has no place for; files of other apps; and restoring the app from its own export. A complete backup comes with the Nextcloud change.

## Capabilities

### New Capabilities

- `data-import`: taking over activities and records from SimpleTimeTracker, with a preview and without changing existing records.
- `data-export`: writing the records to a CSV file for spreadsheets.

### Modified Capabilities

- `time-tracking`: carrying out an import also ends the undo time.
- `visual-design`: the rows for import and export in the settings, and the import screen.

## Impact

- `:domain`: reading both file formats, planning and carrying out an import, writing CSV. `TrackerStore` gets a way to insert many records at once.
- `:data`: the matching insert. The database schema does not change.
- `:app`: a new section in the settings, a new screen for the import with its transitions, and access to files through the Storage Access Framework.
- `docs/architecture.adoc`, `README.adoc` and the project rules in `.claude/CLAUDE.adoc`, which list the use cases that may change data.
- No new dependency and no new permission.
