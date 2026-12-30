# Verification for version 1.0.0

## Checks performed

- Built debug, test and release variants with OpenJDK 21, Gradle 8.11.1, Android Gradle Plugin 8.9.1 and Android SDK 35. Android lint found no issues. All four local JUnit tests passed.
- Installed the debug APK and the instrumentation package on an Android 8.0 API 26 x86 software emulator. All 18 tests passed with the phone and tablet configurations. The suite covers all 16 toys, injected MotionEvents through the Android View, pen pressure, erasing, finger strokes, undo, word resource availability, incorrect and correct parent gate answers, an expired deadline on launch and a new session.
- Inspected the two shelves and balloon interaction. Checked the layout in portrait and landscape using 480 × 854 at 220 dpi and a 720 × 1100 at 160 dpi window override. The latter models a tablet window on the same emulator.
- Installed the separately signed release APK after removing the test builds. Launched it from the Android launcher activity, drew with a touch swipe, returned to the shelf and opened the grown-up gate.
- Verified v1, v2 and v3 APK signatures and alignment. Inspected the final manifest for zero requested permissions and disabled backup. Verified that the APK contains no native libraries and contains all 67 WAV files byte for byte.

## Scope and remaining device checks

The emulator used software rendering and no host audio output. Automated tests check the sound data and the events that trigger individual words and notes. No native-speaker evaluation of pronunciation quality was performed. The emulator produced a system UI delay during its initial boot. No app crash occurred during the test runs.

Before a wider release, check a physical tablet and a Galaxy S25 Ultra. In Draw, compare light and firm pressure with a pen, rest a hand on the screen, undo, switch to the eraser, toggle the flower and rotate the phone. Try the three languages in airplane mode, listen at low media volume, turn sounds off, and verify that the system navigation gestures still work at the screen edges. Include a timed session with the screen off and on, then confirm that the parent gate appears.
