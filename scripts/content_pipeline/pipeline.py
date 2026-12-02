#!/usr/bin/env python3
"""
English Flashcard — Controlled Content Pipeline CLI
Supports: import, enrich (draft suggestions only), validate, review-export, approve, build-dataset, publish.
Never auto-publishes AI suggestions or infers Oxford 3000/5000 without verified source evidence.
"""
import argparse
import csv
import hashlib
import json
import os
import zipfile
from datetime import datetime, timezone


def cmd_import(args):
    records = []
    if args.input.endswith(".csv"):
        with open(args.input, newline="", encoding="utf-8") as f:
            for row in csv.DictReader(f):
                records.append({
                    "wordEntryId": row["wordEntryId"].strip(),
                    "headwordId": row["headwordId"].strip(),
                    "lemma": row["lemma"].strip(),
                    "normalizedLemma": row["lemma"].strip().lower(),
                    "partOfSpeech": row["partOfSpeech"].strip().lower(),
                    "ukIpa": row.get("ukIpa") or None,
                    "usIpa": row.get("usIpa") or None,
                    "thaiPronunciation": row.get("thaiPronunciation") or None,
                    "syllableText": row.get("syllableText") or None,
                    "status": "draft",
                    "meanings": [],
                    "examples": [],
                    "pronunciations": [],
                    "classifications": [],
                })
    else:
        with open(args.input, encoding="utf-8") as f:
            data = json.load(f)
            records = data.get("wordEntries", data)

    seen = set()
    deduped = []
    for rec in records:
        rec["lemma"] = rec["lemma"].strip()
        rec["normalizedLemma"] = rec.get("normalizedLemma") or rec["lemma"].lower()
        rec["partOfSpeech"] = rec["partOfSpeech"].strip().lower()
        key = (rec["normalizedLemma"], rec["partOfSpeech"], rec.get("variantLabel") or "")
        if key not in seen:
            seen.add(key)
            rec.setdefault("status", "draft")
            deduped.append(rec)

    with open(args.output, "w", encoding="utf-8") as f:
        json.dump({"wordEntries": deduped}, f, ensure_ascii=False, indent=2)
    print(f"Imported {len(deduped)} unique entries -> {args.output}")


def cmd_enrich(args):
    with open(args.input, encoding="utf-8") as f:
        payload = json.load(f)
    for entry in payload.get("wordEntries", []):
        if not entry.get("syllableText"):
            entry["suggestedSyllableText"] = entry["lemma"]
        # Always mark AI suggestions as draft for human review; never alter Oxford verification
        entry["status"] = "review"
    with open(args.output, "w", encoding="utf-8") as f:
        json.dump(payload, f, ensure_ascii=False, indent=2)
    print(f"Prepared draft enrichment suggestions (status='review') -> {args.output}")


def cmd_validate(args):
    with open(args.input, encoding="utf-8") as f:
        payload = json.load(f)
    errors = []
    seen_ids = set()
    for idx, entry in enumerate(payload.get("wordEntries", [])):
        wid = entry.get("wordEntryId")
        if not wid or wid in seen_ids:
            errors.append(f"Row {idx}: missing or duplicate wordEntryId")
        seen_ids.add(wid)
        if not entry.get("lemma") or not entry.get("partOfSpeech"):
            errors.append(f"{wid}: missing lemma or partOfSpeech")
        for cls in entry.get("classifications", []):
            if cls.get("scheme") in ("oxford_3000", "oxford_5000"):
                if cls.get("verificationStatus") == "verified" and not cls.get("sourceName"):
                    errors.append(f"{wid}: verified Oxford classification missing sourceName evidence")
    if errors:
        print("VALIDATION FAILED:")
        for e in errors:
            print(" -", e)
        raise SystemExit(1)
    print(f"Validation passed ({len(seen_ids)} entries).")


def cmd_review_export(args):
    with open(args.input, encoding="utf-8") as f:
        payload = json.load(f)
    lines = ["# Human Review Report", ""]
    for entry in payload.get("wordEntries", []):
        lines.append(f"- `{entry['wordEntryId']}` **{entry['lemma']}** ({entry['partOfSpeech']}) — status: `{entry.get('status', 'draft')}`")
    with open(args.output, "w", encoding="utf-8") as f:
        f.write("\n".join(lines))
    print(f"Exported review report -> {args.output}")


def cmd_approve(args):
    with open(args.input, encoding="utf-8") as f:
        payload = json.load(f)
    approved_ids = set(args.ids or [])
    count = 0
    for entry in payload.get("wordEntries", []):
        if not approved_ids or entry["wordEntryId"] in approved_ids:
            entry["status"] = "approved"
            count += 1
    with open(args.output, "w", encoding="utf-8") as f:
        json.dump(payload, f, ensure_ascii=False, indent=2)
    print(f"Marked {count} entries as approved -> {args.output}")


def cmd_build_dataset(args):
    with open(args.input, encoding="utf-8") as f:
        payload = json.load(f)
    approved = [e for e in payload.get("wordEntries", []) if e.get("status") in ("approved", "published")]
    if not approved:
        raise SystemExit("Refusing to build dataset: 0 human-approved entries found.")

    os.makedirs(args.out_dir, exist_ok=True)
    zip_path = os.path.join(args.out_dir, "dataset.zip")
    with zipfile.ZipFile(zip_path, "w", compression=zipfile.ZIP_DEFLATED) as zf:
        zf.writestr("dataset.json", json.dumps({"wordEntries": approved}, ensure_ascii=False, indent=2))

    sha = hashlib.sha256()
    with open(zip_path, "rb") as f:
        for chunk in iter(lambda: f.read(8192), b""):
            sha.update(chunk)
    checksum = sha.hexdigest()
    size_bytes = os.path.getsize(zip_path)

    manifest = {
        "datasetVersion": args.version,
        "schemaVersion": 1,
        "publishedAt": datetime.now(timezone.utc).isoformat(),
        "releaseNotes": args.notes or ["Reviewed vocabulary release"],
        "package": {
            "path": f"datasets/{args.version}/dataset.zip",
            "sizeBytes": size_bytes,
            "sha256": checksum,
        },
        "compatibility": {
            "minimumAppVersion": args.min_app_version
        },
    }
    manifest_path = os.path.join(args.out_dir, "manifest.json")
    with open(manifest_path, "w", encoding="utf-8") as f:
        json.dump(manifest, f, indent=2)
    print(f"Built dataset.zip ({size_bytes} bytes, sha256={checksum}) and manifest.json in {args.out_dir}")


def main():
    parser = argparse.ArgumentParser(description="English Flashcard Content Pipeline CLI")
    sub = parser.add_subparsers(dest="cmd", required=True)

    p_imp = sub.add_parser("import")
    p_imp.add_argument("--input", required=True)
    p_imp.add_argument("--output", required=True)
    p_imp.set_defaults(func=cmd_import)

    p_enr = sub.add_parser("enrich")
    p_enr.add_argument("--input", required=True)
    p_enr.add_argument("--output", required=True)
    p_enr.set_defaults(func=cmd_enrich)

    p_val = sub.add_parser("validate")
    p_val.add_argument("--input", required=True)
    p_val.set_defaults(func=cmd_validate)

    p_rev = sub.add_parser("review-export")
    p_rev.add_argument("--input", required=True)
    p_rev.add_argument("--output", required=True)
    p_rev.set_defaults(func=cmd_review_export)

    p_app = sub.add_parser("approve")
    p_app.add_argument("--input", required=True)
    p_app.add_argument("--output", required=True)
    p_app.add_argument("--ids", nargs="*")
    p_app.set_defaults(func=cmd_approve)

    p_bld = sub.add_parser("build-dataset")
    p_bld.add_argument("--input", required=True)
    p_bld.add_argument("--version", required=True)
    p_bld.add_argument("--out-dir", required=True)
    p_bld.add_argument("--min-app-version", default="1.0.0")
    p_bld.add_argument("--notes", nargs="*")
    p_bld.set_defaults(func=cmd_build_dataset)

    args = parser.parse_args()
    args.func(args)


if __name__ == "__main__":
    main()
