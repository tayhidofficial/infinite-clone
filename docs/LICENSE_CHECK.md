# License Check

Date: 2027-01-02.

## This package

- Original code in this package: MIT (`LICENSE` at repo root).
- No third-party code is vendored, copied or linked in this package.
- AndroidX / Kotlin dependencies declared in Gradle are Apache-2.0, which
  is compatible with MIT distribution of this project.
- The supplied logo remains the project owner's asset, used unedited; it
  is not relicensed by this package.

## Before any virtualization engine is added (Phase 2 gate)

Candidate engines must be checked at their actual repositories, at the
exact version/commit considered, for:

1. License type and obligations (permissive vs copyleft). A copyleft
   engine would change what this project can promise about its own
   licensing, so this decision belongs to the project owner before any
   code is vendored.
2. Android-version support on current releases, proven by running a real
   target app, not by README claims.
3. Maintenance state and known security issues.
4. Whether Play Services, split APKs and native libraries are handled or
   explicitly unsupported, matching the brief's excluded list.

No engine is named as chosen here, and none should be merged until the
four checks above are recorded with links and dates.

## NewBlackbox spike 2027-01-02

Pinned `89b59836c66f173756a4ae258cf379a957649820`: root LICENSE Apache-2.0 (Copyright 2022 BlackBox per README), no NOTICE file, only 1 LICENSE file in repo; Dobby/xDL/FreeReflection/black-reflection/compiler licenses not in-tree. **HOLD integration, no vendored code.** Full evidence: `docs/NEWBLACKBOX_SPIKE_EVIDENCE.md`.
