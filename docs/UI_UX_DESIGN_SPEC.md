# VOCABLOOM — UI/UX Design Specification (`UI_UX_DESIGN_SPEC.md`)

**Visual Direction:** Game-First, Learning-Focused, Soft 3D Claymorphism, Warm Chicken-Inspired Palette (Original VOCABLOOM identity — zero copied branding, logos, or owl assets).

---

## 1. Screen Architecture & Key UX Flows

### 1.1 Splash Screen (`SplashScreen`)
- Warm `#FFF8EF` (Light) / `#29232A` (Dark) canvas with centered animated VOCABLOOM chicken mascot (`IDLE`/`WAVE`), wordmark `"VOCABLOOM"`, localized status subtitle (initializing local DB / loading mascot wardrobe / ready), and minimum smooth transition without blocking offline startup.

### 1.2 Home (`HomeScreen`)
- **Top HUD Strip:** Compact player badge (`level`, `coins`, `streak` with flame, daily goal progress ring, `accent` UK/US quick pill).
- **Active Unit / Course Card:** Colored header showing current CEFR stage (e.g. `A1 • หมู่บ้านต้นกล้า`), completion fraction, and `"ไปต่อจากเดิม"` / `"เรียนต่อ"` primary CTA + Daily Reward quick banner when unclaimed.
- **Vertical Winding Learning Journey Path (`HomeJourneyPathComponents`):**
  - 6–8 nodes per CEFR unit arranged along a gentle S-curve path (`Vocabulary Intro`, `Flashcards`, `Quiz`, `Pronunciation`, `SRS Review`, `Boss Challenge`, `Treasure Chest`).
  - Visual states: `LOCKED` (muted border + lock), `AVAILABLE` (bright elevated clay button with bounce pulse), `IN_PROGRESS` (progress ring), `COMPLETED` / `PERFECT` / `MASTERED` (gold crown/star accent).
  - VOCABLOOM chicken companion stands cleanly beside the active path segment without blocking node taps.
  - Tapping a node opens a bottom sheet / modal card showing node title, word focus, XP/Coin reward, and a `"เริ่มเลย"` / `"Start"` launch button wired directly to that mode + CEFR filter.

### 1.3 Library (`CollectionScreen`)
- Clean search input (`AppTextField`), quick filter pills (Wordbooks, CEFR A1–C2, Part of Speech, Favorites), and horizontal Wordbook/Custom Deck management chips.
- Vocabulary list cards preserving UK/US pronunciation audio buttons, IPA, Thai meaning pill, and Favorite toggle (`48.dp` minimum targets).

### 1.4 Play Hub (`PlayHubScreen`)
- Dedicated game-mode launcher tab (`เล่น` / `Play`):
  - **Featured Sound Academy Card:** Elevated coral/gold-accented clay card with prominent green **`"แนะนำ"`** (`"Recommended"`) badge, IPA & articulation summary, and mastery count.
  - **2x2 Learning Mode Grid:** Flashcards (`แฟลชการ์ด`), Quiz (`ควิซคำศัพท์`), Pronunciation (`ฝึกออกเสียง`), and SRS Review (`ทบทวนความจำ` with live due-count badge).
  - **Custom Play Launcher:** Filter by CEFR, POS, Wordbook, Favorites, or Custom Deck.

### 1.5 Learning Screens & Shared Result Overlay
- **Quiz:** Supports word-meaning MCQ, Thai-to-English context, and audio listening prompt cards with immediate visual/audio feedback.
- **Flashcards:** Unchanged 4-way swipe + 3D flip card polished with warm surface palette and clear progress indicator.
- **Pronunciation & Sound Academy:** Crisp IPA typography (`IpaFontFamily`), mic waveform feedback, UK/US toggle, speech rate control.
- **Shared Lesson Result Card (`LessonResultCard`):** Celebratory chicken mascot (`CELEBRATING`), accuracy %, XP earned, Coins earned, streak status, and direct `"เล่นอีกครั้ง"` / `"กลับหน้าหลัก"` actions.

### 1.6 Progress (`ProgressScreen`)
- 4-stat summary grid (`Learned`, `Due`, `Accuracy`, `Streak`), 7-day XP Bar Chart (`Mon–Sun`), 14-day `Asia/Bangkok` Streak Calendar, **12 Monthly Badges (Jan–Dec)** showcase grid, CEFR Mastery progress bars, Daily Missions with Claim actions, and 1,162+ Achievements Explorer.

### 1.7 Profile & Dressing Room (`ProfileScreen`, `MascotDressingRoomScreen`)
- Full-body animated chicken hero preview card with quick Dress-Up button, level badge, rank title, and modular hub tiles (`Wardrobe Studio`, `Cosmetic Shop`, `Levels 1–100`, `Missions & Ledger`, `Updates`, `Audio Credits`, `Asset Manager`, `Update History`, `Settings`).
- **Dressing Room:** Full-body layered chicken standing inside a warm Light/Dark dressing room stage (never a circular avatar crop), horizontal category tabs (`ทั้งหมด`, `ชุดบน`, `กางเกง/เอี๊ยม`, `รองเท้า`, `หมวก`, `แว่น/หน้า`, `คอ`, `กระเป๋า/หลัง`, `ถือในมือ`, etc.), item status badges (`ล็อก`, `ซื้อได้`, `มีอยู่`, `สวมใส่อยู่`), Save / Revert / Reset / Randomize / Zoom controls, and 19 animation pose chips.
