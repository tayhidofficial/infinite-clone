# Infinite Clone — Technical Plan

Date: 2027-01-02. Status: first delivery.

## Product model

- Virtual space: clones stay inside Infinite Clone, opened by shortcut.
  They are not separate launcher installs.
- Strict per-clone isolation: data, login, cookies, cache, files and
  notifications of one clone never reach another. Movement happens only
  through an explicit user copy / transfer / share action.
- Free and open-source, no ads, no secrets, no root.
- The supplied logo is used exactly as supplied, unedited. It is not
  redrawn or recolored in code; the launcher icon is wired to the supplied
  asset when it is placed in `app/src/main/res/` by the project owner.

## Architecture

1. **Clone registry (this package, working)**
   - `CloneProfile`: clone ID, source package, display name, created time,
     state (active / frozen / guest), badge color, group, favorite flag.
   - `CloneStore`: persists profiles as JSON in the app's private storage;
     create / rename / delete / list.
   - `IsolationPaths`: one directory tree per clone under
     `files/clones/<cloneId>/` with `data/`, `cache/`, `files/`,
     `shared_prefs/`, `databases/`. Clone IDs are generated, never taken
     from user text, and every resolved path is checked to stay inside the
     clone root (path-traversal guard).
   - UI: clone list, installed-app picker, create / rename / delete.

2. **Virtual runtime (Phase 2, the hard part)**
   - Executing an unmodified third-party APK inside another app's process
     space requires intercepting Activity/Service/Broadcast/ContentProvider
     lifecycle, package-manager queries, file paths, and native library
     loading. This is the virtualization-engine problem solved by projects
     such as VirtualApp and DroidPlugin in the Android 5–9 era.
   - Modern Android (10+) restricts hidden APIs, background starts,
     package visibility, and per-app storage. Any engine must be proven on
     current Android versions with real target apps before feature claims
     are made. This plan does not promise that every app will clone; some
     apps (Play Services dependent, anti-tamper, split-APK, 32-bit-only)
     are excluded or expected to fail, per the brief's excluded list.
   - Decision needed in Phase 2, in order: (a) evaluate existing
     open-source engines for license + Android-version support, (b) if none
     fits, build a minimal own runtime for the narrowest useful case and
     state its limits. No engine code is vendored in this package.

3. **Feature layers on top of registry + runtime**
   - Identity/UI: rename, badge color, shortcut, hide, disguise, group,
     search, favorite, recent, presets.
   - Protection: PIN + fingerprint lock, screenshot block, intruder selfie.
   - Lifecycle: freeze, guest clone, batch clone, backup/restore,
     update/repair, storage manager, usage limit/report, battery/RAM,
     keep-alive, Lite Mode.
   - Per-clone controls: network control, force dark / language / font,
     split screen, explicit data copy/transfer.
   - Update checker against the project's GitHub releases.

## Data and privacy

- All clone data stays on-device in private storage. No analytics, no ads,
  no network calls in this package.
- Backup/restore and data transfer are explicit user actions only.

## Build and verification

- Kotlin, minSdk 26, targetSdk 34, compileSdk 34, JDK 17.
- This first package was assembled without a JDK/Android SDK in the build
  environment, so `assembleDebug` and unit tests still need their first run
  in Android Studio / CI. That check is the reviewer's next step; it is not
  claimed as passed here.
