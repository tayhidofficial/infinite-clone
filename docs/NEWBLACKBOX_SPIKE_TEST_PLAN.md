# NewBlackbox Spike — Test Plan (run only after license HOLD lifts)

Preconditions: bundled-component license record complete, owner accepts
targetSdk decision, throwaway branch/build (never main tree), pinned
commit `89b59836c66f173756a4ae258cf379a957649820` built in CI as AAR
(JDK 21, NDK 29.0.13846066, compileSdk 35), no secrets in build env.

## Build checks
1. CI builds `:Bcore:assembleRelease` from pinned commit; record AAR
   size, native libs per ABI, APK size delta vs current app.
2. Host builds at targetSdk 28 and separately at 34; record which
   builds/installs/runs. Release signing is ours, never debug config.
3. Attribution bundle present: Apache-2.0 LICENSE, Copyright 2022
   BlackBox notice, every bundled component license/NOTICE.

## Device checks (real device, current Android; repeat on Android 14)
4. Clone one real target app twice; both launch in-space.
5. Log in separately in each clone; restart host; sessions persist and
   stay separate. Delete clone A; clone B data untouched.
6. Isolation proof: files/cache/cookies/notifications of A never appear
   in B or host; state shared-UID limit honestly in UI/docs.
7. Notifications separated per clone; freeze stops live process;
   network policy, force dark/language/font, lite mode each verified
   or marked unsupported with evidence.
8. Split-APK target (e.g. large social app) installs/launches or exact
   failure recorded. GMS-dependent target result recorded (expected
   fragile; Play Store crash issue #37 is the reference failure).
9. Battery/RAM per clone measured; keep-alive behaviour recorded.
10. Upgrade/repair: update target app, clones still launch; corrupt
    clone data, repair path result recorded.

## Pass/fail
Pass = 4–6 all green on current Android + targetSdk decision recorded
with distribution consequences + size/battery numbers recorded.
Any isolation leak, license gap, or targetSdk surprise = fail, engine
stays out, fallback adapter remains the shipped runtime.
