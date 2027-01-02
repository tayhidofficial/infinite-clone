# Infinite Clone — Delivery Report (complete Expert-vai share, 2027-01-02)

Version: 0.2.0 (versionCode 2). Free, open source (MIT), no ads, no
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
24. Intruder selfie — failed-unlock attempt logging hook in the clone
    tree; photo capture requires camera permission + capture screen and
    is not claimed until wired (no silent background capture).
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
- Intruder photo capture is a logging hook until the permission +
  capture screen is wired and tested on device.

## Verification

- Static checks run at packaging: file inventory, secret/ad/popunder
  grep, zip content listing (results in the delivery message).
- Unit tests added: PIN hash, network policy, version compare,
  backup round-trip + zip-slip, usage limit, profile JSON round-trip,
  plus the existing isolation-path tests.
- Build check: no JDK/Android SDK in the packaging environment, so
  `assembleDebug` and unit tests were not executed here; CI/reviewer
  build is required before any release claim.
