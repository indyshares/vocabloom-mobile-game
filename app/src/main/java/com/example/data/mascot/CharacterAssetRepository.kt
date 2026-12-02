package com.example.data.mascot

import android.content.Context
import com.example.domain.logic.CharacterRig
import com.example.domain.model.AnchorBindPose
import com.example.domain.model.AssetProductionStatus
import com.example.domain.model.CharacterAnchorId
import com.example.domain.model.CharacterIdentity
import com.example.domain.model.CosmeticItem
import com.example.domain.model.EquipmentSlot
import com.example.domain.model.MascotAnimationState
import com.example.domain.model.MascotAssetAuditSummary
import com.example.domain.model.MascotExpression
import com.example.domain.model.MascotStateSpec
import com.example.domain.model.SpriteSheetSpec
import org.json.JSONObject
import java.io.File

/**
 * Loads and validates the 5 canonical character manifests:
 * character_manifest.json, anchor_manifest.json, animation_manifest.json,
 * equipment_manifest.json, and compatibility_manifest.json.
 */
class CharacterAssetRepository(
    private val context: Context,
    private val assetCache: CharacterAssetCache = CharacterAssetCache.getInstance(context)
) {
    private val baseAssetPaths = LinkedHashMap<String, String>()
    private val spriteSheets = LinkedHashMap<String, SpriteSheetSpec>()
    private val stateSpecs = LinkedHashMap<MascotAnimationState, MascotStateSpec>()
    private val anchorPoses = LinkedHashMap<CharacterAnchorId, AnchorBindPose>()
    private val equipmentSpritePaths = LinkedHashMap<String, String>()
    private val equipmentStatuses = LinkedHashMap<String, AssetProductionStatus>()
    private var loaded = false

    @Synchronized
    fun ensureManifestsLoaded() {
        if (loaded) return
        loadCharacterManifest()
        loadAnchorManifest()
        loadAnimationManifest()
        loadEquipmentManifest()
        loaded = true
    }

    fun getCharacterId(): String = CharacterIdentity.CHARACTER_ID

    fun getAnchorBindPoses(): Map<CharacterAnchorId, AnchorBindPose> {
        ensureManifestsLoaded()
        return if (anchorPoses.isEmpty()) CharacterRig.defaultBindPoses else anchorPoses
    }

    fun getSpriteSheetSpec(sheetId: String): SpriteSheetSpec? {
        ensureManifestsLoaded()
        return spriteSheets[sheetId]
    }

    fun getStateSpec(state: MascotAnimationState): MascotStateSpec? {
        ensureManifestsLoaded()
        return stateSpecs[state]
    }

    fun getBaseAssetPath(assetId: String): String? {
        ensureManifestsLoaded()
        return baseAssetPaths[assetId]
    }

    fun resolveEquipmentSpritePath(item: CosmeticItem?): String? {
        if (item == null) return null
        ensureManifestsLoaded()
        val mapped = equipmentSpritePaths[item.itemId]
        val candidate = when {
            !mapped.isNullOrBlank() -> mapped
            !item.assetReference.startsWith("vector://") && !item.assetReference.startsWith("theme://") -> item.assetReference
            else -> null
        }
        return candidate?.takeIf { assetCache.assetExists(it) }
    }

    fun resolvePreviewPath(item: CosmeticItem): String? {
        val candidate = item.previewAsset.takeIf {
            it.isNotBlank() && !it.startsWith("vector://") && !it.startsWith("theme://")
        } ?: return resolveEquipmentSpritePath(item)
        return candidate.takeIf { assetCache.assetExists(it) } ?: resolveEquipmentSpritePath(item)
    }

    fun buildAuditSummary(catalog: List<CosmeticItem>): MascotAssetAuditSummary {
        ensureManifestsLoaded()
        val baseReady = baseAssetPaths.values.count { assetCache.assetExists(it) }
        val sheetsReady = spriteSheets.values.count { assetCache.assetExists(it.path) }

        val outfits = catalog.filter { it.slot == EquipmentSlot.OUTFIT }
        val accessories = catalog.filter { it.isMascotEquipment && it.slot != EquipmentSlot.OUTFIT && it.slot != EquipmentSlot.EMOTE_POSE }

        val outfitsReady = outfits.count { resolveEquipmentSpritePath(it) != null }
        val accessoriesReady = accessories.count { resolveEquipmentSpritePath(it) != null }
        val pendingIds = (outfits + accessories)
            .filter { resolveEquipmentSpritePath(it) == null }
            .map { it.itemId }

        return MascotAssetAuditSummary(
            baseAssetsReady = baseReady,
            baseAssetsTotal = baseAssetPaths.size.coerceAtLeast(10),
            spriteSheetsReady = sheetsReady,
            spriteSheetsTotal = spriteSheets.size.coerceAtLeast(2),
            outfitsReady = outfitsReady,
            outfitsTotal = outfits.size,
            accessoriesReady = accessoriesReady,
            accessoriesTotal = accessories.size,
            missingOrPendingAssetIds = pendingIds
        )
    }

    private fun readCharacterManifestText(fileName: String): String? {
        val moduleDirs = listOf("source_game_core", "source_game_animations", "source_game_cosmetics")
        for (mod in moduleDirs) {
            val f = File(context.filesDir, "source_game/$mod/active/character/$fileName")
            if (f.exists() && f.isFile) {
                return runCatching { f.readText() }.getOrNull()
            }
        }
        return runCatching {
            context.assets.open("source_game/character/$fileName").bufferedReader().use { it.readText() }
        }.getOrNull()
    }

    private fun loadCharacterManifest() {
        val raw = readCharacterManifestText("character_manifest.json") ?: return
        runCatching {
            val root = JSONObject(raw)
            val arr = root.optJSONArray("base_assets") ?: return
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                baseAssetPaths[obj.getString("asset_id")] = obj.getString("path")
            }
        }
    }

    private fun loadAnchorManifest() {
        val raw = readCharacterManifestText("anchor_manifest.json") ?: return
        runCatching {
            val root = JSONObject(raw)
            val arr = root.optJSONArray("anchors") ?: return
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = CharacterAnchorId.fromKey(obj.getString("anchor_id"))
                anchorPoses[id] = AnchorBindPose(
                    anchorId = id,
                    normX = obj.getDouble("x").toFloat(),
                    normY = obj.getDouble("y").toFloat(),
                    baseScale = obj.optDouble("base_scale", 1.0).toFloat()
                )
            }
        }
    }

    private fun loadAnimationManifest() {
        val raw = readCharacterManifestText("animation_manifest.json") ?: return
        runCatching {
            val root = JSONObject(raw)
            val sheetsArr = root.optJSONArray("sprite_sheets")
            if (sheetsArr != null) {
                for (i in 0 until sheetsArr.length()) {
                    val obj = sheetsArr.getJSONObject(i)
                    val spec = SpriteSheetSpec(
                        sheetId = obj.getString("sheet_id"),
                        path = obj.getString("path"),
                        cols = obj.getInt("cols"),
                        rows = obj.getInt("rows"),
                        frameWidth = obj.getInt("frame_width"),
                        frameHeight = obj.getInt("frame_height"),
                        totalFrames = obj.getInt("total_frames"),
                        fps = obj.optInt("fps", 6),
                        productionStatus = AssetProductionStatus.fromRaw(obj.optString("production_status")),
                        sizeBytes = obj.optLong("size_bytes", 0L),
                        sha256 = obj.optString("sha256", "")
                    )
                    spriteSheets[spec.sheetId] = spec
                }
            }
            val statesArr = root.optJSONArray("states")
            if (statesArr != null) {
                for (i in 0 until statesArr.length()) {
                    val obj = statesArr.getJSONObject(i)
                    val state = MascotAnimationState.entries.firstOrNull {
                        it.name.equals(obj.getString("state"), ignoreCase = true)
                    } ?: continue
                    val framesArr = obj.optJSONArray("frame_indices")
                    val frames = buildList {
                        if (framesArr != null) {
                            for (j in 0 until framesArr.length()) add(framesArr.getInt(j))
                        }
                    }
                    val expr = MascotExpression.entries.firstOrNull {
                        it.name.equals(obj.optString("expression"), ignoreCase = true)
                    } ?: MascotExpression.NEUTRAL
                    stateSpecs[state] = MascotStateSpec(
                        state = state,
                        loop = obj.optBoolean("loop", true),
                        durationMs = obj.optInt("duration_ms", 1200),
                        priority = obj.optInt("priority", 1),
                        sheetId = obj.optString("sheet_id", "anim_idle_4x3"),
                        frameIndices = frames,
                        rigBobAmp = obj.optDouble("rig_bob_amp", 0.015).toFloat(),
                        rigTiltDeg = obj.optDouble("rig_tilt_deg", 1.5).toFloat(),
                        rigJumpY = obj.optDouble("rig_jump_y", 0.0).toFloat(),
                        expression = expr,
                        usesBaseRigFallback = obj.optBoolean("uses_base_rig_fallback", true)
                    )
                }
            }
        }
    }

    private fun loadEquipmentManifest() {
        val raw = readCharacterManifestText("equipment_manifest.json") ?: return
        runCatching {
            val root = JSONObject(raw)
            val arr = root.optJSONArray("items") ?: return
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val itemId = obj.getString("item_id")
                val path = obj.optString("sprite_path", "")
                if (path.isNotBlank()) {
                    equipmentSpritePaths[itemId] = path
                }
                equipmentStatuses[itemId] = AssetProductionStatus.fromRaw(obj.optString("production_status"))
            }
        }
    }
}
