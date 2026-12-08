#!/usr/bin/env bash
set -euo pipefail
mkdir -p evidence/screenshots
pkg=at.cip.arcaneclock.preview
gradle --no-daemon :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell pm clear "$pkg"
adb shell am instrument -w -r "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee evidence/instrumentation.txt
grep -E 'OK \([1-9][0-9]* tests?\)' evidence/instrumentation.txt
! grep -E 'FAILURES!!!|INSTRUMENTATION_FAILED|Process crashed' evidence/instrumentation.txt
for name in clock-empty clock-populated clock-recreated; do
  adb exec-out run-as "$pkg" cat "files/$name.png" > "evidence/screenshots/$name.png"
  test -s "evidence/screenshots/$name.png"
done
adb exec-out run-as "$pkg" cat shared_prefs/clock.xml > evidence/before-update.xml
grep -F Ada evidence/before-update.xml
grep -F Ben evidence/before-update.xml
ARCANE_VERSION_CODE=2 gradle --no-daemon :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am force-stop "$pkg"
adb shell am start -W -n "$pkg/at.cip.arcaneclock.MainActivity"
adb exec-out run-as "$pkg" cat shared_prefs/clock.xml > evidence/after-update.xml
cmp evidence/before-update.xml evidence/after-update.xml
adb shell dumpsys package "$pkg" > evidence/updated-package.txt
grep -F 'versionCode=2' evidence/updated-package.txt
