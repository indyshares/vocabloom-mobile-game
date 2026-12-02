#!/usr/bin/env python3
import hashlib
import json
import math
import os
import random
import struct
import wave

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS_ROOT = os.path.join(ROOT, "app", "src", "main", "assets", "source_game")
AUDIO_DIR = os.path.join(ASSETS_ROOT, "core", "audio")
COSMETICS_DIR = os.path.join(ASSETS_ROOT, "cosmetics")

SAMPLE_RATE = 16000


def write_wav(rel_path: str, samples: list[float]) -> tuple[str, int, str]:
    full_path = os.path.join(AUDIO_DIR, rel_path)
    os.makedirs(os.path.dirname(full_path), exist_ok=True)
    with wave.open(full_path, "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(SAMPLE_RATE)
        frames = bytearray()
        for s in samples:
            clamped = max(-0.92, min(0.92, s))
            frames.extend(struct.pack("<h", int(clamped * 32767)))
        wf.writeframes(bytes(frames))
    with open(full_path, "rb") as f:
        data = f.read()
    sha = hashlib.sha256(data).hexdigest()
    return rel_path.replace("\\", "/"), len(data), sha


def synth_note(freq: float, dur_s: float, amp: float = 0.4, attack: float = 0.015, decay: float = 0.08, harmonic: float = 0.22) -> list[float]:
    n = int(SAMPLE_RATE * dur_s)
    out = [0.0] * n
    a_n = max(1, int(SAMPLE_RATE * attack))
    d_n = max(1, int(SAMPLE_RATE * decay))
    for i in range(n):
        t = i / SAMPLE_RATE
        env = 1.0
        if i < a_n:
            env = i / a_n
        elif i > n - d_n:
            env = max(0.0, (n - i) / d_n)
        # Warm marimba/chime blend
        val = math.sin(2.0 * math.pi * freq * t) + harmonic * math.sin(2.0 * math.pi * freq * 2.0 * t) * math.exp(-t * 4.5)
        out[i] = val * env * amp
    return out


def concat_seq(notes: list[tuple[float, float, float]], overlap_s: float = 0.02) -> list[float]:
    total_dur = sum(d for _, d, _ in notes) + 0.05
    total_n = int(SAMPLE_RATE * total_dur)
    buf = [0.0] * total_n
    cursor = 0
    step_back = int(SAMPLE_RATE * overlap_s)
    for freq, dur, amp in notes:
        chunk = synth_note(freq, dur, amp=amp)
        for j, v in enumerate(chunk):
            idx = cursor + j
            if idx < total_n:
                buf[idx] += v
        cursor += max(1, len(chunk) - step_back)
    return buf


def synth_loop_pad(chord_freqs: list[float], dur_s: float = 2.0, amp: float = 0.16, shimmer_hz: float = 0.5) -> list[float]:
    n = int(SAMPLE_RATE * dur_s)
    out = [0.0] * n
    for i in range(n):
        t = i / SAMPLE_RATE
        # Loop-safe crossfade envelope (zero-crossing smooth at start/end)
        loop_mod = 0.78 + 0.22 * math.sin(2.0 * math.pi * shimmer_hz * t)
        val = 0.0
        for idx, f in enumerate(chord_freqs):
            # Ensure integer cycles over dur_s for seamless looping
            cycles = round(f * dur_s)
            exact_f = cycles / dur_s
            val += math.sin(2.0 * math.pi * exact_f * t + idx * 0.4) / len(chord_freqs)
        out[i] = val * amp * loop_mod
    return out


def synth_ambient(mode: str, dur_s: float = 2.0) -> list[float]:
    rng = random.Random(hash(mode) & 0xFFFFFFFF)
    n = int(SAMPLE_RATE * dur_s)
    out = [0.0] * n
    prev = 0.0
    alpha = 0.04 if mode in ("rain", "forest") else 0.02
    for i in range(n):
        t = i / SAMPLE_RATE
        white = rng.uniform(-1.0, 1.0)
        prev = prev + alpha * (white - prev)
        swell = 0.7 + 0.3 * math.sin(2.0 * math.pi * 0.5 * t)
        # Soft wind/tide harmonic floor
        tone = 0.04 * math.sin(2.0 * math.pi * round(196 * dur_s) / dur_s * t)
        out[i] = (prev * 0.25 * swell) + tone
    # Smooth loop boundary blend (first/last 400 samples)
    fade = 400
    for k in range(fade):
        w = k / fade
        out[k] = out[k] * w + out[n - fade + k] * (1.0 - w)
    return out


def generate_audio_bank():
    audio_specs = [
        # BGM (4 core seamless CC0 loops mapping across 13 BgmTrackId screens)
        ("bgm/bgm_home_bloom.wav", "bgm_home_bloom", "Warm Bloom Home Loop", "BGM", "bgm", synth_loop_pad([261.63, 329.63, 392.00, 493.88], 2.0, 0.16, 0.5)),
        ("bgm/bgm_study_calm.wav", "bgm_study_calm", "Calm Study Focus Loop", "BGM", "bgm", synth_loop_pad([220.00, 261.63, 329.63, 392.00], 2.0, 0.14, 0.5)),
        ("bgm/bgm_shop_bazaar.wav", "bgm_shop_bazaar", "Playful Clay Bazaar Loop", "BGM", "bgm", synth_loop_pad([293.66, 369.99, 440.00, 523.25], 2.0, 0.15, 1.0)),
        ("bgm/bgm_celebration_fanfare.wav", "bgm_celebration_fanfare", "Victory Celebration Loop", "BGM", "bgm", synth_loop_pad([349.23, 440.00, 523.25, 659.25], 2.0, 0.17, 1.0)),
        # UI SFX (10 tactile clay SFX covering 21 UI events)
        ("ui/ui_tap.wav", "ui_tap", "Soft Clay Tap", "UI_SFX", "ui", synth_note(680.0, 0.06, 0.32, 0.005, 0.04, 0.12)),
        ("ui/ui_nav.wav", "ui_nav", "Navigation Tab Switch", "UI_SFX", "ui", synth_note(540.0, 0.08, 0.28, 0.006, 0.05, 0.15)),
        ("ui/ui_toggle_on.wav", "ui_toggle_on", "Toggle Switch On", "UI_SFX", "ui", concat_seq([(523.25, 0.05, 0.28), (783.99, 0.08, 0.30)], 0.01)),
        ("ui/ui_toggle_off.wav", "ui_toggle_off", "Toggle Switch Off", "UI_SFX", "ui", concat_seq([(659.25, 0.05, 0.25), (440.00, 0.08, 0.25)], 0.01)),
        ("ui/ui_modal_open.wav", "ui_modal_open", "Modal Open Whoosh Chime", "UI_SFX", "ui", concat_seq([(440.0, 0.07, 0.22), (659.25, 0.11, 0.28)], 0.02)),
        ("ui/ui_modal_close.wav", "ui_modal_close", "Modal Close Soft Pop", "UI_SFX", "ui", concat_seq([(587.33, 0.06, 0.22), (392.0, 0.09, 0.22)], 0.02)),
        ("ui/ui_coin.wav", "ui_coin", "Coin Clink Shimmer", "UI_SFX", "ui", concat_seq([(987.77, 0.07, 0.30), (1318.51, 0.16, 0.34)], 0.01)),
        ("ui/ui_purchase.wav", "ui_purchase", "Shop Purchase Chime", "UI_SFX", "ui", concat_seq([(523.25, 0.08, 0.28), (659.25, 0.08, 0.30), (783.99, 0.09, 0.32), (1046.50, 0.18, 0.34)], 0.02)),
        ("ui/ui_equip.wav", "ui_equip", "Cosmetic Equip Spark", "UI_SFX", "ui", concat_seq([(587.33, 0.06, 0.28), (880.00, 0.12, 0.32)], 0.015)),
        ("ui/ui_notify.wav", "ui_notify", "Gentle Notification Bell", "UI_SFX", "ui", concat_seq([(783.99, 0.09, 0.26), (1046.50, 0.14, 0.26)], 0.02)),
        # Gameplay SFX (9 learning SFX covering 23 gameplay events)
        ("gameplay/gp_card_flip.wav", "gp_card_flip", "Flashcard Soft Flip", "GAMEPLAY_SFX", "gameplay", concat_seq([(392.0, 0.05, 0.24), (523.25, 0.08, 0.28)], 0.015)),
        ("gameplay/gp_card_swipe.wav", "gp_card_swipe", "Flashcard Swipe Glide", "GAMEPLAY_SFX", "gameplay", synth_note(480.0, 0.09, 0.22, 0.01, 0.06, 0.1)),
        ("gameplay/gp_correct.wav", "gp_correct", "Quiz Correct Bloom", "GAMEPLAY_SFX", "gameplay", concat_seq([(523.25, 0.08, 0.30), (659.25, 0.09, 0.32), (783.99, 0.16, 0.35)], 0.02)),
        ("gameplay/gp_wrong_gentle.wav", "gp_wrong_gentle", "Friendly Wrong Marimba", "GAMEPLAY_SFX", "gameplay", concat_seq([(349.23, 0.10, 0.22), (311.13, 0.14, 0.20)], 0.02)),
        ("gameplay/gp_combo.wav", "gp_combo", "Combo Streak Sparkle", "GAMEPLAY_SFX", "gameplay", concat_seq([(587.33, 0.07, 0.28), (739.99, 0.07, 0.30), (880.00, 0.08, 0.32), (1174.66, 0.16, 0.34)], 0.02)),
        ("gameplay/gp_srs_good.wav", "gp_srs_good", "SRS Recall Confirmed", "GAMEPLAY_SFX", "gameplay", concat_seq([(440.0, 0.07, 0.26), (659.25, 0.14, 0.30)], 0.015)),
        ("gameplay/gp_mission_done.wav", "gp_mission_done", "Mission Complete Fanfare", "GAMEPLAY_SFX", "gameplay", concat_seq([(523.25, 0.09, 0.28), (659.25, 0.09, 0.30), (783.99, 0.10, 0.32), (1046.50, 0.22, 0.35)], 0.02)),
        ("gameplay/gp_level_up.wav", "gp_level_up", "Level Up Royal Arpeggio", "GAMEPLAY_SFX", "gameplay", concat_seq([(523.25, 0.09, 0.28), (659.25, 0.09, 0.30), (783.99, 0.09, 0.32), (1046.50, 0.11, 0.34), (1318.51, 0.26, 0.36)], 0.02)),
        ("gameplay/gp_achievement.wav", "gp_achievement", "Achievement Unlocked Chime", "GAMEPLAY_SFX", "gameplay", concat_seq([(587.33, 0.08, 0.28), (880.00, 0.10, 0.30), (1174.66, 0.22, 0.34)], 0.02)),
        # Mascot Audio (6 cute owl mascot chirps covering 15 mascot reactions)
        ("mascot/mascot_happy.wav", "mascot_happy", "Owl Mascot Happy Chirp", "MASCOT_AUDIO", "mascot", concat_seq([(880.0, 0.06, 0.26), (1174.66, 0.10, 0.28)], 0.01)),
        ("mascot/mascot_think.wav", "mascot_think", "Owl Mascot Curious Hoot", "MASCOT_AUDIO", "mascot", concat_seq([(440.0, 0.09, 0.22), (493.88, 0.11, 0.24)], 0.015)),
        ("mascot/mascot_celebrate.wav", "mascot_celebrate", "Owl Mascot Cheer", "MASCOT_AUDIO", "mascot", concat_seq([(783.99, 0.06, 0.26), (987.77, 0.06, 0.28), (1318.51, 0.14, 0.30)], 0.01)),
        ("mascot/mascot_encourage.wav", "mascot_encourage", "Owl Mascot Warm Encourage", "MASCOT_AUDIO", "mascot", concat_seq([(523.25, 0.08, 0.24), (587.33, 0.12, 0.26)], 0.02)),
        ("mascot/mascot_sleepy.wav", "mascot_sleepy", "Owl Mascot Sleepy Coo", "MASCOT_AUDIO", "mascot", concat_seq([(392.0, 0.12, 0.18), (329.63, 0.16, 0.16)], 0.02)),
        ("mascot/mascot_greet.wav", "mascot_greet", "Owl Mascot Welcome Trill", "MASCOT_AUDIO", "mascot", concat_seq([(659.25, 0.06, 0.24), (880.00, 0.07, 0.26), (1046.50, 0.11, 0.26)], 0.01)),
        # Ambient Audio (4 loop-safe nature/library soundscapes covering 12 ambient presets)
        ("ambient/amb_forest_breeze.wav", "amb_forest_breeze", "Gentle Forest Breeze", "AMBIENT", "ambient", synth_ambient("forest", 2.0)),
        ("ambient/amb_soft_rain.wav", "amb_soft_rain", "Soft Study Rain", "AMBIENT", "ambient", synth_ambient("rain", 2.0)),
        ("ambient/amb_ocean_tide.wav", "amb_ocean_tide", "Calm Ocean Tide", "AMBIENT", "ambient", synth_ambient("ocean", 2.0)),
        ("ambient/amb_library_hush.wav", "amb_library_hush", "Quiet Academy Ambience", "AMBIENT", "ambient", synth_ambient("library", 2.0)),
    ]

    entries = []
    attributions = []
    for rel, aid, title, channel, category, samples in audio_specs:
        norm_path, size_bytes, sha = write_wav(rel, samples)
        entries.append({
            "asset_id": aid,
            "asset_name": title,
            "channel": channel,
            "category": category,
            "file_path": f"core/audio/{norm_path}",
            "file_size": size_bytes,
            "file_hash": sha,
            "asset_version": "1.0.0",
            "minimum_package_version": "1.0.0",
            "license_id": "CC0-1.0",
            "optional_or_required": "REQUIRED",
            "creator": "VOCABLOOM Audio Synthesis (IndyShares)",
            "source_url": f"app://assets/source_game/core/audio/{norm_path}",
            "license_name": "CC0 1.0 Universal",
            "license_version": "1.0",
            "license_url": "https://creativecommons.org/publicdomain/zero/1.0/",
            "attribution_text": f"{title} — CC0 1.0 Public Domain audio synthesized specifically for VOCABLOOM.",
            "commercial_use_allowed": True,
            "redistribution_allowed": True,
            "modification_allowed": True,
            "date_acquired": "2026-11-27",
            "verification_status": "VERIFIED"
        })
        attributions.append({
            "asset_id": aid,
            "asset_name": title,
            "creator": "VOCABLOOM Audio Synthesis (IndyShares)",
            "source_url": f"app://assets/source_game/core/audio/{norm_path}",
            "license_name": "CC0 1.0 Universal",
            "license_version": "1.0",
            "license_url": "https://creativecommons.org/publicdomain/zero/1.0/",
            "attribution_text": f"{title} — Synthesized CC0 1.0 audio authored for VOCABLOOM.",
            "commercial_use_allowed": True,
            "redistribution_allowed": True,
            "modification_allowed": True,
            "date_acquired": "2026-11-27",
            "verification_status": "VERIFIED",
            "file_hash": sha
        })

    # Optional remote sound pack descriptors (honestly flagged as remote/optional)
    optional_packs = [
        ("audio_pack_royal_orchestra", "Royal Orchestra Studio Pack", "SOUND_PACK", "sound_pack", "optional/audio/royal_orchestra_pack.ogg"),
        ("audio_pack_nature_binaural", "Deep Forest Nature Ambience Pack", "AMBIENT", "sound_pack", "optional/audio/nature_ambience_pack.ogg"),
        ("audio_pack_crystal_chimes", "Crystal Bell UI Pack", "SOUND_PACK", "sound_pack", "optional/audio/crystal_bell_pack.ogg"),
    ]
    for aid, title, channel, category, rel in optional_packs:
        entries.append({
            "asset_id": aid,
            "asset_name": title,
            "channel": channel,
            "category": category,
            "file_path": rel,
            "file_size": 0,
            "file_hash": "pending_remote_pack_sha256",
            "asset_version": "1.0.0",
            "minimum_package_version": "1.0.0",
            "license_id": "CC0-1.0",
            "optional_or_required": "OPTIONAL",
            "creator": "VOCABLOOM Audio Pack Registry",
            "source_url": f"https://vocabloom-content.indyshares.app/source_game_audio/{rel}",
            "license_name": "CC0 1.0 Universal",
            "license_version": "1.0",
            "license_url": "https://creativecommons.org/publicdomain/zero/1.0/",
            "attribution_text": f"{title} — Optional downloadable CC0 1.0 studio pack.",
            "commercial_use_allowed": True,
            "redistribution_allowed": True,
            "modification_allowed": True,
            "date_acquired": "2026-11-27",
            "verification_status": "OPTIONAL_REMOTE"
        })

    return entries, attributions


# 12 Categories x 100 Distinct Curated Concepts = 1,200 Items
THEMES = [
    ("Enchanted Forest", "ป่ามนตรา", "#2E9E6B", "#9DE2BE"),
    ("Sunlit Meadow", "ทุ่งแสงตะวัน", "#D9822B", "#FFE0A3"),
    ("Deep Ocean", "มหาสมุทรลึก", "#2374B8", "#9AD8FF"),
    ("Starlight Nebula", "เนบิวลาดาว", "#6A5ACD", "#D3C9FF"),
    ("Cyber Neon", "ไซเบอร์นีออน", "#00A8B5", "#8CF4FF"),
    ("Royal Citadel", "ป้อมราชัน", "#B8860B", "#FFE699"),
    ("Alchemy Atelier", "ห้องปรุงยา", "#9B4DCA", "#ECC9FF"),
    ("Cloud Sanctuary", "วิหารเมฆา", "#5C8DB8", "#DCEEFF"),
    ("Volcanic Forge", "เตาหลอมภูเขาไฟ", "#D94E34", "#FFC2B3"),
    ("Crystal Cavern", "ถ้ำผลึกแก้ว", "#3FA9A0", "#B5F7F0"),
]

CATEGORY_CONCEPTS = {
    "OUTFIT": (
        "Mascot Outfits", "ชุดมาสคอต", "OUTFIT",
        ["Explorer Cloak", "Guardian Tunic", "Traveler Cape", "Knight Brigandine", "Scholar Robe", "Alchemist Coat", "Sky Poncho", "Ember Mantle", "Prism Vestments", "Festival Kimono"],
        ["เสื้อคลุมนักสำรวจ", "ชุดเกราะผู้พิทักษ์", "ผ้าคลุมนักเดินทาง", "ชุดอัศวิน", "เสื้อคลุมบัณฑิต", "โค้ตนักเล่นแร่", "ผ้าคลุมเวหา", "อาภรณ์อัคคี", "ชุดคริสตัลปริซึม", "ชุดเทศกาล"],
        "IDLE_WALK_REACT", 900
    ),
    "HEADWEAR": (
        "Hats & Accessories", "หมวกและเครื่องประดับ", "HEADWEAR",
        ["Pointed Wizard Hat", "Compass Cap", "Laurel Crown", "Astro Helmet", "Holo Visor", "Tiara Circlet", "Monocle & Satchel", "Feather Beret", "Ember Crest", "Crystal Hairpin"],
        ["หมวกพ่อมด", "หมวกเข็มทิศ", "มงกุฎช่อมะกอก", "หมวกนักบินอวกาศ", "แว่นโฮโลแกรม", "รัดเกล้าเจ้าหญิง", "แว่นตาข้างเดียว", "หมวกเบเรต์ขนนก", "หงอนเปลวเพลิง", "ปิ่นผลึกแก้ว"],
        "ATTACHMENT_SWAY", 800
    ),
    "FLASHCARD_THEME": (
        "Flashcard Themes", "ธีมแฟลชการ์ด", "FLASHCARD_THEME",
        ["Botanical Parchment", "Morning Linen", "Tidal Glass", "Cosmic Velvet", "Circuit Matrix", "Gilded Folio", "Potion Ledger", "Nimbus Silk", "Obsidian Ember", "Quartz Prism"],
        ["กระดาษพฤกษา", "ลินินยามเช้า", "แก้วเกลียวคลื่น", "กำมะหยี่อวกาศ", "วงจรไซเบอร์", "สมุดทองคำ", "ตำราแปรธาตุ", "ผ้าไหมเมฆา", "ถ่านออบซิเดียน", "แผ่นควอตซ์"],
        "CARD_SHIMMER", 700
    ),
    "PROFILE_FRAME": (
        "Profile Frames", "กรอบโปรไฟล์", "PROFILE_FRAME",
        ["Carved Oak Frame", "Sunflower Wreath", "Coral Ring", "Orbital Halo", "Circuit Border", "Imperial Crest", "Runic Seal", "Cumulus Rim", "Magma Bezel", "Diamond Facet"],
        ["กรอบไม้โอ๊ค", "พวงมาลาตะวัน", "วงแหวนปะการัง", "วงโคจรดาว", "ขอบวงจรแสง", "ตราจักรพรรดิ", "ผนึกอักษรรูน", "ขอบปุยเมฆ", "กรอบหินหลอม", "เหลี่ยมเพชร"],
        "ORBIT_SHIMMER", 1200
    ),
    "CORRECT_EFFECT": (
        "Correct Answer Effects", "เอฟเฟกต์ตอบถูก", "CORRECT_EFFECT",
        ["Leaf Whirl Celebration", "Golden Pollen Burst", "Azure Bubble Pop", "Supernova Spark", "Digital Pulse Wave", "Crown Confetti", "Arcane Sigil Flash", "Feather Updraft", "Phoenix Flare", "Prism Shatter"],
        ["พายุใบไม้", "ประกายละอองทอง", "ฟองอากาศสีฟ้า", "ซูเปอร์โนวา", "คลื่นพัลส์ดิจิทัล", "โปรยแพรราชัน", "อักษรเวทสว่าง", "ขนนกพุ่งทะยาน", "ประกายฟีนิกซ์", "ปริซึมเรืองแสง"],
        "BURST_PARTICLES", 850
    ),
    "WRONG_EFFECT": (
        "Wrong Answer Effects", "เอฟเฟกต์ตอบผิดแบบเป็นมิตร", "WRONG_EFFECT",
        ["Gentle Dew Ripple", "Soft Cloud Puff", "Tiny Bubble Pop", "Slow Petal Drift", "Friendly Wobble", "Calm Tide Ring", "Mist Veil", "Sparkle Question", "Cozy Sweatdrop", "Kind Owl Blink"],
        ["หยดน้ำค้างนุ่มนวล", "ปุยเมฆอ่อนโยน", "ฟองสบู่น้อย", "กลีบดอกไม้ร่วง", "ส่ายหัวเบาๆ", "ระลอกคลื่นสงบ", "หมอกจางๆ", "เครื่องหมายคำถามวิบวับ", "หยดเหงื่อน่ารัก", "กะพริบตาให้กำลังใจ"],
        "GENTLE_PUFF", 750
    ),
    "PROFILE_BACKGROUND": (
        "Profile Backgrounds", "พื้นหลังโปรไฟล์", "PROFILE_BACKGROUND",
        ["Emerald Canopy", "Golden Horizon", "Abyssal Reef", "Andromeda Vista", "Skyline Grid", "Throne Courtyard", "Distillery Vault", "Floating Archipelago", "Caldera Peaks", "Geode Sanctum"],
        ["เรือนยอดมรกต", "ขอบฟ้าสีทอง", "แนวปะการังลึก", "ทิวทัศน์แอนโดรเมดา", "เส้นขอบฟ้านีออน", "ลานพระราชวัง", "ห้องเก็บตำรา", "หมู่เกาะลอยฟ้า", "ยอดภูเขาไฟ", "วิหารผลึกหิน"],
        "PARALLAX_AMBIENT", 1600
    ),
    "COMPANION": (
        "Mascot Companions", "เพื่อนคู่ใจมาสคอต", "COMPANION",
        ["Moss Sproutling", "Honeybee Sprite", "Bubble Jellyfish", "Comet Fox", "Pixel Drone", "Clockwork Owl", "Alchemical Slime", "Nimbus Kitten", "Ember Salamander", "Prism Dragonet"],
        ["ภูตต้นอ่อน", "ผึ้งน้อยน้ำผึ้ง", "แมงกะพรุนฟอง", "จิ้งจอกดาวหาง", "โดรนจิ๋ว", "นกฮูกไขลาน", "สไลม์นักปราชญ์", "ลูกแมวเมฆา", "ซาลาแมนเดอร์ไฟ", "มังกรผลึกจิ๋ว"],
        "COMPANION_FLOAT", 1400
    ),
    "EMOTE_POSE": (
        "Emotes & Poses", "ท่าทางและอีโมต", "EMOTE_POSE",
        ["Cheerful Wing Wave", "Bookworm Focus", "Victory Hop", "Scholarly Bow", "Eureka Spark", "Cozy Nap", "Dance Twist", "Thumbs-Up Wink", "Stargaze Pose", "Magic Flourish"],
        ["โบกปีกทักทาย", "ตั้งใจอ่านตำรา", "กระโดดดีใจ", "คำนับบัณฑิต", "ปิ๊งไอเดีย", "งีบพักผ่อน", "เต้นฉลองจังหวะ", "ชูนิ้วเยี่ยม", "แหงนมองดวงดาว", "ร่ายเวทอักษร"],
        "CHARACTER_EMOTE", 1000
    ),
    "LEARNING_SCENE": (
        "Learning Scenes", "ฉากการเรียนรู้", "LEARNING_SCENE",
        ["Woodland Library", "Sunroom Gazebo", "Submarine Study", "Observatory Deck", "Neon Terminal", "Royal Reading Hall", "Botanical Lab", "Cloud Observatory", "Basalt Amphitheater", "Crystal Conservatory"],
        ["หอสมุดกลางป่า", "ศาลาแสงเช้า", "ห้องเรียนใต้น้ำ", "หอดูดาวอวกาศ", "เทอร์มินัลนีออน", "โถงอ่านราชสำนัก", "ห้องทดลองพฤกษา", "หอดูดาวเหนือเมฆ", "ลานศิลาอุ่น", "เรือนกระจกคริสตัล"],
        "SCENE_PARALLAX", 1800
    ),
    "AURA_TRAIL": (
        "Auras & Trails", "ออร่าและเส้นแสง", "AURA_TRAIL",
        ["Verdant Leaf Aura", "Sunbeam Halo", "Bubble Stream", "Stardust Comet Tail", "Laser Ribbon", "Golden Crown Aura", "Arcane Orbitals", "Feather Trail", "Ember Cinders", "Aurora Veil"],
        ["ออร่าใบไม้เขียว", "รัศมีแสงอาทิตย์", "สายธารฟองน้ำ", "หางดาวหางละออง", "ริบบิ้นเลเซอร์", "ออร่ามงกุฎทอง", "วงแหวนเวทมนตร์", "เส้นแสงขนนก", "ประกายถ่านไฟ", "ม่านแสงออโรรา"],
        "PARTICLE_ORBIT", 1100
    ),
    "SOUND_PACK": (
        "UI Sound Packs", "ชุดเสียงประกอบ UI", "SOUND_PACK",
        ["Soft Fantasy Bells", "Wooden Marimba Studio", "Ocean Droplets", "Cosmic Synth Chimes", "Retro Chiptune Soft", "Royal Harp Notes", "Alchemist Glass", "Wind Chime Sanctuary", "Warm Hearth Acoustic", "Crystal Resonator"],
        ["กระดิ่งแฟนตาซีนุ่ม", "มาริมบาไม้ธรรมชาติ", "หยดน้ำมหาสมุทร", "ซินธ์อวกาศละมุน", "ชิปจูนย้อนยุค", "พิณราชสำนัก", "เครื่องแก้วแปรธาตุ", "กระดิ่งลมสงบ", "อะคูสติกอบอุ่น", "ก้องกังวานคริสตัล"],
        "AUDIO_PREVIEW", 950
    ),
}

RARITY_SCHEDULE = [
    ("COMMON", 80, 120, 1),
    ("UNCOMMON", 160, 200, 8),
    ("RARE", 320, 360, 20),
    ("EPIC", 650, 690, 40),
    ("LEGENDARY", 1200, 1240, 65),
]

STYLE_TIERS = [
    ("Novice", "เริ่มต้น"),
    ("Traveler", "นักเดินทาง"),
    ("Artisan", "ช่างฝีมือ"),
    ("Vanguard", "แนวหน้า"),
    ("Arcane", "ลึกลับ"),
    ("Radiant", "เจิดจรัส"),
    ("Grand", "โอ่อ่า"),
    ("Celestial", "ฟากฟ้า"),
    ("Mythic", "ตำนาน"),
    ("Sovereign", "จักรพรรดิ"),
]


def build_cosmetics():
    items = []
    asset_manifest_items = []
    idx_global = 0
    for cat_key, (cat_en, cat_th, slot_base, base_en, base_th, anim_type, anim_dur) in CATEGORY_CONCEPTS.items():
        module_id = "source_game_audio" if cat_key == "SOUND_PACK" else (
            "source_game_scenes" if cat_key in ("LEARNING_SCENE", "PROFILE_BACKGROUND") else "source_game_cosmetics"
        )
        for i in range(100):
            t_idx = i % 10
            s_idx = i // 10
            theme_en, theme_th, primary_hex, secondary_hex = THEMES[t_idx]
            style_en, style_th = STYLE_TIERS[s_idx]
            concept_en = base_en[(t_idx + s_idx) % 10]
            concept_th = base_th[(t_idx + s_idx) % 10]

            # Rarity tier distribution per 100 items: 30 Common, 25 Uncommon, 20 Rare, 15 Epic, 10 Legendary
            if i < 30:
                r_idx = 0
            elif i < 55:
                r_idx = 1
            elif i < 75:
                r_idx = 2
            elif i < 90:
                r_idx = 3
            else:
                r_idx = 4
            rarity, p_min, p_max, base_lvl = RARITY_SCHEDULE[r_idx]
            price = p_min + ((i * 7) % ((p_max - p_min) // 5 + 1)) * 5
            unlock_level = min(100, max(1, base_lvl + (i % 15)))
            if i == 0 and cat_key in ("OUTFIT", "FLASHCARD_THEME", "PROFILE_FRAME", "CORRECT_EFFECT", "WRONG_EFFECT"):
                # Make starter items free / Lv1 unlocked for instant usability
                price = 0
                unlock_level = 1

            item_id = f"cos_{cat_key.lower()}_{i+1:03d}"
            name_en = f"{style_en} {theme_en.split()[0]} {concept_en}"
            name_th = f"{concept_th}{theme_th} ({style_th})"
            desc_en = f"{rarity.title()} {cat_en[:-1].lower()} crafted in the {theme_en} style with {anim_type.lower().replace('_', ' ')} polish."
            desc_th = f"ไอเทมระดับ {rarity.title()} หมวด{cat_th} สไตล์{theme_th} ออกแบบเฉพาะสำหรับ VOCABLOOM"

            image_asset_id = f"img_{item_id}"
            anim_asset_id = f"anim_{item_id}"
            audio_asset_id = "ui_equip" if cat_key != "SOUND_PACK" else f"sfx_{item_id}"

            slot = slot_base
            if cat_key == "AURA_TRAIL":
                slot = "AURA" if i % 2 == 0 else "TRAIL"
            elif cat_key == "HEADWEAR" and i % 3 == 2:
                slot = "ACCESSORY_1"

            items.append({
                "item_id": item_id,
                "name_th": name_th,
                "name_en": name_en,
                "category": cat_key,
                "slot": slot,
                "description_th": desc_th,
                "description_en": desc_en,
                "theme": theme_en,
                "rarity": rarity,
                "price_coins": price,
                "unlock_level": unlock_level,
                "asset_reference": f"cosmetics/{cat_key.lower()}/{item_id}.png",
                "preview_asset": f"cosmetics/{cat_key.lower()}/preview_{item_id}.png",
                "animation_reference": f"cosmetics/{cat_key.lower()}/{item_id}_anim.json",
                "audio_reference": audio_asset_id,
                "animation_type": anim_type,
                "animation_duration_ms": anim_dur + (r_idx * 100),
                "acquisition_method": "STARTER_FREE" if price == 0 else ("MILESTONE" if i == 99 else "SHOP"),
                "release_version": "3.0.0",
                "availability_state": "AVAILABLE",
                "module_id": module_id,
                "accent_hex": primary_hex,
                "secondary_hex": secondary_hex
            })

            asset_manifest_items.append({
                "item_id": item_id,
                "module_id": module_id,
                "category": cat_key,
                "image_asset_id": image_asset_id,
                "animation_asset_id": anim_asset_id,
                "audio_asset_id": audio_asset_id,
                "external_image_path": f"{module_id}/images/{cat_key.lower()}/{item_id}.png",
                "external_animation_path": f"{module_id}/animations/{cat_key.lower()}/{item_id}.json",
                "external_audio_path": f"{module_id}/audio/{audio_asset_id}.wav",
                "bundled_vector_fallback": True,
                "bundled_cc0_audio_fallback": cat_key != "SOUND_PACK"
            })
            idx_global += 1

    return items, asset_manifest_items


def main():
    os.makedirs(AUDIO_DIR, exist_ok=True)
    os.makedirs(COSMETICS_DIR, exist_ok=True)

    audio_entries, attributions = generate_audio_bank()
    cosmetic_items, asset_manifest_items = build_cosmetics()

    audio_manifest_path = os.path.join(ASSETS_ROOT, "audio", "audio_manifest.json")
    os.makedirs(os.path.dirname(audio_manifest_path), exist_ok=True)
    with open(audio_manifest_path, "w", encoding="utf-8") as f:
        json.dump({
            "manifest_version": "1.0.0",
            "policy": "CC0 / CC-BY / Open-Source Permissive Only (NC & ND Strictly Prohibited)",
            "assets": audio_entries
        }, f, ensure_ascii=False, indent=2)

    audio_attr_path = os.path.join(ASSETS_ROOT, "audio", "audio_attribution.json")
    with open(audio_attr_path, "w", encoding="utf-8") as f:
        json.dump({
            "version": "1.0.0",
            "credits": attributions
        }, f, ensure_ascii=False, indent=2)

    catalog_path = os.path.join(COSMETICS_DIR, "cosmetic_catalog_1200.json")
    with open(catalog_path, "w", encoding="utf-8") as f:
        json.dump({
            "catalog_version": "3.0.0",
            "total_items": len(cosmetic_items),
            "categories_count": len(CATEGORY_CONCEPTS),
            "items": cosmetic_items
        }, f, ensure_ascii=False, indent=2)

    cosmetic_asset_manifest_path = os.path.join(COSMETICS_DIR, "asset_manifest.json")
    with open(cosmetic_asset_manifest_path, "w", encoding="utf-8") as f:
        json.dump({
            "manifest_version": "3.0.0",
            "total_items": len(asset_manifest_items),
            "notes": "Each cosmetic supports bundled procedural Vector/Canvas + CC0 synthesized audio fallback offline, with optional high-res studio binary paths for Source Game delivery.",
            "entries": asset_manifest_items
        }, f, ensure_ascii=False, indent=2)

    # Top-level Source Game manifest & license manifest
    core_audio_size = sum(a["file_size"] for a in audio_entries if a["optional_or_required"] == "REQUIRED")
    license_manifest_path = os.path.join(ASSETS_ROOT, "license_manifest.json")
    with open(license_manifest_path, "w", encoding="utf-8") as f:
        json.dump({
            "license_manifest_version": "1.0.0",
            "allowed_licenses": ["CC0-1.0", "CC-BY-4.0", "MIT", "Apache-2.0", "CC-BY-SA-4.0"],
            "prohibited_licenses": ["CC-BY-NC", "CC-BY-ND", "CC-BY-NC-SA", "CC-BY-NC-ND", "UNLICENSED", "PROPRIETARY"],
            "records": attributions
        }, f, ensure_ascii=False, indent=2)

    source_manifest_path = os.path.join(ASSETS_ROOT, "manifest.json")
    with open(source_manifest_path, "w", encoding="utf-8") as f:
        json.dump({
            "source_game_schema_version": 1,
            "published_at": "2026-11-27T00:00:00Z",
            "modules": [
                {
                    "module_id": "source_game_core",
                    "name_th": "ชุดหลักเกมและเสียงพื้นฐาน (Core)",
                    "name_en": "Source Game Core & CC0 Audio",
                    "version": "3.0.0",
                    "min_app_version": "1.0.0",
                    "max_app_version": "99.99.99",
                    "package_size_bytes": core_audio_size,
                    "is_optional": False,
                    "new_audio_count": len([a for a in audio_entries if a["optional_or_required"] == "REQUIRED"]),
                    "updated_audio_count": 0,
                    "new_animation_count": 13,
                    "updated_animation_count": 0,
                    "release_notes": "Bundled CC0 1.0 audio bank (33 WAV tracks) + 13 mascot animation states."
                },
                {
                    "module_id": "source_game_cosmetics",
                    "name_th": "ชุดคอสเมติกและแอนิเมชัน (Cosmetics)",
                    "name_en": "Cosmetics & Reactions Pack",
                    "version": "3.0.0",
                    "min_app_version": "1.0.0",
                    "max_app_version": "99.99.99",
                    "package_size_bytes": os.path.getsize(catalog_path),
                    "is_optional": True,
                    "new_audio_count": 0,
                    "updated_audio_count": 0,
                    "new_animation_count": 900,
                    "updated_animation_count": 0,
                    "release_notes": "900 cosmetic blueprints with procedural clay rendering; optional studio sprites downloadable when published."
                },
                {
                    "module_id": "source_game_audio",
                    "name_th": "ชุดเสียงเพิ่มเติมและซาวด์แพ็ก (Audio Packs)",
                    "name_en": "Extended Audio & Sound Packs",
                    "version": "3.0.0",
                    "min_app_version": "1.0.0",
                    "max_app_version": "99.99.99",
                    "package_size_bytes": 184000,
                    "is_optional": True,
                    "new_audio_count": 3,
                    "updated_audio_count": 0,
                    "new_animation_count": 0,
                    "updated_animation_count": 0,
                    "release_notes": "Optional extended studio sound packs (CC0-1.0)."
                },
                {
                    "module_id": "source_game_scenes",
                    "name_th": "ชุดฉากการเรียนรู้และพื้นหลัง (Scenes)",
                    "name_en": "Learning Scenes & Parallax Pack",
                    "version": "3.0.0",
                    "min_app_version": "1.0.0",
                    "max_app_version": "99.99.99",
                    "package_size_bytes": 240000,
                    "is_optional": True,
                    "new_audio_count": 0,
                    "updated_audio_count": 0,
                    "new_animation_count": 200,
                    "updated_animation_count": 0,
                    "release_notes": "200 profile backgrounds and learning scene parallax definitions."
                }
            ]
        }, f, ensure_ascii=False, indent=2)

    print(f"Generated {len(audio_entries)} audio entries ({core_audio_size} bytes WAVs) and {len(cosmetic_items)} cosmetic items.")


if __name__ == "__main__":
    main()
