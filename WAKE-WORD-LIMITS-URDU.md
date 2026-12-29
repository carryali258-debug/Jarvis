JARVIS wake phrase (experimental)

1. Install the APK built by GitHub Actions.
2. Open JARVIS and allow microphone permission.
3. Tap “SAY ‘JARVIS’ TO ACTIVATE”.
4. Keep the app open and say “Jarvis”. Then speak your command.
5. Tap “STOP JARVIS LISTENING” to stop microphone use.

Important: this is foreground speech recognition, not an always-on offline wake-word service. Android may stop microphone recognition when the app is in the background or the screen is off. A reliable background wake word requires a dedicated on-device hotword engine, a microphone foreground service with a persistent notification, battery-optimization handling, and device-specific testing. Android does not permit unrestricted control of every app; users must grant permissions and some actions remain blocked by app/OS security.
