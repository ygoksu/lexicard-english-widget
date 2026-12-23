# LexiCard Android handoff

## Current state

The owner wants a full-height home screen card with tight spacing between the word, example, translation and actions. Keep the dark palette, highlighted word, IPA, speech and app shortcuts. The visible badge shows the current word's level. Tapping it cycles the filter. Do not restore the separate B2+C1 pill. The in-app filter remains available.

This snapshot builds on GitHub commit 8f6c402. The previous 1.3.0 preview centered a wrap_content card inside a transparent frame. On the phone this exposed large strips of wallpaper above and below the card. In 1.3.1 both the frame and widget_root fill the launcher bounds. The example container uses 0dp plus weight and the example TextView fills it. Keep the quote background on the filled area. The launcher may still reserve outer padding.

## Code map

- app/src/main/java/com/lexicard/vocabwidget/widget/VocabWidgetProvider.kt builds RemoteViews. Android 12+ uses a size map with compact, medium (220×255 dp) and expanded (240×315 dp) layouts. Older devices use height thresholds. Update both paths together.
- app/src/main/res/layout/widget_vocab_{compact,card,expanded}.xml share view IDs. The expanded layout increases typography and button size. Compact shares vertical space with the reveal and action rows.
- app/build.gradle.kts sets versionCode 6 and versionName 1.3.2. Local debug builds append .debug to the application ID and -debug to the version. The manifest uses the LexiCard app label for both launcher and widget picker.
- Vocabulary data, scheduling, TTS and weekly sync are unchanged.

## Distribution and signing

- Publish a single release build at releases/LexiCard-B2-C1-Widget.apk. Update README.md and this handoff together. Keep the visible name LexiCard.
- Preserve applicationId com.lexicard.vocabwidget.preview and the widget receiver class. The internal suffix allows in-place updates from 1.3.0 and 1.3.1. The older 1.2.0 package has a different ID and key and cannot be upgraded by this APK. Its data is separate.
- 1.3.2 uses the release build type with debugging disabled. To keep update compatibility it was signed locally with the same development key as 1.3.1. The key is environment-specific. A newly generated debug keystore cannot sign compatible updates. Never commit key files or credentials. Before broader distribution, arrange durable signing and plan migration if changing keys.
- Check the APK with apksigner verify --print-certs. Expected certificate SHA-256 is 63f620ab79339e742d9d5701fa7096eb4e7f4904ea8d57d006d645f09b5756e3. Increase versionCode on each update. Verify that the GitHub download matches the signed artifact.

## Verification and next steps

Run `./gradlew testReleaseUnitTest assembleRelease` with Android SDK 35 and JDK 17 or compatible. The APK is generated at app/build/outputs/apk/release/ (unsigned unless keystore.properties configures signing). All three vocabulary unit tests passed for 1.3.2. They do not test widget rendering.

Next, verify 1.3.2 on a phone at the same grid size as the prior preview. Check all three sizes, long words and translations, large system fonts, reveal/hide, filter, speech, both action buttons and the completed deck state. Confirm the background fills the allocated height and buttons stay visible. Ask for a screenshot if spacing still needs adjustment. Keep release notes and these instructions current.
