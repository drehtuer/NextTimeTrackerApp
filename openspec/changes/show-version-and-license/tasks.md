# Tasks

Tasks marked "(device)" need the Pixel 10a.

## 1. Settings (`:app`)

- [x] 1.1 Add the section "About" with version, license and link (design D1, D2); verify with unit tests of the text of the version, with Compose tests of every scenario of the `about` spec, and with the existing layout tests at 200 % font size and for touch targets
- [x] 1.2 Name the section in `docs/architecture.adoc`; verify that it renders without a warning

## 2. Checks on the phone

- [x] 2.1 (device) Select "Source code"; verify that the repository opens in the browser, and that back returns to the settings. Checked with Firefox

## Workflow follow-up

- Run openspec-verify-architecture before archiving.
- Archive the change once it is merged and checked on the phone (`openspec archive show-version-and-license`).
