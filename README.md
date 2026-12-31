# AI Translator

An Android translator app written in Kotlin. It translates text, speech, camera images and documents,
works offline once a language is downloaded, and includes a dictionary, a phrasebook, notes and a to-do list.

- **Package:** `com.aitranslatorpro`
- **Min SDK:** 24 · **Target / compile SDK:** 37
- **Language / UI:** Kotlin, XML layouts with View Binding, single-activity with Navigation Component

## Features

| Area | What it does |
| --- | --- |
| Text translator | Translate typed or spoken text between two languages, swap languages, save results |
| Multi translator | Translate one text into several languages at once |
| Talking translator | Conversation mode with voice input |
| Camera translator | Reads text from a photo (ML Kit text recognition) and translates it |
| Document translator | Reads a document and translates its text |
| Dictionary | Word definitions with recent searches |
| Phrasebook | Ready-made phrases by category, translated to the chosen language, can be saved |
| Saved translations | History of saved translations, filtered by kind |
| Offline languages | Download or delete ML Kit language models |
| Notes and to-do | Local notes and a to-do list stored on the device |
| AI Chat | Bot picker and chat screens |
| Settings, onboarding, language picker | App language, first-run flow, source/target language selection |

## Tech stack

- **UI:** AndroidX AppCompat, Material, ConstraintLayout, Navigation (fragment + UI), View Binding, Splash Screen API
- **Architecture:** ViewModels with Kotlin Coroutines and `StateFlow`, repositories behind interfaces
- **Dependency injection:** Koin
- **Storage:** Room (notes, to-dos, saved translations), DataStore Preferences (language settings)
- **Translation and OCR:** ML Kit Translate and ML Kit Text Recognition (on-device)
- **Camera:** CameraX
- **Networking:** Ktor client (dictionary lookups)
- **Build:** Gradle Kotlin DSL with a version catalog (`gradle/libs.versions.toml`), KSP for Room

## Project structure

```
app/src/main/java/com/aitranslatorpro/
├── BaseApp.kt                  Application: Koin, Analytics, Remote Config, notification channel
├── MainActivity.kt             Single activity, bottom navigation, notification permission
├── core/
│   ├── analytics/              Analytics helper (screen and feature events)
│   ├── config/                 Remote Config feature flags
│   ├── notification/           Firebase Cloud Messaging service
│   └── component/              Shared dialogs and bottom sheets
├── di/                         Koin modules
├── main_feature/
│   ├── data/                   Room database, DataStore, repository implementations
│   ├── domain/                 Entities, repository interfaces, ViewModels
│   └── presentation/           Fragments and adapters
├── navigation/                 Bottom navigation controller
└── utilis/                     Helpers (voice input, document reader, locale, etc.)
```

## Getting started

1. Clone the repository and open it in a recent Android Studio.
2. Create your own Firebase project and register an Android app with the package name `com.aitranslatorpro`.
3. Download `google-services.json` and place it in the `app/` folder.
   **This file is not in the repository on purpose** (it is listed in `.gitignore`), so the build fails until you add it.
4. Sync Gradle and run the `app` configuration on a device or emulator.

## Firebase

The app uses these Firebase products. All of them need the `google-services.json` from step 3.

### Crashlytics
Crash reports are uploaded automatically. View them in the Firebase console under **Crashlytics**.

### Analytics
`Analytics` (`core/analytics/Analytics.kt`) wraps Firebase Analytics.

- A `screen_view` is logged for every navigation destination, named after its id (for example `homeFragment`).
- Feature events: `translate_text`, `translate_failed`, `translate_multi`, `camera_scan`, `dictionary_search`,
  `save_translation`, `phrase_save`, `note_save`, `note_delete`, `todo_add`, `todo_toggle`, `todo_delete`,
  `offline_language_download`, `offline_language_delete`.
- User content (translated text, notes, search words) is never sent. Only languages, text length, counts and results.

To watch events live, enable debug mode on the device and open **Analytics > DebugView**:

```
adb shell setprop debug.firebase.analytics.app com.aitranslatorpro
```

Turn it off again with:

```
adb shell setprop debug.firebase.analytics.app .none.
```

### Remote Config (feature flags)
The Home screen cards can be shown or hidden from the console without an app update. Create these Boolean
parameters and click **Publish changes**. A missing parameter counts as `true`.

| Key | Controls |
| --- | --- |
| `ai_chat_enabled` | AI Chat card |
| `talking_translator_enabled` | Talking translator card |
| `camera_translator_enabled` | Camera translator card |
| `dictionary_enabled` | Dictionary card |
| `document_translator_enabled` | Document translator card |
| `phrasebook_enabled` | Phrasebook card |

Changes reach a running app through the Remote Config real-time listener.

### Cloud Messaging (push notifications)
`AppMessagingService` shows notifications when the app is in the foreground. When the app is in the background,
the system shows them. The app asks for the notification permission on Android 13 and later.

To test, open **Messaging > New campaign > Notifications**, click **Send test message**, and paste the device's
FCM registration token. The token is printed in Logcat with the tag `FCM`. Treat it as private.

## Notes

- Do not commit `google-services.json`.
- The Crashlytics, Analytics and Cloud Messaging plugins and libraries are managed through the version catalog.
