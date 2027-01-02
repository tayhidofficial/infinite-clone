# Infinite Clone — NewBlackbox Hold-Lift License Verdict

Date checked: **2027-01-02**
Pinned engine: `ALEX5402/NewBlackbox` commit
`89b59836c66f173756a4ae258cf379a957649820` (still `main` HEAD when
re-checked 2027-01-02; root `LICENSE` Apache-2.0, README "Copyright 2022
BlackBox", no root `NOTICE`, root dirs include `black-reflection/` and
`compiler/`; credits: VirtualApp/VirtualAPK, Dobby/xDL,
BlackReflection/FreeReflection).
Evidence: https://github.com/ALEX5402/NewBlackbox and pinned LICENSE
https://github.com/ALEX5402/NewBlackbox/blob/89b59836c66f173756a4ae258cf379a957649820/LICENSE
(see also `NEWBLACKBOX_SPIKE_EVIDENCE.md`).

**This is an engineering license review, not legal advice. No vendored
code was added. Rule applied: unclear = hold.**

## Final verdict: NO — hold does NOT lift (conditional path below)

Five of six component groups are permissive and clear upstream. The
blocker is **VirtualApp lineage**: NewBlackbox/BlackBox credit
VirtualApp as "Original Framework", but upstream VirtualApp has **no
LICENSE file at latest**, its README demands a purchased business
license for GitHub code (including internal use / app-market upload),
and its history includes GPL-3.0 release, later removal, and a GPL
lawsuit. Whether NewBlackbox's tree contains copied/derived VirtualApp
code, clean-room reimplementation, or only inspiration is **not proven**
by anything in the pinned tree. Apache-2.0 on the NewBlackbox root
cannot grant rights its authors may not hold in derived portions.
Until provenance is proven or written permission obtained, integrating
and distributing this engine in an MIT/Apache-2.0 free project is not
cleared.

## Per-component findings (checked 2027-01-02)

### 1. Dobby — PASS (conditional on attribution restore)
- Upstream: https://github.com/jmpews/Dobby — latest commit
  `5dfc8546954ce3b3198132ab13fddb89ee92cdd7`, root `LICENSE` present,
  GitHub detection **Apache-2.0**, no root `NOTICE` in listing.
- In NewBlackbox: native hook code in-tree (`Bcore/src/main/cpp/Dobby/`
  per spike evidence) **without** Dobby's license file — a compliance
  gap in the pinned tree, fixable by us.
- Obligations: include Apache-2.0 license text, preserve copyright /
  attribution notices, mark changed files, reproduce NOTICE contents
  if any are later found (Apache-2.0 §4). README credits frida-gum,
  minhook, substrate, v8, dart, vixl — if any of that code is in the
  vendored subset, its notices must be audited file-by-file before
  distribution; not verified here.
- Compatibility: Apache-2.0 component may ship in an MIT project;
  that component stays Apache-2.0 (multi-license distribution).

### 2. xDL — PASS (conditional on attribution restore)
- Upstream: https://github.com/hexhacking/xDL — latest commit
  `1e0b6254165a2ddcbd32f77a371700c69155acf8`, root `LICENSE`,
  **MIT**, README "MIT licensed", no root `NOTICE`. Copyright
  HexHacking Team (per upstream file headers/notices in downstream
  copies).
- In NewBlackbox: credited ("Native Hooks: Dobby, xDL"), no xDL
  license file in-tree.
- Obligations: MIT copyright + permission notice in all copies /
  substantial portions.
- Compatibility: MIT in MIT/Apache project — no conflict.

### 3. VirtualApp / VirtualAPK lineage — FAIL / UNCLEAR (= hold)
- VirtualAPK upstream: https://github.com/didi/VirtualAPK — archived,
  latest commit `b1a778a06688f89f574ec8608f0764eadb9009b7`, root
  `LICENSE`, **Apache-2.0**, README "licensed under the Apache License
  2.0", file headers "Copyright (C) 2017 Beijing Didi Infinity
  Technology and Development Co.,Ltd.", no root `NOTICE`. **This half
  passes** with Apache-2.0 attribution duties.
- VirtualApp upstream: https://github.com/asLody/VirtualApp — latest
  commit `b4d0e6c9455aa11c64897cd9884308bea5aca572`, root listing has
  **no LICENSE and no NOTICE**; GitHub shows no license. README
  (English: https://raw.githubusercontent.com/asLody/VirtualApp/master/README_eng.md)
  states GitHub code stopped Dec 2017, business version continues,
  "please purchase a business license" to use GitHub code, and warns
  of police/court action for unlicensed internal use, commercial
  profit, or app-market upload.
- History (secondary source, OpenChain KWG summary of China's first
  GPL ruling): VirtualApp was LGPL-3.0 (2016-07-08), then GPL-3.0
  (2016-08-12), "no free use" notices added 2017, open-source license
  removed 2017-10-29; a 2021 ruling found GPL-3.0 non-compliance =
  infringement, RMB 500,000 damages.
  https://korea-wg.openchainproject.org/en/blog/2021/11/15/virtualapp-gpl/
- Consequence: three mutually exclusive possible regimes (old GPL-3.0
  copies, current commercial-only claim, BlackBox/NewBlackbox Apache
  re-release) and no provenance record in the pinned tree showing
  which code, if any, derives from VirtualApp. **Unclear = hold.**
  GPL-3.0-derived code would also be incompatible with distributing
  the combined work as MIT/Apache-only.

### 4. BlackReflection / FreeReflection — PASS (conditional)
- BlackReflection upstream: https://github.com/CodingGay/BlackReflection
  — latest commit `5eadef2dd322964b7fa61246ba58e02bbb864c8a`, root
  `LICENSE`, **Apache-2.0**, README "Copyright 2022 Milk", modules
  `core` + `compiler`, no root `NOTICE`.
- FreeReflection upstream: https://github.com/tiann/FreeReflection —
  latest commit `550e36e464539fe59fcc6e49c8f54bfbf376dbfe`, root
  `LICENSE`, **MIT**, README License: MIT, no root `NOTICE`.
  NewBlackbox `Bcore` depends on `com.github.tiann:FreeReflection:3.2.2`
  (spike evidence); upstream README example shows 3.1.0 — exact 3.2.2
  tag contents were not separately audited here.
- Obligations: Apache-2.0 license + "Copyright 2022 Milk" attribution
  for BlackReflection; MIT notice for FreeReflection.
- Compatibility: both permissive; Apache part stays Apache-2.0.

### 5. `black-reflection/` + `compiler/` modules in NewBlackbox — CONDITIONAL
- Present as root directories at the pinned commit, **no own LICENSE /
  NOTICE** (only 1 LICENSE file repo-wide, per spike evidence).
- Structure mirrors CodingGay/BlackReflection (`core`/`compiler`
  upstream vs `black-reflection`/`compiler` here), so these are
  plausibly derived from that Apache-2.0 project — but derivation is
  not documented in-tree, and "Copyright 2022 Milk" attribution is
  absent from NewBlackbox's README (only a generic credit).
- Treated as: covered by root Apache-2.0 **only if** authors had the
  rights; safe path is to restore upstream Apache-2.0 license +
  Milk copyright attribution for these modules regardless.
- Compatibility: Apache-2.0, same multi-license note as above.

### 6. toml4j — PASS
- Upstream: https://github.com/mwanji/toml4j — latest commit
  `de99e5e70f9537e107283c3933d61ca7f7d43d74`, root `LICENSE`, **MIT**,
  README: "toml4j is copyright (c) 2013-2015 Moandji Ezana and is
  licensed under the MIT License", coordinate
  `com.moandjiezana.toml:toml4j:0.7.2` matches NewBlackbox's declared
  dependency exactly; no root `NOTICE`. Upstream is unmaintained
  (README badge) — maintenance risk, not a license blocker.
- Obligations: MIT copyright + permission notice.
- Compatibility: MIT — no conflict.

## NOTICE / attribution bundle required if integration ever proceeds
No upstream root `NOTICE` file was found for NewBlackbox, Dobby, xDL,
VirtualAPK, BlackReflection, FreeReflection, or toml4j (root listings
checked 2027-01-02), so Apache-2.0 §4(d) currently has no upstream
NOTICE text to reproduce. Still required in any distribution:
Apache-2.0 full text (NewBlackbox/BlackBox, Dobby, VirtualAPK,
BlackReflection), MIT texts + copyright lines (xDL/HexHacking,
FreeReflection/tiann, toml4j/Moandji Ezana), preserved file-header
notices, changed-file marks, and a THIRD_PARTY_NOTICES listing. The
combined app must be described as MIT (own code) + Apache-2.0/MIT
components — not "MIT" alone.

## targetSdk 28 implication
Pinned root `build.gradle`: compileSdk 35, **targetSdkVersion 28**,
minSdk 21 (spike evidence:
https://github.com/ALEX5402/NewBlackbox/blob/89b59836c66f173756a4ae258cf379a957649820/build.gradle).
- **Sideload / direct APK:** Android 15 blocks fresh installs only
  below targetSdk 24, so a targetSdk-28 APK still installs on
  Android 15. Sideload distribution is technically possible.
- **Google Play:** not possible. Play requires new apps/updates to
  target API 36 (Android 16) from 31 Aug 2026, and existing apps
  API 35 to stay available to new users on newer Android — targetSdk
  28 fails both by a wide margin.
  https://support.google.com/googleplay/android-developer/answer/11926878?hl=en-GB
- **Android 15 runtime:** unproven for this engine. README claims
  5.0–14.0+ and tells Android 15 users to use the latest build;
  issue #37 records a Play Store-inside-virtual-space
  `CHANGE_CONFIGURATION` SecurityException crash on Android 15.
  https://github.com/alex5402/newblackbox/issues/37
  Raising host targetSdk toward 34/35/36 to satisfy Play would change
  hidden-API, permission, storage and background behaviour the engine
  was built around at 28 — compatibility must be device-proven, not
  assumed.

## Conditional path to lift the hold (all required)
1. **VirtualApp provenance:** written clarification/permission from
   the VirtualApp rights holder, a purchased business license, or a
   documented file-level provenance audit proving no VirtualApp-derived
   code in the pinned tree (and no GPL-3.0-derived code).
2. **Attribution bundle** above added to the distribution; Dobby/xDL/
   BlackReflection license files restored for vendored subsets.
3. **Owner decision** recorded: sideload-only at targetSdk 28, or
   device-proven compatibility at a Play-eligible targetSdk.
4. Spike test plan passes on a real current-Android device
   (`NEWBLACKBOX_SPIKE_TEST_PLAN.md`).

Until 1–4 are met: **HOLD remains. No vendored NewBlackbox code, no
integration, adapter stub stays unavailable.**
