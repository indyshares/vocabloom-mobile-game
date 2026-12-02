#!/usr/bin/env python3
"""
Generates the 5 canonical Character Manifests, 100 Outfits + 100 Accessories + UI Themes catalog,
cosmetics asset_manifest.json, and updated source_game/manifest.json with honest status flags
and verified SHA-256 checksums for all real PNG assets on disk.
"""
import hashlib
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SG_ROOT = ROOT / "app" / "src" / "main" / "assets" / "source_game"
CHAR_DIR = SG_ROOT / "character"
COS_DIR = SG_ROOT / "cosmetics"
CHAR_DIR.mkdir(parents=True, exist_ok=True)
COS_DIR.mkdir(parents=True, exist_ok=True)


def file_meta(rel_path: str) -> tuple[bool, int, str]:
    p = SG_ROOT / rel_path
    if p.exists() and p.is_file():
        data = p.read_bytes()
        return True, len(data), hashlib.sha256(data).hexdigest()
    return False, 0, ""


# ---------------------------------------------------------------------------
# 1. character_manifest.json
# ---------------------------------------------------------------------------
base_views = [
    ("base_reference", "canonical_reference", "character/base/original_mascot_rgba.png", 512, 512, "Canonical reference silhouette with starter scarf & backpack"),
    ("base_clean", "neutral_clean", "character/base/base_clean.png", 512, 512, "Clean unclad front/3-4 base owl body for outfit & accessory layering"),
    ("view_three_quarter", "three_quarter", "character/base/view_three_quarter.png", 512, 512, "Three-quarter right-facing clean turnaround view"),
    ("view_side", "side_profile", "character/base/view_side.png", 512, 512, "Side profile clean turnaround view"),
    ("view_back", "back_view", "character/base/view_back.png", 512, 512, "Back clean turnaround view showing plumage and tail base"),
    ("part_left_wing", "modular_part", "character/base/part_left_wing.png", 256, 256, "Rigged left flipper-wing sprite"),
    ("part_right_wing", "modular_part", "character/base/part_right_wing.png", 256, 256, "Rigged right flipper-wing sprite"),
    ("part_feet", "modular_part", "character/base/part_feet.png", 256, 256, "Rigged two-toed orange feet sprite"),
    ("part_leaf", "modular_part", "character/base/part_leaf.png", 256, 256, "Rigged crown green sprout leaf sprite"),
    ("part_eyes_blink", "expression_part", "character/base/part_eyes_blink.png", 256, 256, "Closed curved blinking eye arc overlay"),
]

char_assets_list = []
for aid, role, rel, w, h, desc in base_views:
    exists, size_b, sha = file_meta(rel)
    char_assets_list.append({
        "asset_id": aid,
        "role": role,
        "path": rel,
        "width": w,
        "height": h,
        "description": desc,
        "has_alpha": True,
        "production_status": "PRODUCTION_READY" if exists else "MISSING",
        "size_bytes": size_b,
        "sha256": sha,
    })

character_manifest = {
    "schema_version": 2,
    "character_id": "VOCABLOOM_MASCOT_001",
    "name_th": "น้องนกฮูก VOCABLOOM",
    "name_en": "Vocabloom Owl",
    "species": "Chibi Owl Scholar-Explorer",
    "single_player_character_rule": True,
    "companion_avatar_allowed": False,
    "canonical_reference": "design/reference/mascot/original_mascot.png",
    "logical_canvas": {"width": 512, "height": 512, "ground_anchor_y": 0.88},
    "color_palette": {
        "primary_orange": "#F59E3D",
        "primary_highlight": "#FFC56E",
        "primary_shadow": "#D67624",
        "face_cream": "#FFF3E2",
        "belly_cream": "#F7DEC4",
        "lineart_brown": "#4A2312",
        "leaf_green": "#5F8D37",
        "leaf_highlight": "#89BA52",
        "beak_gold": "#FFB81C",
        "cheek_blush": "#FAD0C4",
        "starter_scarf_coral": "#EE5A28"
    },
    "default_equipment": {
        "NECK": "acc_neck_001",
        "BACK": "acc_back_001",
        "OUTFIT": "cos_outfit_001"
    },
    "layer_order": [
        {"z_order": 0, "layer": "GROUND_SHADOW"},
        {"z_order": 10, "layer": "AURA_BACK"},
        {"z_order": 20, "layer": "TRAIL_BACK"},
        {"z_order": 30, "layer": "BACK_ACCESSORY"},
        {"z_order": 40, "layer": "WINGS_BASE"},
        {"z_order": 50, "layer": "BODY_BASE"},
        {"z_order": 60, "layer": "OUTFIT_BODY"},
        {"z_order": 70, "layer": "BODY_ACCESSORY"},
        {"z_order": 80, "layer": "ARMS_BASE"},
        {"z_order": 90, "layer": "NECK_ACCESSORY"},
        {"z_order": 100, "layer": "HEAD_BASE"},
        {"z_order": 110, "layer": "EYES_EYEBROWS_MOUTH"},
        {"z_order": 120, "layer": "FACE_ACCESSORY"},
        {"z_order": 130, "layer": "HEADWEAR"},
        {"z_order": 140, "layer": "HANDHELD_OBJECT"},
        {"z_order": 150, "layer": "AURA_FRONT"},
        {"z_order": 160, "layer": "PARTICLES_AND_EMOTES"}
    ],
    "base_assets": char_assets_list,
}
(CHAR_DIR / "character_manifest.json").write_text(json.dumps(character_manifest, indent=2, ensure_ascii=False))

# ---------------------------------------------------------------------------
# 2. anchor_manifest.json (13 rig-calculated normalized anchors)
# ---------------------------------------------------------------------------
anchor_manifest = {
    "schema_version": 2,
    "character_id": "VOCABLOOM_MASCOT_001",
    "coordinate_space": "normalized_512",
    "anchors": [
        {"anchor_id": "ground_anchor", "parent_bone": "root_bone", "x": 0.50, "y": 0.89, "base_scale": 1.0, "notes": "Floor contact pivot for shadow, trails, walk bob"},
        {"anchor_id": "aura_anchor", "parent_bone": "root_bone", "x": 0.50, "y": 0.54, "base_scale": 1.05, "notes": "Surrounding aura rings and petal swirls"},
        {"anchor_id": "back_anchor", "parent_bone": "torso_bone", "x": 0.34, "y": 0.58, "base_scale": 0.50, "notes": "Behind-torso attachment for backpacks, wings, capes"},
        {"anchor_id": "body_anchor", "parent_bone": "torso_bone", "x": 0.50, "y": 0.68, "base_scale": 0.66, "notes": "Torso center for outfits, belts, honor sashes"},
        {"anchor_id": "neck_anchor", "parent_bone": "neck_bone", "x": 0.50, "y": 0.57, "base_scale": 0.42, "notes": "Collar curve for scarves, bowties, medallions"},
        {"anchor_id": "left_wing_anchor", "parent_bone": "left_arm_bone", "x": 0.25, "y": 0.65, "base_scale": 0.32, "notes": "Left shoulder wing pivot"},
        {"anchor_id": "right_wing_anchor", "parent_bone": "right_arm_bone", "x": 0.76, "y": 0.63, "base_scale": 0.32, "notes": "Right shoulder wing pivot"},
        {"anchor_id": "left_hand_anchor", "parent_bone": "left_arm_bone", "x": 0.21, "y": 0.69, "base_scale": 0.34, "notes": "Left flipper tip for dual-hand props"},
        {"anchor_id": "right_hand_anchor", "parent_bone": "right_arm_bone", "x": 0.79, "y": 0.66, "base_scale": 0.34, "notes": "Primary handheld prop tip (books, wands, lanterns)"},
        {"anchor_id": "face_anchor", "parent_bone": "head_bone", "x": 0.52, "y": 0.41, "base_scale": 0.38, "notes": "Eye bridge for glasses, monocles, visors, masks"},
        {"anchor_id": "forehead_anchor", "parent_bone": "head_bone", "x": 0.51, "y": 0.27, "base_scale": 0.40, "notes": "Forehead band / goggles rest"},
        {"anchor_id": "head_anchor", "parent_bone": "head_bone", "x": 0.50, "y": 0.18, "base_scale": 0.44, "notes": "Crown base for hats, crowns, helmets"},
        {"anchor_id": "leaf_anchor", "parent_bone": "leaf_sprout_bone", "x": 0.45, "y": 0.13, "base_scale": 0.22, "notes": "Green sprout leaf spring attachment & emote offset"},
        {"anchor_id": "emote_anchor", "parent_bone": "head_bone", "x": 0.78, "y": 0.18, "base_scale": 0.26, "notes": "Floating reaction emote bubble beside crown"},
    ],
}
(CHAR_DIR / "anchor_manifest.json").write_text(json.dumps(anchor_manifest, indent=2))

# ---------------------------------------------------------------------------
# 3. animation_manifest.json (18 states, 7-tier priority queue, 2 real sprite sheets)
# ---------------------------------------------------------------------------
idle_ok, idle_size, idle_sha = file_meta("character/animations/anim_idle_4x3.png")
react_ok, react_size, react_sha = file_meta("character/animations/anim_reactions_4x3.png")

animation_states_spec = [
    ("IDLE", True, 2400, 1, "anim_idle_4x3", list(range(0, 6)), 0.015, 1.5, 0.0, "NEUTRAL"),
    ("BLINK", False, 320, 1, "anim_idle_4x3", [6, 7, 8], 0.005, 0.5, 0.0, "BLINK"),
    ("LOOK_AROUND", False, 1400, 1, "anim_idle_4x3", [9, 10, 11], 0.010, 4.0, 0.0, "NEUTRAL"),
    ("HAPPY", False, 1200, 3, "anim_reactions_4x3", [0], 0.045, 5.0, -0.02, "HAPPY"),
    ("THINKING", True, 2000, 2, "anim_reactions_4x3", [1], 0.015, -6.0, 0.0, "THINKING"),
    ("READING", True, 2200, 2, "anim_reactions_4x3", [2], 0.012, 3.0, 0.0, "READING"),
    ("WALKING", True, 950, 2, "anim_reactions_4x3", [3], 0.032, 6.0, -0.01, "NEUTRAL"),
    ("JUMP", False, 900, 3, "anim_reactions_4x3", [4], 0.080, 3.0, -0.08, "HAPPY"),
    ("WAVE", False, 1100, 3, "anim_reactions_4x3", [5], 0.025, 4.0, 0.0, "HAPPY"),
    ("DANCE", True, 1100, 2, "anim_reactions_4x3", [6], 0.045, 8.0, -0.02, "HAPPY"),
    ("CELEBRATE", False, 1500, 4, "anim_reactions_4x3", [7], 0.065, 6.0, -0.05, "CELEBRATE"),
    ("CORRECT", False, 950, 3, "anim_reactions_4x3", [8], 0.055, 4.5, -0.03, "HAPPY"),
    ("WRONG", False, 950, 3, "anim_reactions_4x3", [9], 0.012, -7.0, 0.01, "SAD"),
    ("SAD", False, 1100, 3, "anim_reactions_4x3", [9], 0.010, -5.0, 0.015, "SAD"),
    ("SLEEP", True, 3200, 2, "anim_reactions_4x3", [10], 0.010, -2.0, 0.02, "SLEEP"),
    ("SURPRISE", False, 1000, 3, "anim_reactions_4x3", [11], 0.040, 2.0, -0.04, "SURPRISE"),
    ("LEVEL_UP", False, 1800, 6, "anim_reactions_4x3", [7], 0.075, 5.0, -0.07, "CELEBRATE"),
    ("RANK_UP", False, 2200, 7, "anim_reactions_4x3", [4, 7], 0.085, 6.0, -0.08, "CELEBRATE"),
    ("CUSTOM_POSE", True, 2000, 2, "anim_idle_4x3", [11], 0.020, 2.5, 0.0, "HAPPY"),
]

animation_manifest = {
    "schema_version": 2,
    "character_id": "VOCABLOOM_MASCOT_001",
    "sprite_sheets": [
        {
            "sheet_id": "anim_idle_4x3",
            "path": "character/animations/anim_idle_4x3.png",
            "cols": 4,
            "rows": 3,
            "frame_width": 256,
            "frame_height": 256,
            "total_frames": 12,
            "fps": 6,
            "production_status": "PRODUCTION_READY" if idle_ok else "MISSING",
            "size_bytes": idle_size,
            "sha256": idle_sha,
        },
        {
            "sheet_id": "anim_reactions_4x3",
            "path": "character/animations/anim_reactions_4x3.png",
            "cols": 4,
            "rows": 3,
            "frame_width": 256,
            "frame_height": 256,
            "total_frames": 12,
            "fps": 8,
            "production_status": "PRODUCTION_READY" if react_ok else "MISSING",
            "size_bytes": react_size,
            "sha256": react_sha,
        },
    ],
    "priority_tiers": [
        {"tier": 7, "name": "RANK_UP", "interruptible": False},
        {"tier": 6, "name": "LEVEL_UP", "interruptible_by": ["RANK_UP"]},
        {"tier": 5, "name": "ACHIEVEMENT", "interruptible_by": ["RANK_UP", "LEVEL_UP"]},
        {"tier": 4, "name": "MISSION_COMPLETE", "interruptible_by": ["RANK_UP", "LEVEL_UP", "ACHIEVEMENT"]},
        {"tier": 3, "name": "REACTION", "interruptible_by": ["RANK_UP", "LEVEL_UP", "ACHIEVEMENT", "MISSION_COMPLETE"]},
        {"tier": 2, "name": "CUSTOM_POSE", "interruptible": True},
        {"tier": 1, "name": "IDLE", "interruptible": True},
    ],
    "states": [
        {
            "state": st,
            "loop": loop,
            "duration_ms": dur,
            "priority": prio,
            "sheet_id": sheet,
            "frame_indices": frames,
            "rig_bob_amp": bob,
            "rig_tilt_deg": tilt,
            "rig_jump_y": jump_y,
            "expression": expr,
            "uses_base_rig_fallback": True,
        }
        for st, loop, dur, prio, sheet, frames, bob, tilt, jump_y, expr in animation_states_spec
    ],
}
(CHAR_DIR / "animation_manifest.json").write_text(json.dumps(animation_manifest, indent=2))

# ---------------------------------------------------------------------------
# 4. compatibility_manifest.json
# ---------------------------------------------------------------------------
compatibility_manifest = {
    "schema_version": 2,
    "character_id": "VOCABLOOM_MASCOT_001",
    "slots": [
        {"slot": "OUTFIT", "max_equipped": 1, "default_item_id": "cos_outfit_001", "z_order": 60, "anchor": "body_anchor"},
        {"slot": "HEADWEAR", "max_equipped": 1, "default_item_id": None, "z_order": 130, "anchor": "head_anchor"},
        {"slot": "FACE", "max_equipped": 1, "default_item_id": None, "z_order": 120, "anchor": "face_anchor"},
        {"slot": "NECK", "max_equipped": 1, "default_item_id": "acc_neck_001", "z_order": 90, "anchor": "neck_anchor"},
        {"slot": "BACK", "max_equipped": 1, "default_item_id": "acc_back_001", "z_order": 30, "anchor": "back_anchor"},
        {"slot": "HANDHELD", "max_equipped": 1, "default_item_id": None, "z_order": 140, "anchor": "right_hand_anchor"},
        {"slot": "BODY_ACCESSORY", "max_equipped": 1, "default_item_id": None, "z_order": 70, "anchor": "body_anchor"},
        {"slot": "AURA", "max_equipped": 1, "default_item_id": None, "z_order": 10, "anchor": "aura_anchor"},
        {"slot": "TRAIL", "max_equipped": 1, "default_item_id": None, "z_order": 20, "anchor": "ground_anchor"},
        {"slot": "EMOTE_POSE", "max_equipped": 1, "default_item_id": None, "z_order": 160, "anchor": "emote_anchor"},
        {"slot": "EMOTE", "max_equipped": 1, "default_item_id": None, "z_order": 160, "anchor": "emote_anchor"},
    ],
    "conflict_rules": [
        {
            "rule_id": "full_helmet_blocks_face_mask",
            "when_tag": "FULL_HELMET",
            "source_slot": "HEADWEAR",
            "conflicts_with_slot": "FACE",
            "conflicts_with_tags": ["BULKY_MASK", "VISOR"],
            "action": "AUTO_UNEQUIP_CONFLICTING",
            "hide_leaf_sprout": True,
        },
        {
            "rule_id": "cape_outfit_blocks_back_cape",
            "when_tag": "INTEGRATED_CAPE",
            "source_slot": "OUTFIT",
            "conflicts_with_slot": "BACK",
            "conflicts_with_tags": ["CAPE"],
            "action": "AUTO_UNEQUIP_CONFLICTING",
            "hide_leaf_sprout": False,
        },
        {
            "rule_id": "hood_hat_hides_leaf",
            "when_tag": "COVERS_CROWN",
            "source_slot": "HEADWEAR",
            "conflicts_with_slot": None,
            "conflicts_with_tags": [],
            "action": "OCCLUDE_LEAF",
            "hide_leaf_sprout": True,
        },
        {
            "rule_id": "two_handed_prop_arm_override",
            "when_tag": "BOTH_HANDS",
            "source_slot": "HANDHELD",
            "conflicts_with_slot": None,
            "conflicts_with_tags": [],
            "action": "ARM_MODE_DUAL_HOLD",
            "hide_leaf_sprout": False,
        },
    ],
}
(CHAR_DIR / "compatibility_manifest.json").write_text(json.dumps(compatibility_manifest, indent=2))

# ---------------------------------------------------------------------------
# 5. Catalog Generation: 100 Outfits + 100 Accessories + 1,000 UI/Scene Themes = 1,200 items (NO COMPANION!)
# ---------------------------------------------------------------------------
OUTFIT_CATEGORIES = [
    ("ADVENTURE_EXPLORER", "ผจญภัยและนักสำรวจ", "Adventure & Explorer", "#EE5A28", "#FFE3D4", [
        ("Trailblazer Explorer Poncho", "เสื้อคลุมนักสำรวจทางไกล"),
        ("Safari Khaki Vest", "เสื้อกั๊กซาฟารีสีทราย"),
        ("Mountaineer Parka", "เสื้อกันหนาวนักปีนเขา"),
        ("Pirate Captain Coat", "เสื้อคลุมกัปตันโจรสลัด"),
        ("Desert Nomad Tunic", "เสื้อนักเดินทางทะเลทราย"),
        ("Jungle Scout Uniform", "ชุดลูกเสือผจญภัยป่าลึก"),
        ("Polar Fur Anorak", "ชุดขนสัตว์ขั้วโลกเหนือ"),
        ("Deep-Sea Diver Suit", "ชุดนักประดาน้ำลึก"),
        ("Canyon Ranger Jacket", "แจ็กเก็ตผู้พิทักษ์แคนยอน"),
        ("Sky-Ship Aviator Suit", "ชุดนักบินเรือเหาะฟ้า"),
    ]),
    ("FANTASY_MAGIC", "แฟนตาซีและเวทมนตร์", "Fantasy & Magic", "#6B3FA0", "#ECE0FF", [
        ("Apprentice Starry Robe", "เสื้อคลุมจอมเวทฝึกหัด"),
        ("Forest Druid Cloak", "ผ้าคลุมดรูอิดแห่งพงไพร"),
        ("Arcane Wizard Robe", "เสื้อคลุมจอมเวทอักขระทอง"),
        ("Potion Alchemist Apron", "ผ้ากันเปื้อนนักปรุงยา"),
        ("Moonlight Witch Cape", "ผ้าคลุมแม่มดแสงจันทร์"),
        ("Runic Battlemage Coat", "เสื้อคลุมนักรบเวทมนตร์"),
        ("Fairy Blossom Tunic", "ชุดภูตบุปผาเรืองแสง"),
        ("Crystal Seer Mantle", "ผ้าคลุมผู้หยั่งรู้ผลึก"),
        ("Chrono-Mage Garb", "อาภรณ์จอมเวทกาลเวลา"),
        ("Celestial Oracle Robe", "ชุดมหาพยากรณ์แห่งดวงดาว"),
    ]),
    ("ROYAL_NOBLE", "ราชวงศ์และขุนนาง", "Royal & Noble", "#1B3B6F", "#FFF1D0", [
        ("Velvet Squire Tunic", "เสื้อกำมะหยี่อัศวินฝึกหัด"),
        ("Courtyard Herald Tabard", "เสื้อคลุมผู้ประกาศราชสำนัก"),
        ("Royal Scholar Coat", "เสื้อคลุมราชบัณฑิตกำมะหยี่"),
        ("Noble Waltz Tailcoat", "ทักซิโด้ขุนนางเต้นรำ"),
        ("Velvet Duchess Gown", "ชุดราตรีกำมะหยี่หรูหรา"),
        ("Golden Paladin Surcoat", "เกราะผ้าคลุมอัศวินทองคำ"),
        ("Imperial Admiral Coat", "เสื้อคลุมจอมพลจักรวรรดิ"),
        ("Crown Regent Mantle", "ผ้าคลุมผู้สำเร็จราชการ"),
        ("Sovereign Velvet Cape", "ผ้าคลุมราชันย์ขลิบทอง"),
        ("Diamond Monarch Regalia", "ฉลองพระองค์เพชรมงกุฎ"),
    ]),
    ("NATURE_ELEMENTAL", "ธรรมชาติและธาตุ", "Nature & Elemental", "#4C8C57", "#E4F5E5", [
        ("Sprout Gardener Overalls", "เอี๊ยมชาวสวนดอกไม้"),
        ("Moss Woodland Tunic", "ชุดมอสส์แห่งป่าใหญ่"),
        ("Raindrop Leaf Cape", "ผ้าคลุมใบไม้หยาดฝน"),
        ("Sunpetal Blossom Dress", "ชุดกลีบดอกทานตะวัน"),
        ("Tidal Wave Kimono", "กิโมโนเกลียวคลื่นสมุทร"),
        ("Zephyr Cloud Robe", "เสื้อคลุมสายลมปุยเมฆ"),
        ("Amber Autumn Sweater", "ไหมพรมใบไม้ร่วงสีอำพัน"),
        ("Frost Crystal Coat", "เสื้อคลุมผลึกน้ำแข็ง"),
        ("Ember Flame Haori", "ฮาโอริเปลวเพลิงอบอุ่น"),
        ("Aurora Spirit Garment", "อาภรณ์แสงเหนือเรืองรอง"),
    ]),
    ("SPACE_GALAXY", "อวกาศและกาแล็กซี", "Space & Galaxy", "#58A6FF", "#E5F2FF", [
        ("Cadet Flight Suit", "ชุดนักบินอวกาศฝึกหัด"),
        ("Orbital EVA Spacesuit", "ชุดอวกาศเดินวงโคจร"),
        ("Starlight Pilot Jacket", "แจ็กเก็ตนักบินแสงดาว"),
        ("Nebula Explorer Suit", "ชุดสำรวจเนบิวลา"),
        ("Lunar Rover Jumpsuit", "ชุดปฏิบัติการดวงจันทร์"),
        ("Comet Racer Armor", "เกราะนักแข่งดาวหาง"),
        ("Saturn Ring Mantle", "ผ้าคลุมวงแหวนดาวเสาร์"),
        ("Pulsar Tech-Robe", "เสื้อคลุมพลังงานพัลซาร์"),
        ("Black-Hole Void Cloak", "ผ้าคลุมห้วงอวกาศมืด"),
        ("Cosmic Guardian Exo-Suit", "เกราะผู้พิทักษ์จักรวาล"),
    ]),
    ("SCIENCE_TECH", "วิทยาศาสตร์และเทคโนโลยี", "Science & Technology", "#20B2AA", "#E0FAF8", [
        ("Junior Lab Coat", "เสื้อกาวน์นักวิทย์น้อย"),
        ("Steampunk Brass Vest", "เสื้อกั๊กเฟืองทองเหลือง"),
        ("Robotics Tinkerer Apron", "ผ้ากันเปื้อนนักประดิษฐ์"),
        ("Cyber Neon Hoodie", "ฮู้ดดี้ไซเบอร์นีออน"),
        ("Holo-Coder Jacket", "แจ็กเก็ตโปรแกรมเมอร์"),
        ("Quantum Physicist Coat", "เสื้อคลุมนักฟิสิกส์ควอนตัม"),
        ("Bio-Botanist Suit", "ชุดนักพฤกษศาสตร์ชีวภาพ"),
        ("Mecha Wing Frame", "โครงชุดกลไกปีกเหล็ก"),
        ("Nanotech Circuit Suit", "ชุดวงจรนาโนเทคโนโลยี"),
        ("Hologram Architect Robe", "เสื้อคลุมสถาปนิกโฮโลแกรม"),
    ]),
    ("ACADEMIC_SCHOLAR", "วิชาการและบัณฑิต", "Academic & Scholar", "#8B2635", "#F9EDE4", [
        ("Prep Academy Blazer", "เบลเซอร์นักเรียนดีเด่น"),
        ("Academic Library Cardigan", "คาร์ดิแกนบรรณารักษ์"),
        ("Oxford Tweed Suit", "สูททวีดบัณฑิตอ็อกซ์ฟอร์ด"),
        ("Grammar Prefect Uniform", "เครื่องแบบหัวหน้าห้องภาษา"),
        ("Debate Club Tailcoat", "ชุดชมรมโต้วาที"),
        ("Classics Professor Robe", "เสื้อคลุมศาสตราจารย์"),
        ("Calligraphy Kimono", "กิโมโนนักคัดลายมือ"),
        ("Honor Roll Sweater-Vest", "เสื้อกั๊กไหมพรมเกียรตินิยม"),
        ("Valedictorian Gown", "ชุดครุยบัณฑิตเกียรตินิยม"),
        ("Dean's Ceremonial Robe", "ฉลองครุยคณบดีทองคำ"),
    ]),
    ("SEASONAL_FESTIVAL", "เทศกาลและฤดูกาล", "Seasonal & Festival", "#E65C4F", "#FFEAE6", [
        ("Songkran Floral Shirt", "เสื้อลายดอกเทศกาลสงกรานต์"),
        ("Loy Krathong Thai Silk", "ชุดผ้าไหมไทยลอยกระทง"),
        ("Cozy Winter Knit", "สเวตเตอร์ถักฤดูหนาว"),
        ("Cherry Blossom Yukata", "ยูกาตะซากุระบาน"),
        ("Lantern Tangzhuang", "ชุดจีนเทศกาลโคมไฟ"),
        ("Autumn Harvest Flannel", "เสื้อลายสก็อตเก็บเกี่ยว"),
        ("Pumpkin Trickster Cape", "ผ้าคลุมฟักทองฮาโลวีน"),
        ("Snowman Pom-Pom Coat", "เสื้อโค้ทตุ๊กตาหิมะ"),
        ("New Year Sparkle Tux", "สูทประกายแสงปีใหม่"),
        ("Summer Beach Aloha", "เสื้อฮาวายรับลมร้อน"),
    ]),
    ("MYTHICAL_LEGENDARY", "ตำนานและเทพนิยาย", "Mythical & Legendary", "#E88725", "#FFF0D6", [
        ("Griffin Rider Armor", "เกราะอัศวินขี่กริฟฟิน"),
        ("Phoenix Feather Mantle", "ผ้าคลุมขนนกฟีนิกซ์"),
        ("Kitsune Shrine Robe", "ชุดศาลเจ้าจิ้งจอกเก้าหาง"),
        ("Valkyrie Winged Mail", "เกราะปีกเทพธิดาวัลคีรี"),
        ("Dragonscale Tunic", "ชุดเกล็ดมังกรโบราณ"),
        ("Pegasus Cloud Armor", "เกราะเพกาซัสแห่งสวรรค์"),
        ("Thunderbird Cloak", "ผ้าคลุมวิหคสายฟ้า"),
        ("Unicorn Starlight Robe", "ชุดคลุมยูนิคอร์นแสงดาว"),
        ("Leviathan Tide Scale", "เกราะเกล็ดมังกรสมุทร"),
        ("Eternal Sun-Bird Regalia", "ฉลององค์สุริยปักษา"),
    ]),
    ("CREATIVE_SPECIAL", "สร้างสรรค์และพิเศษ", "Creative & Special", "#D65D7A", "#FFE6EE", [
        ("Pastel Painter Smock", "เสื้อคลุมจิตรกรสีพาสเทล"),
        ("Lo-Fi Musician Hoodie", "ฮู้ดดี้นักดนตรีชิลๆ"),
        ("Pastry Chef Apron", "ชุดเชฟขนมอบแสนอร่อย"),
        ("Origami Paper Tunic", "ชุดพับกระดาษโอริกามิ"),
        ("Clay Sculptor Overalls", "เอี๊ยมนักปั้นดินเผา"),
        ("Cozy Pajama Onesie", "ชุดนอนแสนอบอุ่น"),
        ("Retro Pixel Bomber", "แจ็กเก็ตเรโทรพิกเซล"),
        ("Tea-Ceremony Robe", "ชุดพิธีชงชาสงบใจ"),
        ("Stained-Glass Cloak", "ผ้าคลุมกระจกสีวิจิตร"),
        ("Golden Director Suit", "สูทผู้กำกับทองคำ"),
    ]),
]

# Real PNG mapping for Outfits (keyed by index 1..100)
REAL_OUTFIT_PNG = {
    1: "cosmetics/outfits/outfit_adv_001.png",
    13: "cosmetics/outfits/outfit_fan_003.png",
    23: "cosmetics/outfits/outfit_roy_003.png",
    31: "cosmetics/outfits/outfit_nat_001.png",
    41: "cosmetics/outfits/outfit_spc_001.png",
    62: "cosmetics/outfits/outfit_aca_002.png",
    82: "cosmetics/outfits/outfit_myt_002.png",
}

ITEMS = []
EQUIPMENT_MANIFEST_ITEMS = []

# Keep exact milestone IDs from GamificationEngine.kt:
# 1, 11, 26, 41, 56, 71, 86, 100
MILESTONE_FREE_OUTFITS = {1, 11, 26, 41, 56, 71, 86, 100}

idx = 1
for cat_idx, (cat_key, cat_th, cat_en, accent, sec, concepts) in enumerate(OUTFIT_CATEGORIES):
    for sub_idx, (en_name, th_name) in enumerate(concepts):
        item_id = f"cos_outfit_{idx:03d}"
        rarity = (
            "LEGENDARY" if idx == 100 or sub_idx == 9 else
            "EPIC" if sub_idx >= 7 else
            "RARE" if sub_idx >= 4 else
            "UNCOMMON" if sub_idx >= 2 else
            "COMMON"
        )
        unlock_lvl = 1 if idx == 1 else min(98, ((idx - 1) // 2) + 1)
        is_free = idx == 1 or idx in MILESTONE_FREE_OUTFITS
        price = 0 if idx == 1 else (0 if idx in MILESTONE_FREE_OUTFITS else 120 + idx * 18)
        acq = "STARTER_FREE" if idx == 1 else ("LEVEL_MILESTONE" if idx in MILESTONE_FREE_OUTFITS else "SHOP")

        png_rel = REAL_OUTFIT_PNG.get(idx, "")
        has_real, sz, sha = file_meta(png_rel) if png_rel else (False, 0, "")
        prev_rel = f"cosmetics/previews/{Path(png_rel).name}" if has_real else ""
        prod_status = "PRODUCTION_READY" if has_real else "GENERATION_PENDING"

        tags = ["INTEGRATED_CAPE"] if ("Cape" in en_name or "Mantle" in en_name or "Cloak" in en_name) else ["TAILORED_GARMENT"]

        ITEMS.append({
            "item_id": item_id,
            "name_th": th_name,
            "name_en": en_name,
            "category": "OUTFIT",
            "sub_category": cat_key,
            "slot": "OUTFIT",
            "is_mascot_equipment": True,
            "description_th": f"ชุดคอสเมติกสำหรับน้องนกฮูกหมวด {cat_th}",
            "description_en": f"Mascot outfit in the {cat_en} collection",
            "theme": cat_key,
            "rarity": rarity,
            "price_coins": price,
            "unlock_level": unlock_lvl,
            "asset_reference": png_rel or f"vector://outfit/{item_id}",
            "preview_asset": prev_rel or f"vector://preview/{item_id}",
            "animation_reference": "character/animations/anim_idle_4x3.png",
            "audio_reference": "ui_equip",
            "animation_type": "RIG_ATTACHED",
            "animation_duration_ms": 900,
            "acquisition_method": acq,
            "release_version": "3.0.0",
            "availability_state": "AVAILABLE",
            "production_status": prod_status,
            "module_id": "source_game_cosmetics",
            "accent_hex": accent,
            "secondary_hex": sec,
            "z_order": 60,
            "attachment_anchor": "body_anchor",
            "compatibility_tags": tags,
        })

        EQUIPMENT_MANIFEST_ITEMS.append({
            "item_id": item_id,
            "slot": "OUTFIT",
            "sub_category": cat_key,
            "name_en": en_name,
            "name_th": th_name,
            "layer": "OUTFIT_BODY",
            "z_order": 60,
            "attachment_anchors": ["body_anchor"],
            "sprite_path": png_rel,
            "preview_path": prev_rel,
            "uses_base_rig_fallback": True,
            "compatibility_tags": tags,
            "production_status": prod_status,
            "size_bytes": sz,
            "sha256": sha,
        })
        idx += 1

# ---------------------------------------------------------------------------
# 100 Accessories (HEADWEAR: 20, FACE: 15, NECK: 15, BACK: 15, HANDHELD: 15, BODY_ACCESSORY: 10, SPECIAL: 10)
# ---------------------------------------------------------------------------
ACCESSORY_GROUPS = [
    ("HEADWEAR", "HEADWEAR", "head_anchor", 130, "#F5B041", "#FFF3D6", [
        ("acc_head_001", "Explorer Pith Helmet", "หมวกนักสำรวจคลาสสิก", "cosmetics/accessories/acc_head_001.png", ["HAT"]),
        ("acc_head_002", "Pointed Star Wizard Hat", "หมวกจอมเวทดวงดาว", "cosmetics/accessories/acc_head_002.png", ["HAT", "COVERS_CROWN"]),
        ("acc_head_003", "Royal Gold Crown", "มงกุฎทองคำอัญมณี", "cosmetics/accessories/acc_head_003.png", ["CROWN"]),
        ("acc_head_004", "Astro Space Helmet", "หมวกนักบินอวกาศแก้วใส", "", ["FULL_HELMET", "COVERS_CROWN"]),
        ("acc_head_005", "Scholar Mortarboard", "หมวกรับปริญญาบัณฑิต", "", ["HAT"]),
        ("acc_head_006", "Spring Blossom Pin", "กิ๊บดอกไม้ผลิบาน", "", ["LIGHT_CLIP"]),
        ("acc_head_007", "Artist Velvet Beret", "หมวกเบเร่ต์ศิลปิน", "", ["HAT"]),
        ("acc_head_008", "Aviator Pilot Cap", "หมวกนักบินพร้อมแว่นคาด", "", ["HAT", "COVERS_CROWN"]),
        ("acc_head_009", "Chef Tall Toque", "หมวกเชฟทรงสูง", "", ["HAT"]),
        ("acc_head_010", "Forest Leaf Hood", "ฮู้ดใบไม้เขียว", "", ["HOOD", "COVERS_CROWN"]),
        ("acc_head_011", "Cat-Ear Headphones", "หูฟังหูแมวสไตล์เทค", "", ["HEADBAND"]),
        ("acc_head_012", "Laurel Victory Wreath", "ช่อมะกอกแห่งชัยชนะ", "", ["CROWN"]),
        ("acc_head_013", "Winter Pom-Pom Beanie", "หมวกไหมพรมปอมปอม", "", ["HAT", "COVERS_CROWN"]),
        ("acc_head_014", "Steampunk Top Hat", "หมวกทรงสูงสตีมพังก์", "", ["HAT"]),
        ("acc_head_015", "Pirate Tricorne Hat", "หมวกกัปตันโจรสลัด", "", ["HAT"]),
        ("acc_head_016", "Celestial Halo Ring", "วงแหวนแสงศักดิ์สิทธิ์", "", ["HALO"]),
        ("acc_head_017", "Knight Plumed Helm", "หมวกเกราะอัศวินขนนก", "", ["FULL_HELMET", "COVERS_CROWN"]),
        ("acc_head_018", "Straw Sun Hat", "หมวกฟางรับลมร้อน", "", ["HAT"]),
        ("acc_head_019", "Kitsune Festival Mask-Band", "หน้ากากจิ้งจอกคาดหน้าผาก", "", ["HEADBAND"]),
        ("acc_head_020", "Sovereign Archmage Tiara", "รัดเกล้าจอมเวทสูงสุด", "", ["CROWN"]),
    ]),
    ("FACE", "HEADWEAR", "face_anchor", 120, "#7C5230", "#E8F4FA", [
        ("acc_face_001", "Round Scholar Glasses", "แว่นตากลมบัณฑิต", "cosmetics/accessories/acc_face_001.png", ["GLASSES"]),
        ("acc_face_002", "Brass Monocle", "แว่นตาข้างเดียวทองเหลือง", "cosmetics/accessories/acc_face_002.png", ["MONOCLE"]),
        ("acc_face_003", "Cyber Neon Visor", "แว่นตาดิจิทัลไซเบอร์", "", ["VISOR"]),
        ("acc_face_004", "Star Cheek Stickers", "สติกเกอร์แก้มรูปดาว", "", ["CHEEK_DECAL"]),
        ("acc_face_005", "Heart Blush Stickers", "สติกเกอร์แก้มหัวใจ", "", ["CHEEK_DECAL"]),
        ("acc_face_006", "Masquerade Half-Mask", "หน้ากากงานเต้นรำ", "", ["BULKY_MASK"]),
        ("acc_face_007", "Brass Aviator Goggles", "แว่นตานักสำรวจลม", "", ["VISOR"]),
        ("acc_face_008", "Half-Rim Reading Frames", "แว่นอ่านหนังสือครึ่งกรอบ", "", ["GLASSES"]),
        ("acc_face_009", "Hero Leaf Bandage", "พลาสเตอร์แก้มนักผจญภัย", "", ["CHEEK_DECAL"]),
        ("acc_face_010", "Summer Star Shades", "แว่นกันแดดทรงเก๋", "", ["GLASSES"]),
        ("acc_face_011", "Sparkle Mustache", "หนวดสุภาพบุรุษจอมปราชญ์", "", ["FACE_DECAL"]),
        ("acc_face_012", "Alchemist Lens Loupe", "แว่นขยายนักเล่นแร่", "", ["VISOR"]),
        ("acc_face_013", "Frost Crystal Face-Paint", "ลวดลายผลึกน้ำแข็ง", "", ["CHEEK_DECAL"]),
        ("acc_face_014", "Holo Translator Eyepiece", "จอมองภาพนักแปลภาษา", "", ["VISOR"]),
        ("acc_face_015", "Royal Golden Mask", "หน้ากากทองคำราชสำนัก", "", ["BULKY_MASK"]),
    ]),
    ("NECK", "HEADWEAR", "neck_anchor", 90, "#EE5A28", "#FFE5DA", [
        ("acc_neck_001", "Starter Coral Scarf", "ผ้าพันคอสีส้มแดงคู่ใจ", "cosmetics/accessories/acc_neck_001.png", ["SCARF"]),
        ("acc_neck_002", "Red Scholar Bowtie", "โบไทสีแดงบัณฑิต", "cosmetics/accessories/acc_neck_002.png", ["BOWTIE"]),
        ("acc_neck_003", "Golden Compass Pendant", "จี้เข็มทิศทองคำ", "", ["PENDANT"]),
        ("acc_neck_004", "Champion Gold Medallion", "เหรียญเกียรติยศทองคำ", "", ["PENDANT"]),
        ("acc_neck_005", "Cozy Plaid Muffler", "ผ้าพันคอไหมพรมลายสก็อต", "", ["SCARF"]),
        ("acc_neck_006", "Royal Silk Cravat", "ผ้าผูกคอไหมราชสำนัก", "", ["TIE"]),
        ("acc_neck_007", "Tropical Flower Lei", "พวงมาลัยดอกไม้สดใส", "", ["COLLAR"]),
        ("acc_neck_008", "Jingle Gold Bell Collar", "ปลอกคอกระดิ่งทอง", "", ["COLLAR"]),
        ("acc_neck_009", "Emerald Brooch Ribbon", "โบว์เข็มกลัดมรกต", "", ["BOWTIE"]),
        ("acc_neck_010", "Starlight Choker", "สร้อยคอแสงดารา", "", ["PENDANT"]),
        ("acc_neck_011", "Academy Striped Necktie", "เนกไทลายทางนักเรียน", "", ["TIE"]),
        ("acc_neck_012", "Alchemist Vial Necklace", "สร้อยขวดยานำโชค", "", ["PENDANT"]),
        ("acc_neck_013", "Winter Fluffy Collar", "ปกคอขนปุยกันหนาว", "", ["SCARF"]),
        ("acc_neck_014", "Pearl Ribbon Ruff", "ปกคอจีบประดับมุก", "", ["COLLAR"]),
        ("acc_neck_015", "Astral Rune Torc", "สร้อยคออักขระเวท", "", ["PENDANT"]),
    ]),
    ("BACK", "HEADWEAR", "back_anchor", 30, "#8E522B", "#E8F8FF", [
        ("acc_back_001", "Explorer Bedroll Backpack", "เป้เดินทางผูกผ้าห่มม้วน", "cosmetics/accessories/acc_back_001.png", ["BACKPACK"]),
        ("acc_back_002", "Crystal Fairy Wings", "ปีกนางฟ้าคริสตัลใส", "cosmetics/accessories/acc_back_002.png", ["WINGS"]),
        ("acc_back_003", "Crimson Hero Mini Cape", "ผ้าคลุมฮีโร่สีแดง", "cosmetics/accessories/acc_back_003.png", ["CAPE"]),
        ("acc_back_004", "Rocket Explorer Jetpack", "เจ็ตแพ็กนักบินอวกาศ", "", ["PACK"]),
        ("acc_back_005", "Leather Book Satchel", "กระเป๋าสะพายสมุดบันทึก", "", ["BACKPACK"]),
        ("acc_back_006", "Angel Feather Wings", "ปีกขนนกสีขาวบริสุทธิ์", "", ["WINGS"]),
        ("acc_back_007", "Monarch Butterfly Wings", "ปีกผีเสื้อลายสีส้มทอง", "", ["WINGS"]),
        ("acc_back_008", "Ancient Scroll Quiver", "กระบอกคัมภีร์โบราณ", "", ["PACK"]),
        ("acc_back_009", "Clockwork Brass Key", "ไขลานทองเหลือง", "", ["MECHANICAL"]),
        ("acc_back_010", "Dragon Ember Wings", "ปีกมังกรเพลิง", "", ["WINGS"]),
        ("acc_back_011", "Starry Velvet Cloak", "ผ้าคลุมกำมะหยี่ประดับดาว", "", ["CAPE"]),
        ("acc_back_012", "Botanist Flower Basket", "ตะกร้าดอกไม้เก็บคำศัพท์", "", ["BACKPACK"]),
        ("acc_back_013", "Cyber Hologram Wings", "ปีกโฮโลแกรมไซเบอร์", "", ["WINGS"]),
        ("acc_back_014", "Acoustic Mini Guitar", "กีตาร์โปร่งสะพายหลัง", "", ["PACK"]),
        ("acc_back_015", "Phoenix Radiant Mantle", "ผ้าคลุมแสงฟีนิกซ์", "", ["CAPE"]),
    ]),
    ("HANDHELD", "HEADWEAR", "right_hand_anchor", 140, "#46B3E6", "#FFF5D6", [
        ("acc_hand_001", "Open Dictionary Tome", "คัมภีร์พจนานุกรมเรืองแสง", "cosmetics/accessories/acc_hand_001.png", ["BOTH_HANDS", "BOOK"]),
        ("acc_hand_002", "Crystal Star Wand", "คทาผลึกดาวเวทมนตร์", "cosmetics/accessories/acc_hand_002.png", ["WAND"]),
        ("acc_hand_003", "Brass Magnifying Glass", "แว่นขยายนักสืบคำศัพท์", "", ["TOOL"]),
        ("acc_hand_004", "Golden Feather Quill", "ปากกาขนนกทองคำ", "", ["TOOL"]),
        ("acc_hand_005", "Warm Brass Mini Lantern", "ตะเกียงทองเหลืองอบอุ่น", "cosmetics/accessories/acc_hand_005.png", ["LANTERN"]),
        ("acc_hand_006", "Vocabloom Trophy Cup", "ถ้วยรางวัลผู้พิชิต", "", ["TROPHY"]),
        ("acc_hand_007", "Explorer Brass Telescope", "กล้องส่องทางไกลทองเหลือง", "", ["TOOL"]),
        ("acc_hand_008", "Artist Wooden Palette", "จานสีศิลปิน", "", ["BOTH_HANDS"]),
        ("acc_hand_009", "Druid Oak Staff", "ไม้เท้าพฤกษา", "", ["STAFF"]),
        ("acc_hand_010", "Origami Paper Airplane", "เครื่องบินกระดาษสื่อสาร", "", ["PROP"]),
        ("acc_hand_011", "Glowing Potion Flask", "ขวดน้ำยาเรืองแสง", "", ["PROP"]),
        ("acc_hand_012", "Scroll of Wisdom", "ม้วนคัมภีร์ปัญญา", "", ["PROP"]),
        ("acc_hand_013", "Compass Map Folio", "แผนที่ขุมทรัพย์ภาษา", "", ["BOTH_HANDS"]),
        ("acc_hand_014", "Rainbow Pinwheel", "กังหันลมสีรุ้ง", "", ["PROP"]),
        ("acc_hand_015", "Astral Star Globe", "ลูกแก้วจำลองดวงดาว", "", ["PROP"]),
    ]),
    ("BODY_ACCESSORY", "HEADWEAR", "body_anchor", 70, "#9E5B32", "#FFF0D6", [
        ("acc_body_001", "Explorer Leather Utility Belt", "เข็มขัดหนังนักผจญภัย", "cosmetics/accessories/acc_body_001.png", ["WAIST_BELT"]),
        ("acc_body_002", "Crimson Gold Honor Sash", "สายสะพายเกียรติยศขลิบทอง", "cosmetics/accessories/acc_body_002.png", ["CHEST_SASH"]),
        ("acc_body_003", "Gold Star Lapel Pin", "เข็มกลัดดาวทองเกียรติยศ", "", ["CHEST_BADGE"]),
        ("acc_body_004", "Alchemist Potion Bandolier", "สายสะพายขวดยาเล็ก", "", ["CHEST_SASH"]),
        ("acc_body_005", "Owl Crest Shoulder Pauldron", "เกราะไหล่ตรานกฮูก", "", ["SHOULDER"]),
        ("acc_body_006", "Silk Ribbon Waistband", "ผ้าคาดเอวริบบิ้นไหม", "", ["WAIST_BELT"]),
        ("acc_body_007", "Brass Pocket Watch Chain", "สายสร้อยนาฬิกาพก", "", ["CHEST_BADGE"]),
        ("acc_body_008", "Botanist Flower Corsage", "เข็มกลัดดอกไม้ติดอก", "", ["CHEST_BADGE"]),
        ("acc_body_009", "Scholar Merit Medal", "เหรียญตราเรียนดี", "", ["CHEST_BADGE"]),
        ("acc_body_010", "Royal Gold Waist Cord", "เชือกถักทองคาดเอว", "", ["WAIST_BELT"]),
    ]),
    ("AURA", "AURA_TRAIL", "aura_anchor", 10, "#EAB64D", "#FFF7D6", [
        ("acc_aura_001", "Golden Sparkles Aura", "ออร่าประกายดาวทองคำ", "cosmetics/effects/acc_aura_001.png", ["AURA_RING"]),
        ("acc_aura_002", "Cherry Blossom Petals Aura", "ออร่ากลีบซากุระร่ายรำ", "cosmetics/effects/acc_aura_002.png", ["AURA_RING"]),
        ("acc_aura_003", "Arcane Rune Halo", "วงแหวนอักขระเวทมนตร์", "cosmetics/effects/acc_aura_003.png", ["AURA_RING"]),
        ("acc_aura_004", "Galaxy Starlight Orbit", "วงโคจรหมู่ดาวกาแล็กซี", "", ["AURA_RING"]),
    ]),
    ("TRAIL", "AURA_TRAIL", "ground_anchor", 20, "#FF7695", "#E0F7FA", [
        ("acc_trail_001", "Rainbow Stardust Trail", "เส้นแสงละอองดาวสีรุ้ง", "cosmetics/effects/acc_trail_001.png", ["TRAIL_RIBBON"]),
        ("acc_trail_002", "Green Leaf Flutter Trail", "เส้นทางใบไม้ปลิวไสว", "", ["TRAIL_PARTICLE"]),
        ("acc_trail_003", "Pixel Star Spark Trail", "เส้นแสงดาวพิกเซล", "", ["TRAIL_PARTICLE"]),
    ]),
    ("EMOTE", "EMOTE_POSE", "emote_anchor", 160, "#FF6B8B", "#FFF4D9", [
        ("acc_emote_001", "Heart Bloom Emote", "อีโมตหัวใจเบ่งบาน", "cosmetics/effects/acc_emote_001.png", ["EMOTE_ICON"]),
        ("acc_emote_002", "Eureka Lightbulb Emote", "อีโมตปิ๊งไอเดียสว่างวาบ", "cosmetics/effects/acc_emote_002.png", ["EMOTE_ICON"]),
        ("acc_emote_003", "Golden Fanfare Emote", "อีโมตถ้วยชัยชนะเฉลิมฉลอง", "cosmetics/effects/acc_emote_003.png", ["EMOTE_ICON"]),
    ]),
]

acc_counter = 0
for slot_name, cat_name, anchor, z_ord, accent, sec, entries in ACCESSORY_GROUPS:
    for g_idx, (item_id, en_name, th_name, png_rel, tags) in enumerate(entries):
        acc_counter += 1
        has_real, sz, sha = file_meta(png_rel) if png_rel else (False, 0, "")
        prev_rel = f"cosmetics/previews/{Path(png_rel).name}" if has_real else ""
        prod_status = "PRODUCTION_READY" if has_real else "GENERATION_PENDING"
        is_starter = item_id in {"acc_neck_001", "acc_back_001"}
        rarity = "COMMON" if is_starter else ("LEGENDARY" if g_idx >= len(entries) - 2 else ("RARE" if g_idx >= 4 else "UNCOMMON"))
        price = 0 if is_starter else 90 + acc_counter * 14
        unlock_lvl = 1 if (is_starter or has_real) else min(90, 2 + acc_counter // 2)

        ITEMS.append({
            "item_id": item_id,
            "name_th": th_name,
            "name_en": en_name,
            "category": cat_name,
            "sub_category": slot_name,
            "slot": slot_name,
            "is_mascot_equipment": True,
            "description_th": f"เครื่องประดับมาสคอตช่อง {slot_name.lower()}",
            "description_en": f"Mascot {slot_name.lower().replace('_', ' ')} accessory",
            "theme": slot_name,
            "rarity": rarity,
            "price_coins": price,
            "unlock_level": unlock_lvl,
            "asset_reference": png_rel or f"vector://accessory/{item_id}",
            "preview_asset": prev_rel or f"vector://preview/{item_id}",
            "animation_reference": "character/animations/anim_idle_4x3.png",
            "audio_reference": "ui_equip",
            "animation_type": "ANCHOR_SYNC",
            "animation_duration_ms": 800,
            "acquisition_method": "STARTER_FREE" if is_starter else "SHOP",
            "release_version": "3.0.0",
            "availability_state": "AVAILABLE",
            "production_status": prod_status,
            "module_id": "source_game_cosmetics",
            "accent_hex": accent,
            "secondary_hex": sec,
            "z_order": z_ord,
            "attachment_anchor": anchor,
            "compatibility_tags": tags,
        })

        EQUIPMENT_MANIFEST_ITEMS.append({
            "item_id": item_id,
            "slot": slot_name,
            "sub_category": slot_name,
            "name_en": en_name,
            "name_th": th_name,
            "layer": f"{slot_name}_LAYER",
            "z_order": z_ord,
            "attachment_anchors": [anchor],
            "sprite_path": png_rel,
            "preview_path": prev_rel,
            "uses_base_rig_fallback": True,
            "compatibility_tags": tags,
            "production_status": prod_status,
            "size_bytes": sz,
            "sha256": sha,
        })

assert idx - 1 == 100, f"Expected 100 outfits, got {idx - 1}"
assert acc_counter == 100, f"Expected 100 accessories, got {acc_counter}"

# ---------------------------------------------------------------------------
# 1,000 UI & Scene Themes (zero COMPANION, keeps total catalog == 1,200)
# ---------------------------------------------------------------------------
UI_THEMES = [
    ("CLASSIC_PAPER", "กระดาษคลาสสิก", "Classic Paper", "#F47B4A", "#FFE4D4"),
    ("SAKURA_SPRING", "ซากุระฤดูใบไม้ผลิ", "Sakura Spring", "#EC6D9C", "#FFE4EE"),
    ("OCEAN_BREEZE", "สายลมมหาสมุทร", "Ocean Breeze", "#2E86DE", "#DFF0FF"),
    ("MINT_FOREST", "ป่ามิ้นต์สดชื่น", "Mint Forest", "#36B995", "#DFF7EF"),
    ("GOLDEN_SOLAR", "สุริยันทองคำ", "Golden Solar", "#EAB64D", "#FFF3D4"),
    ("COSMIC_NEBULA", "เนบิวลาจักรวาล", "Cosmic Nebula", "#8D75E8", "#ECE6FF"),
    ("ARCANE_TWILIGHT", "สนธยาเวทมนตร์", "Arcane Twilight", "#B65CF2", "#F4E2FF"),
    ("CYBER_WAVE", "คลื่นไซเบอร์", "Cyber Wave", "#17B8C8", "#D9FAFC"),
    ("ROYAL_VELVET", "กำมะหยี่ราชันย์", "Royal Velvet", "#C73E5B", "#FFE1E8"),
    ("CRIMSON_PHOENIX", "ฟีนิกซ์เพลิง", "Crimson Phoenix", "#E8594A", "#FFE2DE"),
]

UI_CATEGORIES = [
    ("FLASHCARD_THEME", "FLASHCARD_THEME", 125, "ธีมแฟลชการ์ด", "Flashcard Theme"),
    ("PROFILE_FRAME", "PROFILE_FRAME", 125, "กรอบโปรไฟล์", "Profile Frame"),
    ("CORRECT_EFFECT", "CORRECT_EFFECT", 125, "เอฟเฟกต์ตอบถูก", "Correct FX"),
    ("WRONG_EFFECT", "WRONG_EFFECT", 125, "เอฟเฟกต์ตอบผิด", "Wrong FX"),
    ("PROFILE_BACKGROUND", "PROFILE_BACKGROUND", 125, "พื้นหลังโปรไฟล์", "Profile Background"),
    ("EMOTE_POSE", "EMOTE_POSE", 125, "ท่าทางเฉพาะตัว", "Mascot Pose"),
    ("LEARNING_SCENE", "LEARNING_SCENE", 125, "ฉากการเรียนรู้", "Learning Scene"),
    ("SOUND_PACK", "SOUND_PACK", 125, "ชุดเสียง UI", "UI Sound Pack"),
]

POSE_NAMES = ["HAPPY", "CELEBRATE", "THINKING", "READING", "WALKING", "JUMP", "WAVE", "DANCE", "SLEEP", "SURPRISE"]

for cat_key, slot_key, count, th_prefix, en_prefix in UI_CATEGORIES:
    for n in range(1, count + 1):
        t_key, t_th, t_en, acc_hex, sec_hex = UI_THEMES[(n - 1) % len(UI_THEMES)]
        item_id = f"ui_{cat_key.lower()}_{n:03d}"
        is_starter = n == 1 and slot_key in {"PROFILE_BACKGROUND", "FLASHCARD_THEME"}
        rarity = "LEGENDARY" if n > 110 else ("EPIC" if n > 85 else ("RARE" if n > 50 else ("UNCOMMON" if n > 20 else "COMMON")))
        price = 0 if is_starter else 80 + n * 12
        unlock_lvl = 1 if is_starter else min(95, 1 + (n // 2))
        pose_ref = POSE_NAMES[(n - 1) % len(POSE_NAMES)] if slot_key == "EMOTE_POSE" else "NONE"

        ITEMS.append({
            "item_id": item_id,
            "name_th": f"{th_prefix} • {t_th} #{n}",
            "name_en": f"{en_prefix} • {t_en} #{n}",
            "category": cat_key,
            "sub_category": t_key,
            "slot": slot_key,
            "is_mascot_equipment": False,
            "description_th": f"{th_prefix}สไตล์{t_th} สำหรับปรับแต่งบรรยากาศแอป",
            "description_en": f"{en_prefix} in {t_en} style",
            "theme": t_key,
            "rarity": rarity,
            "price_coins": price,
            "unlock_level": unlock_lvl,
            "asset_reference": f"theme://{slot_key.lower()}/{item_id}",
            "preview_asset": f"theme://preview/{item_id}",
            "animation_reference": pose_ref,
            "audio_reference": "ui_equip",
            "animation_type": pose_ref if slot_key == "EMOTE_POSE" else "THEME_STYLE",
            "animation_duration_ms": 900,
            "acquisition_method": "STARTER_FREE" if is_starter else "SHOP",
            "release_version": "3.0.0",
            "availability_state": "AVAILABLE",
            "production_status": "VECTOR_THEME_READY",
            "module_id": "source_game_scenes" if slot_key in {"LEARNING_SCENE", "PROFILE_BACKGROUND"} else "source_game_cosmetics",
            "accent_hex": acc_hex,
            "secondary_hex": sec_hex,
            "z_order": 0,
            "attachment_anchor": "NONE",
            "compatibility_tags": [],
        })

assert len(ITEMS) == 1200, f"Expected 1200 total catalog items, got {len(ITEMS)}"

catalog_doc = {
    "catalog_version": "3.0.0",
    "character_id": "VOCABLOOM_MASCOT_001",
    "total_count": len(ITEMS),
    "mascot_outfit_count": 100,
    "mascot_accessory_count": 100,
    "ui_theme_count": 1000,
    "items": ITEMS,
}
(COS_DIR / "cosmetic_catalog_1200.json").write_text(json.dumps(catalog_doc, indent=2, ensure_ascii=False))

# Count production ready mascot items
ready_count = sum(1 for e in EQUIPMENT_MANIFEST_ITEMS if e["production_status"] == "PRODUCTION_READY")
pending_count = sum(1 for e in EQUIPMENT_MANIFEST_ITEMS if e["production_status"] == "GENERATION_PENDING")

equipment_manifest = {
    "schema_version": 2,
    "character_id": "VOCABLOOM_MASCOT_001",
    "total_items": len(EQUIPMENT_MANIFEST_ITEMS),
    "production_ready_count": ready_count,
    "generation_pending_count": pending_count,
    "items": EQUIPMENT_MANIFEST_ITEMS,
}
(CHAR_DIR / "equipment_manifest.json").write_text(json.dumps(equipment_manifest, indent=2, ensure_ascii=False))

# Also refresh source_game/cosmetics/asset_manifest.json
asset_manifest_entries = []
for e in EQUIPMENT_MANIFEST_ITEMS:
    asset_manifest_entries.append({
        "item_id": e["item_id"],
        "slot": e["slot"],
        "external_image_path": e["sprite_path"],
        "external_preview_path": e["preview_path"],
        "bundled_vector_fallback": True,
        "production_status": e["production_status"],
        "sha256": e["sha256"],
        "size_bytes": e["size_bytes"],
    })
(COS_DIR / "asset_manifest.json").write_text(json.dumps({
    "schema_version": 2,
    "total_mascot_equipment": len(asset_manifest_entries),
    "production_ready_count": ready_count,
    "generation_pending_count": pending_count,
    "entries": asset_manifest_entries,
}, indent=2))

# Update source_game/manifest.json keeping existing core/cosmetics/audio/scenes + adding animations/effects summary
sg_manifest = {
    "source_game_schema_version": 2,
    "published_at": "2026-11-28T00:00:00Z",
    "character_id": "VOCABLOOM_MASCOT_001",
    "modules": [
        {
            "module_id": "source_game_core",
            "name_th": "ชุดหลักตัวละครและเสียงพื้นฐาน (Core)",
            "name_en": "Mascot Core Rig & CC Audio",
            "version": "3.0.0",
            "min_app_version": "1.0.0",
            "max_app_version": "99.99.99",
            "package_size_bytes": 11500000,
            "is_optional": False,
            "new_audio_count": 33,
            "updated_audio_count": 0,
            "new_animation_count": 19,
            "updated_animation_count": 13,
            "release_notes": "VOCABLOOM_MASCOT_001 clean base rig, 3 turnaround views, 5 modular parts, 2 sprite sheets (24 frames), and 33 verified CC0/CC-BY audio assets."
        },
        {
            "module_id": "source_game_cosmetics",
            "name_th": "ชุดแต่งตัวมาสคอต 100 ชุด + 100 เครื่องประดับ",
            "name_en": "Mascot Outfits & Accessories Pack",
            "version": "3.0.0",
            "min_app_version": "1.0.0",
            "max_app_version": "99.99.99",
            "package_size_bytes": 4650000,
            "is_optional": True,
            "new_audio_count": 0,
            "updated_audio_count": 0,
            "new_animation_count": 200,
            "updated_animation_count": 0,
            "release_notes": f"100 mascot outfits + 100 mascot accessories ({ready_count} production RGBA PNG sprites bundled, {pending_count} pending studio batches with rig-anchored vector fallback)."
        },
        {
            "module_id": "source_game_animations",
            "name_th": "ชุดสไปรต์แอนิเมชันมาสคอต (Animations)",
            "name_en": "Mascot Sprite Sheets & Reactions",
            "version": "3.0.0",
            "min_app_version": "1.0.0",
            "max_app_version": "99.99.99",
            "package_size_bytes": 1577523,
            "is_optional": True,
            "new_audio_count": 0,
            "updated_audio_count": 0,
            "new_animation_count": 24,
            "updated_animation_count": 0,
            "release_notes": "Idle 4x3 (12 frames) & Reactions 4x3 (12 frames) transparent PNG sprite sheets."
        },
        {
            "module_id": "source_game_effects",
            "name_th": "ชุดเอฟเฟกต์ออร่า เส้นแสง และอีโมต",
            "name_en": "Mascot Aura, Trail & Emote Effects",
            "version": "3.0.0",
            "min_app_version": "1.0.0",
            "max_app_version": "99.99.99",
            "package_size_bytes": 620000,
            "is_optional": True,
            "new_audio_count": 0,
            "updated_audio_count": 0,
            "new_animation_count": 10,
            "updated_animation_count": 0,
            "release_notes": "7 production PNG aura/trail/emote sprites + pooled particle effects."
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
            "name_th": "ชุดฉากการเรียนรู้และธีม (Scenes & Themes)",
            "name_en": "UI Themes & Learning Scenes Pack",
            "version": "3.0.0",
            "min_app_version": "1.0.0",
            "max_app_version": "99.99.99",
            "package_size_bytes": 240000,
            "is_optional": True,
            "new_audio_count": 0,
            "updated_audio_count": 0,
            "new_animation_count": 1000,
            "updated_animation_count": 0,
            "release_notes": "1,000 UI, flashcard, frame, background, and learning scene themes separated cleanly from mascot wearables."
        }
    ]
}
(SG_ROOT / "manifest.json").write_text(json.dumps(sg_manifest, indent=2, ensure_ascii=False))

print(f"Generated manifests! Outfits=100, Accessories=100 (PRODUCTION_READY={ready_count}, GENERATION_PENDING={pending_count}), UI Themes=1000, Total={len(ITEMS)}")
