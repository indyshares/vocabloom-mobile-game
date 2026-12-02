# RESOLVE — ปฏิรูประบบอัปเดตชุดคำศัพท์และแพ็กเกจเสริม

วันที่ตรวจสอบ: 2026-12-02  
ขอบเขต: Android client (`VOCABLOOM`), Supabase (PostgREST + Storage), GitHub Actions release pipeline

---

## 1. บทสรุปผู้บริหาร

อาการที่ผู้ใช้เห็นมีสาเหตุหลัก 3 ชั้นซ้อนกัน ไม่ใช่ปัญหาเดียว:

1. **APK ที่ปล่อยจาก GitHub Release ไม่มีค่า Supabase เลย** — CI build โดยไม่มีไฟล์ `.env` ทำให้ `BuildConfig.SUPABASE_URL` เป็น `https://your-project.supabase.co` และ `SUPABASE_ANON_KEY` เป็น `your-public-anon-key` ดังนั้น `SupabaseContentService.isConfigured()` คืน `false` ทุกครั้ง → แอปไม่เคยเช็กอัปเดตจริง และไม่เคยแสดงปุ่มอัปเดต
2. **ฝั่งเซิร์ฟเวอร์ยังไม่มีระบบแจกแพ็กเกจเสริมเลย** — ไม่มีตาราง/วิว `published_source_game_manifest`, ไม่มี bucket สำหรับ source game ทำให้ client ได้ `package_url` ว่างตลอด แล้วขึ้นข้อความ “ยังไม่มีไฟล์อัปโหลดบนเซิร์ฟเวอร์”
3. **สัญญา path ของไฟล์ dataset ไม่ตรงกัน** — DB เก็บ `datasets/3.0.0/dataset.zip` แต่ client เติม bucket `datasets` อีกชั้นเป็น `datasets/datasets/3.0.0/dataset.zip` ซึ่ง Storage ตอบ HTTP 400 ทั้งที่ไฟล์จริงอยู่ที่ key `3.0.0/dataset.zip`

นอกจากนี้ยังมีปัญหาความปลอดภัยแฝง: Secrets Gradle Plugin ปัจจุบันดึง **ทุกตัวแปร** จาก `.env` เข้า `BuildConfig` รวมถึง `SUPABASE_SERVICE_ROLE_KEY`, `DATABASE_URL`, `DIRECT_URL` ถ้าเราแก้ CI แบบง่ายด้วยการ copy `.env` ทั้งไฟล์เข้า build จะทำให้ service-role key หลุดไปใน APK ทันที

เป้าหมายใหม่ที่ตรงกับความต้องการ:

> “เวอร์ชันเป็นเพียงป้ายชื่อที่แสดงให้มนุษย์อ่าน ส่วนการตัดสินใจอัปเดตใช้ตัวระบุรุ่นเนื้อหาจากเซิร์ฟเวอร์ (`release_id` + `content_revision`) และไม่ขึ้นกับเวอร์ชันแอปเลย”

---

## 2. อาการที่รายงาน

- กดอัปเดตแพ็กเกจเสริมแล้วขึ้นว่าเวอร์ชันนั้นไม่มีไฟล์อัปโหลดบนเซิร์ฟเวอร์ตลอดเวลา
- ชุดคำศัพท์ค้างอยู่ที่ `v2.1.0` ไม่ยอมขึ้นปุ่มอัปเดตเป็น `v3.0.0`
- ในฐานข้อมูลเห็น `dataset_releases.version = 3.0.0`, `dataset_items.content_revision = 3` และ `content_version = 3.0.0` ซึ่งใหม่กว่าตัวแอป
- ต้องการให้เลขเวอร์ชันมีผลแค่การแสดงผล ไม่บล็อกการดาวน์โหลด/อัปเดต
- ต้องการให้ระบบดูจากเซิร์ฟเวอร์ว่า “มีรุ่นเนื้อหาใหม่กว่าที่ติดตั้งอยู่หรือไม่” แล้วแสดงปุ่มอัปเดต

---

## 3. หลักฐานจากการตรวจระบบจริง

### 3.1 APK ที่ปล่อยอยู่ (`v3.0.0`)

ตรวจ dex ภายใน `VOCABLOOM-3.0.0.apk` ที่ดาวน์โหลดจาก GitHub Release:

```text
พบ string: https://your-project.supabase.co
พบ string: your-project.supabase.co
ไม่พบ: silyfrcjvgighxflfqqf.supabase.co
```

แปลว่า APK ที่ผู้ใช้ติดตั้ง **ไม่ได้ชี้ไปที่ Supabase project จริง** และ `isConfigured()` จะเป็น `false`:

```kotlin
// SupabaseContentService.kt:30-35
fun isConfigured(): Boolean {
    return baseUrl.startsWith("https://") &&
        !baseUrl.contains("your-project.supabase.co") &&
        anonKey.isNotBlank() &&
        anonKey != "your-public-anon-key"
}
```

เมื่อ `isConfigured()` เป็น `false`:

```kotlin
// RepositoryImpls.kt:1222-1227
if (!remoteService.isConfigured()) {
    _hasUpdateAvailable.value = false
    val state = UpdateCheckState.UpToDate(installedVer, activeCount)
    _updateState.value = state
    return state
}
```

ผลคือ UI แสดง “เป็นเวอร์ชันล่าสุดแล้ว” และไม่แสดงปุ่มอัปเดต แม้เซิร์ฟเวอร์จะมี `3.0.0` ก็ตาม

**สาเหตุ:** `.env` ถูก gitignore และ workflow ไม่ได้สร้าง `.env` ก่อน build:

```text
# .gitignore
.env

# .github/workflows/release-apk.yml
# ไม่มี step เขียน .env และไม่มี env SUPABASE_URL / SUPABASE_ANON_KEY
```

Secrets Gradle Plugin จึง fallback ไปใช้ `.env.example` ซึ่งมีค่า placeholder

### 3.2 ข้อมูลจริงบน Supabase (อ่านด้วย service role, ไม่เปิดเผย key)

| รายการ | ค่าที่พบ |
|---|---|
| `dataset_releases` | 1 แถว: `version = 3.0.0`, `status = published`, `published_at = 2026-11-26` |
| `package_path` | `datasets/3.0.0/dataset.zip` |
| `package_size_bytes` | `11,702,394` |
| `checksum_sha256` | `a87a79cf…78d5` |
| `min_app_version` | `2.3.0` |
| `dataset_items` | 19,734 แถว, `content_revision = 3` |
| `published_word_entries` | 19,734 แถว |
| `meanings` | 48,677 แถว |
| `examples` | 19,734 แถว |
| `published_dataset_manifest` | คืน `3.0.0` ถูกต้อง |
| Storage bucket `datasets` | public, มี object key `3.0.0/dataset.zip` ขนาด 11,702,394 bytes |
| `published_source_game_manifest` | **HTTP 404 — ไม่มีอยู่จริง** |
| ตาราง/วิวที่ PostgREST เปิด | มีเฉพาะ vocabulary: `dataset_releases`, `dataset_items`, `published_*`, `wordbooks` ฯลฯ |
| Storage buckets | มีเฉพาะ `datasets`; ไม่มี bucket สำหรับ source game |

### 3.3 Path ไม่ตรงกัน

Client สร้าง URL แบบนี้:

```kotlin
// SupabaseContentService.kt:163-164
val cleanPath = packagePath.trimStart('/')
val url = "$baseUrl/storage/v1/object/public/datasets/$cleanPath"
```

เมื่อ `packagePath = "datasets/3.0.0/dataset.zip"` จะได้:

```text
https://<project>.supabase.co/storage/v1/object/public/datasets/datasets/3.0.0/dataset.zip
```

ผลทดสอบจริง:

| URL | ผล |
|---|---|
| `/object/public/datasets/3.0.0/dataset.zip` | HTTP 200 |
| `/object/public/datasets/datasets/3.0.0/dataset.zip` | HTTP 400 |

### 3.4 แพ็กเกจเสริมไม่มีข้อมูลบนเซิร์ฟเวอร์

Client เรียก:

```kotlin
// SupabaseContentService.kt:120
val endpoint = "$baseUrl/rest/v1/published_source_game_manifest?select=*&order=module_id.asc"
```

แต่ PostgREST ตอบ 404 เพราะไม่มีตาราง/วิวนี้ จากนั้น `refreshRemoteCatalog()` จะ fallback ไปใช้ manifest ในเครื่อง:

```kotlin
// SourceGamePackageManager.kt:246-255
val remote = remoteRes.getOrNull().orEmpty()
if (remote.isEmpty()) {
    _catalogManifests.value = local
}
```

manifest ในเครื่องไม่มี `package_url` (เพราะเป็น asset bundled) ทำให้:

```kotlin
// SourceGamePackageManager.kt:94-95
val hasRemoteUpdate = manifest.packageUrl.isNotBlank() && isNewer
```

เป็น `false` → ไม่มีปุ่มอัปเดต และเมื่อกดดาวน์โหลดจะเจอ:

```kotlin
// SourceGamePackageManager.kt:320-324
if (manifest.packageUrl.isBlank()) {
    val msg = "แพ็กเกจเพิ่มเติมเวอร์ชัน ${manifest.version} ยังไม่มีไฟล์อัปโหลดบนเซิร์ฟเวอร์ ..."
    ...
}
```

### 3.5 ความเสี่ยงความปลอดภัย: `.env` ทั้งไฟล์ถูกฝังใน BuildConfig

ตรวจ `BuildConfig.java` ของ debug build ที่สร้างจาก `.env` ในเครื่อง พบ:

```text
public static final String SUPABASE_SERVICE_ROLE_KEY = "...";
public static final String DATABASE_URL = "postgresql://...";
public static final String DIRECT_URL = "postgresql://...";
```

แม้ release APK ปัจจุบันจะไม่มี key เหล่านี้ (เพราะ CI ไม่มี `.env`) แต่ถ้าแก้ CI ด้วยการเขียน `.env` ทั้งไฟล์เมื่อไร service-role key และรหัสฐานข้อมูลจะหลุดไปใน APK ทันที

ต้องแก้ `secrets { ignoreList }` ก่อนทำ CI fix:

```kotlin
secrets {
    propertiesFileName = ".env"
    defaultPropertiesFileName = ".env.example"
    ignoreList.add("SUPABASE_SERVICE_ROLE_KEY")
    ignoreList.add("DATABASE_URL")
    ignoreList.add("DIRECT_URL")
    ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}
```

---

## 4. Root Cause Matrix

| ระดับ | ปัญหา | ผลกระทบ | หลักฐาน |
|---|---|---|---|
| **P0** | CI ไม่ได้ inject `SUPABASE_URL` / `SUPABASE_ANON_KEY` | แอปไม่เช็กอัปเดตเลยทั้ง vocabulary และ modules | dex ของ APK มี `your-project.supabase.co` |
| **P0** | ไม่มี `published_source_game_manifest` และไม่มี source-game bucket | แพ็กเสริมโหลดไม่ได้ทุกโมดูล | PostgREST 404, bucket list มีแค่ `datasets` |
| **P0 (security)** | Secrets plugin ฝัง service-role key + DB URL ลง BuildConfig | ถ้า inject `.env` ทั้งไฟล์ จะหลุด credential ใน APK | `BuildConfig.java` local |
| **P1** | `package_path` มี prefix bucket ซ้ำกับ URL builder | ดาวน์โหลด zip ตรง ๆ ไม่ได้ (fallback live tables ทำงานแทน) | Storage 200 vs 400 |
| **P1** | `min_app_version` ยังถูกใช้เป็นเงื่อนไขในโค้ดเก่า/ข้อมูล | แอปเก่าอาจถูกบล็อกทั้งที่ควรอัปเดตได้ | DB `min_app_version = 2.3.0`; โค้ดเดิม `DatasetValidator.isAppCompatible` |
| **P1** | เมื่อ manifest fetch ล้มเหลว โค้ดสร้าง manifest ปลอมที่ version = installed | ซ่อนอัปเดตและรายงาน “ล่าสุดแล้ว” แทน error | `RepositoryImpls.kt:1245-1255` |
| **P1** | `hasRemoteUpdate` ผูกกับ `packageUrl.isNotBlank()` | ถ้าเซิร์ฟเวอร์มี version ใหม่แต่ URL ยังไม่พร้อม ปุ่มอัปเดตหายเงียบ | `SourceGamePackageManager.kt:94-95` |
| **P2** | Live table sync ดึงข้อมูลทีละ 1,000 rows หลายรอบ | ช้า/เสี่ยง timeout เมื่อข้อมูลโต | `fetchAllPages()` + ตาราง 19k/48k rows |
| **P2** | `dataset_items` เปิด RLS แต่ไม่มี public policy | client อ่าน directly ไม่ได้ (ตอนนี้ไม่ได้ใช้) | anon query ได้ 0 แถว, service role ได้ 19,734 |
| **P2** | seed script hardcode `2.0.0` และ path ผิดรูปแบบ | รันซ้ำแล้วสร้างข้อมูลไม่ตรงกับที่ deploy จริง | `seed_and_migrate_supabase.py:581, 723-750` |

---

## 5. เป้าหมายสถาปัตยกรรมใหม่

### 5.1 หลักการ

1. **Server-authoritative** — เซิร์ฟเวอร์เป็นผู้ตัดสินว่ามีรุ่นเนื้อหาใหม่หรือไม่
2. **Version is a label** — `version` ใช้แสดงผลเท่านั้น ห้ามใช้ตัดสิน compatibility หรือการอัปเดต
3. **Monotonic revision** — ใช้ `content_revision` (integer/timestamp) ที่เพิ่มขึ้นเสมอเป็นตัวเปรียบเทียบ
4. **No app-version gate** — ห้ามบล็อกดาวน์โหลดเพราะเวอร์ชันแอป
5. **Fail loud, not silent** — เชื่อมต่อไม่ได้ต้องแสดง error + ปุ่มลองใหม่ ไม่ใช่ “ล่าสุดแล้ว”
6. **One path contract** — DB เก็บ path แบบ bucket-relative เท่านั้น; client เป็นผู้สร้าง public URL
7. **Least privilege** — APK มีแค่ `SUPABASE_URL` + `SUPABASE_ANON_KEY`

### 5.2 โมเดลข้อมูลเป้าหมาย

```
dataset_releases
  id (uuid)
  version (text)              -- display only
  content_revision (bigint)   -- ตัวตัดสินการอัปเดต
  status (draft|published|withdrawn)
  published_at
  package_path                -- bucket-relative: "3.0.0/dataset.zip"
  checksum_sha256
  package_size_bytes
  schema_version
  min_app_version             -- เก็บไว้เพื่อ backward compat แต่ไม่ใช้ตัดสิน
  entry_count

dataset_items
  dataset_release_id
  word_entry_id
  content_revision            -- revision ของ item นี้

source_game_releases
  id
  module_id
  version (display only)
  release_seq (bigint)        -- ตัวตัดสินการอัปเดต
  package_path                -- bucket-relative: "source_game_core/3.0.0.zip"
  checksum_sha256
  package_size_bytes
  schema_version
  status
  published_at
  release_notes
  new_audio_count / updated_audio_count / new_animation_count / updated_animation_count
```

### 5.3 สูตรตัดสินการอัปเดต

Vocabulary:

```text
update_available =
    remote.status == 'published'
    AND (
        installed.release_id IS NULL
        OR remote.id != installed.release_id
        OR remote.content_revision > installed.content_revision
    )
```

Source game (ต่อโมดูล):

```text
update_available =
    remote.status == 'published'
    AND (
        installed IS NULL
        OR remote.release_seq > installed.release_seq
    )
```

ไม่มีการเรียก `isNewerVersion(version)` เพื่อตัดสินใจอีกต่อไป — ใช้เฉพาะแสดงข้อความ `v2.1.0 → v3.0.0`

---

## 6. การแก้ฝั่งเซิร์ฟเวอร์

### 6.1 Hotfix ข้อมูลที่มีอยู่ตอนนี้

รันบน Supabase SQL Editor:

```sql
-- 1) แก้ path ให้เป็น bucket-relative
UPDATE dataset_releases
SET package_path = '3.0.0/dataset.zip'
WHERE version = '3.0.0'
  AND package_path = 'datasets/3.0.0/dataset.zip';

-- 2) ปิดการบล็อกด้วยเวอร์ชันแอป (ข้อมูลเก่า)
UPDATE dataset_releases
SET min_app_version = '1.0.0'
WHERE status = 'published';

-- 3) ตรวจว่า object มีจริงและขนาดตรง
-- ใช้ Storage API หรือ Dashboard ตรวจ key: datasets/3.0.0/dataset.zip
```

หลังแก้ ต้องตรวจว่า `checksum_sha256` ตรงกับไฟล์จริง:

```bash
sha256sum dataset.zip
# ต้องได้ a87a79cffa87f16312133f1f005bd89fe48fa2e38a0d5822294f272d33c878d5
```

### 6.2 เพิ่ม `content_revision` ให้ release

```sql
ALTER TABLE dataset_releases
    ADD COLUMN IF NOT EXISTS content_revision BIGINT NOT NULL DEFAULT 0;

-- ตั้งค่าเริ่มต้นจาก published_at (epoch ms) เพื่อให้ monotonic
UPDATE dataset_releases
SET content_revision = (EXTRACT(EPOCH FROM published_at) * 1000)::BIGINT
WHERE content_revision = 0 AND published_at IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_dataset_releases_revision
    ON dataset_releases (status, content_revision DESC);

-- อัปเดตวิวให้ client เห็นข้อมูลที่ต้องใช้
CREATE OR REPLACE VIEW published_dataset_manifest AS
SELECT
    id,
    version,
    content_revision,
    schema_version,
    published_at,
    release_notes,
    package_path,
    package_size_bytes,
    checksum_sha256,
    min_app_version,
    entry_count
FROM dataset_releases
WHERE status = 'published'
ORDER BY content_revision DESC, published_at DESC NULLS LAST;
```

> หมายเหตุ: `entry_count` ยังไม่มีในตารางเดิม ให้เพิ่มเป็น column หรือคำนวณจาก `dataset_items` ผ่านวิวแยก แล้วค่อย expose

### 6.3 สร้างระบบแจกแพ็กเกจเสริม

สร้าง migration ใหม่ `supabase/migrations/003_source_game_releases.sql`:

```sql
CREATE TABLE IF NOT EXISTS source_game_releases (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    module_id TEXT NOT NULL,
    version TEXT NOT NULL,
    release_seq BIGINT NOT NULL,
    package_path TEXT NOT NULL,
    checksum_sha256 TEXT NOT NULL,
    package_size_bytes BIGINT NOT NULL DEFAULT 0,
    schema_version INTEGER NOT NULL DEFAULT 1,
    status TEXT NOT NULL DEFAULT 'draft'
        CHECK (status IN ('draft', 'published', 'withdrawn')),
    published_at TIMESTAMPTZ,
    release_notes TEXT NOT NULL DEFAULT '',
    new_audio_count INTEGER NOT NULL DEFAULT 0,
    updated_audio_count INTEGER NOT NULL DEFAULT 0,
    new_animation_count INTEGER NOT NULL DEFAULT 0,
    updated_animation_count INTEGER NOT NULL DEFAULT 0,
    is_optional BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE (module_id, version)
);

CREATE INDEX IF NOT EXISTS idx_source_game_releases_latest
    ON source_game_releases (module_id, status, release_seq DESC);

CREATE OR REPLACE VIEW published_source_game_manifest AS
SELECT DISTINCT ON (module_id)
    module_id,
    version,
    release_seq,
    package_path,
    checksum_sha256,
    package_size_bytes,
    schema_version,
    published_at,
    release_notes,
    new_audio_count,
    updated_audio_count,
    new_animation_count,
    updated_animation_count,
    is_optional
FROM source_game_releases
WHERE status = 'published'
ORDER BY module_id, release_seq DESC;

ALTER TABLE source_game_releases ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Public read published source game releases"
    ON source_game_releases
    FOR SELECT
    USING (status = 'published');

GRANT SELECT ON published_source_game_manifest TO anon, authenticated;
```

สร้าง bucket และอัปโหลด:

```text
Bucket: source-game (public read)
Keys:
  source_game_core/3.0.0.zip
  source_game_cosmetics/3.0.0.zip
  source_game_animations/3.0.0.zip
  source_game_effects/3.0.0.zip
  source_game_audio/3.0.0.zip
  sound_academy_core/3.0.0.zip
  ...
```

แต่ละแถวใน `source_game_releases` ต้องมี `package_path` เป็น key ข้างบน (ไม่มีชื่อ bucket)

### 6.4 เพิ่ม policy สำหรับ `dataset_items` (ถ้าจะใช้ incremental)

```sql
CREATE POLICY "Public read items of published releases"
    ON dataset_items
    FOR SELECT
    USING (
        EXISTS (
            SELECT 1 FROM dataset_releases dr
            WHERE dr.id = dataset_items.dataset_release_id
              AND dr.status = 'published'
        )
    );
```

หรือดีกว่า: ไม่ให้ client อ่าน `dataset_items` โดยตรง แต่ทำ RPC/วิว `published_dataset_items` ที่กรองแล้ว

### 6.5 แก้ seed script

`scripts/content_pipeline/seed_and_migrate_supabase.py` ต้อง:

1. รับ `--version` แทน hardcode `2.0.0`
2. เก็บ `package_path = f"{version}/dataset.zip"` (bucket-relative)
3. upload ไปที่ `POST /storage/v1/object/datasets/{version}/dataset.zip` (bucket `datasets`, key `{version}/dataset.zip`)
4. upsert `dataset_releases` พร้อม `content_revision = int(time.time() * 1000)`
5. insert `dataset_items` ให้ครบทุก entry
6. ตรวจ checksum/size หลัง upload ก่อน mark published

---

## 7. การแก้ฝั่งแอป

### 7.1 `SupabaseContentService`

เพิ่มตัวสร้าง URL กลาง:

```kotlin
private fun publicStorageUrl(bucket: String, path: String): String {
    val clean = path
        .trim()
        .removePrefix("$bucket/")
        .trimStart('/')
    return "$baseUrl/storage/v1/object/public/$bucket/$clean"
}
```

และรองรับ absolute URL:

```kotlin
private fun resolvePackageUrl(pathOrUrl: String, bucket: String): String {
    return if (pathOrUrl.startsWith("http://") || pathOrUrl.startsWith("https://")) {
        pathOrUrl
    } else {
        publicStorageUrl(bucket, pathOrUrl)
    }
}
```

แก้ `downloadPackage()` ให้ใช้ `resolvePackageUrl(..., "datasets")` และ `fetchSourceGameManifest()` ให้สร้าง `packageUrl` จาก `package_path` ด้วย bucket `source-game` ถ้า `package_url` ว่าง

เพิ่มการตรวจ response แบบอ่าน error body เพื่อให้ข้อความ error บอกสาเหตุจริง (400/404/403) ไม่ใช่แค่ “ไม่มีไฟล์”

### 7.2 `RepositoryImpls.checkForUpdates()`

ลบ fallback ที่สร้าง manifest ปลอมเมื่อ fetch ล้มเหลว:

```kotlin
// ลบ logic เดิมที่ใช้ installedVer เป็น datasetVersion
val manifest = manifestResult.getOrElse { err ->
    _hasUpdateAvailable.value = false
    _updateState.value = UpdateCheckState.Error(
        message = "ตรวจสอบเซิร์ฟเวอร์ไม่สำเร็จ: ${err.message}",
        isOfflineOrUnconfigured = true
    )
    return _updateState.value
}
```

เปลี่ยนเงื่อนไขอัปเดต:

```kotlin
val installed = datasetDao.getInstalledDatasetOnce()
val hasNewerRelease =
    installed == null ||
    installed.releaseId != manifest.releaseId ||
    manifest.contentRevision > installed.contentRevision

val nextState = if (hasNewerRelease) {
    UpdateCheckState.UpdateAvailable(
        manifest = manifest,
        isCompatible = true,          // ไม่ใช้ app version ตัดสิน
        compatibilityMessage = null,
        remoteEntryCount = effectiveRemoteCount
    )
} else {
    UpdateCheckState.UpToDate(installed.version, activeCount)
}
```

ลบ `DatasetValidator.isAppCompatible()` ออกจากเส้นทางตัดสินใจทั้งหมด (เก็บไว้เป็น info/diagnostic เท่านั้น)

### 7.3 `syncFromLiveTables()`

- เก็บ `release_id` และ `content_revision` ลง `InstalledDatasetEntity`
- ใช้ `manifest.releaseId` / `manifest.contentRevision` เป็นค่าที่ติดตั้ง
- อย่าตั้ง `schemaVersion = 2` แบบ hardcode ให้ใช้ค่าจาก manifest
- ถ้า entry count จากเซิร์ฟเวอร์เป็น 0 ให้ error ไม่ใช่ติดตั้งทับ
- เพิ่ม timeout/retry และ log จำนวน row ต่อหน้า

### 7.4 `SourceGamePackageManager`

เปลี่ยนการแสดง update:

```kotlin
val hasRemoteUpdate = isNewer || (manifest.packageUrl.isNotBlank() && isNewer)
```

จริง ๆ ต้องเป็น:

```kotlin
val hasRemoteUpdate = remoteReleaseSeq > (installed?.releaseSeq ?: -1)
```

และแยกสถานะ “มีรุ่นใหม่แต่ไฟล์ยังไม่พร้อม”:

```kotlin
enum class ModuleDownloadState {
    Idle, Downloading, Paused, Verifying, Installing,
    Failed, PackageNotReady
}
```

ถ้า `packageUrl` ว่าง แต่มีรุ่นใหม่ → แสดง `PackageNotReady` พร้อมปุ่ม “ลองอีกครั้ง” ไม่ซ่อนปุ่ม

แก้ `downloadAndInstallModule()` ให้ resolve URL จาก `packagePath` ก่อนตรวจว่าง และตรวจ HTTP status โดยอ่าน error body

### 7.5 Room migration

เพิ่ม field ใน `InstalledDatasetEntity` และ `InstalledSourcePackageEntity`:

```kotlin
val releaseId: String? = null
val contentRevision: Long = 0
val releaseSeq: Long = 0
```

ต้องมี migration version ใหม่ + `fallbackToDestructiveMigration` ห้ามใช้ใน production โดยไม่ตั้งใจ

---

## 8. การแก้ CI/CD และความปลอดภัย

### 8.1 เพิ่ม secrets

ใน GitHub repo settings → Secrets and variables → Actions:

```text
SUPABASE_URL
SUPABASE_ANON_KEY
```

ห้ามใช้ `SUPABASE_SERVICE_ROLE_KEY` ใน workflow build

### 8.2 เพิ่ม step ก่อน build

ใน `.github/workflows/release-apk.yml` ก่อน `Run unit tests`:

```yaml
      - name: Write public Supabase config
        env:
          SUPABASE_URL: ${{ secrets.SUPABASE_URL }}
          SUPABASE_ANON_KEY: ${{ secrets.SUPABASE_ANON_KEY }}
        run: |
          set -euo pipefail
          [ -n "$SUPABASE_URL" ] || { echo "::error::Missing SUPABASE_URL"; exit 1; }
          [ -n "$SUPABASE_ANON_KEY" ] || { echo "::error::Missing SUPABASE_ANON_KEY"; exit 1; }
          cat > .env <<EOF
          SUPABASE_URL=$SUPABASE_URL
          SUPABASE_ANON_KEY=$SUPABASE_ANON_KEY
          EOF
```

### 8.3 ป้องกัน secret หลุด

แก้ `app/build.gradle.kts`:

```kotlin
secrets {
    propertiesFileName = ".env"
    defaultPropertiesFileName = ".env.example"
    ignoreList.add("SUPABASE_SERVICE_ROLE_KEY")
    ignoreList.add("DATABASE_URL")
    ignoreList.add("DIRECT_URL")
    ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}
```

### 8.4 Build-time guard

เพิ่ม step หลัง build:

```yaml
      - name: Verify Supabase config is embedded
        run: |
          set -euo pipefail
          BC=$(find app/build/generated/source/buildConfig/release -name BuildConfig.java | head -n1)
          grep -q 'silyfrcjvgighxflfqqf.supabase.co' "$BC" \
            || { echo "::error::Supabase URL missing/placeholder in BuildConfig"; exit 1; }
          grep -q 'your-project.supabase.co' "$BC" \
            && { echo "::error::Placeholder Supabase URL embedded"; exit 1; } || true
          ! grep -q 'service_role' "$BC" \
            || { echo "::error::Service role key leaked into BuildConfig"; exit 1; }
```

หรือทำเป็น unit test ที่ assert `SupabaseContentService(...).isConfigured() == true` ใน release variant

### 8.5 ตรวจ APK ก่อนปล่อย

เพิ่มการตรวจ dex strings ใน CI:

```bash
unzip -p app-release.apk classes.dex | strings | grep -q 'your-project.supabase.co' \
  && { echo "::error::Placeholder Supabase URL in APK"; exit 1; } || true
```

---

## 9. Server Runbook (ทำตามลำดับ)

### Phase 0 — Hotfix วันนี้

1. เพิ่ม GitHub secrets `SUPABASE_URL`, `SUPABASE_ANON_KEY`
2. แก้ `secrets { ignoreList }` ก่อน
3. เพิ่ม step เขียน `.env` + guard ใน workflow
4. แก้ `dataset_releases.package_path` เป็น `3.0.0/dataset.zip`
5. ตั้ง `min_app_version = '1.0.0'` สำหรับ release ที่ published
6. ออก APK ใหม่ (versionCode ถัดไป) แล้วทดสอบ:
   - เปิดแอป → Profile → Updates ต้องเห็น `v3.0.0`
   - กดอัปเดต → ต้องได้ 19,734 entries
7. ตรวจ APK ว่าไม่มี `your-project.supabase.co` และไม่มี `service_role`

### Phase 1 — Source game distribution

1. รัน migration `003_source_game_releases.sql`
2. สร้าง bucket `source-game` (public read)
3. อัปโหลด zip ของแต่ละโมดูล
4. insert แถว `source_game_releases` (status published, release_seq = epoch ms)
5. ตรวจ `GET /rest/v1/published_source_game_manifest` ต้องได้ทุกโมดูล
6. ตรวจ `GET /storage/v1/object/public/source-game/<module>/<version>.zip` ต้อง 200

### Phase 2 — Client release

1. เพิ่ม `releaseId` / `contentRevision` / `releaseSeq` ใน entity + migration
2. เปลี่ยน logic update check ตามข้อ 7
3. ลบ app-version gate ออกจากทุกเส้นทาง
4. เพิ่ม unit tests + integration test กับ staging
5. ปล่อย APK

### Phase 3 — Cleanup

1. ลบ `min_app_version` ออกจาก view/response (หรือเก็บเป็น metadata)
2. ลบโค้ด fallback ที่สร้าง manifest ปลอม
3. อัปเดตเอกสาร `README`, `docs/BUILD_AND_PIPELINE.md`
4. ลบ hardcode `2.0.0` ใน seed script

---

## 10. แผนทดสอบและ Acceptance Criteria

### 10.1 Unit tests

- `isNewerVersion("3.0.0", "2.1.0") == true`
- `isNewerVersion("3.0.0", "3.0.0") == false`
- `contentRevision` มากกว่า → update
- `releaseId` ต่างกันแต่ revision เท่ากัน → update
- `package_path` มี prefix bucket / ไม่มี prefix → URL ถูกต้องเหมือนกัน
- absolute URL ถูกใช้ตามเดิม
- `isConfigured()` เป็น false เมื่อ placeholder
- `isConfigured()` เป็น true เมื่อ URL/anon key จริง

### 10.2 Integration tests (staging Supabase)

- `published_dataset_manifest` คืน release ล่าสุด
- `published_source_game_manifest` คืนทุกโมดูล
- Storage object 200 ทุก path
- checksum ตรงกับไฟล์
- `dataset_items` count = `published_word_entries` count
- anon key อ่านได้เฉพาะ published content
- service role ไม่ถูกฝังใน APK

### 10.3 Manual QA

| สถานการณ์ | ผลที่ต้องได้ |
|---|---|
| ติดตั้งใหม่ (bundled 2.1.0) | เห็นปุ่มอัปเดต 3.0.0 |
| กดอัปเดต vocabulary | สำเร็จ, entry count 19,734, version 3.0.0 |
| เปิดแอปซ้ำหลังอัปเดต | ไม่เห็นปุ่มอัปเดต |
| เซิร์ฟเวอร์ออฟไลน์ | เห็น error + ปุ่มลองใหม่ ไม่ใช่ “ล่าสุดแล้ว” |
| เซิร์ฟเวอร์มี 3.0.1 | เห็นปุ่มอัปเดตทันที |
| แพ็กเสริมมีรุ่นใหม่ | เห็นปุ่มอัปเดต |
| แพ็กเสริมยังไม่อัปโหลด | เห็น “ไฟล์ยังไม่พร้อม” + ลองใหม่ |
| ดาวน์โหลดแพ็กเสริมแล้ว kill app | resume ได้ |
| APK release | ไม่มี `your-project`, ไม่มี `service_role` |

### 10.4 Definition of Done

- [ ] APK release มี Supabase URL จริงและ `isConfigured() == true`
- [ ] ไม่มี secret ใด ๆ ใน APK
- [ ] Vocabulary update ทำงานจาก 2.1.0 → 3.0.0
- [ ] Source game ทุกโมดูลมี manifest + package URL + ดาวน์โหลดได้
- [ ] ไม่มีเงื่อนไขเปรียบเทียบเวอร์ชันแอปในการตัดสินอัปเดต
- [ ] Error state แยกจาก UpToDate ชัดเจน
- [ ] Tests ผ่านทั้ง unit + integration + manual

---

## 11. ความเสี่ยงและมาตรการลด

| ความเสี่ยง | มาตรการ |
|---|---|
| Service-role key หลุดใน APK | `ignoreList` + CI guard + ตรวจ dex ก่อนปล่อย |
| RLS เข้มเกินจน client อ่านไม่ได้ | ใช้ view/RPC ที่ grant ให้ anon; test ด้วย anon key จริง |
| Path ซ้ำ/ผิดอีก | ใช้ฟังก์ชันกลาง + unit test + ตรวจ HEAD ก่อน publish |
| Live sync ช้า/timeout | พิจารณา RPC เดียวคืน bundle หรือใช้ zip เป็นหลัก |
| Downgrade โดยไม่ตั้งใจ | เทียบ `content_revision` และเพิ่ม flag `allowDowngrade=false` |
| ผู้ใช้เก่าโหลดไม่ได้ | ตั้ง `min_app_version = 1.0.0` และคง schema เดิมไว้อย่างน้อย 1 รุ่น |

---

## 12. ภาคผนวก — State Matrix

| installed | remote | ผล |
|---|---|---|
| ไม่มี | published 3.0.0 | UpdateAvailable |
| 2.1.0 (rev 100) | 3.0.0 (rev 300) | UpdateAvailable |
| 3.0.0 (rev 300) | 3.0.0 (rev 300) | UpToDate |
| 3.0.0 (rev 300) | 3.0.1 (rev 301) | UpdateAvailable |
| 3.0.0 (rev 300) | 2.9.0 (rev 299) | UpToDate (ไม่ downgrade) |
| ใด ๆ | fetch error | Error + Retry |
| ใด ๆ | isConfigured false | Error “ยังไม่ได้ตั้งค่าเซิร์ฟเวอร์” (ไม่ใช่ UpToDate) |

---

## 12.5 ภาคผนวก B — ผลตรวจซ้ำเพื่อยืนยันสมมติฐาน

ตรวจด้วย anon key (สิทธิ์เดียวกับที่ APK ใช้) และ service role เทียบกัน:

| การทดสอบ | ผล | สรุป |
|---|---|---|
| `GET /rest/v1/published_dataset_manifest?select=*&limit=1` ด้วย service role | 200, คืน `3.0.0` | วิวทำงาน |
| `GET /rest/v1/published_word_entries?select=word_entry_id&limit=1` ด้วย anon key + `Prefer: count=exact` | 206, `Content-Range: 0-0/19734` | anon อ่านได้จริง 19,734 แถว |
| คอลัมน์ของวิว `published_dataset_manifest` | ไม่มี `entry_count` | client ได้ `0` (ใช้ `optInt`) ไม่ crash แต่ตัวเลขแสดงผลจะผิด |
| `isNewerVersion("3.0.0", "2.1.0")` | `true` | ตรรกะเทียบเวอร์ชันถูกอยู่แล้ว |
| `hasAdditionalRows` = 19,734 > 1,322 | `true` | ต่อให้ version เท่ากันก็ยังควรขึ้นปุ่มอัปเดต |

**ข้อสรุปสำคัญ:** ตรรกะฝั่ง client ไม่ได้ผิดสำหรับ vocabulary — ถ้า `isConfigured()` เป็น `true` ปุ่มอัปเดตจะขึ้นทันทีที่ `2.1.0 → 3.0.0` ดังนั้นสาเหตุที่ผู้ใช้ไม่เห็นปุ่มคือ APK ที่ติดตั้งไม่มีค่า Supabase จริง (P0 ข้อ 3.1) ไม่ใช่เพราะการเทียบเวอร์ชัน

ส่วนแพ็กเกจเสริมล้มเหลวได้จากสองทางพร้อมกัน: config ว่าง (ทำให้ไม่ยิง request) และวิว `published_source_game_manifest` ไม่มีอยู่ (404) — ต้องแก้ทั้งคู่

---

## 13. สรุปสิ่งที่ต้องทำก่อนปล่อยรอบถัดไป

1. **อย่าปล่อย APK ที่มี `your-project.supabase.co`** — แก้ CI + guard
2. **อย่า inject `.env` ทั้งไฟล์** — ignore service role/DB URLs ก่อน
3. **แก้ `package_path`** เป็น `3.0.0/dataset.zip`
4. **สร้าง `published_source_game_manifest` + bucket source-game** หรือซ่อนข้อความ “ไม่มีไฟล์” ชั่วคราว
5. **เปลี่ยนการตัดสินอัปเดตเป็น release/revision** ไม่ใช่ version แอป
6. **แยก Error กับ UpToDate** ให้ชัด
7. **ทดสอบด้วย anon key จริงจาก APK release** ไม่ใช่แค่ debug build
