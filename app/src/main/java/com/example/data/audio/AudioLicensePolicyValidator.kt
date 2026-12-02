package com.example.data.audio

import android.content.Context
import com.example.domain.model.AudioAssetMetadata
import com.example.domain.model.AudioChannel
import com.example.domain.model.AudioLicenseStatus
import org.json.JSONObject

object AudioLicensePolicyValidator {

    private val prohibitedTokens = listOf(
        "BY-NC", "NC-SA", "NC-ND", "BY-ND", "NONCOMMERCIAL", "NON-COMMERCIAL",
        "NO-DERIVATIVES", "NODERIVS", "UNLICENSED", "COPYRIGHTED", "PROPRIETARY",
        "ALL RIGHTS RESERVED"
    )

    private val allowedLicensePatterns = listOf(
        "CC0", "PUBLIC DOMAIN", "CC BY 4.0", "CC-BY-4.0", "CC BY 3.0", "CC-BY-3.0",
        "CC BY-SA 4.0", "CC-BY-SA-4.0", "MIT", "APACHE-2.0", "APACHE 2.0", "BSD"
    )

    fun evaluatePolicy(metadata: AudioAssetMetadata): AudioLicenseStatus {
        val combinedLicense = "${metadata.licenseId} ${metadata.licenseName}".uppercase()
        if (prohibitedTokens.any { combinedLicense.contains(it) }) {
            return AudioLicenseStatus.REJECTED_RESTRICTIVE
        }
        if (!metadata.commercialUseAllowed || !metadata.redistributionAllowed) {
            return AudioLicenseStatus.REJECTED_RESTRICTIVE
        }
        val matchesPermissive = allowedLicensePatterns.any { combinedLicense.contains(it) }
        if (!matchesPermissive) {
            return AudioLicenseStatus.REJECTED_RESTRICTIVE
        }
        if (metadata.creator.isBlank() ||
            metadata.sourceUrl.isBlank() ||
            metadata.licenseUrl.isBlank() ||
            metadata.attributionText.isBlank() ||
            metadata.fileHash.isBlank()
        ) {
            return AudioLicenseStatus.REJECTED_MISSING_METADATA
        }
        return if (metadata.verificationStatus.equals("OPTIONAL_REMOTE", ignoreCase = true)) {
            AudioLicenseStatus.OPTIONAL_REMOTE_PERMISSIVE
        } else {
            AudioLicenseStatus.VERIFIED_PERMISSIVE
        }
    }

    fun isAllowedForPlaybackAndDistribution(metadata: AudioAssetMetadata): Boolean {
        val status = evaluatePolicy(metadata)
        return status == AudioLicenseStatus.VERIFIED_PERMISSIVE ||
            status == AudioLicenseStatus.OPTIONAL_REMOTE_PERMISSIVE
    }

    fun loadBundledAudioManifest(context: Context): List<AudioAssetMetadata> {
        return runCatching {
            val raw = context.assets.open("source_game/audio/audio_manifest.json")
                .bufferedReader().use { it.readText() }
            parseAudioManifestJson(raw)
        }.getOrDefault(emptyList())
    }

    fun parseAudioManifestJson(rawJson: String): List<AudioAssetMetadata> {
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("assets") ?: return emptyList()
        val list = ArrayList<AudioAssetMetadata>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val channelRaw = obj.optString("channel", "UI_SFX")
            val channel = AudioChannel.entries.firstOrNull { it.name == channelRaw } ?: AudioChannel.UI_SFX
            val draft = AudioAssetMetadata(
                assetId = obj.optString("asset_id"),
                assetName = obj.optString("asset_name"),
                channel = channel,
                category = obj.optString("category"),
                filePath = obj.optString("file_path"),
                fileSizeBytes = obj.optLong("file_size", 0L),
                fileHash = obj.optString("file_hash"),
                assetVersion = obj.optString("asset_version", "1.0.0"),
                minimumPackageVersion = obj.optString("minimum_package_version", "1.0.0"),
                licenseId = obj.optString("license_id"),
                isRequired = obj.optString("optional_or_required", "REQUIRED")
                    .equals("REQUIRED", ignoreCase = true),
                creator = obj.optString("creator"),
                sourceUrl = obj.optString("source_url"),
                licenseName = obj.optString("license_name"),
                licenseVersion = obj.optString("license_version", "1.0"),
                licenseUrl = obj.optString("license_url"),
                attributionText = obj.optString("attribution_text"),
                commercialUseAllowed = obj.optBoolean("commercial_use_allowed", false),
                redistributionAllowed = obj.optBoolean("redistribution_allowed", false),
                modificationAllowed = obj.optBoolean("modification_allowed", false),
                dateAcquired = obj.optString("date_acquired", "2026-11-27"),
                verificationStatus = obj.optString("verification_status", "UNVERIFIED")
            )
            val status = evaluatePolicy(draft)
            list += draft.copy(policyStatus = status)
        }
        return list
    }
}
