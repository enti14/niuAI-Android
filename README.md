# niuAI v0.2 – Native Android

**Developed by niuthings.** This project is an independent Android implementation. It does **not** embed the website and uses **no WebView**.

## What is implemented
- Native Android chat, local conversations and profiles
- OpenRouter and Gemini API connections with network processing off the UI thread
- Provider keys encrypted with Android Keystore (never stored in Git)
- Dynamic native widget cards and a widget laboratory
- Native code display, copy and export via Android document picker
- Android text file imports with explicit consent before transmitting to AI
- Native Wikipedia search
- Native interface with dark glass-inspired appearance
- No Eggs, EggsMAX, Ollama or Codex

## Current parity limitations
This is an early independent native build, **not yet feature-complete 1:1 parity** with the v0.2 web version. Advanced interactive widgets, online image-generation pipelines, model-independent live weather, SSE streaming, ZIP/PDF workspace editing, and some media tools still require further development and integration. Do not describe those as working without tests.

## Build APK
GitHub Actions runs on each push to `main`. Go to **Actions → niuAI Android APK**, open the completed run and download artifact `niuAI-v0.2-Native-Android-APK`. Extract `app-debug.apk` to install.

Build locally with JDK 17, Android SDK 35 and Gradle 8.9:
```bash
gradle :app:assembleDebug
```

Debug builds are intended for testing, not Play Store publication.
