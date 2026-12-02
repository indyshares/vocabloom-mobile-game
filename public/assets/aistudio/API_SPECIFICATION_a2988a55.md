# API and Integration Specification — English Flashcard
**Version:** 1.3

## 1. Scope
This document defines client-to-cloud content interactions, local repository contracts, background jobs, and content publishing interfaces. It does not define player account APIs because the product has no player accounts or cloud saves.

## 2. Cloud access principles
- Android client accesses published content only.
- Use Supabase client-safe credentials with restrictive RLS / policies.
- Never embed Supabase service-role keys in the APK.
- Prefer published views or read-only endpoints for player content.
- Store downloadable files in Supabase Storage.
- No player SRS, XP, favorites, or history is uploaded.

## 3. Supabase logical resources
Exact table and view names may be adjusted during SQL implementation while preserving these contracts.

| Resource | Method | Purpose |
|---|---|---|
| `published_dataset_manifest` | SELECT | Read current published dataset metadata |
| `published_word_entries` | SELECT | Optional incremental content retrieval |
| `dataset_releases` | SELECT | Read compatible release metadata |
| Storage dataset bucket | GET | Download dataset package |
| Storage media bucket | GET | Download pronunciation/audio assets |

## 4. Dataset manifest contract
Example logical JSON:
```json
{
  "datasetVersion": "1.3.0",
  "schemaVersion": 1,
  "publishedAt": "2026-11-24T00:00:00Z",
  "releaseNotes": ["Added reviewed vocabulary entries"],
  "package": {
    "path": "datasets/1.3.0/dataset.zip",
    "sizeBytes": 12345678,
    "sha256": "hexadecimal-sha256"
  },
  "compatibility": {
    "minimumAppVersion": "1.0.0"
  }
}
```
Values above are illustrative only, not a real release.

## 5. Client use cases / repository contracts
Suggested domain-facing contracts:

```kotlin
interface VocabularyRepository {
    fun observeWordEntries(query: String? = null): Flow<List<WordEntry>>
    suspend fun getWordEntry(id: String): WordEntry?
    suspend fun getRandomNewEntries(limit: Int): List<WordEntry>
}

interface ReviewRepository {
    fun observeDueReviews(now: Instant): Flow<List<ReviewItem>>
    suspend fun submitRating(wordEntryId: String, rating: ReviewRating, reviewedAt: Instant)
}

interface DatasetRepository {
    suspend fun getRemoteManifest(): DatasetManifest
    suspend fun getInstalledDataset(): InstalledDataset?
    suspend fun downloadDataset(manifest: DatasetManifest): DownloadResult
    suspend fun verifyDataset(file: File, manifest: DatasetManifest): VerificationResult
    suspend fun installDataset(file: File, manifest: DatasetManifest): InstallResult
}

interface BackupRepository {
    suspend fun exportBackup(destination: Uri): BackupResult
    suspend fun validateBackup(source: Uri): BackupValidation
    suspend fun restoreBackup(source: Uri, strategy: RestoreStrategy): RestoreResult
}
```

These are architectural contracts, not a requirement to expose a public HTTP API.

## 6. Update workflow
1. App requests current manifest from the published Supabase resource.
2. Validate manifest fields and compatibility.
3. Compare remote dataset version with installed version.
4. If newer, show update information in the Updates screen.
5. Enforce Wi-Fi-only and storage preferences.
6. Enqueue a WorkManager download task.
7. Download to temporary storage.
8. Verify SHA-256, size, schema version, and minimum app version.
9. Import into staging.
10. Activate transactionally.
11. Update installed version metadata.
12. Clean up temporary files and retain rollback capability until activation is confirmed.

## 7. WorkManager jobs
| Worker | Trigger | Constraints | Responsibility |
|---|---|---|---|
| `DatasetCheckWorker` | App request / periodic schedule | Network | Check manifest |
| `DatasetDownloadWorker` | Player starts download | Network; unmetered if Wi-Fi-only | Download package and report progress |
| `DatasetInstallWorker` | Download verified | Storage available | Import and activate dataset |
| `MediaPrefetchWorker` | Player setting / content selection | Network and optional unmetered | Cache selected audio/media |

Periodic work is inexact; the OS controls execution timing. The app must also provide a manual “Check for updates” action.

## 8. Notifications
FCM payload should contain only update notification metadata, such as event type and dataset version. The app must fetch and validate the authoritative manifest from Supabase rather than trusting the notification payload as the source of truth.

Example conceptual payload:
```json
{
  "type": "dataset_update_available",
  "datasetVersion": "1.3.0"
}
```

## 9. Content publishing scripts
Trusted scripts may provide commands such as:
- `import`: ingest JSON/CSV source files.
- `enrich`: generate AI suggestions into draft fields.
- `validate`: schema, duplicate, provenance, license, and linguistic checks.
- `review-export`: produce a human-review report.
- `approve`: mark explicitly reviewed records approved.
- `build-dataset`: create versioned package and checksum.
- `publish`: upload package and update manifest.

The exact CLI language and command syntax are implementation choices. Publishing must require explicit approval and must not be triggered by AI enrichment alone.

## 10. Error handling
| Error | Expected behavior |
|---|---|
| No network | Continue using installed dataset; offer retry later |
| Manifest unavailable | Show check failure without blocking learning |
| Incompatible app version | Explain update requirement |
| Insufficient storage | Stop safely and explain required space |
| Download interrupted | Retry/resume where supported; preserve active dataset |
| Checksum mismatch | Reject package and retain active dataset |
| Invalid dataset schema | Reject package and report validation failure |
| Import failure | Roll back staging and retain previous dataset |
| Backup invalid | Reject before changing local data |
| Restore conflict | Explain merge/replace strategy and require confirmation |

## 11. Security requirements
- RLS must restrict client reads to published content.
- Storage policies must expose only intended published assets.
- Service-role keys are server/CI secrets only.
- Validate every remote manifest and package.
- Do not accept remote instructions as executable code.
- Do not upload local player progress.
