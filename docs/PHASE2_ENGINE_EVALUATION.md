# Infinite Clone — Phase 2 Virtual Runtime: Engine Evaluation and License Gate

Status: **gate closed.** No third-party virtualization code is vendored,
copied or depended on in this package. `VirtualRuntime` ships with only
`UnavailableVirtualRuntime`, which reports the gate plainly in the UI.
An engine may be integrated only after every gate item below passes and
the project owner approves the choice.

## What the engine must do

Execute a cloned app inside Infinite Clone's process space, redirecting
its private storage into that clone's isolated tree
(`<filesDir>/clones/<cloneId>/`), with per-clone identity for
notifications and configuration overrides, without root, on modern
Android (API 26+ target, current releases included).

## Candidate categories (evaluate, do not assume)

1. **Open-source virtual-space / app-virtualization frameworks** —
   historically the main route for no-root cloners. Risks: many are
   unmaintained, target old Android versions, break under current
   hidden-API and scoped-storage rules, or carry licenses incompatible
   with this project's MIT distribution.
2. **Work-profile / managed-profile based separation** — Android-native
   and robust, but limited clone count and user-visible profile model;
   does not match "unlimited clones inside the app".
3. **Multi-user / secondary-user based separation** — device and OEM
   dependent, not available to a normal app for arbitrary clones.
4. **Building an in-house runtime** — full control and clean licensing,
   but a large, long-term effort (activity/service/provider redirection,
   native library handling, Play services absence) with no shortcut.
5. **Commercial SDKs** — possible only with owner-approved budget and
   license terms; none is approved or contacted.

No specific project is named as suitable here, because suitability and
license terms must be verified at the project's own repository at
evaluation time, not from memory or secondary summaries.

## Evaluation criteria (all must be evidenced)

- License: exact license text read at the upstream repository; compatible
  with MIT distribution of Infinite Clone; attribution/NOTICE duties
  listed; no copyleft or non-commercial term silently inherited.
- Maintenance: recent commits/releases; issues answered; supported
  Android versions stated and plausible.
- Compatibility proof: on a real device, one real target app cloned
  twice, both logged in separately, data proven isolated, notifications
  separated, clone delete proven to remove only its own data.
- Modern Android behaviour: hidden-API restrictions, scoped storage,
  background limits, 64-bit native code, split APKs.
- Security: no credential interception, no traffic routing, no data
  leaving the device, code auditable before integration.
- Size and performance cost per clone; battery impact measured, not
  estimated.
- Exit cost: engine replaceable behind `VirtualRuntime` without touching
  the registry layer.

## License gate checklist (before any code is added)

- [ ] Candidate repository and exact version/commit recorded.
- [ ] License file read at that commit; terms summarized in
      `docs/LICENSE_CHECK.md` with a link to the source.
- [ ] Compatibility with MIT distribution confirmed in writing.
- [ ] Required attribution/NOTICE files prepared.
- [ ] On-device compatibility proof above passed and recorded.
- [ ] Project owner approval recorded.
- [ ] Only then: integrate behind `VirtualRuntime`, keep
      `UnavailableVirtualRuntime` as the fallback, update
      `docs/FEASIBILITY_32.md` statuses with evidence.

Until every box is checked, runtime-dependent features stay honestly
unavailable: in-space launch, live freeze, notification interception,
network enforcement inside clones, in-clone config overrides, lite-mode
execution and per-clone battery/RAM attribution.
