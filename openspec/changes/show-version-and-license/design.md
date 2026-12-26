# Design

## Context

The settings are one scrolling screen with sections. Nothing in the app opens another app yet, except for Android's file picker.

## Goals / Non-Goals

**Goals:**

- The version shown is always the one that was built.
- Everything can be tested on the JVM.

**Non-Goals:**

- A screen of its own. Two rows do not need one, so the navigation stays as it is.

## Decisions

### D1: The version comes from `BuildConfig`

The build writes `versionName` and `versionCode` into `BuildConfig`, so they cannot differ from the APK. Asking `PackageManager` gives the same values, but needs a `Context` and may give no name. A pure function makes the text from both.

### D2: The link is opened with Compose's `LocalUriHandler`

It sends `Intent.ACTION_VIEW`, and a test can replace it. The browser loads the page, so the app needs no permission. Without an app for links the handler throws an `IllegalArgumentException`; the settings then show an error instead of ending the app.

## Risks / Trade-offs

- The address of the repository is fixed in the app → GitHub redirects if the repository is renamed.
