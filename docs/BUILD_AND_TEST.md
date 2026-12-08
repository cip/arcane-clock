# Android build and test channels

## Preview
PR and main validation use the disposable package at.cip.arcaneclock.preview and ephemeral debug signing. Artifacts are never presented as update-compatible. A separate emulator job installs the preview, exercises real Compose UI and SharedPreferences, saves screenshots, recreates the Activity, and installs a higher-code preview signed with the same runner's debug key. It checks the stored XML byte-for-byte before and after the upgrade. This is not a test of the owner's stable certificate or migration from the old preview.

Screenshot checks compare the rendered empty and populated dial, assert a coarse independent color/geometry invariant, and compare the populated dial against its recreated version. PNGs are uploaded as evidence. These are same-run visual regressions, not yet a reviewed cross-commit golden baseline. The comparator is implemented: add the three reviewed PNGs from a successful fixed-profile emulator run to app/src/androidTest/assets/golden/ (clock-empty.png, clock-populated.png, clock-recreated.png). All three must exist if any is present. Each future run compares size and mean per-channel pixel difference (<1.0). Review and explicitly commit the initial golden files; do not silently regenerate on failures. Until then the instrumentation logs that golden comparisons were skipped.

## Stable development APK
The manually dispatched workflow on main uses package at.cip.arcaneclock, a dedicated owner-controlled signing key, and the repository-wide build-counter branch. Counter seed 1 (no previous stable APK). Each new stable build reserves the next code through a non-force push with bounded contention retries; reruns reserve again, gaps are allowed. Never delete, reset, or force-push build-counter. Do not copy the disposable preview key. Do not publish a lower version as latest; only exact-build artifacts are provided.

Owner setup (required; no secrets should be sent in chat or committed):
1. Create a GitHub Actions environment named stable-signing. Restrict its deployment branch to main, and require review if available. The workflow does not use pull_request_target or sign PR artifacts.
2. On your trusted machine create a dedicated keystore, e.g. run:
   keytool -genkeypair -v -keystore arcane-development.jks -alias arcane -keyalg RSA -keysize 3072 -validity 10000
   Choose a strong password when prompted, back up the encrypted keystore and credentials securely. Never lose or rotate the signing key casually.
3. Add environment secrets ARCANE_KEYSTORE_B64 (base64 of the keystore), ARCANE_STORE_PASSWORD, ARCANE_KEY_ALIAS, ARCANE_KEY_PASSWORD. A key password equal to the store password is acceptable if required by the keystore format. Use local GitHub CLI or Settings UI; avoid shell history/terminal output containing passwords.
   Example for the binary: base64 < arcane-development.jks | tr -d '\n' | gh secret set ARCANE_KEYSTORE_B64 --env stable-signing --repo cip/arcane-clock
4. Use keytool -list -v -keystore arcane-development.jks -alias arcane to obtain the SHA256 certificate fingerprint. Add it as environment variable ARCANE_CERT_SHA256, exactly 64 hexadecimal digits without colons.
5. Protect build-counter against deletion and non-fast-forward changes without blocking the CI token's fast-forward reservation pushes. Restrict write access to trusted actors. If the branch is lost, determine the highest ever distributed code from actual APK records and recover strictly above it, never from a guessed default.
6. After reviewing and merging the PR, dispatch Stable development APK on main. Missing credentials fail closed. Verify the run and its exact artifact. Test a stable-to-stable update with real sample data before relying on update compatibility.

This is a debug/development distribution track, not a Play Store production release. The existing preview app remains installed separately; there is no automatic data transfer. Do not uninstall it to make room. The stable APK is debuggable and should not be used for sensitive production data. Actual stable signing and device upgrade verification remain pending until the owner provisions the key.

## Evidence
Report exact run, built commit/ref, allocated code, versionName, certificate fingerprint, and test evidence. PR preview and stable APK validation are separate. No untested emulator or device result should be claimed. CI uploads exact-run artifacts only; no mutable latest pointer.
