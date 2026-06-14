# Agent Guide - BGG4A

This document provides a technical overview and guidelines for AI agents working on the BoardGameGeek4Android (BGG4A) project.

## 🚀 Project Overview
BGG4A is an unofficial Android client for BoardGameGeek.com. It allows users to browse games, manage their collection, record plays, and view their buddies.

## 🛠 Tech Stack
- **Language**: Kotlin
- **Architecture**: MVVM (Model-View-ViewModel)
- **Dependency Injection**: Hilt
- **Local Database**: Room
- **Networking**: Retrofit 2 + OkHttp 5
- **Parsing**: GSON (JSON) and SimpleXML (BGG XML API)
- **Background Work**: WorkManager
- **UI**: Compose, Material 3 (replacing View Binding, Fragments)
- **Logging**: Timber
- **Image Loading**: Coil (replacing Picasso)

## 🏗 Project Structure
- `com.boardgamegeek.db`: Room database, Entities, and DAOs.
- `com.boardgamegeek.ui`: Activities and Fragments, organized by type of component.
- `com.boardgamegeek.viewmodel`: ViewModels for the UI components.
- `com.boardgamegeek.api`: Retrofit service interfaces and API models.
- `com.boardgamegeek.mappers`: Converters between various models: API, Database, UI, etc.
- `com.boardgamegeek.work`: WorkManager workers for synchronization.
- `com.boardgamegeek.extensions`: Kotlin extension functions.
- `com.boardgamegeek.repository`: Repositories containing the business logic.
- `com.boardgamegeek.model`: Models used primarily in the UI.
- `com.boardgamegeek.io`: Model and logic for network calls, mainly the BoardGameGeek API.
- `com.boardgamegeek.provider`: Content provider and pre-Room database.
- `com.boardgamegeek.di`: Hilt (Dagger) modules.
- `com.boardgamegeek.auth`: Logic to authenticate to BoardGameGeek.
- `com.boardgamegeek.export`: Models for data backup.
- `com.boardgamegeek.filterer`: Logic for filtering the collection view.
- `com.boardgamegeek.sorter`: Logic for sorting the collection.
- `com.boardgamegeek.pref`: Settings.
- `com.boardgamegeek.livedata`: Helper classes for working with LiveData.
- `com.boardgamegeek.firebase`: Firebase messaging service.
- `com.boardgamegeek.util`: Miscellaneous code. Don't continue to add to this.

## 🔄 Sync Logic
Syncing is a core part of the app. It handles:
- **Collection**: Syncs user's board game collection (full sync weekly, incremental daily).
- **Plays**: Records and syncs user's game plays. Note: Uploading plays uses a JavaScript-based approach as no official API exists for it.
- **Buddies**: Syncs BGG buddy lists.

See `SyncLogic.md` for detailed rules on how data is fetched and updated to avoid rate limiting and unnecessary data usage.

## 🚦 Agent Guidelines
1. **Kotlin First**: Write new code in Kotlin. Use modern idioms (coroutines, flow, extension functions).
2. **Hilt for DI**: Always use Hilt for injecting dependencies into ViewModels, Fragments, and Workers.
3. **View Binding**: Use View Binding for layout interactions; avoid `findViewById`.
4. **Timber Logging**: Use `Timber` for all logging. Avoid `Log.d` or `System.out.print`.
5. **XML Parsing**: Be careful with `SimpleXML` and BGG's XML API. It can be finicky. Ensure models match the expected XML structure exactly.
6. **Error Handling**: Implement robust error handling for network requests, especially since the BGG API can return 202 (Accepted) while processing or experience timeouts.
7. **Database Migration**: If modifying Room entities, ensure you provide a migration or handle schema changes appropriately (the project uses KSP for Room).
8. **UI State**: Prefer `StateFlow` or `LiveData` in ViewModels to expose state to UI components.

## 🛠 Development Setup
- **Firebase**: Requires a `google-services.json` file in the `app/` directory. If missing, the project will not build. Follow `CONTRIBUTING.md` for instructions on generating a placeholder.
- **BGG API**: The app interacts with `boardgamegeek.com/xmlapi2`. Be mindful of their rate limits (don't spam requests).
