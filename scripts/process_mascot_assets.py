#!/usr/bin/env python3
"""
VOCABLOOM Mascot Asset Processor
Extracts clean RGBA transparent PNG sprites, turnaround views, modular parts,
and aligned 4x3 sprite sheets from raw generated sheets using ImageMagick.
"""
import hashlib
import json
import os
import subprocess
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DRAWABLE = ROOT / "app" / "src" / "main" / "res" / "drawable"
CHAR_BASE = ROOT / "app" / "src" / "main" / "assets" / "source_game" / "character" / "base"
CHAR_ANIMS = ROOT / "app" / "src" / "main" / "assets" / "source_game" / "character" / "animations"
OUTFITS_DIR = ROOT / "app" / "src" / "main" / "assets" / "source_game" / "cosmetics" / "outfits"
ACCESSORIES_DIR = ROOT / "app" / "src" / "main" / "assets" / "source_game" / "cosmetics" / "accessories"
EFFECTS_DIR = ROOT / "app" / "src" / "main" / "assets" / "source_game" / "cosmetics" / "effects"
PREVIEWS_DIR = ROOT / "app" / "src" / "main" / "assets" / "source_game" / "cosmetics" / "previews"

for d in [CHAR_BASE, CHAR_ANIMS, OUTFITS_DIR, ACCESSORIES_DIR, EFFECTS_DIR, PREVIEWS_DIR]:
    d.mkdir(parents=True, exist_ok=True)


def run(cmd):
    res = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)
    if res.returncode != 0:
        raise RuntimeError(f"Command failed: {' '.join(cmd)}\n{res.stderr}")
    return res.stdout.strip()


def find_sheet(prefix: str) -> Path:
    matches = sorted(DRAWABLE.glob(f"{prefix}*.jpg"))
    if not matches:
        raise FileNotFoundError(f"Missing generated sheet matching {prefix}*.jpg in {DRAWABLE}")
    return matches[-1]


def extract_rgba_sprite(
    src: Path,
    crop_geom: str | None,
    out_path: Path,
    canvas_size: int = 512,
    pad_pct: float = 0.08,
    fuzz: str = "11%",
    floodfill_center: bool = False,
    gravity: str = "Center",
    extra_flood_points: list[tuple[float, float]] | None = None,
    trim_bottom_text_ratio: float | None = None,
):
    with tempfile.TemporaryDirectory() as td:
        td_path = Path(td)
        cropped = td_path / "cropped.png"
        alpha_raw = td_path / "alpha_raw.png"
        trimmed = td_path / "trimmed.png"

        # 1. Crop region (with optional bottom safety slice to drop labels)
        if crop_geom:
            run(["convert", str(src), "-crop", crop_geom, "+repage", str(cropped)])
        else:
            run(["convert", str(src), str(cropped)])

        if trim_bottom_text_ratio is not None:
            dims = run(["identify", "-format", "%w %h", str(cropped)]).split()
            cw, ch = int(dims[0]), int(dims[1])
            keep_h = int(ch * trim_bottom_text_ratio)
            run(["convert", str(cropped), "-crop", f"{cw}x{keep_h}+0+0", "+repage", str(cropped)])

        # Get cropped dims
        dims = run(["identify", "-format", "%w %h", str(cropped)]).split()
        w, h = int(dims[0]), int(dims[1])

        # Add 2px white border around cropped region so floodfill from (0,0) flows around all edges cleanly
        bordered = td_path / "bordered.png"
        run(["convert", str(cropped), "-bordercolor", "#FFFFFF", "-border", "4x4", str(bordered)])
        bw, bh = w + 8, h + 8

        # 2. Flood-fill from top-left corner + optional center/extra points
        cmd = [
            "convert", str(bordered),
            "-alpha", "set",
            "-fuzz", fuzz,
            "-fill", "none",
            "-draw", "color 0,0 floodfill",
            "-draw", f"color {bw-1},{bh-1} floodfill",
        ]
        if floodfill_center:
            cmd.extend(["-draw", f"color {bw//2},{bh//2} floodfill"])
        if extra_flood_points:
            for fx, fy in extra_flood_points:
                px = int(fx * bw)
                py = int(fy * bh)
                cmd.extend(["-draw", f"color {px},{py} floodfill"])

        # Gentle anti-aliased edge cleanup without eroding dark outlines
        cmd.extend([
            "-shave", "4x4",
            "-channel", "A", "-blur", "0x0.4", "-level", "25%,92%", "+channel",
            str(alpha_raw)
        ])
        run(cmd)

        # 3. For reaction cells or noisy white specks, remove tiny disconnected specs if needed via trim
        run(["convert", str(alpha_raw), "-trim", "+repage", str(trimmed)])

        # Verify trimmed isn't empty
        tdims = run(["identify", "-format", "%w %h", str(trimmed)]).split()
        tw, th = int(tdims[0]), int(tdims[1])
        if tw <= 2 or th <= 2:
            raise RuntimeError(f"Trimmed image empty for {out_path}")

        inner_max = int(canvas_size * (1.0 - 2.0 * pad_pct))
        offset_y = int(canvas_size * 0.05) if gravity == "South" else 0
        geom_arg = f"+0+{offset_y}" if gravity == "South" else "+0+0"

        run([
            "convert", str(trimmed),
            "-resize", f"{inner_max}x{inner_max}",
            "-background", "none",
            "-gravity", gravity,
            "-geometry", geom_arg,
            "-extent", f"{canvas_size}x{canvas_size}",
            "-strip",
            f"PNG32:{out_path}"
        ])


def make_preview(src_png: Path, out_preview: Path, size: int = 128):
    run([
        "convert", str(src_png),
        "-resize", f"{size}x{size}",
        "-background", "none",
        "-gravity", "Center",
        "-extent", f"{size}x{size}",
        "-strip",
        f"PNG32:{out_preview}"
    ])


def detect_column_splits(src: Path, y0: int, y1: int, num_cols: int) -> list[tuple[int, int]]:
    """Split a horizontal band cleanly by dividing into expected column zones around content."""
    dims = run(["identify", "-format", "%w %h", str(src)]).split()
    w = int(dims[0])
    # Use PPM greyscale projection in pure Python (zero PIL needed)
    with tempfile.NamedTemporaryFile(suffix=".pgm") as tmp:
        run(["convert", str(src), "-crop", f"{w}x{y1-y0}+0+{y0}", "+repage", "-colorspace", "Gray", "-compress", "none", tmp.name])
        tokens = Path(tmp.name).read_text().split()
    # PGM ASCII format: P2 width height maxval data...
    pw, ph, maxval = int(tokens[1]), int(tokens[2]), int(tokens[3])
    pixels = [int(v) for v in tokens[4:]]
    col_has_ink = [False] * pw
    for x in range(pw):
        for y in range(ph):
            if pixels[y * pw + x] < 240:
                col_has_ink[x] = True
                break

    # Find horizontal intervals of non-white columns, merge gaps < 12px
    spans = []
    in_span = False
    start = 0
    for x, ink in enumerate(col_has_ink):
        if ink and not in_span:
            in_span = True
            start = x
        elif not ink and in_span:
            in_span = False
            spans.append((start, x))
    if in_span:
        spans.append((start, pw))

    merged = []
    for s, e in spans:
        if merged and s - merged[-1][1] < 14:
            merged[-1] = (merged[-1][0], e)
        else:
            merged.append((s, e))

    if len(merged) == num_cols:
        bounds = []
        for idx, (s, e) in enumerate(merged):
            left = 0 if idx == 0 else (merged[idx - 1][1] + s) // 2
            right = pw if idx == num_cols - 1 else (e + merged[idx + 1][0]) // 2
            bounds.append((left, right))
        return bounds

    # Fallback equal division
    step = w / num_cols
    return [(int(i * step), int((i + 1) * step)) for i in range(num_cols)]


def detect_row_split(src: Path, num_rows: int) -> list[tuple[int, int]]:
    dims = run(["identify", "-format", "%w %h", str(src)]).split()
    w, h = int(dims[0]), int(dims[1])
    with tempfile.NamedTemporaryFile(suffix=".pgm") as tmp:
        run(["convert", str(src), "-colorspace", "Gray", "-compress", "none", tmp.name])
        tokens = Path(tmp.name).read_text().split()
    pw, ph = int(tokens[1]), int(tokens[2])
    pixels = [int(v) for v in tokens[4:]]
    row_has_ink = [False] * ph
    for y in range(ph):
        row_slice = pixels[y * pw:(y + 1) * pw]
        if any(v < 240 for v in row_slice):
            row_has_ink[y] = True

    spans = []
    in_span = False
    start = 0
    for y, ink in enumerate(row_has_ink):
        if ink and not in_span:
            in_span = True
            start = y
        elif not ink and in_span:
            in_span = False
            spans.append((start, y))
    if in_span:
        spans.append((start, ph))

    merged = []
    for s, e in spans:
        if merged and s - merged[-1][1] < 18:
            merged[-1] = (merged[-1][0], e)
        else:
            merged.append((s, e))

    if len(merged) == num_rows:
        bounds = []
        for idx, (s, e) in enumerate(merged):
            top = 0 if idx == 0 else (merged[idx - 1][1] + s) // 2
            bottom = ph if idx == num_rows - 1 else (e + merged[idx + 1][0]) // 2
            bounds.append((top, bottom))
        return bounds

    step = h / num_rows
    return [(int(i * step), int((i + 1) * step)) for i in range(num_rows)]


def build_sprite_sheet(cell_paths: list[Path], cols: int, rows: int, out_sheet: Path):
    assert len(cell_paths) == cols * rows
    cmd = [
        "montage",
        *[str(p) for p in cell_paths],
        "-tile", f"{cols}x{rows}",
        "-geometry", "256x256+0+0",
        "-background", "none",
        "-strip",
        f"PNG32:{out_sheet}",
    ]
    run(cmd)


def main():
    results = []

    def record(path: Path, category: str):
        dims = run(["identify", "-format", "%wx%h %[channels]", str(path)])
        h = hashlib.sha256(path.read_bytes()).hexdigest()
        size = path.stat().st_size
        # Check non-transparent pixel ratio via histogram/mean alpha
        mean_alpha = float(run(["identify", "-format", "%[fx:mean.a]", str(path)]))
        results.append({
            "path": str(path.relative_to(ROOT)),
            "category": category,
            "info": dims,
            "size_bytes": size,
            "mean_alpha": round(mean_alpha, 4),
            "sha256": h,
        })

    # 1. Canonical Reference & Base Clean + Turnaround + Parts
    orig_ref = ROOT / "design" / "reference" / "mascot" / "original_mascot.png"
    base_clean_src = find_sheet("mascot_base_clean")
    turnaround_src = find_sheet("mascot_turnaround_and_parts")

    extract_rgba_sprite(orig_ref, None, CHAR_BASE / "original_mascot_rgba.png", canvas_size=512, pad_pct=0.06, gravity="South")
    record(CHAR_BASE / "original_mascot_rgba.png", "base")

    extract_rgba_sprite(base_clean_src, None, CHAR_BASE / "base_clean.png", canvas_size=512, pad_pct=0.06, gravity="South")
    record(CHAR_BASE / "base_clean.png", "base")

    t_rows = detect_row_split(turnaround_src, 2)
    t_top_cols = detect_column_splits(turnaround_src, t_rows[0][0], t_rows[0][1], 3)
    for (x0, x1), name in zip(t_top_cols, ["view_three_quarter.png", "view_side.png", "view_back.png"]):
        geom = f"{x1 - x0}x{t_rows[0][1] - t_rows[0][0]}+{x0}+{t_rows[0][0]}"
        extract_rgba_sprite(turnaround_src, geom, CHAR_BASE / name, canvas_size=512, pad_pct=0.06, gravity="South")
        record(CHAR_BASE / name, "turnaround")

    t_bot_cols = detect_column_splits(turnaround_src, t_rows[1][0], t_rows[1][1], 4)
    y_bot0, y_bot1 = t_rows[1]
    for (x0, x1), name in zip(t_bot_cols[:3], ["part_left_wing.png", "part_right_wing.png", "part_feet.png"]):
        geom = f"{x1 - x0}x{y_bot1 - y_bot0}+{x0}+{y_bot0}"
        extract_rgba_sprite(turnaround_src, geom, CHAR_BASE / name, canvas_size=256, pad_pct=0.08)
        record(CHAR_BASE / name, "part")

    # 4th column bottom has leaf above closed eyes
    lx0, lx1 = t_bot_cols[3]
    leaf_ey_mid = (y_bot0 + y_bot1) // 2 + 10
    extract_rgba_sprite(
        turnaround_src, f"{lx1 - lx0}x{leaf_ey_mid - y_bot0}+{lx0}+{y_bot0}",
        CHAR_BASE / "part_leaf.png", canvas_size=256, pad_pct=0.14
    )
    record(CHAR_BASE / "part_leaf.png", "part")
    extract_rgba_sprite(
        turnaround_src, f"{lx1 - lx0}x{y_bot1 - leaf_ey_mid}+{lx0}+{leaf_ey_mid}",
        CHAR_BASE / "part_eyes_blink.png", canvas_size=256, pad_pct=0.12
    )
    record(CHAR_BASE / "part_eyes_blink.png", "part")

    # 2. Sprite Sheets: IDLE 4x3 & REACTIONS 4x3
    idle_src = find_sheet("mascot_idle_sheet")
    idle_rows = detect_row_split(idle_src, 3)
    with tempfile.TemporaryDirectory() as td:
        idle_cells = []
        for r_idx, (ry0, ry1) in enumerate(idle_rows):
            cols = detect_column_splits(idle_src, ry0, ry1, 4)
            for c_idx, (cx0, cx1) in enumerate(cols):
                cell_p = Path(td) / f"idle_{r_idx}_{c_idx}.png"
                geom = f"{cx1 - cx0}x{ry1 - ry0}+{cx0}+{ry0}"
                extract_rgba_sprite(idle_src, geom, cell_p, canvas_size=256, pad_pct=0.07, gravity="South")
                idle_cells.append(cell_p)
        build_sprite_sheet(idle_cells, 4, 3, CHAR_ANIMS / "anim_idle_4x3.png")
        record(CHAR_ANIMS / "anim_idle_4x3.png", "animation_sheet")

    react_src = find_sheet("mascot_reactions_sheet")
    # Detect all non-white row bands; character poses are tall (>100px), text captions are short (<50px)
    dims_r = run(["identify", "-format", "%w %h", str(react_src)]).split()
    rw, rh = int(dims_r[0]), int(dims_r[1])
    with tempfile.NamedTemporaryFile(suffix=".pgm") as tmp:
        run(["convert", str(react_src), "-colorspace", "Gray", "-compress", "none", tmp.name])
        tokens = Path(tmp.name).read_text().split()
    pw, ph = int(tokens[1]), int(tokens[2])
    pixels = [int(v) for v in tokens[4:]]
    r_bands = []
    in_b = False
    b_start = 0
    for y in range(ph):
        has_ink = any(v < 240 for v in pixels[y * pw:(y + 1) * pw])
        if has_ink and not in_b:
            in_b = True
            b_start = y
        elif not has_ink and in_b:
            in_b = False
            if (y - b_start) > 100:
                r_bands.append((b_start, y))
    if in_b and (ph - b_start) > 100:
        r_bands.append((b_start, ph))
    if len(r_bands) != 3:
        raise RuntimeError(f"Expected 3 reaction character row bands, detected {r_bands}")

    with tempfile.TemporaryDirectory() as td:
        react_cells = []
        for r_idx, (ry0, ry1) in enumerate(r_bands):
            pad_top = max(0, ry0 - 6)
            pad_bot = min(ph, ry1 + 4)
            cols = detect_column_splits(react_src, pad_top, pad_bot, 4)
            for c_idx, (cx0, cx1) in enumerate(cols):
                cell_p = Path(td) / f"react_{r_idx}_{c_idx}.png"
                geom = f"{cx1 - cx0}x{pad_bot - pad_top}+{cx0}+{pad_top}"
                extract_rgba_sprite(react_src, geom, cell_p, canvas_size=256, pad_pct=0.07, gravity="South")
                react_cells.append(cell_p)
        build_sprite_sheet(react_cells, 4, 3, CHAR_ANIMS / "anim_reactions_4x3.png")
        record(CHAR_ANIMS / "anim_reactions_4x3.png", "animation_sheet")

    # 3. Outfit Batch 1 + Default Scarf & Backpack
    out1_src = find_sheet("outfit_prototype_sheet")
    o1_rows = detect_row_split(out1_src, 2)
    o1_top = detect_column_splits(out1_src, o1_rows[0][0], o1_rows[0][1], 2)
    # Bottom row: left half (0..512) is Royal Scholar Coat; right half (512..1024) has Scarf & Backpack
    o1_bot_right_cols = detect_column_splits(out1_src, o1_rows[1][0], o1_rows[1][1], 3)
    # Specifically compute whitespace gap in x=512..1024 using exact pixel scan
    with tempfile.NamedTemporaryFile(suffix=".pgm") as tmp:
        run([
            "convert", str(out1_src),
            "-crop", f"512x{o1_rows[1][1]-o1_rows[1][0]}+512+{o1_rows[1][0]}",
            "+repage", "-colorspace", "Gray", "-compress", "none", tmp.name
        ])
        tok = Path(tmp.name).read_text().split()
    pw1, ph1 = int(tok[1]), int(tok[2])
    px1 = [int(v) for v in tok[4:]]
    # Find clearest white column between x=150..320 (relative to 512)
    gap_x = 512 + max(range(150, 320), key=lambda x: sum(px1[y * pw1 + x] for y in range(ph1)))

    outfit_specs_1 = [
        (o1_top[0][0], o1_rows[0][0], o1_top[0][1], o1_rows[0][1], OUTFITS_DIR / "outfit_fan_003.png"),
        (o1_top[1][0], o1_rows[0][0], o1_top[1][1], o1_rows[0][1], OUTFITS_DIR / "outfit_adv_001.png"),
        (0, o1_rows[1][0], 512, o1_rows[1][1], OUTFITS_DIR / "outfit_roy_003.png"),
        (512, o1_rows[1][0], gap_x, o1_rows[1][1], ACCESSORIES_DIR / "acc_neck_001.png"),
        (gap_x, o1_rows[1][0], 1024, o1_rows[1][1], ACCESSORIES_DIR / "acc_back_001.png"),
    ]
    for x0, y0, x1, y1, out_p in outfit_specs_1:
        is_outfit = out_p.parent == OUTFITS_DIR
        extract_rgba_sprite(
            out1_src, f"{x1-x0}x{y1-y0}+{x0}+{y0}", out_p,
            canvas_size=512 if is_outfit else 384,
            pad_pct=0.08,
            floodfill_center=False,
        )
        make_preview(out_p, PREVIEWS_DIR / out_p.name)
        record(out_p, "outfit" if is_outfit else "accessory")

    # 4. Outfit Batch 2
    out2_src = find_sheet("outfit_prototype_batch2")
    o2_rows = detect_row_split(out2_src, 2)
    o2_top = detect_column_splits(out2_src, o2_rows[0][0], o2_rows[0][1], 2)
    o2_bot = detect_column_splits(out2_src, o2_rows[1][0], o2_rows[1][1], 2)
    outfit_specs_2 = [
        (o2_top[0][0], o2_rows[0][0], o2_top[0][1], o2_rows[0][1], OUTFITS_DIR / "outfit_spc_001.png"),
        (o2_top[1][0], o2_rows[0][0], o2_top[1][1], o2_rows[0][1], OUTFITS_DIR / "outfit_nat_001.png"),
        (o2_bot[0][0], o2_rows[1][0], o2_bot[0][1], o2_rows[1][1], OUTFITS_DIR / "outfit_aca_002.png"),
        (o2_bot[1][0], o2_rows[1][0], o2_bot[1][1], o2_rows[1][1], OUTFITS_DIR / "outfit_myt_002.png"),
    ]
    for x0, y0, x1, y1, out_p in outfit_specs_2:
        extract_rgba_sprite(out2_src, f"{x1-x0}x{y1-y0}+{x0}+{y0}", out_p, canvas_size=512, pad_pct=0.08)
        make_preview(out_p, PREVIEWS_DIR / out_p.name)
        record(out_p, "outfit")

    # 5. Accessory Prototype Sheet (10 items: 2 rows x 5 cols)
    acc_src = find_sheet("accessory_prototype_sheet")
    a_rows = detect_row_split(acc_src, 2)
    acc_map = [
        # Row 1
        ("acc_head_002.png", False, None),   # Wizard Hat
        ("acc_head_001.png", False, None),   # Explorer Pith Hat
        ("acc_head_003.png", False, None),   # Royal Crown
        ("acc_face_001.png", False, None),   # Round Glasses (keep lens tint intact!)
        ("acc_face_002.png", False, None),   # Brass Monocle (keep lens intact!)
        # Row 2
        ("acc_back_002.png", False, None),   # Crystal Fairy Wings
        ("acc_back_003.png", False, [(0.50, 0.25)]),  # Crimson Mini Cape
        ("acc_hand_001.png", False, None),   # Open Magic Book
        ("acc_hand_002.png", False, None),   # Crystal Star Wand
        ("acc_hand_005.png", False, [(0.50, 0.20)]),  # Mini Lantern (hollow top ring)
    ]
    idx = 0
    for r_idx in range(2):
        ry0, ry1 = a_rows[r_idx]
        cols = detect_column_splits(acc_src, ry0, ry1, 5)
        for cx0, cx1 in cols:
            fname, ff_center, extra_pts = acc_map[idx]
            idx += 1
            out_p = ACCESSORIES_DIR / fname
            extract_rgba_sprite(
                acc_src, f"{cx1-cx0}x{ry1-ry0}+{cx0}+{ry0}", out_p,
                canvas_size=384, pad_pct=0.08,
                floodfill_center=ff_center,
                extra_flood_points=extra_pts,
            )
            make_preview(out_p, PREVIEWS_DIR / fname)
            record(out_p, "accessory")

    # 6. Effects & Extras Sheet (10 items: 2 rows x 5 cols)
    fx_src = find_sheet("cosmetic_effects_and_extras")
    f_rows = detect_row_split(fx_src, 2)
    fx_map = [
        # Row 1
        (EFFECTS_DIR / "acc_aura_001.png", True, None, "effect"),       # Gold Sparkles Aura Ring
        (EFFECTS_DIR / "acc_aura_002.png", True, None, "effect"),       # Cherry Blossom Aura Ring
        (EFFECTS_DIR / "acc_trail_001.png", False, None, "effect"),     # Rainbow Stardust Trail
        (ACCESSORIES_DIR / "acc_body_001.png", True, [(0.45, 0.34), (0.55, 0.42), (0.30, 0.38)], "accessory"), # Utility Belt
        (ACCESSORIES_DIR / "acc_body_002.png", True, [(0.50, 0.35)], "accessory"), # Honor Sash (hollow collar!)
        # Row 2
        (ACCESSORIES_DIR / "acc_neck_002.png", False, None, "accessory"), # Red Scholar Bowtie
        (EFFECTS_DIR / "acc_emote_002.png", False, None, "effect"),     # Eureka Lightbulb
        (EFFECTS_DIR / "acc_emote_001.png", False, None, "effect"),     # Heart Bloom
        (EFFECTS_DIR / "acc_emote_003.png", False, None, "effect"),     # Trophy Fanfare
        (EFFECTS_DIR / "acc_aura_003.png", True, None, "effect"),       # Arcane Rune Halo Ring
    ]
    idx = 0
    for r_idx in range(2):
        ry0, ry1 = f_rows[r_idx]
        cols = detect_column_splits(fx_src, ry0, ry1, 5)
        for cx0, cx1 in cols:
            out_p, ff_center, extra_pts, cat = fx_map[idx]
            idx += 1
            extract_rgba_sprite(
                fx_src, f"{cx1-cx0}x{ry1-ry0}+{cx0}+{ry0}", out_p,
                canvas_size=384, pad_pct=0.08,
                floodfill_center=ff_center,
                extra_flood_points=extra_pts,
            )
            make_preview(out_p, PREVIEWS_DIR / out_p.name)
            record(out_p, cat)

    report_path = ROOT / "docs" / "processed_assets_manifest_temp.json"
    report_path.write_text(json.dumps(results, indent=2))
    print(f"Processed {len(results)} transparent RGBA assets successfully.")


if __name__ == "__main__":
    main()
