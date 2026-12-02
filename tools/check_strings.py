#!/usr/bin/env python3
"""Localisation guard rails.

Checks that:
  1. every strings.xml is well-formed XML;
  2. values/ and values-lt/ declare exactly the same keys;
  3. a translated string uses the same format placeholders as its English
     original (a dropped %1$s is a runtime crash, not a cosmetic bug);
  4. every R.string.* referenced from Kotlin actually exists;
  5. no string resource is unused.

Run from the repository root:  python3 tools/check_strings.py
Exit status is non-zero when a check fails, so it can be used in CI.
"""

from __future__ import annotations

import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

RES = Path("app/src/main/res")
SRC = Path("app/src/main/java")
BASE = RES / "values" / "strings.xml"
TRANSLATIONS = [RES / "values-lt" / "strings.xml"]

PLACEHOLDER = re.compile(r"%(\d+\$)?[a-zA-Z]")
R_STRING_REFERENCE = re.compile(r"R\.string\.([A-Za-z0-9_]+)")

# Keys referenced only from XML (manifest, themes) rather than Kotlin.
XML_ONLY_KEYS = {"app_name"}


def load(path: Path) -> dict[str, str]:
    root = ET.parse(path).getroot()
    entries: dict[str, str] = {}
    for element in root.findall("string"):
        name = element.get("name")
        if name is None:
            raise SystemExit(f"{path}: <string> without a name attribute")
        if name in entries:
            raise SystemExit(f"{path}: duplicate key {name}")
        entries[name] = "".join(element.itertext())
    return entries


def placeholders(value: str) -> list[str]:
    return sorted(PLACEHOLDER.findall(value))


def main() -> int:
    failures: list[str] = []

    base = load(BASE)
    print(f"{BASE}: {len(base)} keys, well-formed")

    for translation_path in TRANSLATIONS:
        translated = load(translation_path)
        print(f"{translation_path}: {len(translated)} keys, well-formed")

        missing = sorted(set(base) - set(translated))
        extra = sorted(set(translated) - set(base))
        for key in missing:
            failures.append(f"{translation_path}: missing key '{key}'")
        for key in extra:
            failures.append(f"{translation_path}: key '{key}' is not in the base file")

        for key in sorted(set(base) & set(translated)):
            if placeholders(base[key]) != placeholders(translated[key]):
                failures.append(
                    f"{translation_path}: '{key}' placeholder mismatch "
                    f"({placeholders(base[key])} vs {placeholders(translated[key])})"
                )

    referenced: set[str] = set()
    for kotlin_file in SRC.rglob("*.kt"):
        referenced |= set(R_STRING_REFERENCE.findall(kotlin_file.read_text("utf-8")))
    print(f"{SRC}: {len(referenced)} distinct R.string references")

    for key in sorted(referenced - set(base)):
        failures.append(f"R.string.{key} is referenced but not declared")

    unused = sorted(set(base) - referenced - XML_ONLY_KEYS)
    for key in unused:
        failures.append(f"string '{key}' is declared but never used")

    # Also verify the locale list matches the shipped translations.
    locales_config = RES / "xml" / "locales_config.xml"
    declared = {
        element.get("{http://schemas.android.com/apk/res/android}name")
        for element in ET.parse(locales_config).getroot()
    }
    expected = {"en"} | {p.parent.name.removeprefix("values-") for p in TRANSLATIONS}
    if declared != expected:
        failures.append(f"{locales_config}: declares {declared}, expected {expected}")

    if failures:
        print("\nFAILED:")
        for failure in failures:
            print(f"  - {failure}")
        return 1

    print("\nAll localisation checks passed.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
