# VOCABLOOM — Gamification System Specification (`GAMIFICATION_SYSTEM_SPEC.md`)

**Timezone Authority:** `RewardConfig.BANGKOK_ZONE` (`Asia/Bangkok`, UTC+7) governs every streak calculation, daily mission reset, 7-day daily reward cycle, weekly activity bar chart, 14-day calendar, and monthly badge cycle.

---

## 1. Core Loops & Anti-Abuse Validation
- **XP & Levels (1–100):** `xpRequiredForLevel(L) = 100 + 25 * (L - 1)` across 7 Ranks (`ผู้เริ่มผลิบาน`, `นักสำรวจตัวอักษร`, `ผู้พิชิตคำศัพท์`, `นักปราชญ์ภาษา`, `ราชันย์คลังคำ`, `ปราชญ์แห่งคำ`, `ตำนาน VOCABLOOM`). Milestone rewards trigger every 5 levels + rank boundaries + level 100.
- **Coins & Shop Economy:** Earned strictly through `RewardValidationService` + `RewardLedgerEntity` (daily rewards, flashcards, quiz accuracy, pronunciation practice, SRS reviews, daily quests, Sound Academy lessons, Journey nodes, monthly badges) — zero pay-to-win, deterministic duplicate suppression.
- **Daily Reward (Days 1–7):** Claimable once per Bangkok calendar day from Home / Profile.

## 2. Learning Journey Path & Node Progression
- 6 CEFR Units (`A1`–`C2`), each structured with winding interactive journey nodes (`Vocab Intro`, `Flashcards`, `Quiz`, `Pronunciation`, `SRS Review`, `Boss Challenge`, `Treasure Chest`).
- Node states: `LOCKED` -> `AVAILABLE` -> `IN_PROGRESS` -> `COMPLETED` -> `PERFECT` / `MASTERED`.
- Completing a node awards node bonus XP + Coins once per threshold and unlocks the next node along the path (while Treasure Chests grant bonus coins/XP on claim).
- **Important Invariant:** Sound Academy remains openly accessible from the `Play` tab (`"แนะนำ"`) regardless of Journey unit completion.

## 3. 12 Monthly Badges (Jan–Dec)
- Tracks monthly engagement per calendar year (`badgeId = "month_YYYY_MM"`, months `1..12`):
  - **Progress Goal:** Target active study days / XP / quests within that Bangkok calendar month (e.g., `targetPoints = 300` XP or `10` active lessons in that month).
  - **States:** `LOCKED` (future month), `IN_PROGRESS` (current month with progress bar), `EARNED` (badge unlocked + celebratory metadata `earnedAtMs`).
  - Displayed as a visual 12-month badge grid on `ProgressScreen` (`ความคืบหน้า`) with current month highlighted.

## 4. Quests & Achievements
- 50+ non-repeating Daily Mission templates (`DailyMissionGenerator`) avoiding yesterday's & recent IDs, scaled across `EASY`, `MEDIUM`, `HARD`.
- 1,162+ lifetime achievements (Vocabulary, Streak, Quiz, Pronunciation, SRS, Sound Academy, Economy) evaluated dynamically from real Room activity metrics.
