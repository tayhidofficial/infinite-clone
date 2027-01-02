# Infinite Clone — Delivery Report (complete Expert-vai share, 2027-01-02)

Version: 0.4.0 (versionCode 4). Expert-vai share on top of the
reviewer-verified v0.3.0 CI build. Free, open source (MIT), no ads, no
secrets, no root. Logo untouched (not embedded in this package; owner
places the exact unedited logo). No GitHub upload/publish in this share.

## Implemented (real code, registry/app layer)

1. Clone an app — profile + isolated tree + picker. In-space execution:
   Phase 2 runtime (see Limits).
2. Unlimited clones — no artificial cap; storage is the only limit.
3. Separate data — per-clone tree (`data/cache/files/shared_prefs/
   databases`), clone-ID keyed, traversal-guarded.
4. Delete clone — record, tree and notification channel removed.
5. Rename clone.
6. Icon badge/color — per-clone badge color stored and selectable.
7. Shortcut — pinned shortcut via ShortcutManager to the clone screen.
8. PIN + fingerprint — salted PBKDF2 PIN hash; framework BiometricPrompt
   (Android 9+) with PIN fallback; app-wide or per-clone PIN.
9. Hide clone — hidden from list/search until shown.
10. Disguise / fake crash — disguise label + owner-set fake-crash screen.
11. Separate notifications — per-clone channel and ID space; interception
    of a running clone's notifications is Phase 2 runtime work.
12. Separate storage — as #3, sizes measured from the real trees.
13. Backup/restore — zip export/import of one clone tree, zip-slip
    rejected; unencrypted per brief.
14. No root — design constraint held; no root APIs used.
15. Update/repair — source version tracked, update re-points clone
    keeping data; repair clears cache only, reports real bytes freed.
16. Freeze — state enforced at open; stopping live processes is Phase 2.
17. Storage manager — per-clone total/cache sizes, real measurements.
18. Group/search/favorite/recent — all implemented in registry + UI.
19. Guest clone — throwaway profile; end-session wipes tree and record.
20. Split screen — multi-window launch intent; runtime windowing Phase 2.
21. Batch clone — multi-select creation in one pass.
22. Explicit copy/transfer — only user-initiated copy crosses isolation.
23. Screenshot block — FLAG_SECURE on clone screens.
24. Intruder selfie — REAL Camera2 front-camera capture on failed PIN or
    biometric unlock (one photo per unlock screen for biometric). Off by
    default per clone; enabling shows a privacy notice first, then asks
    CAMERA permission; denial keeps it off. Photos + timestamped log live
    only in the clone's private tree (`files/intruder/`,
    `files/intruder_attempts.log`); no upload, share or gallery. View and
    delete photos from the clone's Intruder selfie menu. No front camera /
    permission denied / camera error = no photo, logged honestly. Capture
    runs while the unlock screen is foreground; never in background.
25. Battery/RAM — real measured process PSS, device RAM, battery %;
    per-clone attribution needs Phase 2 separate processes. No estimates.
26. Keep-alive — foreground service with visible notification; OEM
    killers may still stop it, stated in UI.
27. Lite Mode — per-clone flag + preset support; reduced execution is a
    Phase 2 runtime behaviour.
28. Per-clone network control — policy model + real transport check at
    open; in-clone enforcement is Phase 2 (or a VPN design decision).
29. Force dark/language/font — stored per clone; real Configuration
    builder ready for the runtime to apply inside the clone.
30. Usage limit/report — daily limit enforced at open, daily reset,
    report screen; foreground-minute recording expands with runtime.
31. Editable presets — save/apply/delete configuration templates.
32. GitHub update checker — read-only latest-release check against
    tayhidofficial/infinite-clone, semver compare, no auto-install.

## Limits (honest, not faked)

- The virtual runtime is behind `VirtualRuntime` with
  `UnavailableVirtualRuntime`: cloned apps do not launch yet. Engine
  choice is gated by `docs/PHASE2_ENGINE_EVALUATION.md` (evaluation
  criteria + license gate; no vendored code, no invented license claims,
  verify at upstream repo).
- Runtime-dependent enforcement (live freeze, notification interception,
  in-clone network/config/lite behaviour, per-clone battery/RAM) waits
  for that engine and its on-device isolation proof.
- Intruder selfie is implemented but NOT device-tested in this share
  (no JDK/Android SDK/device here): reviewer must test enable → deny,
  enable → grant → wrong PIN photo + log, biometric failure photo,
  no-front-camera path, and photo view/delete on a real device.
- UI polish in this share: app-like clone cards with badge-color initial,
  favorite/frozen/guest/hidden/lite/group/last-used tags, All/Favorites/
  Recent/Groups filters, search, Settings entry (privacy notice, camera
  permission status, hidden clones, about), empty states, professional
  English, real data only, logo untouched.

## Verification

- Static checks run at packaging: file inventory, secret/ad/popunder
  grep, zip content listing (results in the delivery message).
- Unit tests: PIN hash, network policy, version compare, backup
  round-trip + zip-slip, usage limit, profile JSON round-trip, isolation
  paths, plus new intruder log/photo-name formatting tests.
- Build check: no JDK/Android SDK in this environment (`java` not found),
  so `assembleDebug` and unit tests were NOT executed here for v0.4.0;
  reviewer CI build + device test required before any release claim.
  No new dependencies were added (Camera2 is framework API).

