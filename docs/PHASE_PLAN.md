# Infinite Clone — Phase Plan

## Phase 1 — Registry and isolation (this package)

- Project scaffold, clone profiles, JSON persistence.
- Per-clone isolated directory trees with traversal guard.
- Clone list + installed-app picker; create / rename / delete.
- Docs: technical plan, feasibility, license check, this plan.
- Exit gate: first `assembleDebug` + unit tests run in Android Studio/CI;
  create two clones of one app and show separate directory trees.

## Phase 2 — Virtual runtime proof

- Evaluate candidate engines (license + Android support + maintenance),
  or scope a minimal own runtime. Owner decision on license recorded.
- Proof target: one real, simple target app cloned twice, both instances
  running with separate logins/data, on a current Android version.
- Exit gate: that proof on a physical device, with failures listed
  honestly. If no engine passes, report that plainly instead of shipping
  placeholders.

## Phase 3 — Identity and protection features

- Rename/badge/shortcut polish, hide, group/search/favorite/recent,
  presets, batch clone, guest clone.
- PIN + fingerprint lock, screenshot block.
- Backup/restore, storage manager, explicit data copy/transfer.

## Phase 4 — Runtime-dependent features

- Separate notifications, freeze enforcement, update/repair,
  force dark/language/font, usage limit/report, Lite Mode.
- Split screen, keep-alive, battery/RAM reporting with real values only.
- Per-clone network control design decision, intruder selfie.

## Phase 5 — Release readiness

- GitHub update checker, release signing by owner, store/landing copy that
  claims only proven behavior, per-Android-version test matrix.
