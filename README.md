# Jarvis for Android

Jarvis 1.1.1 build 4 runs on Android 9 or later. Speech recognition and supported phone actions run locally. Optional online conversation requires your own OpenAI API key and an internet connection.

[Download Jarvis 1.1.1 build 4 for Android](https://github.com/cyclops-stack/Jarvis/raw/refs/heads/version-one/releases/v1.1.1/Jarvis.apk) · [Release notes](https://github.com/cyclops-stack/Jarvis/releases/tag/v1.1.1) · [SHA-256 checksum](releases/v1.1.1/SHA256SUMS)

## Install or update

Open **Jarvis.apk** and choose **Update**. The version name stays at 1.1.1. Android version code 4 replaces the original build 3. See the bottom of Setup for your build number. You can leave the existing installation in place. This build is distributed outside Google Play. Keep Play Protect enabled. Allow about 500 MB of free space for the download, installation and both speech models.

## First voice check

1. Tap **Start listening** in Voice or Setup. Allow microphone access and notifications. Keep the app open while it loads the model. The badge changes from **Mic off** to **Starting** and then **Listening**.
2. Tap **Test reply**. Check that the time appears. This tests the response and speaker separately from the microphone.
3. Say **“Jarvis, what time is it?”** in English. You can also say **“Jarvis”**, wait for the beep and give one command within fifteen seconds.
4. If Jarvis misses the wake word, tap the large waveform. When **Speak now** appears, say **“time”** without the wake word. The tap applies to one command while Voice is visible.
5. Say **“Jarvis, stop listening”** or use the notification or app to stop. Start listening again after a reboot or after installing new apps.

## Wake, talk and lock

**“Jarvis, wake up”** now starts a listening window. You can leave the screen off. Wait for the beep or **Speak now**, then give one request. You can also tap the waveform. **Wake up** leaves the screen lock alone. Start listening manually after reboot or if Android stops the app. The microphone notification stays visible while listening.

**English and Hinglish are automatic.** Both models load when you start listening. Say “Jarvis”, wait for the beep and speak in either language. Try “time batao”, “camera kholo”, “volume kam karo” or “what time is it?”. The next request can be in the other language. Short English commands also work in one phrase. The beep gives better results for mixed speech, names and longer requests. The recognizers can miss words or pick the wrong language. Loading both models uses additional memory and battery.

Offline small talk includes “kaise ho”, “ek joke sunao”, “how are you?”, “thank you” and “what day is it?”. Install offline English and Hindi voices in **Setup → System voice**. Some replies are in English. Jarvis prefers a slightly lower British English voice when available. Voice quality depends on the installed text-to-speech engine.

**Online chat** on the Voice tab appears after starting the microphone. Stay on the unlocked Voice screen, enter your own OpenAI API key and choose Start chat. Ask a question when **Speak now** appears. After an online reply, you have 15 seconds for a conversational follow-up. These follow-ups cannot trigger phone actions. Say “Jarvis” again after a timeout. Tap **End online chat** or leave the app to end the session. To return to offline controls immediately, end chat.

**API key.** Use **Get API key** in the chat dialog or go to [OpenAI API keys](https://platform.openai.com/api-keys) and create a new secret key for your own use. [API billing](https://platform.openai.com/settings/organization/billing/overview) is separate from a ChatGPT subscription. Never share the key or put it in source code. You can skip online chat entirely for the device commands below.

**Privacy and cost.** Anyone nearby can speak. With online chat enabled, unmatched free speech and conversation turns go to OpenAI along with up to four previous turns, using gpt-4.1-mini. API billing is separate from ChatGPT. Internet permission is included for this opt-in feature. The app does not upload audio, the contact database or screen content. Any words interpreted as a chat question can be sent as text. End online chat before dictating private information. The app keeps the key and chat history in memory for the session. Closing the session cannot retract data already sent. Do not speak passwords, banking details or other secrets. Responses may be inaccurate. Only explicitly supported device actions can run.

**Screen lock** in Setup lets you grant Android device administrator permission for force-lock only. This is optional. Once enabled, say “Jarvis, lock my phone”. Anyone nearby can trigger it. Some devices require a PIN or password after a forced lock. Disable Screen lock before uninstalling. Unlocking is a separate request handled by Android. Jarvis cannot disable your secure lock or bypass banking app authentication.

## Setup on HyperOS and other Android phones

You can use voice commands without replacing your current assistant. **Hands-free requests** is optional. It helps Android bring up the unlock screen when Jarvis is running in the background.

Version 1.1 screenshots of the assistant picker (other settings have since changed)

[Setup screen](docs/setup-1.1.png) · [Hands-free guide](docs/hands-free-1.1.png) · [After choosing Jarvis](docs/assistant-selected-1.1.png)

- In **Setup → Hands-free requests**, tap **Default apps**. Look for **Digital assistant app** or **Assist & voice input**, then select **Jarvis**. If this menu is unavailable, try **Voice input** in the same dialog. You can restore your previous assistant in Android Settings.
- Android may show a standard warning about screen contents. Jarvis does not need access to screen text or screenshots. If your phone offers those switches, you can leave them off.
- On HyperOS, search Settings for **Default apps**. Some versions also expose it under **Apps → Manage apps → ⋮ → Other settings → Default apps**. Menu names vary. If Jarvis is absent from the list, keep your current assistant and use **Continue with Jarvis** in notifications.
- **Flashlight** needs camera permission. The app uses the torch switch and takes no photos. Restart listening after changing this permission.
- **Add a contact** stores only the selected name and phone number in private app storage. Adding a shortcut updates the recognizer automatically. For WhatsApp use a full international number beginning with + and the country code. Remove and re-add old shortcuts that lack the country code. Check the number before calling or sending a message.

## What happens at the lock screen

“Jarvis” is a wake word. It cannot identify your voice. Someone nearby or a recording could trigger commands. Turn listening off when you need privacy. Continuous listening uses extra battery. Audio is processed in memory and discarded. Jarvis does not write recordings or chat history to disk. See the optional chat data policy above.

When you request an unlock, app launch, phone call or text, Jarvis asks Android to handle any required authentication. It never sees or enters your PIN, pattern or password. If Android considers your phone trusted or no secure lock is set, Android may dismiss the lock screen without another check. Keep a secure screen lock enabled.

When Jarvis is the active default assistant it can ask Android to display the unlock screen through an assistant session. Use **Show Android unlock** to retry a stalled prompt. Some phones restrict waking the display from background apps. If nothing opens, wake the screen and tap **Continue with Jarvis** within one minute. The notification does not reveal contact names or message contents. If you cannot see it, check Android’s notification and lock-screen settings for Jarvis.

## WhatsApp drafts

1. Save a contact shortcut such as **Mom** with a full international number in Setup.
2. Say “Jarvis”, wait for the beep, then “WhatsApp Mom” or “Mom ko WhatsApp karo”. Complete any Android authentication.
3. Dictate after the next beep. Jarvis treats the entire utterance as draft text. Say “cancel” to discard. Review the recipient and wording in WhatsApp before tapping Send.

You can also say “WhatsApp Mom saying I am running late”, “open WhatsApp chat with Mom” or “type a WhatsApp message” to pick the recipient in WhatsApp. The standard WhatsApp app is preferred, with WhatsApp Business as a fallback. Jarvis cannot read existing chats or send autonomously.

## Voice commands

Start each phrase with **Jarvis**, or give one command when **Speak now** is displayed.

| Say | What happens |
| --- | --- |
| “Turn on Wi-Fi”, “Wi-Fi band karo” | Android 10 and later show system Wi-Fi controls. On Android 9 Jarvis requests the change directly. |
| “Bluetooth on karo”, “turn off Bluetooth” | Android 12 and later open Bluetooth settings for the switch. On older versions Jarvis requests the change directly. |
| “Hotspot on”, “mobile data off”, “location on”, “airplane mode off” | Opens the relevant Android controls where available. Confirm the switch yourself. |
| “Do not disturb on”, “battery saver off”, “NFC on” | Opens system settings. |
| “Display settings”, “sound settings”, “storage settings”, “privacy settings” | Opens the matching panel. Also try security, network, notification, app or battery settings. |
| “Set an alarm for seven thirty A M”, “show alarms” | Opens a compatible clock app. Check the alarm time there. |
| “Show calendar”, “new calendar event”, “compose email” | Opens a calendar or mail app for review. |
| “Search for coffee shops”, “search YouTube for jazz”, “directions to Delhi” | After the beep, passes the spoken search to a search, video or maps app. The app may use the internet. |
| “Open calculator”, “open contacts”, “open gallery”, “open video camera” | Opens compatible apps after any required authentication. |
| “Mute media”, “unmute media”, “set volume to fifty percent”, “charging status” | Adjusts media volume or reports charging status. |
| “Lock my phone” | Requires the optional lock-only administrator in Setup. |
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
- **Time appears but nothing is spoken** — Turn up media volume, check Bluetooth audio routing and enable **Setup → Spoken replies**. Open **Setup → System voice**, install offline English and Hindi voices, then restart listening. Jarvis displays written replies even if speech output is unavailable.
- **The microphone detects speech but misses Jarvis** — Tap the waveform and say “battery level”. Use short phrases after the beep and wait for the previous reply to end.
- **Missed app or contact** — The small English model has a limited vocabulary. Try a distinct, common English name such as Alex. Names, accents and background noise affect accuracy.
- **Phone sleeps** — Some manufacturers stop microphone services to reduce battery usage. On HyperOS, check Jarvis → Battery saver in App info if listening stops after locking. Allowing background use can increase battery drain. Reopen the app and press Start listening if the notification disappears. A device or work-profile policy can also limit background operation.
- **Change access or uninstall** — Open Android Settings → Apps → Jarvis. Uninstalling deletes local shortcuts and the offline model. You can also restore your preferred digital assistant in Default apps.

## Build from source

Use Linux, Python 3.9+, a Java 17 or 21 installation with keytool, Android SDK Platform 36 and Android Build Tools 35.0.0. Set `ANDROID_HOME` to your SDK root, then run `python3 build.py`. The script downloads the Eclipse Java compiler, Vosk Android, JNA and the small US English and Hindi speech models. Each download is checked against its pinned SHA-256 digest. A later build can reuse those downloads offline.

The default builder runs the command tests, compiles Android resources and Java classes, generates DEX, packages the four supported Android ABIs, aligns the APK and verifies the signature. Output is `build/Jarvis.apk`. Keep the generated `.cache/local.p12` and its password private if you plan to sign updates. A locally rebuilt APK uses your own key and cannot replace an installed build signed with a different key.

Use `python3 build.py --skip-tests` to package without running app tests. To run synthetic speech and mocked chat tests, install FFmpeg with the Flite filter and run `python3 build.py --test-speech`. No API key is needed for tests.

See `licenses/` for the third-party license texts and `TESTING.md` for the checks and limitations.
