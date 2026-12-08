# Arcane Clock

A magical family whereabouts clock for Android, with an original antique brass and parchment design. One hand per person, not a timepiece.

## Preview 0.1.0
- German UI, eight fixed statuses, up to eight named hands, animated status changes.
- Add, rename, and explicitly remove people. All data remains local; no network or location permissions.
- New people start at Unknown; statuses are manually declared, not verified or live locations.
- Local persistence, independent pure Kotlin reducer, injected store, deterministic model tests.
- Info shows installed build identity and copyable provenance.

## Build
JDK 17, Gradle 8.9 and Android SDK 35. Run `gradle :app:testDebugUnitTest :app:assembleDebug`. CI uses a pinned Gradle distribution (no wrapper yet). GitHub Actions publishes exact-run preview artifacts only after JVM tests and APK identity/signature checks.

**Preview only:** application ID at.cip.arcaneclock.preview, versionCode 1 and ephemeral runner debug signing. Not a stable upgrade channel. Do not rely on in-place upgrades or put real data into disposable preview installs. Before distributing stable APKs, establish durable version allocation, secure stable signing, a production app ID and tested upgrade/data preservation. No emulator/device checks are claimed.

## Next slices
Custom places, optional per-person consent-based geofencing and synchronization, widget and tablet display. Never infer safety or real whereabouts from stale/missing data. No external assets or third-party fictional universe references.
