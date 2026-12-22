#!/usr/bin/env python3
"""Check tracked files and optional APK for secrets, personal data and build-machine paths."""

from __future__ import annotations

import argparse
import re
import subprocess
import sys
import zipfile
from pathlib import Path

FORBIDDEN_PATH_PATTERNS = [
    re.compile(r"(^|/)local\.properties$"),
    re.compile(r"\.(jks|keystore)$", re.IGNORECASE),
    re.compile(r"(^|/)release/.*\.(apk|aab)$", re.IGNORECASE),
    re.compile(r"(^|/)keystore\.properties$", re.IGNORECASE),
    re.compile(r"(^|/)\.env$"),
]

FORBIDDEN_CONTENT_PATTERNS = [
    re.compile(r"clipbridge2026", re.IGNORECASE),
    re.compile(r"/working_dir(?:/|\\\\)", re.IGNORECASE),
    re.compile(r"C:\\\\Users\\\\", re.IGNORECASE),
    re.compile(r"/Users/[^/\s]+/"),
    re.compile(r"/home/[^/\s]+/"),
    re.compile(r"3012754033"),
    re.compile(r"@qq\.com", re.IGNORECASE),
    re.compile(r"-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----"),
    re.compile(r"\bghp_[A-Za-z0-9]{20,}"),
    re.compile(r"\bgithub_pat_[A-Za-z0-9_]{20,}"),
    re.compile(r"\bAKIA[0-9A-Z]{16}\b"),
    re.compile(r"\bsk-[A-Za-z0-9]{20,}"),
]

TEXT_SUFFIXES = {
    ".md",
    ".txt",
    ".kt",
    ".kts",
    ".xml",
    ".yml",
    ".yaml",
    ".json",
    ".properties",
    ".pro",
    ".gitignore",
    ".py",
    ".sh",
    ".bat",
}


def tracked_files() -> list[Path]:
    try:
        output = subprocess.check_output(
            ["git", "ls-files", "-z"],
            text=True,
            errors="replace",
        )
    except (OSError, subprocess.CalledProcessError):
        return [path for path in Path.cwd().rglob("*") if path.is_file()]

    return [Path(item) for item in output.split("\0") if item]


def is_text_file(path: Path) -> bool:
    if path.suffix.lower() in TEXT_SUFFIXES or path.name in {".gitignore", "gradlew"}:
        return True
    try:
        return b"\0" not in path.read_bytes()[:4096]
    except OSError:
        return False


def scan_text(label: str, text: str) -> list[str]:
    findings: list[str] = []
    for pattern in FORBIDDEN_CONTENT_PATTERNS:
        match = pattern.search(text)
        if match:
            findings.append(f"{label}: matched {pattern.pattern!r} near {match.group(0)!r}")
    return findings


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", nargs="?", type=Path, help="可选：发布 APK，检查 zip 内容")
    args = parser.parse_args()

    findings: list[str] = []
    files = tracked_files()

    for path in files:
        normalized = path.as_posix()
        if path.resolve() == Path(__file__).resolve():
            continue
        for pattern in FORBIDDEN_PATH_PATTERNS:
            if pattern.search(normalized):
                findings.append(f"{normalized}: 禁止提交的文件类型")

        if not path.exists() or not is_text_file(path):
            continue
        try:
            text = path.read_text(encoding="utf-8", errors="replace")
        except OSError:
            continue
        findings.extend(scan_text(normalized, text))

    if args.apk:
        if not args.apk.exists():
            findings.append(f"{args.apk}: APK 不存在")
        else:
            with zipfile.ZipFile(args.apk) as archive:
                for name in archive.namelist():
                    if name.endswith("/"):
                        continue
                    try:
                        payload = archive.read(name)
                    except (KeyError, OSError):
                        continue
                    findings.extend(
                        scan_text(f"{args.apk}::{name}", payload.decode("utf-8", errors="ignore"))
                    )

    if findings:
        print("FAIL: 发布脱敏检查发现问题：", file=sys.stderr)
        for finding in findings:
            print(f"  - {finding}", file=sys.stderr)
        return 1

    print(f"PASS: 已检查 {len(files)} 个跟踪文件" + (" 与 APK 内容" if args.apk else "") + "，未发现敏感信息。")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
