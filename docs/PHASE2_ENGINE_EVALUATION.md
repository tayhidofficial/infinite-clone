# Infinite Clone — Phase 2 Virtual Runtime: 3-Candidate Comparison and License Gate

Researched: **2027-01-02** (web search of upstream repositories and their
READMEs/issues). Every claim below must be **re-verified at the upstream
repository at the exact commit** before any code is taken — fork READMEs in
this ecosystem frequently contradict each other (see NewBlackbox license
note). Status: **gate closed.** No third-party virtualization code is
vendored, copied or depended on in this package. `VirtualRuntime` ships
only `UnavailableVirtualRuntime`.

## What the engine must do

Execute a cloned app inside Infinite Clone's process space, redirecting its
private storage into that clone's isolated tree
(`<filesDir>/clones/<cloneId>/`), with per-clone identity for notifications
and configuration overrides, without root, on modern Android (this app:
minSdk 26, targetSdk 34).

## Candidate 1 — VirtualApp (asLody/VirtualApp) — REJECT on license

- Source checked: https://raw.githubusercontent.com/asLody/VirtualApp/master/README_eng.md
  and search-indexed repository pages (2027-01-02).
- What it is: the original no-root virtual-space framework (2015–); runs
  APKs inside a virtual container in the host process.
- License: **not usable for this project.** Upstream README states the
  project is business-authorized, "VirtualApp is not free", library use
  requires contacting the author, and modifying the app module for market
  distribution is prohibited. A fork page labels it LGPL-3.0, which
  conflicts with the upstream notice — that conflict itself is a stop sign.
  Either way it is not MIT-compatible free code.
- Android support / maintenance: public GitHub code is old (secondary
  sources say public updates stopped around Dec 2017; current Android
  support is in the paid business edition). Unverified beyond the README;
  do not rely on it.
- Verdict: **reject.** Only reconsider with a written commercial license
  approved and paid for by the project owner.

## Candidate 2 — BlackBox (FBlackBox/BlackBox) — REJECT as upstream, lineage only

- Sources checked: https://github.com/FBlackBox/BlackBox/releases ,
  https://github.com/FBlackBox/BlackBox/releases/tag/2.1.0 and a mirrored
  README_EN (2027-01-02).
- What it is: virtual engine to clone/run apps without installing APKs,
  integrated Xposed support in its lineage.
- License: README states **Apache License 2.0** (Copyright 2022 BlackBox).
  Apache-2.0 is compatible with distributing alongside MIT code provided
  copyright/license/NOTICE duties are kept — but see maintenance.
- Android support: README claims **Android 5.0–12.0**, recommends
  targetSdk 28 or below for compatibility. That is below this app's
  targetSdk 34 and below current Android releases.
- Maintenance: **upstream appears deleted/gutted** — a 2026-12-25 index of
  the repository found only a README announcing deletion, and another
  project note (2026-08-10) says the current master contains only metadata
  and README-level content. Latest indexed release 2.1.0 fixes Android 12
  crashes. Treat upstream as unmaintained until proven otherwise at the repo.
- Verdict: **do not integrate from upstream.** Its value is as the lineage
  that Candidate 3 forks.

## Candidate 3 — NewBlackbox (ALEX5402/NewBlackbox) — ONLY spike candidate, gate applies

- Sources checked: https://github.com/ALEX5402/NewBlackbox ,
  https://github.com/ALEX5402 , issue index and
  https://github.com/alex5402/newblackbox/issues/37 , plus fork READMEs
  (2027-01-02).
- What it is: actively forked BlackBox derivative (BlackBoxCore/Bcore);
  other open-source cloners report building its AAR in CI from a pinned
  commit and launching cloned apps, with split-APK patches.
- License: README states **Apache License 2.0** (Copyright 2022
  NewBlackbox/BlackBox). **Warning:** some forks show "MIT" in GitHub's
  license detection while their README text says Apache-2.0. The exact
  LICENSE file at the pinned commit, plus every bundled native/hook
  component's license, must be read before use. Apache-2.0 code can ship in
  this MIT project only with its notices preserved; it does not become MIT.
- Android support: README claims **Android 5.0–14.0** and again recommends
  targetSdk 28 or below. Issue reports show Android 15 use with real
  breakage (e.g. Play Store/GMS crashes, `CHANGE_CONFIGURATION`
  SecurityException, GMS apps crashing) and security issues opened
  2026-11-27 (guest apps share host UID; release APK debug signing in that
  repo's own build). Shared host UID is expected for virtual-space engines
  and means isolation is app-level, not OS-level — the UI/docs must say so.
- Maintenance: maintainer profile shows recent contribution activity
  (Dec 2026, partly private) and issues being filed into late 2026;
  a `2.0-r1beta` AAR release is referenced in issues (Aug 2025). Healthier
  than Candidates 1–2, still a small-maintainer project. Verify commit
  recency at the repo before pinning.
- Known costs if adopted: probable targetSdk reduction or extensive
  compatibility work (targetSdk 28 is sideload-only territory and conflicts
  with modern store/policy expectations), NDK native build in CI, large
  APK size increase, GMS/Play-dependent clones may crash, split-APK
  handling, per-Android-version breakage.

## Recommendation

1. **Do not integrate any engine yet.** Keep `UnavailableVirtualRuntime`.
2. If the owner approves a Phase 2 spike, spike **only NewBlackbox**, from
   a pinned commit, in a throwaway branch/build — never vendored into the
   main tree until the gate below passes.
3. Spike success criteria (on a real current-Android device): one real
   target app cloned twice, both logged in separately, data proven
   isolated (including delete-one-clone), notifications separated,
   targetSdk decision recorded with its distribution consequences, APK
   size and battery impact measured.
4. Alternatives remain: work-profile separation (Android-native, limited
   clone count, different UX), in-house runtime (clean license, very large
   effort), commercial SDK/license (owner budget decision).

## License gate checklist (before any engine code is added)

- [ ] Candidate repository and exact version/commit recorded.
- [ ] LICENSE + NOTICE + every bundled component license read at that
      commit; terms summarized in `docs/LICENSE_CHECK.md` with links.
- [ ] Compatibility with this project's MIT distribution confirmed in
      writing; required attribution files prepared.
- [ ] On-device compatibility/isolation proof above passed and recorded.
- [ ] targetSdk / distribution consequences accepted by the owner.
- [ ] Project owner approval recorded.
- [ ] Only then: integrate behind `VirtualRuntime`, keep
      `UnavailableVirtualRuntime` as fallback, update
      `docs/FEASIBILITY_32.md` with evidence.

Until every box is checked, runtime-dependent features stay honestly
unavailable: in-space launch, live freeze, notification interception,
network enforcement inside clones, in-clone config overrides, lite-mode
execution and per-clone battery/RAM attribution.
