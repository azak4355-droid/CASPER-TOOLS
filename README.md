# BASSAM AI

An Arabic-first Android chat prototype built with Kotlin and Jetpack Compose.

## What works in this prototype

- Arabic, right-to-left chat interface with loading and connection-error states.
- Conversation history saved locally on the device, with a confirmation before clearing it.
- Configurable model name and HTTPS endpoint for an OpenAI Chat Completions-compatible server.
- A navigation drawer for connection settings, network status, model-file selection, color themes, updates, phone/email linking, and app access.
- An in-app app shelf that lists launchable apps visible to Android and opens them, plus Android's system share sheet for conversations/code/files and a document picker.
- An original robot-pet world named **Kasbar** with animated depth-style artwork, touch reactions, mood and energy bars, feeding/play actions, voice repetition, and speech-to-AI chat.
- Photo and video attachments in chat, microphone-only speech recognition, configurable model-download URL, and downloaded GGUF files saved to Android Downloads. Runtime permissions are requested only for microphone and selected media access.
- Android internet and network-state permissions and a launcher activity.

Phone pairing, email sign-in, app updates, multi-user messaging, and shared workspaces are clearly marked as not configured: those require a service/backend, identity setup, or store distribution. Model files can be selected in this prototype, but loading/running one on-device requires choosing and integrating a supported inference runtime.

## Build and run

Open this repository in a recent Android Studio version, allow Gradle sync, then run the `app` configuration on an Android 7.0+ device or emulator. The app uses `com.bassam.app` as its package name. From a terminal, run `./gradlew assembleDebug` for a debug build or `./gradlew assembleRelease` for an unsigned release build. GitHub Actions builds both variants and uploads them as workflow artifacts (`bassam-ai-debug-apk` and `bassam-ai-release-apk`). The release artifact is unsigned unless a signing configuration is supplied separately.

## Connect an AI model

In the app, open **إعداد الاتصال** and enter:

- The HTTPS base URL for your own server (for example, `https://your-service.example/v1`).
- The model name accepted by that server.

The app sends `POST {base-url}/chat/completions` with a JSON body containing `model` and `messages`, and expects an OpenAI-compatible response with `choices[0].message.content`. Put provider credentials and model API keys on the server, not in this Android app. The original `google-services.json` is not required for this prototype and is intentionally not included.

This repository currently contains the Android prototype only. It does not include the original AI Studio model prompt/backend or a web client.
