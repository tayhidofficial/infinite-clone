# NewBlackbox Spike — Evidence (checked 2027-01-02)

Verdict: **HOLD integration. No vendored code.** Root license is clear
Apache-2.0, but bundled-component licensing is not documented in the
repository, so the license gate in `PHASE2_ENGINE_EVALUATION.md` does
not pass yet. Only an honest fallback adapter stub ships
(`NewBlackboxRuntimeAdapter`, always unavailable).

## Pinned commit

- Repository: https://github.com/ALEX5402/NewBlackbox
- Pinned commit (current `main` HEAD when checked, 2027-01-02):
  `89b59836c66f173756a4ae258cf379a957649820`
  https://github.com/ALEX5402/NewBlackbox/commit/89b59836c66f173756a4ae258cf379a957649820
- Commit date: 2026-07-18T21:47:07Z (author/committer date from GitHub
  commit metadata). Message: "Merge pull request #54 from ALEX5402/dev —
  feat: add build and telegram distribution for black-reflection and
  compiler modules".
- Repository created 2025-08-15; 58 commits, 551 stars, 385 forks,
  2 releases/tags, not archived (GitHub repo page, crawled 2027-01-02).
  The same commit is independently pinned by other open-source cloners
  (e.g. https://github.com/XyronixDev/clonex-android README, checked
  2027-01-02).

## LICENSE / NOTICE at the pinned commit

- `LICENSE` exists at root (11,324 bytes, blob
  `b09cd7856d58590578ee1a4f3ad45d1310a97f87`):
  https://github.com/ALEX5402/NewBlackbox/blob/89b59836c66f173756a4ae258cf379a957649820/LICENSE
  Text is the standard **Apache License, Version 2.0, January 2004**,
  sections 1–9 plus appendix. The appendix copyright line is the
  unfilled placeholder `Copyright [yyyy] [name of copyright owner]`;
  the file itself names no copyright owner.
- README license section (same commit): "Copyright 2022 BlackBox",
  Apache License 2.0. GitHub license detection: Apache-2.0.
- **No `NOTICE` file** anywhere in the repository (GitHub code search
  `filename:NOTICE` returned 0 results, 2027-01-02; root listing has no
  NOTICE). Apache-2.0 section 4(d) NOTICE duties therefore have nothing
  upstream to reproduce — but see bundled components.
- Code search `filename:LICENSE` returned exactly **1** file (the root
  one). No per-component license files exist in-tree.

## Why HOLD despite clear root license

Bundled/credited components ship or are required without in-repo
license text at the pinned commit:

- Native hook code in-tree: `Bcore/src/main/cpp/Dobby/` (and Hook/),
  README credits "Native Hooks: Dobby, xDL" — no Dobby/xDL license
  file in the repository.
- README credits "Original Framework: VirtualApp, VirtualAPK" and
  "Reflection: BlackReflection, FreeReflection". VirtualApp upstream is
  business-authorized / not free (see PHASE2_ENGINE_EVALUATION.md), so
  lineage licensing must be clarified in writing, not assumed.
- `black-reflection/` and `compiler/` modules have no own LICENSE.
- Gradle dependencies in `Bcore/build.gradle` at the pinned commit:
  `com.github.tiann:FreeReflection:3.2.2`, `com.moandjiezana.toml:toml4j:0.7.2`,
  AndroidX appcompat 1.2.0, Material 1.3.0 — each needs its own
  license/notice record before distribution.
- Some forks show "MIT" in GitHub detection while README says
  Apache-2.0 (fork confusion; upstream itself is Apache-2.0).

Until each bundled component's license is recorded with source links
(or removed/replaced), integration stays on HOLD. Apache-2.0 code may
ship alongside this MIT project only with license + attribution
preserved; it does not become MIT.

## targetSdk evidence (pinned commit)

- Root `build.gradle`: `compileSdkVersion = 35`,
  **`targetSdkVersion = 28`**, `minSdk = 21`, versionName 4.0.0.
  https://github.com/ALEX5402/NewBlackbox/blob/89b59836c66f173756a4ae258cf379a957649820/build.gradle
- `app/build.gradle`: `targetSdk rootProject.ext.targetSdkVersion`
  (= 28), NDK 29.0.13846066, Java/Kotlin target 21, ABI splits
  armeabi-v7a + arm64-v8a. Release build uses
  `signingConfig signingConfigs.debug` (also open issue #95,
  2026-11-27).
- `Bcore/build.gradle`: library, namespace `top.niunaijun.blackbox`,
  compileSdk from root (35), minSdk from root (21), no own targetSdk,
  NDK build `src/main/cpp/Android.mk`, abiFilters arm64-v8a +
  armeabi-v7a, Java 21.
- Consequence for Infinite Clone (currently targetSdk 34): adopting
  this engine as-is means dropping host targetSdk to 28 (sideload-only
  territory, modern store/policy conflict) or proving compatibility at
  34 on device. Independent evidence agrees: CloneX README states
  targetSdk 28 is an engine requirement; issue #37 host used
  targetSdk 28 / compileSdk 36 on Android 15.
  https://github.com/alex5402/newblackbox/issues/37 (published
  2026-05-28, AAR 2.0-r1beta Aug 2025, Play Store CHANGE_CONFIGURATION
  SecurityException crash).

## Android support

- README claim: Android 5.0–14.0+, ARM64/ARMv7/x86, no root; Android 15
  note says use latest build for stricter security policies.
- Reality evidence: issue #37 Android 15 GMS/Play Store crash (above);
  prior evaluation recorded Android 15 breakage and shared host UID
  (isolation is app-level, not OS-level). Treat 14 as claimed ceiling,
  15+ as unproven until the spike test plan passes on a real device.

## Maintenance

- Last commit 2026-07-18 — about 5.5 months before this check
  (2027-01-02). No newer commit on main at check time.
- Issues still filed late 2026: #93–#95 security/privacy issues opened
  2026-11-27 (debug signing for release, Telegram credentials exposed
  to build steps, privacy) — open, unassigned when checked.
- Small-maintainer project; healthier than VirtualApp/BlackBox
  upstream, but not actively committing. Pinning is mandatory; never
  track floating main.

## Decision

HOLD. Proceed only when: (1) bundled-component licenses recorded or
components replaced, (2) owner accepts targetSdk 28 consequence or
34-compatibility is device-proven, (3) spike test plan passes on real
current-Android device, (4) owner approval recorded. Until then
`RuntimeProvider` keeps `UnavailableVirtualRuntime`; the adapter stub
reports unavailable with the exact gate reason.
