package com.example.domain.model

enum class PlayerRank(
    val rankIndex: Int,
    val minLevel: Int,
    val maxLevel: Int,
    val titleTh: String,
    val titleEn: String,
    val symbol: String,
    val accentHex: String
) {
    SPROUT_LEARNER(1, 1, 10, "ผู้เริ่มผลิบาน", "Sprout Learner", "🌱", "#36B995"),
    WORD_EXPLORER(2, 11, 25, "นักสำรวจถ้อยคำ", "Word Explorer", "🧭", "#2E86DE"),
    LANGUAGE_ADVENTURER(3, 26, 40, "นักผจญภัยภาษา", "Language Adventurer", "⚔️", "#F47B4A"),
    WISDOM_GUARDIAN(4, 41, 55, "ผู้พิทักษ์ปัญญา", "Wisdom Guardian", "🛡️", "#8D75E8"),
    LEXICON_ARCHMAGE(5, 56, 70, "จอมเวทอักษร", "Lexicon Archmage", "✨", "#B65CF2"),
    LANGUAGE_MYTHIC(6, 71, 85, "ตำนานแห่งภาษา", "Language Mythic", "🔥", "#E8594A"),
    WORD_SOVEREIGN(7, 86, 100, "จักรพรรดิแห่งวาจา", "Word Sovereign", "👑", "#EAB64D");

    companion object {
        fun forLevel(level: Int): PlayerRank {
            val safe = level.coerceIn(1, 100)
            return entries.firstOrNull { safe in it.minLevel..it.maxLevel } ?: SPROUT_LEARNER
        }
    }
}

enum class CosmeticCategory(
    val key: String,
    val labelTh: String,
    val labelEn: String,
    val isMascotCharacterCategory: Boolean = false
) {
    OUTFIT("OUTFIT", "ชุดมาสคอต", "Mascot Outfits", true),
    HEADWEAR("HEADWEAR", "เครื่องประดับมาสคอต", "Mascot Accessories", true),
    FLASHCARD_THEME("FLASHCARD_THEME", "ธีมแฟลชการ์ด", "Flashcard Themes"),
    PROFILE_FRAME("PROFILE_FRAME", "กรอบโปรไฟล์", "Profile Frames"),
    CORRECT_EFFECT("CORRECT_EFFECT", "เอฟเฟกต์ตอบถูก", "Correct Effects"),
    WRONG_EFFECT("WRONG_EFFECT", "เอฟเฟกต์ตอบผิด", "Wrong Effects"),
    PROFILE_BACKGROUND("PROFILE_BACKGROUND", "พื้นหลังโปรไฟล์", "Profile Backgrounds"),
    EMOTE_POSE("EMOTE_POSE", "ท่าทางและอีโมต", "Emotes & Poses", true),
    LEARNING_SCENE("LEARNING_SCENE", "ฉากการเรียนรู้", "Learning Scenes"),
    AURA_TRAIL("AURA_TRAIL", "ออร่าและเส้นแสง", "Auras & Trails", true),
    SOUND_PACK("SOUND_PACK", "ชุดเสียง UI", "Sound Packs");

    companion object {
        fun fromKey(raw: String): CosmeticCategory =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: OUTFIT
    }
}

enum class CosmeticRarity(val labelTh: String, val labelEn: String, val hexColor: String) {
    COMMON("ทั่วไป", "Common", "#758095"),
    UNCOMMON("ไม่ธรรมดา", "Uncommon", "#36B995"),
    RARE("หายาก", "Rare", "#2E86DE"),
    EPIC("มหากาพย์", "Epic", "#8D75E8"),
    LEGENDARY("ตำนาน", "Legendary", "#EAB64D");

    companion object {
        fun fromRaw(raw: String): CosmeticRarity =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: COMMON
    }
}

enum class AssetProductionStatus(val labelTh: String, val labelEn: String) {
    PRODUCTION_READY("พร้อมใช้งานจริง", "Production Ready"),
    INTEGRATED("ผสานในระบบแล้ว", "Integrated"),
    VISUALLY_APPROVED("ผ่านการตรวจภาพ", "Visually Approved"),
    TECHNICALLY_VALIDATED("ผ่านการตรวจเทคนิค", "Technically Validated"),
    GENERATED("สร้างไฟล์แล้ว", "Generated"),
    GENERATION_PENDING("รอผลิตภาพสตูดิโอ", "Generation Pending"),
    VECTOR_THEME_READY("ธีมเวกเตอร์พร้อมใช้", "Vector Theme Ready"),
    SPECIFIED("กำหนดสเปกแล้ว", "Specified"),
    MISSING("ไม่พบไฟล์", "Missing");

    fun hasVerifiedRasterAsset(): Boolean =
        this == PRODUCTION_READY || this == INTEGRATED || this == VISUALLY_APPROVED

    companion object {
        fun fromRaw(raw: String?): AssetProductionStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GENERATION_PENDING
    }
}

enum class EquipmentSlot(
    val labelTh: String,
    val labelEn: String,
    val isMascotWearable: Boolean = false
) {
    OUTFIT("ชุดหลัก", "Outfit", true),
    BOTTOM("กางเกง / เอี๊ยม", "Bottom", true),
    FOOTWEAR("รองเท้า", "Footwear", true),
    HEADWEAR("หมวก", "Headwear", true),
    FACE("ใบหน้า / แว่น", "Face", true),
    NECK("คอ / ผ้าพันคอ", "Neck", true),
    BACK("หลัง / ปีก / เป้", "Back", true),
    HANDHELD("ถือในมือ", "Handheld", true),
    BODY_ACCESSORY("ลำตัว / เข็มขัด", "Body Acc", true),
    AURA("ออร่า", "Aura", true),
    TRAIL("เส้นแสง", "Trail", true),
    EMOTE_POSE("ท่าทาง", "Pose", true),
    EMOTE("อีโมต", "Emote", true),
    FLASHCARD_THEME("ธีมการ์ด", "Card Theme", false),
    PROFILE_FRAME("กรอบโปรไฟล์", "Frame", false),
    CORRECT_EFFECT("เอฟเฟกต์ถูก", "Correct FX", false),
    WRONG_EFFECT("เอฟเฟกต์ผิด", "Wrong FX", false),
    PROFILE_BACKGROUND("พื้นหลังโปรไฟล์", "Background", false),
    LEARNING_SCENE("ฉากเรียน", "Scene", false),
    SOUND_PACK("ชุดเสียง", "Sound Pack", false);

    companion object {
        val mascotWearableSlots: List<EquipmentSlot> by lazy {
            entries.filter { it.isMascotWearable }
        }

        fun fromRawOrNull(raw: String): EquipmentSlot? = when (raw.uppercase()) {
            "ACCESSORY_1" -> BODY_ACCESSORY
            "COMPANION" -> null
            "POSE" -> EMOTE_POSE
            else -> entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
        }

        fun fromRaw(raw: String): EquipmentSlot =
            fromRawOrNull(raw) ?: OUTFIT
    }
}

enum class MascotAnimationState {
    IDLE,
    BLINK,
    LOOK_AROUND,
    HAPPY,
    SAD,
    THINKING,
    READING,
    WALKING,
    JUMP,
    WAVE,
    DANCE,
    CELEBRATE,
    CORRECT,
    WRONG,
    LEVEL_UP,
    RANK_UP,
    SLEEP,
    SURPRISE,
    CUSTOM_POSE
}

data class CosmeticItem(
    val itemId: String,
    val nameTh: String,
    val nameEn: String,
    val category: CosmeticCategory,
    val slot: EquipmentSlot,
    val descriptionTh: String,
    val descriptionEn: String,
    val theme: String,
    val rarity: CosmeticRarity,
    val priceCoins: Int,
    val unlockLevel: Int,
    val assetReference: String,
    val previewAsset: String,
    val animationReference: String,
    val audioReference: String,
    val animationType: String,
    val animationDurationMs: Int,
    val acquisitionMethod: String,
    val releaseVersion: String,
    val availabilityState: String,
    val moduleId: String,
    val accentHex: String,
    val secondaryHex: String,
    val subCategory: String = "",
    val isMascotEquipment: Boolean = slot.isMascotWearable,
    val productionStatus: AssetProductionStatus = AssetProductionStatus.GENERATION_PENDING,
    val zOrder: Int = 60,
    val attachmentAnchor: String = "body_anchor",
    val compatibilityTags: List<String> = emptyList()
)

data class RewardLedgerRecord(
    val eventId: String,
    val eventType: String,
    val activityType: String,
    val sourceId: String,
    val xpDelta: Int,
    val coinDelta: Int,
    val timestampMs: Long,
    val validationStatus: String,
    val reason: String,
    val syncStatus: String,
    val bangkokDate: String
)

data class RewardGrantOutcome(
    val granted: Boolean,
    val xpAwarded: Int,
    val coinsAwarded: Int,
    val status: String,
    val reasonTh: String,
    val reasonEn: String,
    val dailyCoinsEarnedToday: Int,
    val dailyCoinLimit: Int
)

data class LevelMilestoneReward(
    val level: Int,
    val rank: PlayerRank,
    val freeCoinBonus: Int,
    val freeCosmeticItemId: String?,
    val titleUnlockedEn: String?,
    val titleUnlockedTh: String?,
    val descriptionTh: String,
    val descriptionEn: String,
    val isClaimed: Boolean = false
)

data class MissionTemplate(
    val templateId: String,
    val category: String,
    val difficulty: QuestDifficulty,
    val titleTh: String,
    val titleEn: String,
    val descriptionTh: String,
    val descriptionEn: String,
    val activityMetricKey: String,
    val targetCount: Int,
    val xpReward: Int,
    val coinReward: Int,
    val minLearnedRequired: Int = 0,
    val requiresSrsDue: Boolean = false,
    val requiresComebackDays: Int = 0
)

sealed interface ShopPurchaseResult {
    data class Success(val item: CosmeticItem, val newBalance: Int) : ShopPurchaseResult
    data class Failure(val reasonTh: String, val reasonEn: String) : ShopPurchaseResult
}
