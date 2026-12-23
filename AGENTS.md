# LexiCard Android handoff

## Working agreement

Answer in Turkish unless requested otherwise. Prefer small, tested changes. Distinguish a question, a preview, source delivery and a published build. Report actual checks and remaining uncertainty. See [portable instructions](docs/ai/Yazilim-Asistani.md) and the [hook guide](docs/ai/README.md).

Read the matching SKILL.md under .agents/skills/ when useful. Use scope-first for unclear scope, debug-first for regressions, change-review for reviews and handoff for session transfers. Use caveman-tr only when concise mode is requested. Use widget-check for RemoteViews changes and release-check before distribution. Mirror updates in .claude/skills/. Run `python scripts/check_project.py` and `python scripts/test_hooks.py -v` after changing the checks. Local hooks do not run on GitHub API commits.

## Release 1.4.0 (versionCode 7)

1.4.0 is distributed as LexiCard 1.4, a separate installation because the 1.3.2 signing key was unavailable. Data from earlier packages stays in those apps. Do not recommend uninstalling them to migrate progress.

QuickAddActivity is a non-exported dialog launched by an immutable activity PendingIntent and the in-app add button. Keep the manual form accessible. All three widget XML variants split the reveal row and restore its full width when showing a translation. QuickLookup uses a local shed card, then Free Dictionary API with the existing translation helper, or direct Tatoeba translations when the dictionary has no suitable example. Store attribution in VocabWord.source. No generated placeholder sentences for quick add. VocabRepository.learnNow reuses existing IDs, sets LEARNING, selects the word and clears the reveal state. A conflicting filter switches to ALL.

Device checks still needed: try shed offline, an unseen word online, re-adding a known card, cancel during lookup, flipping the translation and narrow widget widths. Unit tests use fixtures and do not exercise Android launcher rendering.

## Layout history

The owner wants a full-height home screen card with tight spacing between the word, example, translation and actions. Keep the dark palette, highlighted word, IPA, speech and app shortcuts. The visible badge shows the current word's level. Tapping it cycles the filter. Do not restore the separate B2+C1 pill. The in-app filter remains available.

This snapshot builds on GitHub commit 8f6c402. The previous 1.3.0 preview centered a wrap_content card inside a transparent frame. On the phone this exposed large strips of wallpaper above and below the card. In 1.3.1 both the frame and widget_root fill the launcher bounds. The example container uses 0dp plus weight and the example TextView fills it. Keep the quote background on the filled area. The launcher may still reserve outer padding.

## Code map

- app/src/main/java/com/lexicard/vocabwidget/widget/VocabWidgetProvider.kt builds RemoteViews. Android 12+ uses a size map with compact, medium (220×255 dp) and expanded (240×315 dp) layouts. Older devices use height thresholds. Update both paths together.
- app/src/main/res/layout/widget_vocab_{compact,card,expanded}.xml share view IDs. The expanded layout increases typography and button size. Compact shares vertical space with the reveal and action rows.
- The published APK has versionCode 7 and versionName 1.4.0. Local debug builds append .debug to the application ID and -debug to the version. The manifest uses the LexiCard 1.4 app label for both launcher and widget picker.
- Vocabulary data, scheduling, TTS and weekly sync are unchanged.

## Distribution and signing

- Publish one release APK at releases/LexiCard-B2-C1-Widget.apk. Keep the README and handoff current.
- Keep applicationId com.lexicard.vocabwidget.mobile, the widget receiver class and signing certificate stable. Increase versionCode for the next release. The old 1.3.x applicationId ended in .preview.
- The dedicated signing key is private and outside this repository. Never commit signing credentials. Check for the existing key in the original private project workspace before building updates. Do not silently replace a missing key. Back it up securely before retiring that environment.
- Check apksigner verify --print-certs against certificate SHA-256 139461d1199a6125a9723a1020df81b1fa99766bad04cc563e77c923cd2f2269. Verify that the GitHub download matches the signed artifact.

## Verification and next steps

Run `./gradlew testReleaseUnitTest assembleRelease` with Android SDK 35 and JDK 17 or compatible. The APK is generated at app/build/outputs/apk/release/ (unsigned unless keystore.properties configures signing). The nine unit tests do not test widget rendering.

Next, verify 1.4.0 on a phone at the same grid size as the prior preview. Check all three sizes, long words and translations, large system fonts, reveal/hide, filter, speech, both action buttons and the completed deck state. Confirm the background fills the allocated height and buttons stay visible. Ask for a screenshot if spacing still needs adjustment. Keep release notes and these instructions current.
