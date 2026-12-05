#!/usr/bin/env python3
"""Verify project data integrity, GitHub file-size limits, and offline assets."""

from __future__ import annotations

import gzip
import json
import os
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS_DIR = ROOT / "app" / "src" / "main" / "assets"
GITHUB_HARD_LIMIT_BYTES = 100 * 1024 * 1024  # 100 MiB


def check_required_files() -> list[str]:
    errors: list[str] = []
    required = [
        ROOT / "gradlew",
        ROOT / "gradle" / "wrapper" / "gradle-wrapper.properties",
        ROOT / "gradle" / "wrapper" / "gradle-wrapper.jar",
        ROOT / "gradle" / "libs.versions.toml",
        ROOT / "build.gradle.kts",
        ROOT / "settings.gradle.kts",
        ROOT / "app" / "build.gradle.kts",
        ROOT / "app" / "src" / "main" / "AndroidManifest.xml",
        ROOT / "app" / "src" / "main" / "res" / "values" / "strings.xml",
        ROOT / ".env.example",
        ROOT / "debug.keystore.base64",
    ]
    for path in required:
        if not path.is_file():
            errors.append(f"Missing required project file: {path.relative_to(ROOT)}")
    return errors


def check_assets() -> list[str]:
    errors: list[str] = []
    required_assets = [
        "quran_uthmani_full.json.gz",
        "tafsir_mukhtasar_full.json.gz",
        "tafsir_muyassar_full.json.gz",
        "tajweed_ayah_markers.txt",
        "tajweed_rules_catalog.json",
        "stories.json",
        "word_timings.json",
        "quran_husary.idx",
    ]
    for name in required_assets:
        p = ASSETS_DIR / name
        if not p.is_file() or p.stat().st_size == 0:
            errors.append(f"Missing or empty asset: {name}")

    # Validate Quran corpus
    quran_gz = ASSETS_DIR / "quran_uthmani_full.json.gz"
    if quran_gz.is_file():
        with gzip.open(quran_gz, "rt", encoding="utf-8") as f:
            quran_data = json.load(f)
        surahs = quran_data.get("surahs", [])
        if len(surahs) != 114:
            errors.append(f"Expected 114 surahs in quran_uthmani_full.json.gz, found {len(surahs)}")
        total_ayahs = sum(len(s.get("a") or s.get("ayahs") or []) for s in surahs)
        if total_ayahs != 6236:
            errors.append(f"Expected 6236 ayahs in quran_uthmani_full.json.gz, found {total_ayahs}")

    # Validate Tafsirs
    for tafsir_name in ("tafsir_mukhtasar_full.json.gz", "tafsir_muyassar_full.json.gz"):
        tp = ASSETS_DIR / tafsir_name
        if tp.is_file():
            with gzip.open(tp, "rt", encoding="utf-8") as f:
                tdata = json.load(f)
            if not isinstance(tdata, dict) or len(tdata) != 114:
                errors.append(f"Expected 114 surah entries in {tafsir_name}, found {len(tdata)}")

    # Validate plain JSON catalogs
    for json_name in ("tajweed_rules_catalog.json", "stories.json", "word_timings.json"):
        jp = ASSETS_DIR / json_name
        if jp.is_file():
            with open(jp, "rt", encoding="utf-8") as f:
                data = json.load(f)
            if not data:
                errors.append(f"Empty JSON catalog: {json_name}")

    # Validate tajweed ayah markers & chunked/monolithic audio pack index
    markers_path = ASSETS_DIR / "tajweed_ayah_markers.txt"
    if markers_path.is_file():
        data_lines = [
            ln for ln in markers_path.read_text(encoding="utf-8").splitlines()
            if ln.strip() and not ln.lstrip().startswith("#")
        ]
        if len(data_lines) < 40 or not all("|" in ln for ln in data_lines):
            errors.append(f"Invalid or incomplete tajweed markers: {len(data_lines)} entries")

    idx_path = ASSETS_DIR / "quran_husary.idx"
    if idx_path.is_file():
        lines = [ln.strip() for ln in idx_path.read_text(encoding="utf-8").splitlines() if ln.strip()]
        if len(lines) != 6236:
            errors.append(f"quran_husary.idx expected 6236 slices, found {len(lines)}")
        if idx_path.stat().st_size < 100_000:
            errors.append(f"quran_husary.idx seems truncated: {idx_path.stat().st_size} bytes")

        chunk_dir = ASSETS_DIR / "husary_pak"
        legacy_pak = ASSETS_DIR / "quran_husary.pak"
        referenced_chunks: set[int] = set()
        sampled_slices: list[tuple[int | None, int, int]] = []
        for idx_i, line in enumerate(lines):
            parts = line.split(":")
            if len(parts) == 5:
                c_idx = int(parts[2])
                off = int(parts[3])
                length = int(parts[4])
                referenced_chunks.add(c_idx)
                if idx_i % 250 == 0:
                    sampled_slices.append((c_idx, off, length))
            elif len(parts) == 4:
                off = int(parts[2])
                length = int(parts[3])
                if idx_i % 250 == 0:
                    sampled_slices.append((None, off, length))
            else:
                errors.append(f"Invalid quran_husary.idx line format: {line}")
                break

        if referenced_chunks:
            if not chunk_dir.is_dir():
                errors.append("Missing asset directory: husary_pak/")
            else:
                for c_idx in sorted(referenced_chunks):
                    cp = chunk_dir / f"chunk_{c_idx:02d}.pak"
                    if not cp.is_file() or cp.stat().st_size == 0:
                        errors.append(f"Missing or empty audio chunk: husary_pak/{cp.name}")
                    elif cp.stat().st_size > 10 * 1024 * 1024:
                        errors.append(f"Audio chunk too large for workspace snapshot sync: {cp.name}")
        elif not legacy_pak.is_file() or legacy_pak.stat().st_size == 0:
            errors.append("Missing or empty asset: quran_husary.pak")

        for c_idx, off, length in sampled_slices:
            pak_file = (chunk_dir / f"chunk_{c_idx:02d}.pak") if c_idx is not None else legacy_pak
            if pak_file.is_file():
                with open(pak_file, "rb") as pf:
                    pf.seek(off)
                    magic = pf.read(4)
                    if magic != b"OggS" or length < 150:
                        errors.append(f"Corrupt audio slice header in {pak_file.name} at offset {off}")

    return errors


def check_metadata_and_strings() -> list[str]:
    errors: list[str] = []
    strings_path = ROOT / "app" / "src" / "main" / "res" / "values" / "strings.xml"
    metadata_path = ROOT / "metadata.json"
    if strings_path.is_file() and metadata_path.is_file():
        tree = ET.parse(strings_path)
        app_name_el = tree.getroot().find("./string[@name='app_name']")
        app_name = app_name_el.text.strip() if app_name_el is not None and app_name_el.text else ""
        meta = json.loads(metadata_path.read_text(encoding="utf-8"))
        meta_name = str(meta.get("name", "")).strip()
        if not app_name or app_name != meta_name:
            errors.append(f"App name mismatch: strings.xml='{app_name}' vs metadata.json='{meta_name}'")
    return errors


def check_github_file_sizes() -> list[str]:
    errors: list[str] = []
    ignored_dirs = {".git", ".gradle", ".kotlin", "build", ".build-outputs", ".aistudio", "public", ".idea", "captures"}
    ignored_exts = {".apk", ".aab", ".jks", ".keystore", ".hprof"}
    for dirpath, dirnames, filenames in os.walk(ROOT):
        dirnames[:] = [d for d in dirnames if d not in ignored_dirs]
        for fname in filenames:
            fpath = Path(dirpath) / fname
            if fpath.suffix in ignored_exts or fname == ".env":
                continue
            size = fpath.stat().st_size
            if size >= GITHUB_HARD_LIMIT_BYTES:
                mb = size / (1024 * 1024)
                errors.append(f"File exceeds GitHub 100 MiB limit ({mb:.1f} MiB): {fpath.relative_to(ROOT)}")
    return errors


def main() -> int:
    all_errors = [
        *check_required_files(),
        *check_assets(),
        *check_metadata_and_strings(),
        *check_github_file_sizes(),
    ]
    if all_errors:
        for err in all_errors:
            print(f"ERROR: {err}", file=sys.stderr)
        return 1
    print("OK: All repository files, offline Quran/Tafsir/Audio assets, metadata, and GitHub file-size checks passed.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
