# Solution Architecture — English Flashcard
**Version:** 1.3

## 1. Architecture summary
English Flashcard is a Native Android, offline-first, single-player application. The Android client uses Kotlin, Jetpack Compose, MVVM, and Clean Architecture. Room / SQLite stores the downloaded vocabulary dataset and all player progress. Supabase provides canonical content and downloadable assets. No player account or cloud save exists.

Google AI Studio is used as a development assistant. Android Studio is the native development environment for Gradle builds, emulator/device testing, debugging, and release packaging.

## 2. System context
```mermaid
flowchart TD
    Player[Single Player] --> App[English Flashcard Android App]
    App --> Local[(Room / SQLite)]
    App --> Prefs[(DataStore)]
    App -->|Published manifest and content| Supabase[(Supabase PostgreSQL)]
    App -->|Download media / dataset| Storage[(Supabase Storage)]
    FCM[Firebase Cloud Messaging] -->|Optional update notification| App
    Operator[Content Operator] -->|Dashboard and controlled scripts| Supabase
    Operator -->|Import / Validate / Publish| Pipeline[Content Pipeline]
    Pipeline --> Supabase
```

## 3. Android application architecture
```mermaid
flowchart TB
    UI[Jetpack Compose UI] --> VM[ViewModels / UI State]
    VM --> UseCases[Domain Use Cases]
    UseCases --> RepoInterfaces[Repository Interfaces]
    RepoInterfaces --> RepoImpl[Repository Implementations]
    RepoImpl --> Room[(Room Database)]
    RepoImpl --> Remote[Supabase Data Sources]
    RepoImpl --> Files[Android File / Media Storage]
    Worker[WorkManager Workers] --> UseCases
    DI[Hilt] -. provides dependencies .-> VM
    DI -.-> RepoImpl
```

### Presentation layer
- Compose screens, reusable components, navigation, theme, UI state.
- ViewModels expose immutable state and receive UI events.
- UI does not directly query Supabase or Room.

### Domain layer
- Entities and value objects.
- Use cases for learning sessions, SRS rating, XP, quests, achievements, favorites, and dataset update orchestration.
- Repository interfaces.
- Pure Kotlin business logic where possible.

### Data layer
- Room entities, DAOs, database, and migrations.
- Repository implementations.
- Supabase remote data sources.
- Dataset package download, checksum validation, staging, and activation.
- DataStore preferences.
- Audio/media cache and file management.

## 4. Technology baseline
| Concern | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose |
| Design system | Material 3 |
| Architecture | MVVM + Clean Architecture |
| Local persistence | Room / SQLite |
| Preferences | DataStore |
| Dependency injection | Hilt |
| Background execution | WorkManager |
| Cloud database | Supabase PostgreSQL |
| Cloud object storage | Supabase Storage |
| Notifications | Firebase Cloud Messaging |
| Image loading | Coil |
| Audio | Android Media3 / Android audio APIs |
| Build | Gradle |
| Native IDE | Android Studio |
| Development assistant | Google AI Studio |

Library versions and Android min/target SDK must be pinned during implementation using current stable compatible releases. Do not hard-code obsolete versions in this baseline.

## 5. Data ownership and network policy
### Local-only player data
- SRS state and due dates.
- XP, level, streak, quest progress, achievements.
- Favorites, collection, personal statistics.
- Settings and local player profile.
- Backup/export metadata.

These data are not sent to Supabase.

### Cloud-managed content
- Headwords and Word Entries.
- POS, IPA, meanings, examples, syllables, stress.
- CEFR and verified Oxford classifications.
- Audio/media metadata and storage paths.
- Sources, licensing, review status.
- Dataset releases, manifests, and publication metadata.

## 6. Offline-first strategy
1. On first launch, create local app state and show dataset setup.
2. If online, retrieve the published manifest.
3. Download the required dataset package and assets.
4. Verify package checksum, schema compatibility, and release metadata.
5. Import into a staging dataset or staging tables.
6. Activate the new dataset transactionally.
7. Retain the previous dataset until successful activation.
8. All learning queries use the local database.
9. When offline, skip remote checks and continue with installed content.

The app must distinguish “no internet,” “no dataset installed,” “update available,” “downloading,” “verification failed,” and “installed” states.

## 7. Dataset update flow
```mermaid
sequenceDiagram
    participant App as Android App
    participant API as Supabase
    participant Store as Supabase Storage
    participant Local as Room / Device Storage
    App->>API: Request published manifest
    API-->>App: Version, package URI, checksum, compatibility
    App->>App: Compare installed version
    App-->>App: Show update in Updates screen
    App->>Store: Download package
    Store-->>Local: Package bytes
    App->>Local: Verify checksum and compatibility
    App->>Local: Import to staging
    App->>Local: Activate new dataset
    App-->>App: Update installed version
```

Use WorkManager for deferrable background work, constraints, retry, and progress where suitable. Large downloads must handle interruption and resume/restart safely. Android background restrictions mean exact delivery timing cannot be guaranteed.

## 8. Notifications
- FCM may announce that a new dataset is available.
- Notification permission must be requested contextually on supported Android versions.
- The app must still discover updates through in-app checks if notifications are denied or unavailable.
- Avoid sending player-specific learning data to FCM.
- Do not rely on push notification delivery as the only update mechanism.

## 9. Content pipeline without Admin Dashboard
```mermaid
flowchart LR
    Source[Verified Source Data] --> Import[Import Script]
    Import --> Enrich[AI Enrichment Suggestions]
    Enrich --> Validate[Schema / Rule Validation]
    Validate --> Review[Human Review]
    Review -->|Approved| Package[Build Dataset Package]
    Review -->|Rejected / Fix| Enrich
    Package --> Publish[Publish Manifest and Assets]
    Publish --> Supabase[(Supabase)]
```
- Supabase Dashboard is used for inspection and controlled maintenance.
- Scripts handle bulk import, normalization, validation, package creation, and publishing.
- AI output is untrusted draft data until reviewed.
- Service-role credentials are used only in trusted server/CI environments, never in the Android client.

## 10. Security
- Use Supabase anon/publishable client credentials only where appropriate.
- Enforce RLS for exposed database tables.
- Prefer read-only public access to published content through views or policies.
- Keep service-role keys in environment secrets on trusted tooling.
- Use HTTPS.
- Validate all downloaded package metadata and checksums.
- Treat backup files as untrusted input; validate schema, version, sizes, and types.

## 11. Reliability and recovery
- Use Room transactions for local state changes.
- Use explicit migration tests.
- Keep dataset staging separate from active data until validation succeeds.
- Preserve old dataset until new activation is complete.
- Failed backup restore must not partially overwrite player data.
- Provide clear error states and retry actions.

## 12. Observability and privacy
No server-side player progress analytics are required. Local diagnostics may be used for debugging. Any future crash reporting or telemetry must be explicitly documented, minimized, and privacy-reviewed.

## 13. Deployment environments
- Development: local Android build and Supabase development project.
- Staging: test Supabase project and internal Android builds.
- Production: production Supabase project, published datasets, signed Android release.
- Content publishing must be separated from routine app runtime permissions.

## 14. Key architecture decisions
| Decision | Selected approach |
|---|---|
| Player platform | Native Android |
| UI framework | Kotlin + Jetpack Compose |
| Local database | Room / SQLite |
| Cloud content | Supabase PostgreSQL |
| Cloud files | Supabase Storage |
| Player account | None |
| Player cloud save | None |
| Admin UI | No custom Admin Dashboard |
| Content operations | Supabase Dashboard + scripts |
| Game model | Single-player |
| Competition | No ranking / leaderboard / PvP |
| Offline | Full learning after dataset download |
