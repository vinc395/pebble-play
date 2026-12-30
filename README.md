# Pebble Play

A small offline touchscreen playground for Android phones and tablets. The pictures are the controls. Explore with a finger or pen, with no scores, lives, countdowns, adverts or purchases.

## Start playing

Choose a picture on either shelf. Swipe sideways or tap the big arrows at the bottom to see the other shelf. The house returns to the shelf. The curved arrow restarts a toy or undoes a stroke in Draw. Android Back returns to the shelf and exits from there. Home and the system navigation controls remain available.

| First shelf | How to play |
| --- | --- |
| Balloons | Tap or sweep over a balloon to hear its colour. |
| Feed me | Drag the food to the animal that wants it. |
| Little cars | Move along the road to drive. Tap the car to change its colour. |
| Duck pond | Catch a duck and carry it around the pond. |
| Draw | Pick a colour and draw. Tap the flower for a colouring outline. Use the eraser or undo. |
| Music | Try the two rows of keys or slide across the wide keyboard. Choose Bells or Piano. |
| Dino eggs | Tap an egg three times to hatch a dinosaur. Tap again to start over. |
| Fire engine | Aim the water at a flame or tap the engine for help. |

| Second shelf | How to play |
| --- | --- |
| Fruit baskets | Carry each fruit to the basket marked with its picture. |
| Stack up | Lift a block, move it and let it fall onto a stack. |
| Digger | Swing the excavator to fill the truck and tap the truck to unload. |
| Caterpillars | Guide the berry with a finger. Watch the caterpillars follow it. |
| Splash | Stir the water and pop the bubbles. |
| Shapes | Match both shape and colour to the slots. |
| Puzzles | Assemble a picture from four pieces. |
| Count to 10 | Open the flower buds one at a time. Touch a flower again to repeat its number. |

For matching toys, tap a piece and its destination instead of dragging it. Tapping a piece twice can help place it. There is no penalty for trying a different match.

## Grown-ups

Tap the lock on the shelf and answer the addition question. Set sounds, spoken language and session length, then tap **Start play**. The defaults are English, sounds on and no limit. Seven colours and numbers 1–10 have bundled synthetic pronunciations in English, Mandarin and Cantonese. The labels and grown-up controls are in English.

A session can last 5, 10, 15, 20 or 30 minutes. A local end time continues across closing and reopening the app. At the break screen a grown-up can start another session. This is a gentle reminder, not a security control. Changing the wall clock or clearing application storage can affect it. There is no device lock or device administration.

Draw keeps its canvas in memory while switching toys or resizing the window. The drawing disappears when the activity is destroyed. Older strokes are flattened to bound memory. The flower is a drawing guide and does not restrict marks to a region. Resizing can change the proportions of a drawing. Other toys may reset when resized.

### Privacy

The manifest declares no permissions. The app contains no network client, speech service, analytics, ads, tracking, accounts, camera, microphone, family photos or personal profiles. It stores only local settings and the session end time. Backup and transfer of settings are disabled. Audio is played from local WAV resources. Switching languages never asks the operating system to install voices.

### Devices and pen input

- Minimum Android 6.0 (API 23), target Android 15 (API 35). The app contains platform Java code compiled to DEX and Android resources. It has no native ABI requirement.
- Layout follows the available window and system insets, in both orientations. The same gestures work with a finger or an Android stylus.
- Draw uses Android [MotionEvent stylus data](https://developer.android.com/develop/ui/views/touch-and-input/stylus-input/advanced-stylus-features) including historical samples, pressure and eraser tool type. A pen can take priority over a second finger. An on-screen eraser works even when the hardware exposes no eraser. There are no Bluetooth or remote Air Actions.
- Tested using Android 8.0 emulation, including injected pen and eraser events. A physical Galaxy S25 Ultra and real tablet hardware have not been tested.

## Build and test

Open the project folder in Android Studio or use a JDK 17 or 21 and the Android SDK with platform 35, Build Tools 35.0.0 and Platform Tools. Set `ANDROID_HOME` or provide a local `local.properties` file. First-time setup needs access to the official build repositories. The installed app works offline.

```sh
python3 tools/check_sounds.py
./gradlew testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest assembleRelease
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w org.pebbleplay.test/android.test.InstrumentationTestRunner
```

Use a dedicated test emulator or test device. Session tests exercise local preferences. The Gradle wrapper pins version 8.11.1 and the download checksum. Android Gradle Plugin 8.9.1 builds the app. The optional GitHub Actions workflow runs only when manually requested. It checks the sound files, runs unit tests and lint, builds the APKs and checks the debug manifest.

### Installation and signing

For a supplied signed APK, download it on the Android device and open it from Files or Downloads. If Android asks, grant the file-opening app permission to install this package. Revoke that permission afterwards. Follow any organisation or device restrictions. For USB development, use `adb install path/to/signed.apk`.

The debug APK uses a development key. The release build produces an unsigned APK under `app/build/outputs/apk/release/`. For a maintained distribution use Android Studio's **Generate Signed Bundle / APK** wizard with a release key stored privately outside this checkout. Keep a secure backup of the key. You can verify the signed file using `apksigner verify --verbose --print-certs path/to/signed.apk`.

An in-place update requires the same application ID, the same signing identity and a compatible version code. A differently signed build requires uninstalling the earlier one first, which clears settings. No private signing material is included here.

See [TESTING.md](TESTING.md) for the validation scope and [NOTICES.md](NOTICES.md) for licences and the upstream review.
