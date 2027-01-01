# JARVIS AI Assistant

A Kotlin-based Android assistant prototype inspired by the JARVIS interface.

## Current prototype features
- Tap-to-speak voice input using Android speech recognition.
- Spoken responses using Android text-to-speech.
- Basic commands to open Chrome, YouTube, Settings and Calculator.
- Google web search, time and date commands.
- A dark futuristic activity-log interface.

## Build
Open this repository in Android Studio, allow Gradle sync, then run the **app** configuration on an Android device or emulator.

The app asks for microphone permission when voice input is first used.

## Current limitations
This is the first working assistant foundation, not a full conversational AI yet. It does not have a cloud AI model, long-term memory, background wake-word listening, or unrestricted control of other apps. Those features need additional services, permissions, security design and testing. Do not put private API keys in the source code.