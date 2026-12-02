package com.example.domain.model

enum class AudioChannel {
    BGM,
    UI_SFX,
    GAMEPLAY_SFX,
    MASCOT_AUDIO,
    COSMETIC_PREVIEW,
    AMBIENT,
    SOUND_PACK
}

enum class AudioLicenseStatus {
    VERIFIED_PERMISSIVE,
    OPTIONAL_REMOTE_PERMISSIVE,
    REJECTED_RESTRICTIVE,
    REJECTED_MISSING_METADATA
}

enum class BgmTrackId(val assetId: String) {
    HOME("bgm_home_bloom"),
    LEARNING("bgm_quiz_groove"),
    FLASHCARDS("bgm_quiz_groove"),
    QUIZ("bgm_quiz_groove"),
    PRONUNCIATION("bgm_quiz_groove"),
    SRS_REVIEW("bgm_quiz_groove"),
    SHOP("bgm_shop_bazaar"),
    PROFILE("bgm_home_bloom"),
    MISSIONS("bgm_home_bloom"),
    ACHIEVEMENTS("bgm_celebration_fanfare"),
    SPECIAL_CHALLENGES("bgm_shop_bazaar"),
    LEVEL_UP("bgm_celebration_fanfare"),
    REWARD_PRESENTATION("bgm_celebration_fanfare")
}

enum class UiSfxEvent(val assetId: String) {
    BUTTON_TAP("ui_tap"),
    NAV_SWITCH("ui_nav"),
    CARD_OPEN("ui_modal_open"),
    MODAL_OPEN("ui_modal_open"),
    MODAL_CLOSE("ui_modal_close"),
    TAB_SWITCH("ui_nav"),
    FILTER_CHIP("ui_tap"),
    TOGGLE_ON("ui_toggle_on"),
    TOGGLE_OFF("ui_toggle_off"),
    SLIDER_TICK("ui_tap"),
    PURCHASE_CONFIRM("ui_purchase"),
    PURCHASE_SUCCESS("ui_purchase"),
    PURCHASE_INSUFFICIENT("ui_modal_close"),
    EQUIP_ITEM("ui_equip"),
    UNEQUIP_ITEM("ui_toggle_off"),
    REWARD_CLAIM("ui_coin"),
    COIN_COUNTER("ui_coin"),
    ERROR_NOTICE("ui_modal_close"),
    SUCCESS_NOTICE("ui_notify"),
    BACKUP_COMPLETE("ui_notify"),
    DOWNLOAD_COMPLETE("ui_notify")
}

enum class GameplaySfxEvent(val assetId: String) {
    FLASHCARD_FLIP("gp_card_flip"),
    FLASHCARD_SWIPE_NEXT("gp_card_swipe"),
    FLASHCARD_SWIPE_PREV("gp_card_swipe"),
    FLASHCARD_FAVORITE("ui_equip"),
    FLASHCARD_AGAIN("gp_wrong_gentle"),
    QUIZ_OPTION_SELECT("ui_tap"),
    QUIZ_CORRECT("gp_correct"),
    QUIZ_WRONG("gp_wrong_gentle"),
    QUIZ_COMBO_2("gp_combo"),
    QUIZ_COMBO_5("gp_combo"),
    QUIZ_SESSION_COMPLETE("gp_mission_done"),
    PRONUNCIATION_START("ui_toggle_on"),
    PRONUNCIATION_PASS("gp_correct"),
    PRONUNCIATION_RETRY("gp_wrong_gentle"),
    SRS_RATING_AGAIN("gp_wrong_gentle"),
    SRS_RATING_HARD("gp_card_swipe"),
    SRS_RATING_GOOD("gp_srs_good"),
    SRS_RATING_EASY("gp_combo"),
    DAILY_REWARD_CLAIM("ui_coin"),
    MISSION_COMPLETE("gp_mission_done"),
    LEVEL_UP("gp_level_up"),
    RANK_PROMOTION("gp_level_up"),
    ACHIEVEMENT_UNLOCK("gp_achievement")
}

enum class MascotAudioEvent(val assetId: String) {
    GREETING("mascot_greet"),
    TAP_REACTION("mascot_happy"),
    THINKING("mascot_think"),
    READING("mascot_think"),
    HAPPY("mascot_happy"),
    ENCOURAGE("mascot_encourage"),
    CELEBRATE("mascot_celebrate"),
    VICTORY("mascot_celebrate"),
    SLEEPY("mascot_sleepy"),
    OUTFIT_CHANGE("ui_equip"),
    ACCESSORY_CHANGE("ui_equip"),
    COMPANION_CHIRP("mascot_happy"),
    LEVEL_UP_CHEER("mascot_celebrate"),
    STREAK_CHEER("mascot_greet"),
    COMEBACK_WELCOME("mascot_greet")
}

enum class AmbientSoundId(val assetId: String, val labelEn: String, val labelTh: String) {
    NONE("", "Off", "ปิดเสียงบรรยากาศ"),
    FOREST_BREEZE("amb_forest_breeze", "Forest Breeze", "สายลมในป่า"),
    SOFT_RAIN("amb_soft_rain", "Soft Study Rain", "ฝนตกเบาๆ"),
    OCEAN_TIDE("amb_ocean_tide", "Calm Ocean Tide", "คลื่นทะเลสงบ"),
    LIBRARY_HUSH("amb_library_hush", "Academy Library", "หอสมุดเงียบสงบ"),
    MEADOW_MORNING("amb_forest_breeze", "Morning Meadow", "ทุ่งหญ้ายามเช้า"),
    NIGHT_OBSERVATORY("amb_library_hush", "Starlight Observatory", "หอดูดาวกลางคืน"),
    COZY_RAIN_WINDOW("amb_soft_rain", "Cozy Window Rain", "ฝนริมหน้าต่าง"),
    COASTAL_WIND("amb_ocean_tide", "Coastal Wind", "ลมชายฝั่ง"),
    BAMBOO_GROVE("amb_forest_breeze", "Bamboo Grove", "ป่าไผ่สงบ"),
    STUDY_HALL("amb_library_hush", "Quiet Study Hall", "ห้องอ่านหนังสือ"),
    GENTLE_DRIZZLE("amb_soft_rain", "Evening Drizzle", "ละอองฝนยามเย็น")
}

enum class MotionQuality(val labelEn: String, val labelTh: String) {
    NORMAL("Normal Effects", "แอนิเมชันปกติ"),
    LOW("Low Effects", "ลดเอฟเฟกต์ (ประหยัดแบต)"),
    REDUCE_MOTION("Reduce Motion", "ลดการเคลื่อนไหว")
}

data class AudioAssetMetadata(
    val assetId: String,
    val assetName: String,
    val channel: AudioChannel,
    val category: String,
    val filePath: String,
    val fileSizeBytes: Long,
    val fileHash: String,
    val assetVersion: String,
    val minimumPackageVersion: String,
    val licenseId: String,
    val isRequired: Boolean,
    val creator: String,
    val sourceUrl: String,
    val licenseName: String,
    val licenseVersion: String,
    val licenseUrl: String,
    val attributionText: String,
    val commercialUseAllowed: Boolean,
    val redistributionAllowed: Boolean,
    val modificationAllowed: Boolean,
    val dateAcquired: String,
    val verificationStatus: String,
    val policyStatus: AudioLicenseStatus = AudioLicenseStatus.VERIFIED_PERMISSIVE
)
