# Plainsum

A scientific calculator for Android, laid out like the one on your desk. No ads, no tracking and no internet permission.

<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="240" alt="Plainsum showing the square root of 3 squared plus 4 squared equals 5"> <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="240" alt="A list of earlier calculations and their answers">

- Trig with inverses and hyperbolics, in degrees or radians
- Logs, powers, roots, factorials, percentages and scientific notation
- Answers as you type, a movable cursor, and a history of your last 50 answers
- Phone, tablet and landscape layouts
- Needs Android 8 or newer

## Build it

You need JDK 17 or newer and the Android SDK (platform 37.0, build tools 36.0.0).

    ./gradlew assembleDebug
    ./gradlew testDebugUnitTest

`release.ps1` builds the signed release files on Windows.

## How it was made

The code was written with Claude, an AI assistant.

## Licence

GPL-3.0. See [LICENSE](LICENSE).
