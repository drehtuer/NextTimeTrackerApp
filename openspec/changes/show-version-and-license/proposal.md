# Proposal

## Why

The app does not say which version is installed, under which license it is, or where its source code is. The other Next apps show this in their settings.

## What Changes

- Add a section "About" at the end of the settings, like the one of NextAlarm: the version with the license, and a link to the repository on GitHub.
- The link opens in the browser. The app itself still has no network permission.

Not in this change: the full text of the license, and a list of the libraries with their licenses.

## Capabilities

### New Capabilities

- `about`: what the app says about itself: version, license and source code.

### Modified Capabilities

- `visual-design`: the rows of the section "About".

## Impact

- `:app`: a new section in the settings, one more icon, and `BuildConfig` for the version.
- `docs/architecture.adoc`: the purpose of the settings.
- No new dependency, no new permission and no change of the navigation.
