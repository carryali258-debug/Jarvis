# JARVIS APK phone se banane ka tareeqa

Aap ke paas sirf Android phone hai, is liye GitHub Actions cloud mein APK compile karega. Phone par sirf browser chahiye.

1. GitHub account banayein/sign in karein: https://github.com
2. Browser mein https://github.com/new kholein. Repository name `jarvis-android` rakhein, Public ya Private choose karein, phir Create repository.
3. Repository page par **Add file → Upload files** choose karein. Is ZIP ko pehle phone mein extract karein. Extracted `JARVIS` folder ke andar ki tamam files/folders upload karein, including hidden `.github` folder. GitHub web upload mein hidden folder na dikhe to Chrome menu → Desktop site use karein.
4. Commit changes karein. GitHub Actions workflow automatically start hoga. Repository ke **Actions** tab mein `Build JARVIS APK` run kholein.
5. Build successful ho to page ke neeche **Artifacts** mein `JARVIS-debug-apk` download karein. ZIP extract karein; `app-debug.apk` install karein.
6. Android agar pooche to browser/files app ko **Install unknown apps** permission dein. Sirf apni banayi hui APK install karein.
7. App khol kar SETUP mein API endpoint, model aur API key add karein. API key kisi ko share na karein.

Agar build fail ho, Actions run ka error/log share karein.

Note: Starter version voice input, Urdu TTS, AI endpoint, Google search aur apps launch karne ki basic functionality deta hai. Always-on wake word aur full app-internal control included nahi hain. Android restrictions apply.
