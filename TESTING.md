# Verification

## 1.1.1 build 5

The APK was signed and packaged without runtime testing. The provider picker and live Groq and OpenAI sessions have not been tested in this build.

## 1.1.1 build 4

Packaged without running the app test suites or emulator. The previous build’s results do not verify automatic bilingual recognition, unlock changes, connectivity controls, expanded commands or WhatsApp dictation. Android and HyperOS can require authentication or manual confirmation.

## 1.1.1 build 3 bilingual conversation and screen controls

- The build passed the Java checks with 149 grammar entries, including the wake/lock distinction, Hindi actions, question routing and keeping conversational follow-ups separate from phone actions.
- The desktop streaming test passed all 12 synthetic English audio checks with the two recognizers. This includes “Jarvis, wake up” followed by an open question.
- In a separate desktop test, the bundled Hindi model transcribed synthetic “समय बताओ”, “नमस्ते”, “आप कैसे हैं” and “भारत की राजधानी क्या है” correctly. Four other samples were misheard or truncated, including a battery question. Accents, noise and phrasing matter.
- The chat test uses a fake HTTPS transport in a separate JVM. It checked UTF-8 replies, a four-turn memory limit, keeping the API key out of the prompt and refusing to send another question after the session closes. It makes no live API call.
- Package version code 3, signing certificate continuity and the Hindi asset checksum were verified. New capabilities include internet access for optional online chat and an optional device administrator receiver limited to force-lock.
- A 1.1.1 test build installed over 1.1 on a disposable Android 9 emulator. External instrumentation tapped Language, started the listener, checked the Hindi time response and stopped the microphone. A synthetic “समय बताओ” sample routed to the time action through the packaged Android decoder. Subsequent changes kept chat answers visible during follow-ups and ended chat when switching tabs.
- The final signed APK was installed on the emulator. After enabling its lock-only administrator, external instrumentation verified the lock phrase parser and called the screen lock implementation. The display became non-interactive. The test removed the administrator afterward.
- Live online API responses, physical microphone and speakers, voice lock, biometrics and HyperOS background behavior have not been verified on a handset.

## 1.1 voice and setup fixes

- Run `python3 build.py` for the Java tests covering 138 sample grammar entries, the eight-second wake window, the one-command limit, cancellation on leaving the screen, confidence checks and microphone sample conversion.
- Run `python3 build.py --test-speech` on Linux with FFmpeg and the Flite filter installed to exercise the Java streaming decoder with synthetic English speech. Test-only desktop libraries are checksum-verified and kept outside the APK. The test uses Vosk 0.3.45 on desktop with the same English model as Vosk Android 0.3.75.
- The streaming tests passed full phrases, split phrases, tap-to-speak, the wake cue, rejecting an extra unprefixed command and recognizing a request to open Android’s unlock screen. Separate model checks with four synthetic voices recognized all four “Jarvis, what time is it?” and “Jarvis, flashlight on” samples. One “turn on the torch” sample was missed.
- The APK has the same package name, certificate and permissions as 1.0. The version code increases from 1 to 2.
- On a disposable Android 9 x86 emulator, the signed 1.1 APK installed over the published 1.0 APK. Starting from Setup loaded the packaged speech model and opened the microphone. **Test reply** showed the time. **Stop listening** ended the service. Tapping **Hands-free requests → Default apps** opened Android Settings, which listed Jarvis under **Assist & voice input**. Selecting Jarvis registered its voice interaction service as the active assistant. On return, Jarvis changed **Set up** to **Manage**. Tapping **Microphone input** switched the displayed choice from Standard to Alternate.
- External instrumentation fed synthetic English audio directly to the signed app’s Android Vosk decoder, using audio time for the wake window. It recognized a full time request, the standalone wake word, a time request after a pause and a torch request after arming the tap window. It rejected a second request without a new wake word.
- A stock Android 15 software emulator repeatedly restarted system services during initial boot before Jarvis could install. HyperOS 2.0.15.0, live microphones, physical speakers, newer Android background policies and biometric sensors need on-device testing.

## 1.0 baseline

- The Java tests in `tests/CommandTest.java` run at build time. They cover wake-word filtering, contact and app parsing, every command type’s lock policy, timer boundaries and the sample command grammar.
- The signed app was installed on a disposable Android 9 x86 emulator. The microphone prompt, Start listening, offline model initialization, Setup screen, active voice audio session, notification and foreground service were checked. The signed package includes x86, x86_64, armeabi-v7a and arm64-v8a native libraries.
- An external Android instrumentation test supplied synthesized English speech to the app’s packaged Vosk model. It checked the recognized unlock command and passed it to the app’s command handler while the emulator was asleep with a secure PIN lock. Android accepted the request to dismiss the keyguard, woke the screen and kept the device locked. The test also checked an unknown contact, the Settings app match, and timer start and expiry while locked.
- Additional desktop recognition checks used four synthetic English voices. Short names and dictated messages sometimes failed or were misheard. A phone call or SMS always requires review in the destination app.
- No physical handset, live spoken input, cellular call, SMS delivery, hardware flashlight, Bluetooth player, biometric sensor or manufacturer-specific battery manager was tested. The Android 10+ default-assistant role and background notification fallback still need verification on the target phone.

## Quick checks on your own phone

1. Keep a secure screen lock enabled and choose your preferred options in Setup.
2. Start listening and confirm Android shows a microphone notification. Tap **Test reply** and verify that the time appears. Look for the microphone animation while speaking. Say “Jarvis, battery level.” Repeat with a pause after “Jarvis”, then tap the waveform and say “battery level” without the wake word. Try **Setup → Microphone input** if the input is silent.
3. Lock the screen, then say “Jarvis, set a timer for ten seconds.” Check the timer notification.
4. Say “Jarvis, unlock my phone.” If needed, tap the request notification. Android should require its usual authentication when the device is securely locked.
5. Cancel the authentication screen. Confirm the phone stays locked and private actions do not run. Try again and authenticate normally to continue.
6. Check that “Jarvis, stop listening” removes the microphone notification.
