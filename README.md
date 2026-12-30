# Nothing Calendar

Two native Android home-screen widgets on a flat card that follows the system light or dark mode. Events carry a bar in their calendar's color, all-day events are tinted chips, and whatever is happening now is marked in red.

- **Today + Upcoming** shows a dot-matrix date beside today's events. Spare rows go to later days, each under a heading such as Tomorrow, Thursday or Jan 15. A taller widget shows more events.
- **Today + Month** shows today's events with start and end times beside this month's calendar. Later days fill any room left below them, and take over once today is done.

## Install and add the widget

1. Install the app with [Obtainium](https://github.com/ImranR98/Obtainium), which also tells you about new releases. Open **Add App**, paste this URL, tap **Add**, then install:

   ```text
   https://github.com/thrddqno/nothing-calendar-widget
   ```

   To build it yourself instead, run `./gradlew assembleDebug` and install `app/build/outputs/apk/debug/app-debug.apk`.
2. Open Nothing Calendar and allow calendar access.
3. Tap **Add** under **Today + Upcoming** or **Today + Month**. If your launcher doesn't support that, long-press the home screen and pick the widget from the widget list under **Nothing Calendar**.

Debug builds and releases are signed with different keys. To switch between them, uninstall the app first, then grant calendar access and add the widget again.

The requested size is four columns by two rows. Actual dimensions depend on the launcher. Tap the date or the month to open the calendar, or tap an event to open that occurrence. The app reads calendar data without editing it.

The widgets refresh on calendar and time changes. Android also schedules periodic widget updates. On Android 12 and newer, chip widths follow the length of the event names; on older versions, paired chips are the same width.

## Widget settings

Open the app and tap **Widget settings**. The choices apply to both widgets:

- **Calendars** picks which calendars show up. Until you change it, the widgets follow what is visible in your calendar app.
- **Upcoming days** shows later days, or only today when switched off. **Look ahead** sets how far: 7, 14 or 30 days.
- **All-day events** shows or hides holidays, birthdays and trips.
- **Week starts on** switches the month calendar between Sunday and Monday.

## Build and test

Use JDK 25, Android SDK 37, and an Android 10 (API 29) or newer device or emulator.

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest
./gradlew connectedDebugAndroidTest
```

Verify the widget picker, light and dark mode, row fit at larger system text sizes, and event taps on the target launcher.

## GitHub APK releases

Configure these repository secrets under **Settings → Secrets and variables → Actions** using a dedicated Android release keystore.

| Secret | Value |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Base64-encoded keystore file |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password |
| `ANDROID_KEY_ALIAS` | Signing key alias |
| `ANDROID_KEY_PASSWORD` | Signing key password |

Create the key once with Android Studio's **Generate Signed Bundle / APK** dialog or `keytool`, and keep a secure backup outside the repository. Reuse the same key for every release. An APK installed with a different key, including a local debug APK, needs a one-time reinstall.

Push a tag matching the app's `versionName` to publish the signed APK to GitHub Releases. Increase `versionCode` for each release so Android recognizes it as an update.

```bash
git tag v0.7.3
git push origin v0.7.3
```
