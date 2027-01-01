# JARVIS AI Assistant

A Kotlin-based Android assistant prototype with a dark, futuristic interface. The project is designed to be built as a standard Android APK and tested on Android phones and tablets.

## Current features

- Tap-to-speak voice input using Android's speech recognition service.
- Spoken replies using Android Text-to-Speech when a voice is installed.
- Typed commands as a fallback when speech recognition is unavailable.
- Launch shortcuts for Chrome, YouTube, Calculator, Google Maps, Gmail and Android Settings.
- Google web searches opened in the browser.
- Local notes: say **"remember ..."** and later **"what do you remember?"**.
- Conversation history and saved notes stored locally on the device.
- Clear conversation history from the app.
- Helpful speech error messages and microphone permission handling.

## Example commands

- "Hello Jarvis"
- "Open YouTube"
- "Open Settings"
- "Search for planets in the solar system"
- "What time is it?"
- "Remember my science homework is due Friday"
- "What do you remember?"
- "Clear memory"

## Build

1. Open this repository in Android Studio.
2. Allow Gradle to sync.
3. Use JDK 17.
4. Build with **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

GitHub Actions also builds a debug APK on pushes to `main`, pull requests, and manual workflow dispatch. Successful builds upload an artifact named `jarvis-debug-apk`.

## Important limitations

This is an early, on-device assistant prototype, not a complete movie-style JARVIS. It does **not** currently have an always-listening wake word, an online conversational AI model, remote/cloud memory, unrestricted control of other apps, or background operation. Android speech recognition may require an internet connection and a supported recognition service. App launching is limited to the listed shortcuts.

Do not put private API keys, passwords, or personal tokens in source code or commit them to GitHub. Any future AI service should use secure server-side key handling and clear privacy controls.
