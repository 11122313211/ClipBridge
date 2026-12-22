#!/usr/bin/env python3
"""Fail if an APK or AndroidManifest requests network or broad-visibility permissions."""

from __future__ import annotations

import argparse
import os
import re
import shutil
import subprocess
import sys
from pathlib import Path

FORBIDDEN = {
    "android.permission.INTERNET",
    "android.permission.ACCESS_NETWORK_STATE",
    "android.permission.ACCESS_WIFI_STATE",
    "android.permission.CHANGE_WIFI_STATE",
    "android.permission.QUERY_ALL_PACKAGES",
    "android.permission.BLUETOOTH",
    "android.permission.BLUETOOTH_ADMIN",
    "android.permission.BLUETOOTH_CONNECT",
    "android.permission.BLUETOOTH_SCAN",
    "android.permission.ACCESS_FINE_LOCATION",
    "android.permission.ACCESS_COARSE_LOCATION",
}

ALLOWED_DYNAMIC_RECEIVER = re.compile(
    r"^com\.clipbridge\.imemigrator(?:\.debug)?\.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION$"
)


def find_aapt2() -> str | None:
    sdk_roots = [
        os.environ.get("ANDROID_HOME"),
        os.environ.get("ANDROID_SDK_ROOT"),
    ]
    for root in filter(None, sdk_roots):
        build_tools = Path(root) / "build-tools"
        if not build_tools.is_dir():
            continue
        candidates = sorted(build_tools.glob("*/aapt2.exe")) + sorted(build_tools.glob("*/aapt2"))
        if candidates:
            return str(candidates[-1])
    return shutil.which("aapt2")


def apk_permissions(apk: Path) -> list[str]:
    aapt2 = find_aapt2()
    if not aapt2:
        raise RuntimeError("找不到 aapt2；请设置 ANDROID_HOME/ANDROID_SDK_ROOT 或安装 Build-Tools。")
    result = subprocess.run(
        [aapt2, "dump", "badging", str(apk)],
        check=True,
        capture_output=True,
        text=True,
        errors="replace",
    )
    return re.findall(r"uses-permission: name='([^']+)'", result.stdout)


def manifest_permissions(manifest: Path) -> list[str]:
    text = manifest.read_text(encoding="utf-8")
    return re.findall(r'<uses-permission[^>]*android:name="([^"]+)"', text)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("artifact", type=Path, help="APK 文件或 AndroidManifest.xml")
    args = parser.parse_args()

    if not args.artifact.exists():
        print(f"FAIL: 文件不存在: {args.artifact}", file=sys.stderr)
        return 2

    if args.artifact.suffix.lower() == ".apk":
        permissions = apk_permissions(args.artifact)
    else:
        permissions = manifest_permissions(args.artifact)

    forbidden = sorted(set(permissions) & FORBIDDEN)
    unexpected = sorted(
        permission
        for permission in set(permissions)
        if permission not in FORBIDDEN and not ALLOWED_DYNAMIC_RECEIVER.match(permission)
    )

    print("Permissions:")
    for permission in permissions or ["(none)"]:
        print(f"  - {permission}")

    if forbidden:
        print("\nFAIL: 检测到禁止的联网/敏感权限:", file=sys.stderr)
        for permission in forbidden:
            print(f"  - {permission}", file=sys.stderr)
        return 1

    if unexpected:
        print("\nFAIL: 检测到未在边界清单中的权限:", file=sys.stderr)
        for permission in unexpected:
            print(f"  - {permission}", file=sys.stderr)
        print("如确需新增，请先按 docs/BOUNDARIES.md 取得 A2 批准并更新脚本。", file=sys.stderr)
        return 1

    print("\nPASS: 零联网权限边界检查通过。")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
