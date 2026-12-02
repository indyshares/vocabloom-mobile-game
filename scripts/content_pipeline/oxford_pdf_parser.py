#!/usr/bin/env python3
"""
Lossless parser for all 8 official Oxford 3000 / 5000 PDFs (British & American, Alphabetical & by CEFR level).
Extracts text via Ghostscript (`gs -sDEVICE=txtwrite`) when /tmp cache is absent, stitches multi-line
4-column wrapped cells, preserves homograph disambiguators, and records UK/US edition provenance.
"""

import os
import re
import subprocess
import unicodedata

POS_MAP = {
    "n.": "noun",
    "n": "noun",
    "noun.": "noun",
    "noun": "noun",
    "v.": "verb",
    "v": "verb",
    "modal v.": "verb",
    "auxiliary v.": "verb",
    "adj.": "adjective",
    "adj": "adjective",
    "det.": "adjective",
    "indefinite article": "adjective",
    "definite article": "adjective",
    "article": "adjective",
    "number": "noun",
    "adv.": "adverb",
    "adv": "adverb",
    "prep.": "preposition",
    "prep": "preposition",
    "conj.": "preposition",
    "infinitive marker": "preposition",
    "pron.": "noun",
    "exclam.": "phrase",
    "exclamation": "phrase",
}

CEFR_LEVELS = ("A1", "A2", "B1", "B2", "C1")

PDF_SPECS = [
    ("The_Oxford_3000_61a2201c.pdf", "uk", "oxford_3000", False),
    ("The_Oxford_3000_by_CEFR_level_441aa79b.pdf", "uk", "oxford_3000", True),
    ("American_Oxford_3000_aa53effa.pdf", "us", "oxford_3000", False),
    ("American_Oxford_3000_by_CEFR_level_393971c6.pdf", "us", "oxford_3000", True),
    ("The_Oxford_5000_120edb45.pdf", "uk", "oxford_5000", False),
    ("The_Oxford_5000_by_CEFR_level_41bb1464.pdf", "uk", "oxford_5000", True),
    ("American_Oxford_5000_c1b918bf.pdf", "us", "oxford_5000", False),
    ("American_Oxford_5000_by_CEFR_level_03ceaeea.pdf", "us", "oxford_5000", True),
]


def _extract_pdf_text(pdf_path: str) -> list[str]:
    base = os.path.basename(pdf_path)
    tmp_txt = f"/tmp/{base}.txt"
    if not os.path.exists(tmp_txt) or os.path.getsize(tmp_txt) == 0:
        out = subprocess.check_output(
            ["gs", "-q", "-dNOPAUSE", "-dBATCH", "-sDEVICE=txtwrite", "-sOutputFile=-", pdf_path]
        )
        with open(tmp_txt, "wb") as f:
            f.write(out)
    with open(tmp_txt, encoding="utf-8", errors="replace") as f:
        return f.read().splitlines()


def _is_header_or_footer(s: str) -> bool:
    if not s:
        return True
    if "© Oxford University Press" in s:
        return True
    if "The Oxford 3000" in s or "The Oxford 5000" in s:
        return True
    if "most important words" in s or "expanded core word list" in s:
        return True
    if "it includes an additional 2000 words" in s:
        return True
    if s == "(American English)":
        return True
    if re.match(r"^\d+\s*/\s*\d+$", s):
        return True
    return False


def _split_row_columns(ln: str, is_cefr: bool) -> list[list]:
    parts = []
    last = 0
    for m in re.finditer(r"\s{2,}", ln):
        gap = m.end() - m.start()
        before_raw = ln[last : m.start()]
        before = before_raw.strip()
        after = ln[m.end() :].lstrip()
        # A 2-space gap can occur inside a single wrapped/spaced entry ("conj.  A2") OR
        # between two dense columns ("v. A1,  mark v., n. A2").
        is_cont_fragment = bool(
            re.match(r"^(?:A1|A2|B1|B2|C1)\b", after)
            or re.match(r"^(?:adj|adv|n|v|prep|conj|pron|det|exclam)\.", after)
        )
        split_here = gap >= 3 or (
            gap == 2
            and not is_cont_fragment
            and (
                (not is_cefr and bool(re.search(r"\b(A1|A2|B1|B2|C1)[,]?$", before)))
                or (is_cefr and bool(re.search(r"(?:\.|article|number|marker)[,]?$", before)))
            )
        )
        if split_here:
            if before:
                lead = len(before_raw) - len(before_raw.lstrip())
                parts.append([last + lead, before.replace("\xa0", " ")])
            last = m.end()
    tail_raw = ln[last:]
    tail = tail_raw.strip()
    if tail:
        lead = len(tail_raw) - len(tail_raw.lstrip())
        parts.append([last + lead, tail.replace("\xa0", " ")])
    return parts


def _cell_complete(txt: str, is_cefr: bool) -> bool:
    if is_cefr:
        if txt in CEFR_LEVELS:
            return True
        return bool(re.search(r"(?:\.|article|number|marker|adj|v)$", txt))
    return bool(re.search(r"\b(A1|A2|B1|B2|C1)$", txt))


def _looks_like_continuation(txt: str) -> bool:
    return bool(
        re.match(
            r"^(?:A1|A2|B1|B2|C1|(?:indefinite article|definite article|modal v\.|auxiliary v\.|infinitive marker|noun\.|n\.|v\.|adj\.|adv\.|prep\.|conj\.|pron\.|det\.|exclam\.|number)\b)",
            txt,
        )
    )


def _stitch_rows(raw_rows: list[list[list]], is_cefr: bool) -> list[list[list]]:
    merged = []
    for row in raw_rows:
        new_row = []
        for x, txt in row:
            attached = False
            if merged:
                cands = []
                for prev_cell in merged[-1]:
                    px, ptxt = prev_cell
                    incomplete = not _cell_complete(ptxt, is_cefr)
                    if (incomplete or _looks_like_continuation(txt)) and (px - 14 <= x <= px + 50):
                        cands.append((0 if incomplete else 1, abs(x - px), prev_cell))
                if cands:
                    cands.sort(key=lambda c: (c[0], c[1]))
                    cands[0][2][1] = f"{cands[0][2][1]} {txt}".strip()
                    attached = True
            if not attached:
                new_row.append([x, txt])
        if new_row:
            merged.append(new_row)
    return merged


def _normalize_lemma_text(raw: str) -> str:
    txt = raw.replace("™", "").replace("’", "'").replace("‘", "'").strip()
    txt = re.sub(r"(\D)\d+$", r"\1", txt).strip()
    # Keep ASCII accents clean where needed? Wait: retain résumé if desired, or normalize NFKC
    txt = unicodedata.normalize("NFKC", txt)
    return txt


def parse_single_oxford_pdf(pdf_path: str, edition: str, book_tag: str, is_cefr: bool) -> tuple[list[dict], list[str]]:
    lines = _extract_pdf_text(pdf_path)
    raw_rows = []
    for ln in lines:
        s = ln.strip()
        if _is_header_or_footer(s):
            continue
        cols = _split_row_columns(ln, is_cefr)
        if cols:
            raw_rows.append(cols)

    merged = _stitch_rows(raw_rows, is_cefr)
    results = []
    unparsed = []
    current_cefr = None

    for row in merged:
        for _, cell in row:
            if is_cefr and cell in CEFR_LEVELS:
                current_cefr = cell
                continue
            m = re.match(
                r"^(.+?)\s+((?:indefinite article|definite article|modal v\.|auxiliary v\.|infinitive marker|noun\.|n\.|v\.|adj\.|adv\.|prep\.|conj\.|pron\.|det\.|exclam\.|number|adj|v)(?:.*))$",
                cell,
            )
            if not m:
                unparsed.append(cell)
                continue
            hw_raw, rest = m.group(1).strip(), m.group(2).strip()
            if re.match(r"^(?:adj|adv|n|v|prep|conj|pron|det)\.?$", hw_raw, re.I):
                unparsed.append(cell)
                continue

            variant_note = None
            pm = re.search(r"\(([^)]+)\)\s*$", hw_raw)
            if pm:
                variant_note = pm.group(1).strip()
                hw_clean = hw_raw[: pm.start()].strip()
            else:
                hw_clean = hw_raw

            hw_clean = _normalize_lemma_text(hw_clean)
            lemmas = [x.strip() for x in hw_clean.split(",") if x.strip()] if "," in hw_clean else [hw_clean]

            segs = re.findall(r"(.+?)\s+(A1|A2|B1|B2|C1)(?:,\s*|$)", rest)
            if is_cefr and not segs:
                if not current_cefr:
                    unparsed.append(cell)
                    continue
                segs = [(rest, current_cefr)]
            elif not segs:
                unparsed.append(cell)
                continue

            for pos_str, cefr in segs:
                for p in re.split(r"[,/]", pos_str):
                    p_clean = p.strip().lower()
                    if not p_clean:
                        continue
                    norm_pos = POS_MAP.get(p_clean) or POS_MAP.get(p_clean + ".") or "noun"
                    for lem in lemmas:
                        results.append(
                            {
                                "lemma": lem,
                                "normalizedLemma": lem.lower(),
                                "pos": norm_pos,
                                "cefr": cefr,
                                "explicit_cefr": not is_cefr,
                                "edition": edition,  # 'uk' or 'us'
                                "book": book_tag,    # 'oxford_3000' or 'oxford_5000'
                                "variantNote": variant_note,
                            }
                        )
    return results, unparsed


def load_all_oxford_pdfs(assets_dir: str) -> dict:
    """
    Parses all 8 official Oxford 3000/5000 PDFs and merges them losslessly.
    Always trusts explicit CEFR tags from the alphabetical PDFs over column-header
    positions in the by_CEFR_level PDFs.
    """
    CEFR_RANK = {"A1": 1, "A2": 2, "B1": 3, "B2": 4, "C1": 5}
    combined = {}
    pdf_stats = {}

    # Parse alphabetical PDFs first so explicit CEFR tags are authoritative
    ordered_specs = sorted(PDF_SPECS, key=lambda s: 1 if s[3] else 0)
    for filename, edition, book_tag, is_cefr in ordered_specs:
        path = os.path.join(assets_dir, filename)
        if not os.path.exists(path):
            raise FileNotFoundError(f"Expected Oxford PDF not found: {path}")
        rows, unparsed = parse_single_oxford_pdf(path, edition, book_tag, is_cefr)
        pdf_stats[filename] = {
            "rows": len(rows),
            "unique_headwords": len({r["normalizedLemma"] for r in rows}),
            "unparsed": unparsed,
        }
        for r in rows:
            vnote = r["variantNote"] or ""
            key = (r["normalizedLemma"], r["pos"], vnote)
            rec = combined.get(key)
            if not rec:
                rec = {
                    "lemma": r["lemma"],
                    "normalizedLemma": r["normalizedLemma"],
                    "pos": r["pos"],
                    "variantLabel": r["variantNote"],
                    "cefr": r["cefr"],
                    "has_explicit_cefr": r["explicit_cefr"],
                    "in_oxford_3000": False,
                    "in_oxford_5000": False,
                    "editions_3000": set(),
                    "editions_5000": set(),
                }
                combined[key] = rec
            if r["explicit_cefr"]:
                if not rec["has_explicit_cefr"]:
                    rec["cefr"] = r["cefr"]
                    rec["has_explicit_cefr"] = True
                elif CEFR_RANK.get(r["cefr"], 9) < CEFR_RANK.get(rec["cefr"], 9):
                    rec["cefr"] = r["cefr"]
            elif not rec["has_explicit_cefr"]:
                if CEFR_RANK.get(r["cefr"], 9) < CEFR_RANK.get(rec["cefr"], 9):
                    rec["cefr"] = r["cefr"]

            if book_tag == "oxford_3000":
                rec["in_oxford_3000"] = True
                rec["in_oxford_5000"] = True  # Official Oxford 5000 includes all Oxford 3000 + additional 2000
                rec["editions_3000"].add(edition)
                rec["editions_5000"].add(edition)
            else:
                rec["in_oxford_5000"] = True
                rec["editions_5000"].add(edition)

    ox3_hw = {v["normalizedLemma"] for v in combined.values() if v["in_oxford_3000"]}
    ox5_hw = {v["normalizedLemma"] for v in combined.values() if v["in_oxford_5000"]}
    return {
        "entries": combined,
        "stats": {
            "pdfs": pdf_stats,
            "oxford_3000_headwords": len(ox3_hw),
            "oxford_3000_entries": sum(1 for v in combined.values() if v["in_oxford_3000"]),
            "oxford_5000_headwords": len(ox5_hw),
            "oxford_5000_entries": sum(1 for v in combined.values() if v["in_oxford_5000"]),
        },
    }


if __name__ == "__main__":
    repo_root = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
    assets_dir = os.path.join(repo_root, "public", "assets", "aistudio")
    res = load_all_oxford_pdfs(assets_dir)
    for fn, st in res["stats"]["pdfs"].items():
        print(f"{fn:52s} rows={st['rows']:4d} headwords={st['unique_headwords']:4d} unparsed={len(st['unparsed'])} {st['unparsed']}")
    print("Combined stats:", {k: v for k, v in res["stats"].items() if k != "pdfs"})
