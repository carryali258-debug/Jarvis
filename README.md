# JARVIS Android starter project

A native Kotlin Android starter for a personal Urdu voice assistant.

## Included
- Urdu speech input using Android speech recognition (device/network language support varies).
- Urdu text-to-speech with a lower pitch and slower rate. The exact voice depends on installed Android TTS voices; it does not reproduce the copyrighted JARVIS actor voice.
- Configurable OpenAI-compatible Chat Completions endpoint, model, and API key.
- Google web search intent.
- Launcher app picker and basic `open <app name>` voice/text command.

## Build
1. Install Android Studio (current stable) and Android SDK Platform 35.
2. Open this folder in Android Studio and let Gradle sync.
3. Run on an Android phone (Android 8.0+). Grant microphone permission when prompted.
4. Tap **SETUP** and enter your API endpoint, model, and API key.
5. For an OpenAI-compatible endpoint, use `https://api.openai.com/v1/chat/completions` and a model available to your API account.

## Important limitations
- This is a starter project, not a prebuilt APK. Build it in Android Studio to produce an APK.
- Android does not permit unrestricted control of every app. This project can launch apps and invoke Google search; sending WhatsApp messages, reading private app data, toggling protected settings, and performing actions inside other apps need app-specific integrations, user confirmation, accessibility/intent support, and may be restricted by Android/Play policies.
- Always-on “Hey JARVIS” wake-word listening is not included. It needs a carefully designed foreground service, microphone disclosure, battery handling, and additional implementation.
- The API key is stored in this app's private preferences for this starter. Do not distribute a build containing your personal key. For production, use a secure backend or Android Keystore-backed encrypted storage.
- The app makes API requests directly from the phone; provider charges and data policies apply.

## Wake phrase and phone actions (experimental)
- Use the new **SAY 'JARVIS' TO ACTIVATE** button while the app is open to enable speech-based wake phrase detection.
- Say “Jarvis” / “JARVIS”, then give a short command. You can also say “Jarvis Google …” in one utterance.
- This prototype uses Android's SpeechRecognizer. It is **not an always-on, offline hotword engine**. Android/OEM battery and microphone restrictions can stop listening when the app is backgrounded or the screen is off. Keep JARVIS open for this prototype.
- Supported direct actions include opening installed apps by name, launching Google/web search, opening Android Settings, and opening the phone dialer. Calls are not placed automatically.
- It does not have unrestricted access to every app or the whole phone. Android requires explicit user-granted permissions; private app data, messages, payment flows, security settings and many in-app actions cannot be controlled universally. Accessibility-based control would require a separate user-enabled accessibility service and careful safeguards.
- Voice quality depends on the speech/TTS engines installed on the phone. Pitch adjustment is an approximation, not the original JARVIS actor voice.
