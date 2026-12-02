# VOCABLOOM — Sound Academy Product Requirements (PRD)

## 1. Product Vision
Sound Academy is VOCABLOOM's foundational English phonetics and pronunciation course designed for Thai learners in Light and Dark Claymorphism themes.

## 2. Navigation & Discoverability
- Preserve existing bottom/rail navigation (`nav_menu`, `nav_collection`, `nav_progress`, `nav_profile`) — **zero extra bottom bar items**.
- Place Sound Academy prominently inside `GameMenuScreen` under **Learning Modes ("โหมดฝึกฝน")** alongside Flashcards, Quiz, Pronunciation, and SRS Review.
- Display a prominent green badge:
  - Thai UI: **`แนะนำ`**
  - English UI: **`Recommended`**
- Do **not** lock or block other learning modes behind Sound Academy completion.

## 3. Core Functional Scope
- **10 Sequential & Explorable Course Modules** covering phonetics foundations through connected speech and final mastery.
- **Full Phonemic Inventory**:
  - 24 English consonants (`/p b t d k ɡ f v θ ð s z ʃ ʒ h tʃ dʒ m n ŋ l r j w/`).
  - 12 SSBE/RP reference monophthongs + 8 diphthongs, explicitly contrasted with General American (`GA`) realizations (`LOT-PALM`, `COT-CAUGHT`, rhotic vowels `/ɝ ɚ/`, flap `/ɾ/`, `GOAT /oʊ/` vs `/əʊ/`).
- **7-Step Guided Lesson Architecture**:
  1. Discover (`รู้จักเสียง`)
  2. Listen (`ฟังตัวอย่างเสียง`)
  3. Observe (`สังเกตอวัยวะออกเสียง`)
  4. Understand (`เข้าใจกฎและข้อควรระวัง`)
  5. Practice (`ฝึกแยกแยะและจับคู่`)
  6. Challenge (`ทดสอบความแม่นยำ`)
  7. Review (`สรุปและทบทวน`)
- **Slow (`0.7x`) & Normal (`1.0x`) Audio Playback** with unlimited penalty-free replay.
- **Data-Driven 10-Type Exercise Engine** with localized Thai & English explanations.
- **Gamification & Achievements**: Integrated directly with VOCABLOOM's existing XP ledger, level progression, and 11 Sound Academy achievements.
- **Offline First + Modular Updates**: Core curriculum, IPA fonts, and acoustic cues bundled offline; optional UK/US studio audio and extra illustration packs managed through `SourceGamePackageManager`.
