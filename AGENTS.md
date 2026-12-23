# LexiCard Android handoff

## Current state

The owner wants a full-height home screen card with tight spacing between the word, example, translation and actions. Keep the dark palette, highlighted word, IPA, speech and app shortcuts. The visible badge shows the current word's level. Tapping it cycles the filter. Do not restore the separate B2+C1 pill. The in-app filter remains available.

This snapshot builds on GitHub commit 8f6c402. The previous 1.3.0 preview centered a wrap_content card inside a transparent frame. On the phone this exposed large strips of wallpaper above and below the card. In 1.3.1 both the frame and widget_root fill the launcher bounds. The example container uses 0dp plus weight and the example TextView fills it. Keep the quote background on the filled area. The launcher may still reserve outer padding.

## Code map

- app/src/main/java/com/lexicard/vocabwidget/widget/VocabWidgetProvider.kt builds RemoteViews. Android 12+ uses a size map with compact, medium (220×255 dp) and expanded (240×315 dp) layouts. Older devices use height thresholds. Update both paths together.
- app/src/main/res/layout/widget_vocab_{compact,card,expanded}.xml share view IDs. The expanded layout increases typography and button size. Compact shares vertical space with the reveal and action rows.
- app/build.gradle.kts sets versionCode 5, versionName 1.3.1 and a debug-only .preview suffix. The debug label lives in app/src/debug/res/values/strings.xml. The manifest uses the app label for the widget picker.
- Vocabulary data, scheduling, TTS and weekly sync are unchanged.

## Distribution and signing

- releases/LexiCard-1.3.1-preview.apk is a debug build of com.lexicard.vocabwidget.preview. Its signing certificate matches the distributed 1.3.0 preview. Preview has separate app data. APK SHA-256 is 9864ab19b39e318c35d55d836fc26666db10fdb690d9fa2b5bf91f48019a7cea.
- releases/LexiCard-B2-C1-Widget.apk remains the original 1.2.0 stable build of com.lexicard.vocabwidget. The original signing key was unavailable during this work. Preserve this file and its download URL until a compatible release is ready.
- Check each candidate with apksigner verify --print-certs and compare signer SHA-256 with the intended installed channel. Preview fingerprint is 63f620ab79339e742d9d5701fa7096eb4e7f4904ea8d57d006d645f09b5756e3. Stable fingerprint is 72f6101a593b66272b4fbf26f754d9117249aa8d3698f985994582003d69628d. A fresh environment usually creates a different debug key. Increment versionCode for the next build. Keep keystores and passwords out of Git.

## Verification and next steps

Run `./gradlew testDebugUnitTest assembleDebug` with Android SDK 35 and JDK 17 or compatible. The APK is generated at app/build/outputs/apk/debug/app-debug.apk. All three vocabulary unit tests passed for 1.3.1. They do not test widget rendering.

Next, verify 1.3.1 on a phone at the same grid size as the prior preview. Check all three sizes, long words and translations, large system fonts, reveal/hide, filter, speech, both action buttons and the completed deck state. Confirm the background fills the allocated height and buttons stay visible. Ask for a screenshot if spacing still needs adjustment. Keep release notes and these instructions current.
