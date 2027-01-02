# Infinite Clone — 32-Feature Feasibility

Honest status per feature. "Registry" = buildable on this package now.
"Runtime" = needs the Phase 2 virtual runtime first. "Hard" = possible in
principle, with real Android-version or OEM limits to prove on device.

| # | Feature | Feasibility | Notes |
|---|---------|-------------|-------|
| 1 | Clone an app | Runtime | Registry + isolated space done; executing the clone is Phase 2. |
| 2 | Unlimited clones | Registry | No artificial cap; real limit is device storage. |
| 3 | Separate data per clone | Registry + Runtime | Directory isolation done; runtime must redirect the clone's file access into it. |
| 4 | Delete clone | Registry | Deletes record and its whole directory tree. |
| 5 | Rename clone | Registry | Display name only; source package unchanged. |
| 6 | Icon badge / color | Registry | Badge color stored per clone; rendering in list/shortcut. |
| 7 | Shortcut to clone | Registry | Android shortcut APIs; opens Infinite Clone to that clone. |
| 8 | PIN + fingerprint lock | Registry | BiometricPrompt + hashed PIN; per-clone or app-wide. |
| 9 | Hide clone | Registry | Hidden from list until unlocked/shown. |
| 10 | Disguise / fake crash | Hard | Disguise of Infinite Clone itself is doable; fake-crash behavior must not deceive the device owner. |
| 11 | Separate notifications | Runtime | Needs runtime notification interception per clone. |
| 12 | Separate storage | Registry + Runtime | As #3. |
| 13 | Backup / restore | Registry | Zip of one clone's tree; explicit user action. Encryption excluded by brief. |
| 14 | No root | Yes | Design constraint for every phase. |
| 15 | Update / repair clone | Runtime | Re-point clone at updated source APK; repair = reset cache, keep data. |
| 16 | Freeze clone | Registry + Runtime | State flag done; stopping its processes needs runtime. |
| 17 | Storage manager | Registry | Per-clone size from directory tree; clear cache per clone. |
| 18 | Group / search / favorite / recent | Registry | List metadata; group + favorite fields already in profile. |
| 19 | Guest clone | Registry + Runtime | Throwaway profile whose tree is wiped on exit. |
| 20 | Split screen | Hard | Android multi-window; two clones side by side depends on runtime windowing. |
| 21 | Batch clone | Registry | Create several profiles in one pass. |
| 22 | Explicit data copy / transfer | Registry | Copy between clone trees only on user action. |
| 23 | Screenshot block | Registry | FLAG_SECURE on Infinite Clone screens. |
| 24 | Intruder selfie | Hard | Camera permission + capture on failed unlock; OEM variance, privacy notice required. |
| 25 | Battery / RAM usage | Hard | Per-clone attribution is approximate without runtime process separation; show real measured values only. |
| 26 | Keep-alive | Hard | Foreground service / battery-optimization exemption; OEM killers vary. No guarantee claimed. |
| 27 | Lite Mode | Runtime | Reduced runtime footprint per clone. |
| 28 | Per-clone network control | Hard | VPN-based filtering is the usual route; conflicts with user VPNs. Needs its own design decision. |
| 29 | Force dark / language / font | Runtime | Configuration override inside the clone's context. |
| 30 | Usage limit / report | Registry + Runtime | Foreground time tracked by runtime; limit enforced by freeze. |
| 31 | Editable presets | Registry | Saved clone configuration templates. |
| 32 | GitHub update checker | Registry | Check project releases; no auto-install without user action. |

## Excluded by brief (not built)

Proxy, 32-bit support, Play Services / Play Games inside clones, hide
recents, quick-switch, decoy PIN, website clone, compatibility checker,
notification/permission manager, Bangla/English UI + theme switcher,
floating window, tile/widget, fake GPS/device, Google sign-in per clone,
export APK, schedule freeze, panic/auto lock, encrypted auto backup,
QR transfer, APK clone, game mode, private vault.

## Bottom line

24 of 32 features are registry-layer or straightforward once profiles and
isolation exist. The product stands or falls on the Phase 2 virtual
runtime and on which real apps survive it on modern Android. That proof —
one real target app cloned, logged in, and isolated from a second clone —
is the gate for every runtime feature above.
