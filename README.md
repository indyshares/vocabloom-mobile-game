# VOCABLOOM (v3.1.0)

> **Soft Clay Adventure** — แอปพลิเคชัน Android เกมเรียนรู้คำศัพท์ภาษาอังกฤษแบบ **Offline-First** พร้อมระบบทบทวนความจำ (SRS), ฝึกออกเสียงออฟไลน์, ระบบเศรษฐกิจในเกม, ร้านค้าของตกแต่ง, ตู้เสื้อผ้ามาสคอต และระบบอัปเดตแพ็กเกจคอนเทนต์แบบรวมศูนย์

[![Platform](https://img.shields.io/badge/Platform-Android%20(API%2024%E2%80%9336)-3DDC84?logo=android&logoColor=white)](#)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)](#)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](#)
[![License](https://img.shields.io/badge/License-Non--Commercial%20Copyleft%20(GPLv3--Derived)-D9480F)](#license--%E0%B8%AA%E0%B8%B1%E0%B8%8D%E0%B8%8D%E0%B8%B2%E0%B8%AD%E0%B8%99%E0%B8%B8%E0%B8%8D%E0%B8%B2%E0%B8%95)

---

## สารบัญ

- [ภาพรวมโปรเจกต์](#ภาพรวมโปรเจกต์)
- [ฟีเจอร์หลัก (v3.1.0)](#ฟีเจอร์หลัก-v310)
- [ระบบเสียงและนโยบายลิขสิทธิ์สื่อ](#ระบบเสียงและนโยบายลิขสิทธิ์สื่อ)
- [ระบบจัดการแพ็กเกจและการอัปเดต](#ระบบจัดการแพ็กเกจและการอัปเดต)
- [สถาปัตยกรรมและโครงสร้างโปรเจกต์](#สถาปัตยกรรมและโครงสร้างโปรเจกต์)
- [เทคโนโลยีและไลบรารีที่ใช้](#เทคโนโลยีและไลบรารีที่ใช้)
- [การติดตั้งและรันโปรเจกต์](#การติดตั้งและรันโปรเจกต์)
- [การทดสอบ (Unit & Robolectric Tests)](#การทดสอบ-unit--robolectric-tests)
- [License & สัญญาอนุญาต](#license--สัญญาอนุญาต)

---

## ภาพรวมโปรเจกต์

**VOCABLOOM** เป็นแอปเกมเรียนรู้คำศัพท์ภาษาอังกฤษแบบเล่นคนเดียว (Single-player, No-account required) ที่ออกแบบด้วยแนวคิด **Claymorphism / Soft 3D Game UI** รองรับ **Dual Theme** (Light Clay Theme และ Dark Clay Theme) พร้อมรองรับสองภาษา (**ไทย / อังกฤษ**) อย่างสมบูรณ์

ข้อมูลความคืบหน้าการเรียนทั้งหมด (SRS, XP, เลเวล, เหรียญ, คลังของตกแต่ง, ภารกิจ และสถิติ) ถูกจัดเก็บไว้ในเครื่องของผู้ใช้แบบ 100% ผ่าน Room Database และ DataStore Preferences ทำให้ใช้งานแบบออฟไลน์ได้อย่างเต็มประสิทธิภาพ

---

## ฟีเจอร์หลัก (v3.1.0)

### 1. ระบบเรียนรู้คำศัพท์และฝึกฝน
- **Course Track Selection & Isolated Saves:** เลือกคอร์สคำศัพท์เฉพาะทางตั้งแต่หน้าแรกและสลับคอร์สได้ตลอดเวลา พร้อมแยกความก้าวหน้าและเซฟของแต่ละคอร์สอย่างอิสระ
- **Sound Academy (IPA & Articulation Lab):** เรียนรู้สัทอักษร IPA สระ–พยัญชนะ ภาพประกอบตำแหน่งปาก (CC0), Minimal Pair Ear Test, Articulation Drill และ Vowel Formant Explorer
- **Dual-Mode Session Picker:** เลือกเล่น **ชุดเดิม (Practice Previous)** หรือ **ชุดใหม่ (Start New)** ในทุกโหมดการฝึก (Flashcards, Quiz, Pronunciation, SRS Review, Custom Play)
- **Flashcards แยกตาม Part of Speech (POS):** แสดงความหมาย ระดับ CEFR ตัวอย่างประโยค คำอ่าน และตัวเล่นเสียง
- **Spaced Repetition System (FSRS DSR):** คำนวณรอบทบทวนคำศัพท์อัตโนมัติ (Difficulty, Stability, Retrievability) พร้อมป้องกันคำสปอยล์เฉลยในโหมดทดสอบ
- **โหมดการเล่นหลากหลาย:** Flashcard, Quiz (Zero-Spoiler & Same-POS Distractors), Review และ Custom Play (เลือกกรองคำศัพท์ตามชุด/ระดับได้เอง)
- **Offline Pronunciation Practice:** ฝึกออกเสียงภาษาอังกฤษแบบออฟไลน์ด้วย `vosk-android` ร่วมกับ `PhoneticPronunciationScorer` (รองรับการวิเคราะห์จุดอ่อนของผู้เรียนไทย L1) และ Text-to-Speech (`TTS`)
- **คลังคำศัพท์ (`CollectionScreen`):** ค้นหาแบบออฟไลน์ กรองตามระดับ `CEFR A1–C2`, POS, รายการโปรด และคลังคำศัพท์ 15 หมวดหมู่ (`Oxford 3000`, `Oxford 5000`, `CEFR`, `A-Level`, `TGAT`, `IELTS`, `Cambridge EVP`, `GSE`, `TOEFL`, `TOEIC`, `SAT/GRE/GMAT`, `AWL`, `NGSL`, `Sight Words`, `CU-TEP`, `TU-GET`)

### 2. ระบบเกม ความก้าวหน้า และเศรษฐกิจ (Economy & Progression)
- **ระบบเลเวลและยศ:** เลเวล `1–100` แบ่งเป็น **7 Ranks** (เริ่มต้นจาก *Sprout Learner* จนถึง *Grand Bloom Master*)
- **Reward Validation & Anti-Abuse (`RewardValidationService`):**
  - ตรวจสอบ Idempotency ป้องกันการรับรางวัลซ้ำ
  - Cooldown 5 นาที และ Diminishing Returns เพื่อสมดุลของเกม
  - จำกัดเหรียญสูงสุดต่อวัน **250 เหรียญ/วัน** อ้างอิงโซนเวลา `Asia/Bangkok`
  - บันทึกประวัติธุรกรรมแบบ Append-only Reward Ledger (`MissionsAndLedgerScreen`)
- **Daily Rewards & Missions:** รางวัลเช็กอินต่อเนื่อง 7 วัน, ภารกิจรายวัน/รายสัปดาห์ และระบบ Achievements
- **ร้านค้าของตกแต่ง (`CosmeticShopScreen`):** รายการไอเทมตกแต่ง **1,200+ รายการ** (`cosmetic_catalog_1200.json`) ปลดล็อกตามเลเวลและเหรียญในเกม
- **ตู้เสื้อผ้ามาสคอต (`InventoryAndMascotScreen`):** สวมใส่/ถอดของตกแต่ง พร้อมแสดงอนิเมชันมาสคอต **13 ท่าทาง**

### 3. โปรไฟล์และการตั้งค่า
- **Player Profile (`ProfileScreen`):** สรุปข้อมูลผู้เล่น เลเวล ยศ เหรียญ สถิติการเรียน และทางลัดเข้าสู่ Shop, Wardrobe, Levels, Missions Ledger, Audio Mixer, Asset Manager และ Audio Credits
- **Local Backup & Restore:** ส่งออกและนำเข้าข้อมูลผู้เล่นเป็นไฟล์ JSON ได้อย่างปลอดภัย
- **Bilingual UI (TH / EN):** เปลี่ยนภาษาไทย–อังกฤษได้ทันทีในแอป

---

## ระบบเสียงและนโยบายลิขสิทธิ์สื่อ

- **Centralized `GameAudioManager`:**
  - จัดการแชนเนลเสียงแยกอิสระ: **BGM** (เปลี่ยนอัตโนมัติตามหน้าจอ), **UI SFX**, **Gameplay SFX**, **Mascot Audio** และ **Ambient Soundscape**
  - รองรับ **AudioFocus** รวมถึง **Ducking / Pausing** เสียงเพลงอัตโนมัติเมื่อใช้งาน TTS หรือไมโครโฟน STT
  - หน้าควบคุม **Audio Mixer** ปรับระดับเสียงและ Mute รายแชนเนลได้
- **Permissive-Only Audio Licensing (`AudioLicensePolicyValidator`):**
  - ตรวจสอบ metadata (`license_manifest.json`) และ SHA-256 hash ก่อนโหลดไฟล์เสียง
  - **อนุญาตเฉพาะ:** `CC0 1.0`, `CC BY 4.0`, `MIT`, `Apache-2.0` (และ `CC BY-SA 4.0` เมื่อตรวจสอบความเข้ากันได้แล้ว)
  - **ปฏิเสธทันที:** `CC BY-NC`, `CC BY-ND`, `CC BY-NC-SA`, `CC BY-NC-ND`, `UNLICENSED`, `PROPRIETARY`
  - มีหน้า **Audio Credits** แสดงแหล่งที่มา ชื่อผู้สร้าง และสัญญาอนุญาตของไฟล์เสียงทุกไฟล์ภายในแอป

---

## ระบบจัดการแพ็กเกจและการอัปเดต

`SourceGamePackageManager` และ `UpdatesScreen` รองรับการอัปเดตทั้ง **ชุดคำศัพท์ (Vocabulary Datasets)** และ **แพ็กเกจคอนเทนต์เกม (Source Game Packages)** ในระบบเดียวกัน:
- **โมดูลที่รองรับ:**
  - `source_game_core` — ชุดหลักและไฟล์เสียง CC0 พื้นฐาน (Core Module, ป้องกันการลบ)
  - `source_game_cosmetics` — ชุดคอสเมติกและแอนิเมชัน (Optional)
  - `source_game_audio` — ชุดซาวด์แพ็กเพิ่มเติม (Optional)
  - `source_game_scenes` — ชุดฉากการเรียนรู้และพื้นหลัง Parallax (Optional)
- **ความน่าเชื่อถือของการดาวน์โหลด:**
  - ตรวจสอบอัปเดตอัตโนมัติ **1 ครั้งต่อการเปิดแอป** เมื่อเชื่อมต่ออินเทอร์เน็ต
  - รองรับ HTTP Range **Pause / Resume / Cancel / Retry**
  - ตรวจสอบ **SHA-256 Checksum**, ขนาดไฟล์, ช่วงเวอร์ชันแอปที่รองรับ และใบอนุญาตก่อนติดตั้ง
  - ใช้ **Atomic Directory Swap** ป้องกันไฟล์เสียหายระหว่างอัปเดต พร้อมระบบ **Rollback** กลับเวอร์ชันก่อนหน้า
  - มีหน้า **Asset Manager** และ **Update History** สำหรับตรวจสอบสถานะโมดูลและลบ Optional Modules เพื่อประหยัดพื้นที่

---

## สถาปัตยกรรมและโครงสร้างโปรเจกต์

แอปพัฒนาตามแนวทาง **Clean Architecture + MVVM** ร่วมกับ `StateFlow` และ Constructor Injection ผ่าน `AppContainer`:

```text
.
├── app/
│   ├── build.gradle.kts                     # การตั้งค่า Build, Dependencies, Signing & Test options
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── assets/
│       │   │   ├── starter_dataset.json     # ชุดคำศัพท์เริ่มต้นสำหรับโหมดออฟไลน์
│       │   │   ├── i18n/                    # ไฟล์ข้อความภาษาไทย/อังกฤษ
│       │   │   └── source_game/             # Manifest, License manifest, Audio (CC0), Cosmetics
│       │   └── java/com/example/
│       │       ├── data/
│       │       │   ├── audio/               # GameAudioManager, AudioLicensePolicyValidator
│       │       │   ├── local/               # Room Database, Entities, DAOs, DataStore
│       │       │   ├── remote/              # Retrofit/OkHttp clients สำหรับซิงก์ชุดคำศัพท์
│       │       │   ├── repository/          # Repository implementations & SourceGamePackageManager
│       │       │   ├── speech/              # Vosk STT, TTS & PhoneticPronunciationScorer
│       │       │   └── worker/              # WorkManager background tasks
│       │       ├── di/                      # AppContainer (Dependency Injection)
│       │       ├── domain/
│       │       │   ├── logic/               # GamificationEngine, SrsScheduler, DatasetValidator, RewardConfig
│       │       │   ├── model/               # Audio, SourceGame, Economy, Dataset, Study models
│       │       │   └── repository/          # Repository interfaces
│       │       └── ui/
│       │           ├── components/          # Claymorphism UI components
│       │           ├── i18n/                # Localization manager
│       │           ├── navigation/          # Type-safe Navigation Compose (AppNavHost)
│       │           ├── screens/             # หน้าจอทั้งหมด (Home, Collection, Study, Shop, Profile ฯลฯ)
│       │           ├── theme/               # Light Clay & Dark Clay Theme, Typography, Shapes
│       │           └── viewmodel/           # ViewModels & StateFlows
│       └── test/java/com/example/           # Unit & Robolectric test suites (9 ไฟล์)
├── docs/
│   └── BUILD_AND_PIPELINE.md                # คู่มือ Content Pipeline & Database Migration
├── scripts/
│   ├── generate_vocabloom_assets.py         # สคริปต์สร้าง assets
│   └── content_pipeline/                    # เครื่องมือสร้าง ตรวจสอบ และบรรจุชุดคำศัพท์
├── supabase/
│   └── migrations/                          # SQL schema & RLS policies สำหรับชุดคำศัพท์ (Optional)
├── .env.example                             # ตัวอย่างตัวแปรสภาพแวดล้อมสำหรับ content sync (Optional)
├── LICENSE                                  # สัญญาอนุญาต Non-Commercial Copyleft (GPLv3-Derived)
└── README.md
```

---

## เทคโนโลยีและไลบรารีที่ใช้

| หมวดหมู่ | เทคโนโลยี / ไลบรารี |
| :--- | :--- |
| **Language** | Kotlin `2.4.21`, Kotlin Coroutines & Flow |
| **UI Framework** | Jetpack Compose (BOM `2024.09.00`), Material 3, Navigation Compose `2.8.9` |
| **Local Storage** | Room `2.7.0` (KSP `2.3.5`), DataStore Preferences `1.1.7` |
| **Networking** | Retrofit `2.12.0`, OkHttp `4.10.0`, Moshi `1.15.2` |
| **Media & Speech** | Coil `2.7.0`, Vosk Android `0.3.75` + JNA `5.18.1`, Android TTS |
| **Background Work** | WorkManager `2.10.0` |
| **Testing** | JUnit 4, Robolectric `4.16.1`, Compose UI Test, Coroutines Test |
| **Android SDK** | `minSdk = 24`, `compileSdk = 36`, `targetSdk = 36` |

---

## การติดตั้งและรันโปรเจกต์

### ข้อกำหนดเบื้องต้น
- **JDK 11** ขึ้นไป
- **Android SDK (API Level 36)**
- **Gradle** หรือ Android Studio เวอร์ชันที่รองรับ AGP `9.1.1`

### ขั้นตอนการ Build
1. **โคลนโปรเจกต์**
   ```bash
   git clone <repository-url>
   cd <project-directory>
   ```

2. **(ไม่บังคับ) ตั้งค่าการซิงก์ชุดคำศัพท์ระยะไกล**
   แอปสามารถทำงานแบบ **Offline 100%** ได้ทันทีโดยไม่ต้องตั้งค่าเพิ่มเติม แต่หากต้องการเชื่อมต่อระบบอัปเดตชุดคำศัพท์จากเซิร์ฟเวอร์ ให้คัดลอก `.env.example` เป็น `.env` (หรือระบุใน AI Studio Secrets panel):
   ```dotenv
   SUPABASE_URL=https://your-project.supabase.co
   SUPABASE_ANON_KEY=your-public-anon-key
   ```
   > **คำเตือนด้านความปลอดภัย:** ห้ามใส่ `service_role` key หรือรหัสผ่านฐานข้อมูลใน `.env` หรือซอร์สโค้ดของแอป Android เด็ดขาด

3. **Build & Run ด้วยสคริปต์อัตโนมัติ (แนะนำ)**
   โปรเจกต์มีสคริปต์ตรวจสอบสภาพแวดล้อม (Java, Android SDK, Keystore, `.env`) และสั่ง Build ให้อัตโนมัติทั้งบน Linux/macOS และ Windows:
   ```bash
   # Linux / macOS / WSL (Debug APK)
   ./build_app.sh

   # รันชุดทดสอบทั้งหมด + Build Debug APK
   ./build_app.sh verify

   # Windows Command Prompt
   build_app.bat
   build_app.bat verify
   ```
   หรือสั่งผ่าน Gradle โดยตรง:
   ```bash
   gradle assembleDebug
   ```
   *(สำหรับข้อมูลการเตรียมฐานข้อมูลและ Content Pipeline CLI โปรดดูรายละเอียดใน `docs/BUILD_AND_PIPELINE.md`)*

---

## การทดสอบ (Unit & Robolectric Tests)

โปรเจกต์ประกอบด้วยชุดทดสอบทั้ง Logic Unit Tests และ Robolectric UI Tests ครอบคลุม 9 ไฟล์ ได้แก่:
- `ExampleUnitTest` และ `ExampleRobolectricTest`
- `ClayThemeAndLayoutTest` — ทดสอบ Dual Theme และ Layout
- `DatabaseAndBackupRobolectricTest` — ทดสอบ Room Database และ Backup/Restore JSON
- `LocalizationTest` — ทดสอบความครบถ้วนของคีย์ภาษาไทย/อังกฤษ
- `PhoneticPronunciationScorerTest` — ทดสอบระบบให้คะแนนการออกเสียง
- `SrsAndGamificationTest` — ทดสอบอัลกอริทึม SRS, XP และ Streak
- `VocabularyAndCustomPlayTest` — ทดสอบคลังคำศัพท์ การกรอง และ Custom Play
- `V220AudioSourceAndEconomyTest` — ทดสอบนโยบายลิขสิทธิ์เสียง, Audio Mixer/Ducking, Package Manager/Rollback, เศรษฐกิจ/Shop/Daily Cap และ Navigation

รันชุดทดสอบทั้งหมดด้วยคำสั่ง:
```bash
gradle :app:testDebugUnitTest
```

---

## License & สัญญาอนุญาต

โปรเจกต์นี้เผยแพร่ภายใต้สัญญาอนุญาต **VOCABLOOM Non-Commercial Copyleft License v1.0** (อ้างอิงโครงสร้าง Copyleft และการเปิดเผยซอร์สโค้ดจาก **GNU General Public License v3.0**) โดยมี **ข้อกำหนดห้ามใช้เชิงพาณิชย์อย่างเคร่งครัดและไม่สามารถแยกส่วนข้อจำกัดออกได้ (Non-Severable Non-Commercial Restriction)**

### เหตุผลทางกฎหมายที่แยกสัญญาอนุญาตจาก GPLv3 ต้นฉบับ
> สัญญาอนุญาต **GNU GPLv3 มาตรฐาน** อนุญาตให้ผู้รับนำไปใช้และจำหน่ายในเชิงพาณิชย์ได้ และมาตรา 7 ของ GPLv3 ระบุให้ผู้รับสามารถตัดข้อจำกัดเพิ่มเติม ("further restrictions") ออกได้ ดังนั้นเพื่อป้องกันช่องโหว่ทางกฎหมายและบังคับใช้เงื่อนไข **ห้ามใช้เชิงพาณิชย์** ได้อย่างสมบูรณ์ ไฟล์ [`LICENSE`](./LICENSE) จึงกำหนดใช้รูปแบบ Non-Commercial Copyleft ที่ยึดหลักการเปิดเผยซอร์สโค้ดแบบ Copyleft ตามแนวทาง GNU GPLv3 พร้อมเงื่อนไขห้ามใช้เชิงพาณิชย์เป็นเงื่อนไขหลักของสัญญา

### สรุปสิทธิ์และข้อจำกัด

| กิจกรรม | สถานะ | รายละเอียด |
| :--- | :---: | :--- |
| ใช้งานส่วนตัวเพื่อการเรียนรู้ | ✅ อนุญาต | ใช้งาน แก้ไข และคอมไพล์บนเครื่องส่วนตัวได้โดยไม่เสียค่าใช้จ่าย |
| การศึกษาและวิจัยที่ไม่แสวงหากำไร | ✅ อนุญาต | ใช้ในสถานศึกษาหรือโครงการวิจัยที่ไม่มีการเก็บค่าเข้าถึงหรือหารายได้ |
| ดัดแปลงและเผยแพร่ต่อแบบไม่แสวงหากำไร | ✅ อนุญาต | ต้องเปิดเผย **Corresponding Source** ภายใต้สัญญาอนุญาตเดียวกัน พร้อมระบุการแก้ไขและคงข้อความลิขสิทธิ์เดิม |
| จำหน่ายแอป / เก็บค่าสมาชิก / IAP / โฆษณา | ❌ **ไม่อนุญาต** | ห้ามเผยแพร่บน App Store แบบเสียเงิน ห้ามติดโฆษณา ห้ามขายไอเทมหรือเก็บค่าสมัครสมาชิก |
| ให้บริการเชิงพาณิชย์ / SaaS / Bundling | ❌ **ไม่อนุญาต** | ห้ามนำไปรวมกับคอร์สเรียนเชิงพาณิชย์ ผลิตภัณฑ์ขาย หรือใช้ภายในองค์กรธุรกิจเพื่อผลประโยชน์ทางการค้า |

หากต้องการนำซอร์สโค้ดหรือแอปพลิเคชันนี้ไปใช้ในเชิงพาณิชย์ ต้องได้รับอนุญาตเป็นลายลักษณ์อักษรจากเจ้าของลิขสิทธิ์ล่วงหน้า

### สัญญาอนุญาตขององค์ประกอบภายนอก (Third-Party & Assets)
- **ไลบรารี Open-Source (`gradle/libs.versions.toml`):** อยู่ภายใต้สัญญาอนุญาตต้นทางของแต่ละไลบรารี (เช่น Apache-2.0, MIT)
- **ไฟล์เสียงในเกม (`app/src/main/assets/source_game/`):**
  - เพลงพื้นหลัง (BGM): ใช้ผลงานเพลงภายใต้สัญญาอนุญาต **Creative Commons: By Attribution 4.0 (CC BY 4.0)** โดย Kevin MacLeod (`incompetech.com`) ได้แก่ *Wholesome*, *Study And Relax*, *Bossa Antigua* และ *Carefree*
  - เอฟเฟกต์เสียงและบรรยากาศ (SFX & Ambient): ใช้ไฟล์เสียงลิขสิทธิ์เสรี `CC0 1.0 Universal` ตามที่บันทึกไว้ใน `license_manifest.json` และแสดงเครดิตครบถ้วนในหน้า Audio Credits ภายในแอป
- **ชุดข้อมูลคำศัพท์โอเพนซอร์ส (`scripts/content_pipeline/`):** คงสัญญาอนุญาตและเครดิตตามแหล่งข้อมูลต้นทาง (เช่น CEFR-J, NGSL, TSL, AWL, Dolch/Fry)

โปรดอ่านรายละเอียดฉบับเต็มในไฟล์ [`LICENSE`](./LICENSE)

---

**Developed by IndyShares**
