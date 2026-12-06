# NOTHING AI — Android starter

This is an early Android UI starter, not a finished AI assistant APK.

## Current contents
- Native Android app shell (Java)
- Minimal black/white/red chat interface
- Launcher label: NOTHING AI
- GitHub Actions workflow to build a debug APK

## Not implemented yet
- llama.cpp / GGUF native runtime integration
- Model download and model management (LIGHT / BALANCED / PRO)
- Persistent chat history, PDF export, settings and language selection
- Release signing

## Build
Open this repository in Android Studio, or use the GitHub Actions workflow.
The workflow creates a debug APK artifact.

## Privacy
Do not commit passwords, API keys, personal documents, private chat logs, or signing keys.
No personal user details are intentionally included in this starter.
The app currently makes no network requests and does not connect to an AI model.

## Model licensing
Before publishing model downloads or bundling any model, check the exact model's license and redistribution terms.
