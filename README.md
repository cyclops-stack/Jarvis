# Jarvis for Android

Jarvis recognizes a set of spoken English commands locally. It works on Android 9 and later. This is a personal, locally signed APK. It does not need a cloud account, subscription or internet permission.

[Download Jarvis 1.0 for Android](https://github.com/cyclops-stack/Jarvis/raw/refs/heads/version-one/releases/v1.0/Jarvis.apk) · [Release notes](https://github.com/cyclops-stack/Jarvis/releases/tag/v1.0) · [SHA-256 checksum](releases/v1.0/SHA256SUMS)

## Get started

1. Open **Jarvis.apk** on your phone. This build is distributed outside Google Play. Only install APKs from a source you trust. Keep Play Protect enabled.
2. In **Setup**, choose the options you want before starting the microphone.
   - **Hands-free requests** lets you choose Jarvis as Android’s default digital assistant. This replaces your current assistant and can affect system voice input. You can change it back in Android Settings under Apps → Default apps → Digital assistant. Android 9 may call this menu Assist & voice input. You can keep your existing assistant and use Jarvis’s notification when Android restricts background app launches.
   - **Flashlight** needs camera permission. The app uses the torch switch and takes no photos.
   - **Add a contact** lets you select one number and give it a short English voice name. Only those shortcuts are stored, in private app storage. Use distinct names and check the phone number. You can remove shortcuts here.
   - **Spoken replies** uses an English offline voice from your phone’s text-to-speech engine. If the phone has no offline English voice, try installing one in Android’s text-to-speech settings. The app also displays status text.
3. Tap **Voice → Start listening**. Allow the microphone and notifications. Wait for **Listening for “Jarvis”**. The first start unpacks the speech model. Allow about 200 MB of free space for the download, installation and model.
4. Say **“Jarvis, what time is it?”** in one phrase. Then lock the phone and try **“Jarvis, unlock my phone.”** Keep the phone close enough to hear you.
5. Say **“Jarvis, stop listening”** or use the notification or app to stop. Start listening again after a reboot or after adding new contact names, apps or camera access.

## What happens at the lock screen

“Jarvis” is a wake word. It cannot identify your voice. Someone nearby or a recording could trigger commands. Turn listening off when you need privacy. Continuous listening uses extra battery. Audio is processed in memory and discarded. The app does not save recordings or transcripts.

When you request an unlock, app launch, phone call or text, Jarvis asks Android to handle any required authentication. It never sees or enters your PIN, pattern or password. If Android considers your phone trusted or no secure lock is set, Android may dismiss the lock screen without another check. Keep a secure screen lock enabled.

Some phones restrict waking the display from background apps. If nothing opens, wake the screen and tap **Continue with Jarvis** within one minute. The notification does not reveal contact names or message contents. If you cannot see it, check Android’s notification and lock-screen settings for Jarvis.

## Voice commands

Start every phrase with **Jarvis**.

| Say | What happens |
| --- | --- |
| “Unlock my phone” | Requests Android’s unlock screen. |
| “Open camera” or “Open settings” | Opens the named app after any required unlock. Use an installed app’s English launcher name. |
| “Call Alex” | Opens the dialer for your saved shortcut. Verify the number and tap Call. |
| “Text Alex saying I am on my way” | Opens a draft. Check the number and text, then tap Send. If dictation fails, the draft may be empty. “Text Alex” opens an empty draft. |
| “Flashlight on” or “Flashlight off” | Switches the rear torch on a supported phone. |
| “Play music”, “Pause music”, “Next track” or “Previous track” | Sends a control to a compatible media player. Start a playlist in your player first. |
| “Volume up” or “Volume down” | Changes media volume by one step. |
| “What time is it?” or “Battery level” | Gives the time or charge level. |
| “Set a timer for five minutes” | Starts one timer. Use 1–99 seconds, 1–99 minutes or 1–24 hours. |
| “Check timer” or “Cancel timer” | Reports or cancels that timer. |
| “Stop listening” | Stops the microphone, cancels any timer and turns off a torch activated by Jarvis. |

Timers depend on the listening service. They end if Android stops the app or the device restarts. Timer sounds follow notification and Do Not Disturb settings. Use your system Clock for essential alarms.

## Troubleshooting

- **No response** — Check the ongoing notification and Android’s microphone privacy switch. Speak in one phrase with a clear pause afterward. Wait for a spoken reply to finish before trying another command. Other recording apps and calls can take over the microphone.
- **Missed app or contact** — The small English model has a limited vocabulary. Try a distinct, common English name such as Alex and restart listening. Names, accents and background noise affect accuracy.
- **Phone sleeps** — Some manufacturers stop microphone services to reduce battery usage. Reopen the app and press Start listening if the notification disappears. A device or work-profile policy can also limit background operation.
- **Change access or uninstall** — Open Android Settings → Apps → Jarvis. Uninstalling deletes local shortcuts and the offline model. You can also restore your preferred digital assistant in Default apps.

## Build from source

Use Linux, Python 3.9+, a Java 17 or 21 installation with keytool, Android SDK Platform 36 and Android Build Tools 35.0.0. Set `ANDROID_HOME` to your SDK root, then run `python3 build.py`. The script downloads the Eclipse Java compiler, Vosk Android, JNA and the small US English speech model. Each download is checked against its pinned SHA-256 digest. A later build can reuse those downloads offline.

The builder runs the command tests, compiles Android resources and Java classes, generates DEX, packages the four supported Android ABIs, aligns the APK and verifies the signature. Output is `build/Jarvis.apk`. Keep the generated `.cache/local.p12` and its password private if you plan to sign updates. A locally rebuilt APK uses your own key and cannot replace an installed build signed with a different key.

See `licenses/` for the third-party license texts and `TESTING.md` for the checks and limitations.
