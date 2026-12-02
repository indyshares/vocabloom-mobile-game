package com.example.domain.logic

import com.example.domain.model.DatasetManifest
import java.io.File
import java.security.MessageDigest

object DatasetValidator {
    const val SUPPORTED_SCHEMA_VERSION = 3

    fun isNewerVersion(remoteVersion: String, installedVersion: String): Boolean {
        val remoteParts = parseVersionParts(remoteVersion)
        val localParts = parseVersionParts(installedVersion)
        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }

    fun isAppCompatible(manifest: DatasetManifest, @Suppress("UNUSED_PARAMETER") currentAppVersion: String): Pair<Boolean, String?> {
        if (manifest.schemaVersion > SUPPORTED_SCHEMA_VERSION) {
            return false to "Dataset schema v${manifest.schemaVersion} requires a newer app version."
        }
        // App version bounds are advisory only: datasets must stay updatable
        // on every app version instead of being blocked by min/max metadata.
        if (manifest.sha256.isBlank() || manifest.packagePath.isBlank()) {
            return false to "Manifest is missing required package integrity metadata."
        }
        return true to null
    }

    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            var bytesRead = input.read(buffer)
            while (bytesRead != -1) {
                digest.update(buffer, 0, bytesRead)
                bytesRead = input.read(buffer)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun verifyFileIntegrity(file: File, expectedSha256: String, expectedSizeBytes: Long): Pair<Boolean, String?> {
        if (!file.exists()) return false to "Downloaded package file does not exist."
        if (expectedSizeBytes > 0 && file.length() != expectedSizeBytes) {
            return false to "Package size mismatch (expected $expectedSizeBytes bytes, got ${file.length()})."
        }
        val actualHash = computeSha256(file)
        if (!actualHash.equals(expectedSha256, ignoreCase = true)) {
            return false to "SHA-256 checksum mismatch."
        }
        return true to null
    }

    private fun parseVersionParts(version: String): List<Int> {
        return version.trim()
            .removePrefix("v")
            .split(".", "-")
            .mapNotNull { it.toIntOrNull() }
    }
}
