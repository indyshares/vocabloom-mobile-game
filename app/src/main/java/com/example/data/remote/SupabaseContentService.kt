package com.example.data.remote

import com.example.BuildConfig
import com.example.data.local.DatasetPackageBundle
import com.example.data.local.LocalClassificationEntity
import com.example.data.local.LocalExampleEntity
import com.example.data.local.LocalMeaningEntity
import com.example.data.local.LocalPronunciationEntity
import com.example.data.local.LocalWordEntryEntity
import com.example.domain.model.DatasetManifest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

class SupabaseContentService(
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build(),
    private val baseUrlOverride: String? = null,
    private val anonKeyOverride: String? = null
) {
    private val baseUrl: String = (baseUrlOverride ?: BuildConfig.SUPABASE_URL).trim().trimEnd('/')
    private val anonKey: String = (anonKeyOverride ?: BuildConfig.SUPABASE_ANON_KEY).trim()

    fun isConfigured(): Boolean = isConfiguredValues(baseUrl, anonKey)

    fun publicStorageUrl(bucket: String, path: String): String =
        Companion.publicStorageUrl(baseUrl, bucket, path)

    fun resolvePackageUrl(pathOrUrl: String, bucket: String): String =
        Companion.resolvePackageUrl(baseUrl, pathOrUrl, bucket)

    companion object {
        fun isConfiguredValues(url: String, key: String): Boolean {
            val cleanUrl = url.trim().trimEnd('/')
            val cleanKey = key.trim()
            return cleanUrl.startsWith("https://") &&
                !cleanUrl.contains("your-project.supabase.co") &&
                cleanKey.isNotBlank() &&
                cleanKey != "your-public-anon-key"
        }

        fun publicStorageUrl(baseUrl: String, bucket: String, path: String): String {
            var clean = path.trim().trimStart('/')
            val bucketPrefix = "$bucket/"
            while (clean.startsWith(bucketPrefix)) {
                clean = clean.removePrefix(bucketPrefix).trimStart('/')
            }
            return "${baseUrl.trim().trimEnd('/')}/storage/v1/object/public/$bucket/$clean"
        }

        fun resolvePackageUrl(baseUrl: String, pathOrUrl: String, bucket: String): String {
            val trimmed = pathOrUrl.trim()
            if (trimmed.isBlank()) return ""
            return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                publicStorageUrl(baseUrl, bucket, trimmed)
            }
        }
    }

    suspend fun fetchPublishedManifest(): Result<DatasetManifest> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Remote update server is not configured. Using offline bundled vocabulary dataset."
                )
            )
        }
        try {
            val endpoint = "$baseUrl/rest/v1/published_dataset_manifest?select=*&limit=1"
            val arr = getRestJsonArray(endpoint)
            if (arr.length() == 0) {
                return@withContext Result.failure(
                    IllegalStateException("No published dataset release found.")
                )
            }
            val obj = arr.getJSONObject(0)
            val notesRaw = obj.optString("release_notes", "")
            val notes = if (notesRaw.startsWith("[")) {
                val jsonNotes = JSONArray(notesRaw)
                (0 until jsonNotes.length()).map { jsonNotes.getString(it) }
            } else {
                notesRaw.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
            }
            val releaseId = obj.optString("id", "").takeIf { it.isNotBlank() && it != "null" }

            Result.success(
                DatasetManifest(
                    releaseId = releaseId,
                    datasetVersion = obj.getString("version"),
                    contentRevision = obj.optLong("content_revision", 0L),
                    schemaVersion = obj.optInt("schema_version", 2),
                    publishedAt = obj.optString("published_at", ""),
                    releaseNotes = notes,
                    packagePath = obj.getString("package_path"),
                    packageSizeBytes = obj.optLong("package_size_bytes", 0L),
                    sha256 = obj.optString("checksum_sha256", ""),
                    minimumAppVersion = obj.optString("min_app_version", "1.0.0"),
                    entryCount = obj.optInt("entry_count", 0)
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchPublishedWordEntryCount(): Result<Int> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Update service is not configured."))
        }
        try {
            val url = "$baseUrl/rest/v1/published_word_entries?select=word_entry_id&limit=1"
            val request = Request.Builder()
                .url(url)
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $anonKey")
                .addHeader("Prefer", "count=exact")
                .get()
                .build()
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val snippet = response.body?.string()?.trim()?.take(200).orEmpty()
                    val detail = if (snippet.isNotBlank()) ": $snippet" else ""
                    return@withContext Result.failure(
                        IllegalStateException("Update count check returned HTTP ${response.code}$detail")
                    )
                }
                val contentRange = response.header("Content-Range") ?: ""
                val totalFromHeader = contentRange.substringAfter("/", "").toIntOrNull()
                if (totalFromHeader != null) {
                    return@withContext Result.success(totalFromHeader)
                }
                val arr = JSONArray(response.body?.string().orEmpty().ifBlank { "[]" })
                Result.success(arr.length())
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchSourceGameManifest(): Result<List<com.example.domain.model.ContentModuleManifest>> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) {
                return@withContext Result.failure(
                    IllegalStateException("Update service is not configured.")
                )
            }
            try {
                val endpoint = "$baseUrl/rest/v1/published_source_game_manifest?select=*&order=module_id.asc"
                val arr = getRestJsonArray(endpoint)
                val list = mutableListOf<com.example.domain.model.ContentModuleManifest>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val moduleId = obj.getString("module_id")
                    val enumMeta = com.example.domain.model.SourceGameModuleId.fromId(moduleId)
                    val packagePath = obj.optString("package_path", "").trim()
                    val rawPackageUrl = obj.optString("package_url", "").trim()
                    val resolvedUrl = when {
                        rawPackageUrl.isNotBlank() -> resolvePackageUrl(rawPackageUrl, "source-game")
                        packagePath.isNotBlank() -> resolvePackageUrl(packagePath, "source-game")
                        else -> ""
                    }
                    list += com.example.domain.model.ContentModuleManifest(
                        moduleId = moduleId,
                        nameTh = obj.optString("name_th", enumMeta?.titleTh ?: moduleId),
                        nameEn = obj.optString("name_en", enumMeta?.titleEn ?: moduleId),
                        version = obj.getString("version"),
                        releaseSeq = obj.optLong("release_seq", 0L),
                        packagePath = packagePath,
                        schemaVersion = obj.optInt("schema_version", 1),
                        minAppVersion = obj.optString("min_app_version", "1.0.0"),
                        maxAppVersion = obj.optString("max_app_version", ""),
                        packageUrl = resolvedUrl,
                        packageSizeBytes = obj.optLong("package_size_bytes", 0L),
                        sha256 = obj.optString("checksum_sha256", ""),
                        signatureSha256 = obj.optString("signature_sha256", ""),
                        publishedAt = obj.optString("published_at", ""),
                        releaseNotes = obj.optString("release_notes", ""),
                        newAudioCount = obj.optInt("new_audio_count", 0),
                        updatedAudioCount = obj.optInt("updated_audio_count", 0),
                        newAnimationCount = obj.optInt("new_animation_count", 0),
                        updatedAnimationCount = obj.optInt("updated_animation_count", 0),
                        isOptional = obj.optBoolean("is_optional", enumMeta?.isOptional ?: true)
                    )
                }
                Result.success(list)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun downloadPackage(
        packagePath: String,
        destinationFile: File,
        onProgress: (Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Update service is not configured."))
        }
        try {
            val url = resolvePackageUrl(packagePath, "datasets")
            if (url.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Empty package path."))
            }
            val request = Request.Builder()
                .url(url)
                .addHeader("apikey", anonKey)
                .get()
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val snippet = response.body?.string()?.trim()?.take(200).orEmpty()
                    val detail = if (snippet.isNotBlank()) ": $snippet" else ""
                    return@withContext Result.failure(
                        IllegalStateException("Package download failed with HTTP ${response.code}$detail")
                    )
                }
                val body = response.body ?: return@withContext Result.failure(
                    IllegalStateException("Empty download response body.")
                )
                val totalBytes = body.contentLength()
                destinationFile.parentFile?.mkdirs()

                body.byteStream().use { input ->
                    FileOutputStream(destinationFile).use { output ->
                        val buffer = ByteArray(8192)
                        var downloaded = 0L
                        var read = input.read(buffer)
                        while (read != -1) {
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0) {
                                onProgress(((downloaded * 100) / totalBytes).toInt().coerceIn(0, 100))
                            }
                            read = input.read(buffer)
                        }
                    }
                }
                onProgress(100)
                Result.success(destinationFile)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Fetches published vocabulary directly from Supabase PostgREST views/tables
     * (published_word_entries, meanings, examples, pronunciations, published_word_classifications)
     * so syncing works immediately after migrating & seeding SQL even without a Storage zip file.
     */
    suspend fun fetchLiveBundleFromTables(
        datasetRevision: Int,
        onProgress: (Int) -> Unit = {}
    ): Result<DatasetPackageBundle> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Update service is not configured."))
        }
        try {
            onProgress(10)
            val entryRows = fetchAllPages("published_word_entries?select=*&order=word_entry_id.asc")
            if (entryRows.isEmpty()) {
                return@withContext Result.failure(
                    IllegalStateException("Published vocabulary catalog is currently empty.")
                )
            }

            onProgress(35)
            val meaningRows = fetchAllPages("meanings?select=*&order=id.asc")
            onProgress(55)
            val exampleRows = fetchAllPages("examples?select=*&order=id.asc")
            onProgress(70)
            val pronunciationRows = fetchAllPages("pronunciations?select=*&order=id.asc")
            onProgress(85)
            val classificationRows = fetchAllPages("published_word_classifications?select=*&order=id.asc")

            val entries = entryRows.map { obj ->
                val stressObj = obj.optJSONObject("stress_pattern")
                LocalWordEntryEntity(
                    wordEntryId = obj.getString("word_entry_id"),
                    headwordId = obj.getString("headword_id"),
                    lemma = obj.getString("lemma"),
                    normalizedLemma = obj.optString("normalized_lemma", obj.getString("lemma").lowercase()),
                    partOfSpeech = obj.getString("part_of_speech"),
                    variantLabel = obj.optString("variant_label").takeIf { it.isNotBlank() && it != "null" },
                    ukIpa = obj.optString("uk_ipa").takeIf { it.isNotBlank() && it != "null" },
                    usIpa = obj.optString("us_ipa").takeIf { it.isNotBlank() && it != "null" },
                    thaiPronunciation = obj.optString("thai_pronunciation").takeIf { it.isNotBlank() && it != "null" },
                    syllableText = obj.optString("syllable_text").takeIf { it.isNotBlank() && it != "null" },
                    syllableCount = if (obj.has("syllable_count") && !obj.isNull("syllable_count")) obj.getInt("syllable_count") else null,
                    primaryStressIndex = if (stressObj != null && stressObj.has("primaryIndex") && !stressObj.isNull("primaryIndex")) {
                        stressObj.getInt("primaryIndex")
                    } else null,
                    secondaryStressIndex = if (stressObj != null && stressObj.has("secondaryIndex") && !stressObj.isNull("secondaryIndex")) {
                        stressObj.getInt("secondaryIndex")
                    } else null,
                    datasetRevision = datasetRevision,
                    isArchived = false
                )
            }

            val entryIdSet = entries.map { it.wordEntryId }.toHashSet()

            val meanings = meaningRows.mapNotNull { obj ->
                val weId = obj.optString("word_entry_id")
                if (weId !in entryIdSet) return@mapNotNull null
                LocalMeaningEntity(
                    id = obj.getString("id"),
                    wordEntryId = weId,
                    languageCode = obj.getString("language_code"),
                    definition = obj.getString("definition"),
                    senseOrder = obj.optInt("sense_order", 1),
                    usageLabel = obj.optString("usage_label").takeIf { it.isNotBlank() && it != "null" }
                )
            }

            val examples = exampleRows.mapNotNull { obj ->
                val weId = obj.optString("word_entry_id")
                if (weId !in entryIdSet) return@mapNotNull null
                val highlightsArr = obj.optJSONArray("highlighted_text")
                val highlights = if (highlightsArr != null) {
                    (0 until highlightsArr.length()).map { highlightsArr.optString(it) }.filter { it.isNotBlank() }
                } else emptyList()
                LocalExampleEntity(
                    id = obj.getString("id"),
                    wordEntryId = weId,
                    sentence = obj.getString("sentence"),
                    translation = obj.optString("translation").takeIf { it.isNotBlank() && it != "null" },
                    highlightedTermsPipe = highlights.joinToString("|"),
                    exampleOrder = obj.optInt("example_order", 1),
                    sourceName = null
                )
            }

            val pronunciations = pronunciationRows.mapNotNull { obj ->
                val weId = obj.optString("word_entry_id")
                if (weId !in entryIdSet) return@mapNotNull null
                LocalPronunciationEntity(
                    id = obj.getString("id"),
                    wordEntryId = weId,
                    accent = obj.getString("accent"),
                    remoteAudioPath = obj.optString("audio_path", ""),
                    localAudioPath = null,
                    audioFormat = obj.optString("audio_format", "tts/mp3"),
                    durationMs = if (obj.has("duration_ms") && !obj.isNull("duration_ms")) obj.getInt("duration_ms") else null,
                    speakerOrSource = obj.optString("speaker_or_source").takeIf { it.isNotBlank() && it != "null" },
                    isAvailable = true
                )
            }

            val classifications = classificationRows.mapNotNull { obj ->
                val weId = obj.optString("word_entry_id")
                if (weId !in entryIdSet) return@mapNotNull null
                LocalClassificationEntity(
                    id = obj.getString("id"),
                    wordEntryId = weId,
                    scheme = obj.getString("scheme"),
                    value = obj.getString("value"),
                    verificationStatus = obj.optString("verification_status", "verified"),
                    sourceName = obj.optString("source_name").takeIf { it.isNotBlank() && it != "null" },
                    licenseName = obj.optString("license_name").takeIf { it.isNotBlank() && it != "null" },
                    notes = obj.optString("notes").takeIf { it.isNotBlank() && it != "null" }
                )
            }

            onProgress(100)
            Result.success(
                DatasetPackageBundle(
                    entries = entries,
                    meanings = meanings,
                    examples = examples,
                    pronunciations = pronunciations,
                    classifications = classifications
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun fetchAllPages(pathAndQuery: String, pageSize: Int = 1000): List<JSONObject> {
        val result = mutableListOf<JSONObject>()
        var offset = 0
        while (true) {
            val sep = if ("?" in pathAndQuery) "&" else "?"
            val url = "$baseUrl/rest/v1/$pathAndQuery${sep}limit=$pageSize&offset=$offset"
            val arr = getRestJsonArray(url)
            for (i in 0 until arr.length()) {
                result.add(arr.getJSONObject(i))
            }
            if (arr.length() < pageSize) break
            offset += pageSize
        }
        return result
    }

    private fun getRestJsonArray(url: String): JSONArray {
        val request = Request.Builder()
            .url(url)
            .addHeader("apikey", anonKey)
            .addHeader("Authorization", "Bearer $anonKey")
            .addHeader("Accept", "application/json")
            .get()
            .build()
        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val snippet = response.body?.string()?.trim()?.take(200).orEmpty()
                val detail = if (snippet.isNotBlank()) ": $snippet" else ""
                throw IllegalStateException("Update server returned HTTP ${response.code}$detail")
            }
            val body = response.body?.string().orEmpty().ifBlank { "[]" }
            return JSONArray(body)
        }
    }
}
