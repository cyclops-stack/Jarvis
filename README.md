# Jarvis for Android

Jarvis recognizes a set of spoken English commands locally. It works on Android 9 and later. This is a personal, locally signed APK. It does not need a cloud account, subscription or internet permission.

[Download Jarvis 1.1 for Android](https://github.com/cyclops-stack/Jarvis/raw/refs/heads/version-one/releases/v1.1/Jarvis.apk) · [Release notes](https://github.com/cyclops-stack/Jarvis/releases/tag/v1.1) · [SHA-256 checksum](releases/v1.1/SHA256SUMS)

## Install or update

Open **Jarvis.apk** and choose **Update** if you already have version 1.0. You can leave the existing installation in place. This build is distributed outside Google Play. Keep Play Protect enabled. Allow about 200 MB of free space for the download, installation and English speech model.

## First voice check

1. Tap **Start listening** in Voice or Setup. Allow microphone access and notifications. Keep the app open while it loads the model. The badge changes from **Mic off** to **Starting** and then **Listening**.
2. Tap **Test reply**. Check that the time appears. This tests the response and speaker separately from the microphone.
3. Say **“Jarvis, what time is it?”** in English. You can also say **“Jarvis”**, wait for the beep and give one command within eight seconds.
4. If Jarvis misses the wake word, tap the large waveform. When **Speak now** appears, say **“time”** without the wake word. The tap applies to one command while Voice is visible.
5. Say **“Jarvis, stop listening”** or use the notification or app to stop. Start listening again after a reboot or after installing new apps.

## Setup on HyperOS and other Android phones

You can use voice commands without replacing your current assistant. **Hands-free requests** is optional. It helps Android bring up the unlock screen when Jarvis is running in the background.

[Setup screen](docs/setup-1.1.png) · [Hands-free guide](docs/hands-free-1.1.png) · [After choosing Jarvis](docs/assistant-selected-1.1.png)

- In **Setup → Hands-free requests**, tap **Default apps**. Look for **Digital assistant app** or **Assist & voice input**, then select **Jarvis**. If this menu is unavailable, try **Voice input** in the same dialog. You can restore your previous assistant in Android Settings.
- Android may show a standard warning about screen contents. Jarvis does not need access to screen text or screenshots. If your phone offers those switches, you can leave them off.
- On HyperOS, search Settings for **Default apps**. Some versions also expose it under **Apps → Manage apps → ⋮ → Other settings → Default apps**. Menu names vary. If Jarvis is absent from the list, keep your current assistant and use **Continue with Jarvis** in notifications.
- **Flashlight** needs camera permission. The app uses the torch switch and takes no photos. Restart listening after changing this permission.
- **Add a contact** stores only the selected name and phone number in private app storage. Adding a shortcut updates the recognizer automatically. Check the number before calling or sending a message.

## What happens at the lock screen

“Jarvis” is a wake word. It cannot identify your voice. Someone nearby or a recording could trigger commands. Turn listening off when you need privacy. Continuous listening uses extra battery. Audio is processed in memory and discarded. The app does not save recordings or transcripts.

When you request an unlock, app launch, phone call or text, Jarvis asks Android to handle any required authentication. It never sees or enters your PIN, pattern or password. If Android considers your phone trusted or no secure lock is set, Android may dismiss the lock screen without another check. Keep a secure screen lock enabled.

Some phones restrict waking the display from background apps. If nothing opens, wake the screen and tap **Continue with Jarvis** within one minute. The notification does not reveal contact names or message contents. If you cannot see it, check Android’s notification and lock-screen settings for Jarvis.

## Voice commands

Start each phrase with **Jarvis**, or give one command when **Speak now** is displayed.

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

- **Mic issue or no sound** — Check the phone’s microphone privacy toggle, close other recording apps and end active calls. Tap **Setup → Microphone input** to switch between Standard and Alternate. The microphone restarts automatically. Speak near the phone and check for movement in the waveform.
- **Time appears but nothing is spoken** — Turn up media volume, check Bluetooth audio routing and enable **Setup → Spoken replies**. Open **Setup → System voice**, install an English voice that works offline, then restart listening. Jarvis displays written replies even if speech output is unavailable.
- **The microphone detects speech but misses Jarvis** — Tap the waveform and say “battery level”. Use short English phrases and wait for the previous reply to end.
- **Missed app or contact** — The small English model has a limited vocabulary. Try a distinct, common English name such as Alex. Names, accents and background noise affect accuracy.
- **Phone sleeps** — Some manufacturers stop microphone services to reduce battery usage. On HyperOS, check Jarvis → Battery saver in App info if listening stops after locking. Allowing background use can increase battery drain. Reopen the app and press Start listening if the notification disappears. A device or work-profile policy can also limit background operation.
- **Change access or uninstall** — Open Android Settings → Apps → Jarvis. Uninstalling deletes local shortcuts and the offline model. You can also restore your preferred digital assistant in Default apps.

## Build from source

Use Linux, Python 3.9+, a Java 17 or 21 installation with keytool, Android SDK Platform 36 and Android Build Tools 35.0.0. Set `ANDROID_HOME` to your SDK root, then run `python3 build.py`. The script downloads the Eclipse Java compiler, Vosk Android, JNA and the small US English speech model. Each download is checked against its pinned SHA-256 digest. A later build can reuse those downloads offline.

The builder runs the command tests, compiles Android resources and Java classes, generates DEX, packages the four supported Android ABIs, aligns the APK and verifies the signature. Output is `build/Jarvis.apk`. Keep the generated `.cache/local.p12` and its password private if you plan to sign updates. A locally rebuilt APK uses your own key and cannot replace an installed build signed with a different key.

See `licenses/` for the third-party license texts and `TESTING.md` for the checks and limitations.
