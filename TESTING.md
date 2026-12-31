# Verification

- The Java tests in `tests/CommandTest.java` run at build time. They cover wake-word filtering, contact and app parsing, every command type’s lock policy, timer boundaries and the sample command grammar.
- The signed app was installed on a disposable Android 9 x86 emulator. The microphone prompt, Start listening, offline model initialization, Setup screen, active voice audio session, notification and foreground service were checked. The signed package includes x86, x86_64, armeabi-v7a and arm64-v8a native libraries.
- An external Android instrumentation test supplied synthesized English speech to the app’s packaged Vosk model. It checked the recognized unlock command and passed it to the app’s command handler while the emulator was asleep with a secure PIN lock. Android accepted the request to dismiss the keyguard, woke the screen and kept the device locked. The test also checked an unknown contact, the Settings app match, and timer start and expiry while locked.
- Additional desktop recognition checks used four synthetic English voices. Short names and dictated messages sometimes failed or were misheard. A phone call or SMS always requires review in the destination app.
- No physical handset, live spoken input, cellular call, SMS delivery, hardware flashlight, Bluetooth player, biometric sensor or manufacturer-specific battery manager was tested. The Android 10+ default-assistant role and background notification fallback still need verification on the target phone.

## Quick checks on your own phone

1. Keep a secure screen lock enabled and choose your preferred options in Setup.
2. Start listening and confirm Android shows a microphone notification. Say “Jarvis, battery level.”
3. Lock the screen, then say “Jarvis, set a timer for ten seconds.” Check the timer notification.
4. Say “Jarvis, unlock my phone.” If needed, tap the request notification. Android should require its usual authentication when the device is securely locked.
5. Cancel the authentication screen. Confirm the phone stays locked and private actions do not run. Try again and authenticate normally to continue.
6. Check that “Jarvis, stop listening” removes the microphone notification.
