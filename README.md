# Chess Hub for Android

The Android version of the iOS app Chess Hub, for phones and tablets with Android 13 (API 33) or later. Kotlin, Jetpack Compose, one activity, 50 languages.

## Building

Open the project in Android Studio, or use its Java runtime on the command line:

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew :app:assembleDebug
```

| Task | What it does |
|---|---|
| `:app:testDebugUnitTest` | Unit tests |
| `:app:connectedDebugAndroidTest` | Tests on a device: solving a puzzle, gestures, 3D rendering, all languages. Uninstalls the app afterwards, together with its data |
| `:app:lintDebug` | Android lint |
| `:app:assembleRelease` | Release build, unsigned until a signing key is configured |

## Structure

Everything is in `app/src/main/java/com/sebastianstrus/chesshub`.

| Package | Contents |
|---|---|
| `chess`, `game` | The rules of chess, and a puzzle while it is being solved |
| `data` | Puzzles, progress, settings and languages |
| `billing` | Premium, sold through Google Play |
| `feedback`, `notifications`, `review` | Sounds and vibration, the daily reminder, asking for a rating |
| `di` | `AppContainer` creates everything that lives as long as the app |
| `ui` | Screens, navigation and theme |
| `ui/ar` | The 3D board. It stands in the real world where ARCore is available, and in a quiet room everywhere else |

## Premium

The app expects these products in the Play Console:

| Product id | Type |
|---|---|
| `com.chesshub.premium.monthly` | Subscription |
| `com.chesshub.premium.yearly` | Subscription |
| `com.chesshub.premium.lifetime` | One-time product |

Names and prices come from the Play Console, so they are translated there. A subscription may have an offer that starts with a free week; the paywall then advertises it to everybody who can still get it.

Debug builds sell from a local catalogue, so that the paywall can be tried without the Play Store. To use the real one in a debug build:

```bash
./gradlew :app:assembleDebug -Pchesshub.localBilling=false
```

## Files that come from the iOS project

Run these from the project folder after something has changed on iOS. The scripts look for the iOS project in `~/Desktop/Chess-Hub`.

| Command | Creates |
|---|---|
| `python3 tools/localization/import_ios_strings.py` | `res/values*/strings.xml`. Do not edit these files by hand: change `android_strings.json` or `key_map.tsv` next to the script |
| `tools/pieces/convert_pieces.sh` | The piece sets |
| `python3 tools/models/convert_models.py` | The 3D pieces |
| `swift tools/icon/make_icon.swift <icon.png> app/src/main` | The layers of the app icon |
| `swift tools/icon/make_symbols.swift` | The chess symbols used as icons |

## Before the first release

1. Create the products above in the Play Console.
2. Configure a signing key for the release build.
3. Try a purchase with a licence tester, and the board in the real world on a device with Google Play Services for AR. An emulator cannot do either.
