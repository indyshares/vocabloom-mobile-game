#!/usr/bin/env python3
"""
English Flashcard — Automated Supabase Schema Migration & Vocabulary Seeder
Reads DIRECT_URL or DATABASE_URL from environment (or .env), applies all SQL migrations
in supabase/migrations/, and idempotently upserts the free categorized vocabulary corpus.

Usage:
  python3 scripts/content_pipeline/seed_and_migrate_supabase.py
  python3 scripts/content_pipeline/seed_and_migrate_supabase.py --dry-run
  python3 scripts/content_pipeline/seed_and_migrate_supabase.py --rebuild-corpus
"""

import argparse
import hashlib
import json
import os
import shutil
import subprocess
import sys
import time
import urllib.error
import urllib.request
import uuid
import zipfile
from datetime import datetime, timezone

NAMESPACE = uuid.UUID("6ba7b810-9dad-11d1-80b4-00c04fd430c8")


def det_uuid(key: str) -> str:
    return str(uuid.uuid5(NAMESPACE, f"english-flashcard:{key}"))


def load_env_file(repo_root: str):
    env_path = os.path.join(repo_root, ".env")
    if not os.path.exists(env_path):
        return
    with open(env_path, encoding="utf-8") as f:
        for line in f:
            line = line.strip()
            if not line or line.startswith("#") or "=" not in line:
                continue
            k, v = line.split("=", 1)
            k = k.strip()
            v = v.strip().strip('"').strip("'")
            if k and k not in os.environ:
                os.environ[k] = v


def get_database_url() -> str:
    return (os.environ.get("DIRECT_URL") or os.environ.get("DATABASE_URL") or "").strip()


def detect_pg_driver():
    for name in ("psycopg", "psycopg2", "pg8000"):
        try:
            mod = __import__(name)
            return name, mod
        except ImportError:
            continue
    if shutil.which("psql"):
        return "psql", None
    return None, None


def prepare_seed_rows(corpus: dict):
    entries = corpus.get("wordEntries", [])
    sources_meta = corpus.get("sources", {})

    source_rows = []
    source_id_by_name = {}
    for key, s in sources_meta.items():
        sid = det_uuid(f"source:{s['source_name']}")
        source_id_by_name[s["source_name"]] = sid
        source_rows.append(
            (
                sid,
                s["source_name"],
                s.get("source_url"),
                "Open Educational Source",
                s.get("license_name", "Open Reference"),
                "permitted",
                f"Sourced from {s['source_name']} ({s.get('license_name', '')})",
            )
        )

    headwords_map = {}
    word_entry_rows = []
    meaning_rows = []
    example_rows = []
    pronunciation_rows = []
    classification_rows = []

    for e in entries:
        hw_key = e["normalizedLemma"]
        hw_uuid = det_uuid(f"hw:{hw_key}")
        headwords_map[hw_key] = (hw_uuid, e["lemma"], hw_key, "en")

        we_uuid = det_uuid(f"we:{e['wordEntryId']}")
        stress_json = json.dumps(
            {
                "primaryIndex": e.get("primaryStressIndex"),
                "secondaryIndex": e.get("secondaryStressIndex"),
            }
        )
        word_entry_rows.append(
            (
                we_uuid,
                hw_uuid,
                e["partOfSpeech"],
                e.get("variantLabel"),
                e.get("ukIpa"),
                e.get("usIpa"),
                e.get("thaiPronunciation"),
                e.get("syllableText"),
                e.get("syllableCount"),
                stress_json,
                "published",
            )
        )

        for m in e.get("meanings", []):
            m_uuid = det_uuid(f"m:{m['id']}")
            meaning_rows.append(
                (
                    m_uuid,
                    we_uuid,
                    m["languageCode"],
                    m["definition"],
                    int(m.get("senseOrder", 1)),
                    m.get("usageLabel"),
                )
            )

        for ex in e.get("examples", []):
            ex_uuid = det_uuid(f"ex:{ex['id']}")
            src_name = ex.get("sourceName")
            if src_name and src_name not in source_id_by_name:
                sid = det_uuid(f"source:{src_name}")
                source_id_by_name[src_name] = sid
                source_rows.append((sid, src_name, None, "Curated", "Editorial Corpus", "permitted", src_name))
            example_rows.append(
                (
                    ex_uuid,
                    we_uuid,
                    ex["sentence"],
                    ex.get("translation"),
                    ex.get("highlightedTerms") or [],
                    int(ex.get("exampleOrder", 1)),
                    source_id_by_name.get(src_name),
                )
            )

        for p in e.get("pronunciations", []):
            p_uuid = det_uuid(f"p:{p['id']}")
            pronunciation_rows.append(
                (
                    p_uuid,
                    we_uuid,
                    p["accent"],
                    p["remoteAudioPath"],
                    p.get("audioFormat", "mp3"),
                    p.get("durationMs"),
                    p.get("speakerOrSource"),
                )
            )

        for c in e.get("classifications", []):
            c_uuid = det_uuid(f"cls:{c['id']}")
            src_name = c.get("sourceName") or "Open Reference"
            if src_name not in source_id_by_name:
                sid = det_uuid(f"source:{src_name}")
                source_id_by_name[src_name] = sid
                source_rows.append(
                    (sid, src_name, None, "Open Reference", c.get("licenseName") or "Open Reference", "permitted", src_name)
                )
            classification_rows.append(
                (
                    c_uuid,
                    we_uuid,
                    c["scheme"],
                    c["value"],
                    source_id_by_name[src_name],
                    c.get("verificationStatus", "verified"),
                    c.get("notes"),
                )
            )

    return {
        "sources": source_rows,
        "headwords": list(headwords_map.values()),
        "word_entries": word_entry_rows,
        "meanings": meaning_rows,
        "examples": example_rows,
        "pronunciations": pronunciation_rows,
        "classifications": classification_rows,
    }


def build_release_bundle(repo_root: str, corpus: dict, version: str = "3.0.0") -> tuple:
    dist_dir = os.path.join(repo_root, "dist", version)
    os.makedirs(dist_dir, exist_ok=True)
    zip_path = os.path.join(dist_dir, "dataset.zip")
    with zipfile.ZipFile(zip_path, "w", compression=zipfile.ZIP_DEFLATED) as zf:
        zf.writestr(
            "dataset.json",
            json.dumps({"wordEntries": corpus["wordEntries"]}, ensure_ascii=False),
        )
    sha = hashlib.sha256()
    with open(zip_path, "rb") as f:
        for chunk in iter(lambda: f.read(8192), b""):
            sha.update(chunk)
    checksum = sha.hexdigest()
    size_bytes = os.path.getsize(zip_path)
    return zip_path, checksum, size_bytes


def run_with_psycopg(db_url: str, driver_name: str, mod, migration_sqls: list, rows: dict, release_meta: tuple, version: str, content_revision: int):
    zip_path, checksum, size_bytes = release_meta
    if driver_name == "psycopg":
        conn = mod.connect(db_url)
    elif driver_name == "psycopg2":
        conn = mod.connect(db_url)
    else:
        raise RuntimeError(f"Unsupported psycopg driver: {driver_name}")

    try:
        with conn:
            with conn.cursor() as cur:
                for fname, sql in migration_sqls:
                    print(f"Applying migration {fname}...")
                    cur.execute(sql)

                print(f"Upserting {len(rows['sources'])} content_sources...")
                for r in rows["sources"]:
                    cur.execute(
                        """
                        INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at)
                        VALUES (%s, %s, %s, %s, %s, %s, %s, now())
                        ON CONFLICT (id) DO UPDATE SET
                            source_name = EXCLUDED.source_name,
                            source_url = EXCLUDED.source_url,
                            license_name = EXCLUDED.license_name,
                            permission_status = EXCLUDED.permission_status,
                            attribution_text = EXCLUDED.attribution_text
                        """,
                        r,
                    )

                print(f"Upserting {len(rows['headwords'])} headwords...")
                cur.executemany(
                    """
                    INSERT INTO headwords (id, lemma, normalized_lemma, language_code)
                    VALUES (%s, %s, %s, %s)
                    ON CONFLICT (normalized_lemma, language_code) DO UPDATE SET
                        lemma = EXCLUDED.lemma,
                        updated_at = now()
                    """,
                    rows["headwords"],
                )

                print(f"Upserting {len(rows['word_entries'])} word_entries...")
                cur.executemany(
                    """
                    INSERT INTO word_entries (id, headword_id, part_of_speech, variant_label, uk_ipa, us_ipa, thai_pronunciation, syllable_text, syllable_count, stress_pattern, status)
                    VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s::jsonb, %s)
                    ON CONFLICT (id) DO UPDATE SET
                        uk_ipa = COALESCE(EXCLUDED.uk_ipa, word_entries.uk_ipa),
                        us_ipa = COALESCE(EXCLUDED.us_ipa, word_entries.us_ipa),
                        thai_pronunciation = COALESCE(EXCLUDED.thai_pronunciation, word_entries.thai_pronunciation),
                        syllable_text = COALESCE(EXCLUDED.syllable_text, word_entries.syllable_text),
                        syllable_count = COALESCE(EXCLUDED.syllable_count, word_entries.syllable_count),
                        stress_pattern = EXCLUDED.stress_pattern,
                        status = EXCLUDED.status,
                        updated_at = now()
                    """,
                    rows["word_entries"],
                )

                print(f"Upserting {len(rows['meanings'])} meanings...")
                cur.executemany(
                    """
                    INSERT INTO meanings (id, word_entry_id, language_code, definition, sense_order, usage_label)
                    VALUES (%s, %s, %s, %s, %s, %s)
                    ON CONFLICT (id) DO UPDATE SET
                        definition = EXCLUDED.definition,
                        sense_order = EXCLUDED.sense_order,
                        usage_label = EXCLUDED.usage_label
                    """,
                    rows["meanings"],
                )

                print(f"Upserting {len(rows['examples'])} examples...")
                cur.executemany(
                    """
                    INSERT INTO examples (id, word_entry_id, sentence, translation, highlighted_text, example_order, source_id)
                    VALUES (%s, %s, %s, %s, %s, %s, %s)
                    ON CONFLICT (id) DO UPDATE SET
                        sentence = EXCLUDED.sentence,
                        translation = EXCLUDED.translation,
                        highlighted_text = EXCLUDED.highlighted_text
                    """,
                    rows["examples"],
                )

                print(f"Upserting {len(rows['pronunciations'])} pronunciations...")
                cur.executemany(
                    """
                    INSERT INTO pronunciations (id, word_entry_id, accent, audio_path, audio_format, duration_ms, speaker_or_source)
                    VALUES (%s, %s, %s, %s, %s, %s, %s)
                    ON CONFLICT (id) DO UPDATE SET
                        audio_path = EXCLUDED.audio_path,
                        speaker_or_source = EXCLUDED.speaker_or_source
                    """,
                    rows["pronunciations"],
                )

                print(f"Upserting {len(rows['classifications'])} word_classifications across all 15 wordbooks...")
                cur.executemany(
                    """
                    INSERT INTO word_classifications (id, word_entry_id, scheme, value, source_id, verification_status, notes)
                    VALUES (%s, %s, %s, %s, %s, %s, %s)
                    ON CONFLICT (id) DO UPDATE SET
                        value = EXCLUDED.value,
                        verification_status = EXCLUDED.verification_status,
                        notes = EXCLUDED.notes
                    """,
                    rows["classifications"],
                )

                rel_id = det_uuid(f"release:{version}")
                pkg_path = f"{version}/dataset.zip"
                entry_count = len(rows["word_entries"])
                cur.execute(
                    """
                    INSERT INTO dataset_releases (id, version, content_revision, release_notes, package_path, checksum_sha256, package_size_bytes, schema_version, min_app_version, entry_count, status, published_at)
                    VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, 'published', now())
                    ON CONFLICT (version) DO UPDATE SET
                        content_revision = EXCLUDED.content_revision,
                        release_notes = EXCLUDED.release_notes,
                        package_path = EXCLUDED.package_path,
                        checksum_sha256 = EXCLUDED.checksum_sha256,
                        package_size_bytes = EXCLUDED.package_size_bytes,
                        entry_count = EXCLUDED.entry_count,
                        min_app_version = EXCLUDED.min_app_version,
                        status = 'published',
                        published_at = now()
                    """,
                    (
                        rel_id,
                        version,
                        content_revision,
                        "Full bilingual English-Thai vocabulary dataset across CEFR A1-C2 and 15 study wordbooks.",
                        pkg_path,
                        checksum,
                        size_bytes,
                        2,
                        "1.0.0",
                        entry_count,
                    ),
                )

                cur.executemany(
                    """
                    INSERT INTO dataset_items (dataset_release_id, word_entry_id, content_revision)
                    VALUES (%s, %s, %s)
                    ON CONFLICT (dataset_release_id, word_entry_id) DO UPDATE SET content_revision = EXCLUDED.content_revision
                    """,
                    [(rel_id, r[0], content_revision) for r in rows["word_entries"]],
                )
        print(f"Supabase migration + seed complete! Release v{version} (rev={content_revision}) ready at {zip_path}")
    finally:
        conn.close()


def generate_chunked_sql_files(data_dir: str, migration_sqls: list, rows: dict, release_meta: tuple, version: str = "3.0.0", content_revision: int = 3) -> list[str]:
    def esc(val):
        if val is None:
            return "NULL"
        return "'" + str(val).replace("'", "''") + "'"

    def arr(vals):
        if not vals:
            return "ARRAY[]::TEXT[]"
        return "ARRAY[" + ",".join(esc(v) for v in vals) + "]::TEXT[]"

    # Remove old generated SQL files in data_dir so *.sql stays clean and ordered
    for existing in os.listdir(data_dir):
        if existing.endswith(".sql"):
            os.remove(os.path.join(data_dir, existing))

    generated_files = []
    _, checksum, size_bytes = release_meta

    def write_sql_chunks(prefix: str, header_comment: str, items: list, rows_per_file: int, stmt_batch_size: int, format_stmt):
        if not items:
            return
        total_parts = (len(items) + rows_per_file - 1) // rows_per_file
        for part_idx in range(total_parts):
            part_items = items[part_idx * rows_per_file : (part_idx + 1) * rows_per_file]
            suffix = f"_part{part_idx + 1:02d}" if total_parts > 1 else ""
            fname = f"{prefix}{suffix}.sql"
            fpath = os.path.join(data_dir, fname)
            with open(fpath, "w", encoding="utf-8") as f:
                f.write(f"-- {header_comment} (part {part_idx + 1}/{total_parts}, {len(part_items)} rows)\nBEGIN;\n")
                for b in range(0, len(part_items), stmt_batch_size):
                    f.write(format_stmt(part_items[b : b + stmt_batch_size]))
                f.write("COMMIT;\n")
            generated_files.append(fpath)

    # 00: Schema migrations + wordbooks catalog + content_sources
    p00 = os.path.join(data_dir, "00_schema_and_sources.sql")
    with open(p00, "w", encoding="utf-8") as f:
        f.write("-- Auto-generated idempotent Supabase schema migrations, wordbooks catalog & content sources\nBEGIN;\n")
        for fname, sql in migration_sqls:
            f.write(f"\n-- === {fname} ===\n{sql}\n")
        f.write("\n-- === Seed content_sources ===\n")
        for r in rows["sources"]:
            f.write(
                f"INSERT INTO content_sources (id, source_name, source_url, publisher, license_name, permission_status, attribution_text, accessed_at) "
                f"VALUES ({esc(r[0])}, {esc(r[1])}, {esc(r[2])}, {esc(r[3])}, {esc(r[4])}, {esc(r[5])}, {esc(r[6])}, now()) "
                f"ON CONFLICT (id) DO UPDATE SET source_name = EXCLUDED.source_name, source_url = EXCLUDED.source_url, license_name = EXCLUDED.license_name;\n"
            )
        f.write("COMMIT;\n")
    generated_files.append(p00)

    # 01: headwords
    write_sql_chunks(
        "01_headwords",
        "Seed headwords",
        rows["headwords"],
        rows_per_file=5000,
        stmt_batch_size=300,
        format_stmt=lambda ch: (
            "INSERT INTO headwords (id, lemma, normalized_lemma, language_code) VALUES\n"
            + ",\n".join(f"({esc(r[0])}, {esc(r[1])}, {esc(r[2])}, {esc(r[3])})" for r in ch)
            + "\nON CONFLICT (normalized_lemma, language_code) DO UPDATE SET lemma = EXCLUDED.lemma;\n"
        ),
    )

    # 02: word_entries
    write_sql_chunks(
        "02_word_entries",
        "Seed word_entries (Oxford 3000/5000 UK+US & all 15 wordbooks)",
        rows["word_entries"],
        rows_per_file=3500,
        stmt_batch_size=250,
        format_stmt=lambda ch: (
            "INSERT INTO word_entries (id, headword_id, part_of_speech, variant_label, uk_ipa, us_ipa, thai_pronunciation, syllable_text, syllable_count, stress_pattern, status) VALUES\n"
            + ",\n".join(
                f"({esc(r[0])}, {esc(r[1])}, {esc(r[2])}, {esc(r[3])}, {esc(r[4])}, {esc(r[5])}, {esc(r[6])}, {esc(r[7])}, {r[8] if r[8] is not None else 'NULL'}, {esc(r[9])}::jsonb, {esc(r[10])})"
                for r in ch
            )
            + "\nON CONFLICT (id) DO UPDATE SET uk_ipa = COALESCE(EXCLUDED.uk_ipa, word_entries.uk_ipa), "
            + "us_ipa = COALESCE(EXCLUDED.us_ipa, word_entries.us_ipa), "
            + "thai_pronunciation = COALESCE(EXCLUDED.thai_pronunciation, word_entries.thai_pronunciation), "
            + "syllable_text = COALESCE(EXCLUDED.syllable_text, word_entries.syllable_text), "
            + "syllable_count = COALESCE(EXCLUDED.syllable_count, word_entries.syllable_count), "
            + "stress_pattern = EXCLUDED.stress_pattern, status = EXCLUDED.status;\n"
        ),
    )

    # 03: meanings (EN + TH)
    write_sql_chunks(
        "03_meanings",
        "Seed bilingual meanings (Thai + English)",
        rows["meanings"],
        rows_per_file=4500,
        stmt_batch_size=300,
        format_stmt=lambda ch: (
            "INSERT INTO meanings (id, word_entry_id, language_code, definition, sense_order, usage_label) VALUES\n"
            + ",\n".join(f"({esc(r[0])}, {esc(r[1])}, {esc(r[2])}, {esc(r[3])}, {r[4]}, {esc(r[5])})" for r in ch)
            + "\nON CONFLICT (id) DO UPDATE SET language_code = EXCLUDED.language_code, definition = EXCLUDED.definition, sense_order = EXCLUDED.sense_order, usage_label = EXCLUDED.usage_label;\n"
        ),
    )

    # 04: examples (EN sentence + TH translation)
    write_sql_chunks(
        "04_examples",
        "Seed bilingual examples (English sentences + Thai translations)",
        rows["examples"],
        rows_per_file=3000,
        stmt_batch_size=200,
        format_stmt=lambda ch: (
            "INSERT INTO examples (id, word_entry_id, sentence, translation, highlighted_text, example_order, source_id) VALUES\n"
            + ",\n".join(f"({esc(r[0])}, {esc(r[1])}, {esc(r[2])}, {esc(r[3])}, {arr(r[4])}, {r[5]}, {esc(r[6])})" for r in ch)
            + "\nON CONFLICT (id) DO UPDATE SET sentence = EXCLUDED.sentence, translation = EXCLUDED.translation, highlighted_text = EXCLUDED.highlighted_text;\n"
        ),
    )

    # 05: pronunciations
    write_sql_chunks(
        "05_pronunciations",
        "Seed pronunciations (UK & US)",
        rows["pronunciations"],
        rows_per_file=6000,
        stmt_batch_size=300,
        format_stmt=lambda ch: (
            "INSERT INTO pronunciations (id, word_entry_id, accent, audio_path, audio_format, duration_ms, speaker_or_source) VALUES\n"
            + ",\n".join(
                f"({esc(r[0])}, {esc(r[1])}, {esc(r[2])}, {esc(r[3])}, {esc(r[4])}, {r[5] if r[5] is not None else 'NULL'}, {esc(r[6])})"
                for r in ch
            )
            + "\nON CONFLICT (id) DO UPDATE SET audio_path = EXCLUDED.audio_path, speaker_or_source = EXCLUDED.speaker_or_source;\n"
        ),
    )

    # 06: word_classifications
    write_sql_chunks(
        "06_word_classifications",
        "Seed word_classifications across all 15 wordbooks & CEFR A1-C2",
        rows["classifications"],
        rows_per_file=6000,
        stmt_batch_size=350,
        format_stmt=lambda ch: (
            "INSERT INTO word_classifications (id, word_entry_id, scheme, value, source_id, verification_status, notes) VALUES\n"
            + ",\n".join(f"({esc(r[0])}, {esc(r[1])}, {esc(r[2])}, {esc(r[3])}, {esc(r[4])}, {esc(r[5])}, {esc(r[6])})" for r in ch)
            + "\nON CONFLICT (id) DO UPDATE SET value = EXCLUDED.value, verification_status = EXCLUDED.verification_status, notes = EXCLUDED.notes;\n"
        ),
    )

    # 07: dataset_releases + dataset_items
    rel_id = det_uuid(f"release:{version}")
    pkg_path = f"{version}/dataset.zip"
    entry_count = len(rows["word_entries"])
    p07 = os.path.join(data_dir, "07_dataset_release.sql")
    with open(p07, "w", encoding="utf-8") as f:
        f.write(f"-- Dataset release v{version} (rev={content_revision}) manifest & items\nBEGIN;\n")
        f.write(
            f"INSERT INTO dataset_releases (id, version, content_revision, release_notes, package_path, checksum_sha256, package_size_bytes, schema_version, min_app_version, entry_count, status, published_at) "
            f"VALUES ({esc(rel_id)}, {esc(version)}, {content_revision}, 'Full Oxford 3000/5000 (UK+US) + CEFR A1-C2 + 15 Bilingual Wordbooks', {esc(pkg_path)}, {esc(checksum)}, {size_bytes}, 2, '1.0.0', {entry_count}, 'published', now()) "
            f"ON CONFLICT (version) DO UPDATE SET content_revision = EXCLUDED.content_revision, package_path = EXCLUDED.package_path, release_notes = EXCLUDED.release_notes, checksum_sha256 = EXCLUDED.checksum_sha256, package_size_bytes = EXCLUDED.package_size_bytes, entry_count = EXCLUDED.entry_count, min_app_version = EXCLUDED.min_app_version, status = 'published', published_at = now();\n"
        )
        for b in range(0, len(rows["word_entries"]), 400):
            ch = rows["word_entries"][b : b + 400]
            vals = ",\n".join(f"({esc(rel_id)}, {esc(r[0])}, {content_revision})" for r in ch)
            f.write(
                f"INSERT INTO dataset_items (dataset_release_id, word_entry_id, content_revision) VALUES\n{vals}\n"
                f"ON CONFLICT (dataset_release_id, word_entry_id) DO UPDATE SET content_revision = EXCLUDED.content_revision;\n"
            )
        f.write("COMMIT;\n")
    generated_files.append(p07)
    return generated_files


def _post_rest_upsert(supabase_url: str, service_key: str, table: str, conflict_col: str, payload: list, chunk_size: int = 250):
    base = supabase_url.rstrip("/")
    endpoint = f"{base}/rest/v1/{table}?on_conflict={conflict_col}"
    headers = {
        "apikey": service_key,
        "Authorization": f"Bearer {service_key}",
        "Content-Type": "application/json",
        "Prefer": "resolution=merge-duplicates,return=minimal",
    }
    for i in range(0, len(payload), chunk_size):
        chunk = payload[i : i + chunk_size]
        data = json.dumps(chunk, ensure_ascii=False).encode("utf-8")
        req = urllib.request.Request(endpoint, data=data, headers=headers, method="POST")
        try:
            with urllib.request.urlopen(req, timeout=60) as resp:
                if resp.status not in (200, 201, 204):
                    raise RuntimeError(f"PostgREST {table} returned HTTP {resp.status}")
        except urllib.error.HTTPError as err:
            body = err.read().decode("utf-8", errors="replace")
            raise RuntimeError(f"PostgREST upsert failed on {table}: HTTP {err.code} {body}") from err


def upload_bundle_to_storage(supabase_url: str, service_key: str, zip_path: str, version: str = "3.0.0"):
    base = supabase_url.rstrip("/")
    headers = {
        "apikey": service_key,
        "Authorization": f"Bearer {service_key}",
    }
    # Ensure public bucket 'datasets' exists
    bucket_req = urllib.request.Request(
        f"{base}/storage/v1/bucket",
        data=json.dumps({"id": "datasets", "name": "datasets", "public": True}).encode("utf-8"),
        headers={**headers, "Content-Type": "application/json"},
        method="POST",
    )
    try:
        with urllib.request.urlopen(bucket_req, timeout=30):
            pass
    except urllib.error.HTTPError as err:
        if err.code not in (400, 409):
            print(f"Warning: bucket create returned HTTP {err.code}")

    with open(zip_path, "rb") as f:
        zip_bytes = f.read()

    # Upload to bucket 'datasets' with bucket-relative key '{version}/dataset.zip'
    obj_url = f"{base}/storage/v1/object/datasets/{version}/dataset.zip"
    upload_req = urllib.request.Request(
        obj_url,
        data=zip_bytes,
        headers={**headers, "Content-Type": "application/zip", "x-upsert": "true"},
        method="POST",
    )
    with urllib.request.urlopen(upload_req, timeout=90) as resp:
        print(f"Uploaded {version}/dataset.zip to Supabase Storage (HTTP {resp.status}).")


def run_with_supabase_rest(supabase_url: str, service_key: str, rows: dict, release_meta: tuple, version: str, content_revision: int):
    zip_path, checksum, size_bytes = release_meta
    print(f"Seeding via Supabase PostgREST API ({supabase_url})...")

    _post_rest_upsert(
        supabase_url,
        service_key,
        "content_sources",
        "id",
        [
            {
                "id": r[0],
                "source_name": r[1],
                "source_url": r[2],
                "publisher": r[3],
                "license_name": r[4],
                "permission_status": r[5],
                "attribution_text": r[6],
            }
            for r in rows["sources"]
        ],
    )
    _post_rest_upsert(
        supabase_url,
        service_key,
        "headwords",
        "normalized_lemma,language_code",
        [
            {
                "id": r[0],
                "lemma": r[1],
                "normalized_lemma": r[2],
                "language_code": r[3],
            }
            for r in rows["headwords"]
        ],
    )
    _post_rest_upsert(
        supabase_url,
        service_key,
        "word_entries",
        "id",
        [
            {
                "id": r[0],
                "headword_id": r[1],
                "part_of_speech": r[2],
                "variant_label": r[3],
                "uk_ipa": r[4],
                "us_ipa": r[5],
                "thai_pronunciation": r[6],
                "syllable_text": r[7],
                "syllable_count": r[8],
                "stress_pattern": json.loads(r[9]),
                "status": r[10],
            }
            for r in rows["word_entries"]
        ],
    )
    _post_rest_upsert(
        supabase_url,
        service_key,
        "meanings",
        "id",
        [
            {
                "id": r[0],
                "word_entry_id": r[1],
                "language_code": r[2],
                "definition": r[3],
                "sense_order": r[4],
                "usage_label": r[5],
            }
            for r in rows["meanings"]
        ],
    )
    _post_rest_upsert(
        supabase_url,
        service_key,
        "examples",
        "id",
        [
            {
                "id": r[0],
                "word_entry_id": r[1],
                "sentence": r[2],
                "translation": r[3],
                "highlighted_text": r[4],
                "example_order": r[5],
                "source_id": r[6],
            }
            for r in rows["examples"]
        ],
    )
    _post_rest_upsert(
        supabase_url,
        service_key,
        "pronunciations",
        "id",
        [
            {
                "id": r[0],
                "word_entry_id": r[1],
                "accent": r[2],
                "audio_path": r[3],
                "audio_format": r[4],
                "duration_ms": r[5],
                "speaker_or_source": r[6],
            }
            for r in rows["pronunciations"]
        ],
    )
    _post_rest_upsert(
        supabase_url,
        service_key,
        "word_classifications",
        "id",
        [
            {
                "id": r[0],
                "word_entry_id": r[1],
                "scheme": r[2],
                "value": r[3],
                "source_id": r[4],
                "verification_status": r[5],
                "notes": r[6],
            }
            for r in rows["classifications"]
        ],
    )

    rel_id = det_uuid(f"release:{version}")
    pkg_path = f"{version}/dataset.zip"
    entry_count = len(rows["word_entries"])
    upload_bundle_to_storage(supabase_url, service_key, zip_path, version=version)

    _post_rest_upsert(
        supabase_url,
        service_key,
        "dataset_releases",
        "version",
        [
            {
                "id": rel_id,
                "version": version,
                "content_revision": content_revision,
                "release_notes": "CEFR A1-C2 + 15 Wordbooks (Oxford, CEFR, A-Level, TGAT, IELTS, Cambridge EVP, GSE, TOEFL, TOEIC, SAT/GRE/GMAT, AWL, NGSL, Sight Words, CU-TEP, TU-GET).",
                "package_path": pkg_path,
                "checksum_sha256": checksum,
                "package_size_bytes": size_bytes,
                "schema_version": 2,
                "min_app_version": "1.0.0",
                "entry_count": entry_count,
                "status": "published",
            }
        ],
    )
    _post_rest_upsert(
        supabase_url,
        service_key,
        "dataset_items",
        "dataset_release_id,word_entry_id",
        [
            {"dataset_release_id": rel_id, "word_entry_id": r[0], "content_revision": content_revision}
            for r in rows["word_entries"]
        ],
    )
    print(f"Supabase REST seed + Storage {pkg_path} upload complete (rev={content_revision})!")


def main():
    parser = argparse.ArgumentParser(description="Migrate & Seed Supabase via DIRECT_URL or DATABASE_URL")
    parser.add_argument("--version", default="3.0.0", help="Semantic label for this dataset release (default: 3.0.0)")
    parser.add_argument("--dry-run", action="store_true", help="Validate migrations, build bundle + seed.sql without DB connection")
    parser.add_argument("--rebuild-corpus", action="store_true", help="Refetch open sources and rebuild full_corpus.json first")
    args = parser.parse_args()

    version = args.version.strip() or "3.0.0"
    content_revision = int(time.time() * 1000)

    script_dir = os.path.dirname(os.path.abspath(__file__))
    repo_root = os.path.abspath(os.path.join(script_dir, "..", ".."))
    load_env_file(repo_root)

    corpus_path = os.path.join(script_dir, "data", "full_corpus.json")
    if args.rebuild_corpus or not os.path.exists(corpus_path):
        subprocess.check_call([sys.executable, os.path.join(script_dir, "build_corpus.py")])

    with open(corpus_path, encoding="utf-8") as f:
        corpus = json.load(f)

    mig_dir = os.path.join(repo_root, "supabase", "migrations")
    mig_files = sorted(f for f in os.listdir(mig_dir) if f.endswith(".sql"))
    migration_sqls = []
    for fname in mig_files:
        with open(os.path.join(mig_dir, fname), encoding="utf-8") as f:
            migration_sqls.append((fname, f.read()))

    rows = prepare_seed_rows(corpus)
    release_meta = build_release_bundle(repo_root, corpus, version=version)
    data_dir = os.path.join(script_dir, "data")
    sql_files = generate_chunked_sql_files(
        data_dir,
        migration_sqls,
        rows,
        release_meta,
        version=version,
        content_revision=content_revision,
    )

    print(
        f"Prepared {len(migration_sqls)} SQL migrations + seed payload (v{version}, rev={content_revision}): "
        f"{len(rows['headwords'])} headwords, {len(rows['word_entries'])} word_entries, "
        f"{len(rows['meanings'])} meanings, {len(rows['examples'])} examples, "
        f"{len(rows['classifications'])} wordbook classifications."
    )
    print(f"Generated {len(sql_files)} numbered SQL files in {data_dir}:")
    for sf in sql_files:
        print(f"  - {os.path.basename(sf)} ({os.path.getsize(sf)//1024} KB)")
    print(f"Generated dataset.zip: {release_meta[0]} (sha256={release_meta[1]}, bytes={release_meta[2]})")

    if args.dry_run:
        print("Dry-run completed cleanly.")
        return

    db_url = get_database_url()
    supabase_url = os.environ.get("SUPABASE_URL", "").strip()
    service_key = os.environ.get("SUPABASE_SERVICE_ROLE_KEY", "").strip()
    driver_name, mod = detect_pg_driver()

    seeded = False
    if db_url and driver_name in ("psycopg", "psycopg2"):
        run_with_psycopg(db_url, driver_name, mod, migration_sqls, rows, release_meta, version=version, content_revision=content_revision)
        seeded = True
    elif db_url and driver_name == "psql":
        for sf in sql_files:
            print(f"Applying {os.path.basename(sf)} via psql...")
            subprocess.check_call(["psql", db_url, "-v", "ON_ERROR_STOP=1", "-f", sf])
        print("Supabase migration + seed completed via psql!")
        seeded = True

    if supabase_url.startswith("https://") and service_key and not service_key.startswith("your-"):
        if not seeded:
            run_with_supabase_rest(supabase_url, service_key, rows, release_meta, version=version, content_revision=content_revision)
            seeded = True
        else:
            try:
                upload_bundle_to_storage(supabase_url, service_key, release_meta[0], version=version)
            except Exception as exc:
                print(f"Warning: Storage upload skipped ({exc})")

    if not seeded:
        print(
            "\nNOTICE: Could not connect to Supabase automatically.\n"
            "Provide either:\n"
            "  1) SUPABASE_URL + SUPABASE_SERVICE_ROLE_KEY (works with Python stdlib, migrations already run), OR\n"
            "  2) DIRECT_URL / DATABASE_URL with psycopg or psql.\n"
            "Or run scripts/content_pipeline/data/00_schema_and_sources.sql through 07_dataset_release.sql in numeric order in the Supabase SQL Editor.",
            file=sys.stderr,
        )
        raise SystemExit(2)


if __name__ == "__main__":
    main()
