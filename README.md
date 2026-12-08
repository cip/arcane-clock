# Arcane Clock

A magical family whereabouts clock for Android, with an original antique brass and parchment design. One hand per person, not a timepiece.

## 0.1.1
- German UI, eight fixed statuses, up to eight named hands, animated status changes.
- Add, rename, and explicitly remove people. All data remains local; no network or location permissions.
- New people start at Unknown; statuses are manually declared, not verified or live locations.
- Local persistence, independent pure Kotlin reducer, injected store, deterministic model tests.
- Info shows installed build identity and copyable provenance.

## Build and verification
JDK 17, Gradle 8.9, Android SDK 35. Run gradle :app:testDebugUnitTest :app:assembleDebug and python3 -m unittest discover -s scripts -p 'test_*.py' -v.
PR CI builds disposable previews and runs emulator regression checks. A separate owner-controlled main workflow provides stable signed development APKs after signing setup. See [build channels, owner setup and evidence](docs/BUILD_AND_TEST.md). Stable signing is not configured automatically.

## Next slices
Custom places, optional per-person consent-based geofencing and synchronization, widget and tablet display. Never infer safety or real whereabouts from stale/missing data. No external assets or third-party fictional universe references.
