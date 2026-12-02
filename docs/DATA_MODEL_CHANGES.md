# VOCABLOOM — Data Model Changes (`DATA_MODEL_CHANGES.md`)

**Database Engine:** Room `2.7.0` (`AppDatabase`: `version = 5` -> **`version = 6`**)  
**Migration Policy:** Non-destructive additive `MIGRATION_5_6` (`CREATE TABLE IF NOT EXISTS ...`). Zero `fallbackToDestructiveMigration()`.

---

## 1. New Room Entities (v6)

### 1.1 `learning_journey_node_progress` (`LearningJourneyNodeProgressEntity`)
| Column | Type | Notes |
|---|---|---|
| `nodeId` | `TEXT PRIMARY KEY` | e.g. `"A1_node_1_intro"` |
| `unitCefr` | `TEXT NOT NULL` | `"A1"`..`"C2"` |
| `nodeOrder` | `INTEGER NOT NULL` | Ordered position along unit winding path |
| `nodeType` | `TEXT NOT NULL` | `VOCAB_INTRO`, `FLASHCARDS`, `QUIZ`, `PRONUNCIATION`, `SRS_REVIEW`, `CHALLENGE`, `BOSS`, `CHEST` |
| `status` | `TEXT NOT NULL` | `LOCKED`, `AVAILABLE`, `IN_PROGRESS`, `COMPLETED`, `PERFECT`, `MASTERED` |
| `bestScorePercent` | `INTEGER NOT NULL` | `0..100` |
| `completionCount` | `INTEGER NOT NULL` | Count of completions |
| `rewardClaimed` | `INTEGER NOT NULL` | Boolean `0`/`1` for chest / node milestone bonus |
| `updatedAtMs` | `INTEGER NOT NULL` | Last update epoch ms |

Index: `index_journey_node_unitCefr` on `(unitCefr)`.

### 1.2 `monthly_badge_progress` (`MonthlyBadgeProgressEntity`)
| Column | Type | Notes |
|---|---|---|
| `badgeId` | `TEXT PRIMARY KEY` | `"month_{year}_{month}"` e.g. `"month_2026_12"` |
| `year` | `INTEGER NOT NULL` | Bangkok calendar year |
| `month` | `INTEGER NOT NULL` | `1..12` |
| `currentPoints` | `INTEGER NOT NULL` | Monthly XP/challenge points earned |
| `targetPoints` | `INTEGER NOT NULL` | Monthly threshold (default `300`) |
| `isEarned` | `INTEGER NOT NULL` | Boolean `0`/`1` |
| `earnedAtMs` | `INTEGER` | Nullable unlock timestamp |

Index: `index_monthly_badge_year` on `(year)`.

---

## 2. Domain Model & Enum Updates
- **`EquipmentSlot`:** Add `BOTTOM` (`"bottom_anchor"`) and `FOOTWEAR` (`"footwear_anchor"`).
- **`CharacterAnchorId`:** Add `BOTTOM_ANCHOR` (`"bottom_anchor"`) and `FOOTWEAR_ANCHOR` (`"footwear_anchor"`).
- **`CharacterLayerId`:** Add `BOTTOM_GARMENT` (`z = 60`) and `FOOTWEAR` (`z = 70`), cleanly shifting higher foreground z-orders while maintaining full sort order.
- **`JourneyNodeState`, `JourneyNodeType`, `JourneyNode`, `MonthlyBadge`:** Pure Kotlin domain models exposed via `GamificationRepository`.

## 3. Backup JSON Compatibility (`BackupJsonSerializer`)
- Continues supporting `backupFormatVersion = 1` and `2` seamlessly.
- Adds optional `journeyProgress` and `monthlyBadges` JSON arrays when exporting (`v2` compatible extension; missing fields default safely to empty lists when restoring older backups).
