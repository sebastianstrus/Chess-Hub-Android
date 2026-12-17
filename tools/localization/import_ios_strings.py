#!/usr/bin/env python3
"""Converts the iOS string catalogue into Android string resources.

    python3 tools/localization/import_ios_strings.py [--ios ~/Desktop/Chess-Hub]

Reads
    <ios>/Chess Hub/Resources/Localizable.xcstrings   every translated text
    key_map.tsv                                       Android name for every iOS key
    android_strings.json                              texts that only exist on Android, and
                                                      wording that has to differ from iOS
Writes
    app/src/main/res/values*/strings.xml              one file per language
    app/src/main/res/xml/locales_config.xml           the languages offered by Android's settings

The script fails loudly when a key is missing from the map, when a translation is
missing, or when a translation does not use the same arguments as the English text.
"""

import argparse
import json
import re
import sys
from pathlib import Path
from xml.sax.saxutils import escape

HERE = Path(__file__).resolve().parent
RES = HERE.parent.parent / "app" / "src" / "main" / "res"

# iOS language code -> Android resource qualifier. "en" lives in plain `values`.
QUALIFIERS = {
    "en": "",
    "en-AU": "en-rAU",
    "en-CA": "en-rCA",
    "en-GB": "en-rGB",
    "es-MX": "b+es+419",      # also serves every other Latin American Spanish
    "fr-CA": "fr-rCA",
    "he": "iw",               # Android still resolves Hebrew through its legacy code
    "id": "in",               # ... and Indonesian too
    "pt-BR": "pt",            # default Portuguese, as on iOS
    "pt-PT": "pt-rPT",
    "zh-Hans": "b+zh+Hans",
    "zh-Hant": "b+zh+Hant",
}

# Plain `values` serves US English only: for just "en" Android prefers a variant such as en-CA.
TAGS = {"en": "en-US"}

PLACEHOLDER = re.compile(r"%(?:(\d+)\$)?(lld|ld|d|@)")
PLURAL_ORDER = ["zero", "one", "two", "few", "many", "other"]


def qualifier(lang):
    return QUALIFIERS.get(lang, lang)


def convert_placeholders(text):
    """%lld / %@ -> positional Java arguments. Numbers are grouped, as SwiftUI does."""
    counter = 0

    def repl(match):
        nonlocal counter
        counter += 1
        index = int(match.group(1)) if match.group(1) else counter
        return f"%{index}$s" if match.group(2) == "@" else f"%{index}$,d"

    return PLACEHOLDER.sub(repl, text)


def arguments(text):
    return sorted(set(re.findall(r"%\d\$(?:,d|s)", text)))


def to_resource(text):
    text = escape(text)
    text = text.replace("\\", "\\\\").replace("'", "\\'").replace('"', '\\"').replace("\n", "\\n")
    if text[:1] in "@?":
        text = "\\" + text
    return text


def read_map():
    names = {}
    skipped = set()
    order = []
    section = None
    for raw in (HERE / "key_map.tsv").read_text(encoding="utf-8").splitlines():
        if not raw:
            continue
        if raw.startswith("#"):
            if raw.startswith("# ---"):
                section = raw[5:].strip()
            continue
        name, key = raw.split("\t")
        key = key.replace("\\n", "\n")
        if name == "-":
            skipped.add(key)
        else:
            names.setdefault(name, []).append(key)
            if name not in [n for _, n in order]:
                order.append((section, name))
    return names, skipped, order


def translation(entry, key, lang):
    """Returns a plain string, or a dict of plural category -> string."""
    unit = entry.get("localizations", {}).get(lang)
    if unit is None:
        return key if lang == "en" else None
    if "variations" in unit:
        return {q: convert_placeholders(v["stringUnit"]["value"])
                for q, v in unit["variations"]["plural"].items()}
    return convert_placeholders(unit["stringUnit"]["value"])


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--ios", default="~/Desktop/Chess-Hub")
    args = parser.parse_args()
    ios = Path(args.ios).expanduser()

    catalogue = json.loads((ios / "Chess Hub/Resources/Localizable.xcstrings").read_text(encoding="utf-8"))["strings"]
    android = json.loads((HERE / "android_strings.json").read_text(encoding="utf-8"))
    names, skipped, order = read_map()

    errors = []
    mapped = {k for keys in names.values() for k in keys}
    for key in catalogue:
        if key not in mapped and key not in skipped:
            errors.append(f"iOS key is not in key_map.tsv: {key!r}")

    languages = sorted({lang for e in catalogue.values() for lang in e.get("localizations", {})})

    for lang in languages:
        resources = {}
        for name, keys in names.items():
            values = []
            for key in keys:
                value = translation(catalogue[key], key, lang)
                if value is None:
                    errors.append(f"{lang}: no translation for {key!r}")
                    continue
                values.append(value)
            if not values:
                continue
            if any(v != values[0] for v in values):
                print(f"note: {lang}: {name} differs between {keys}, using the first one", file=sys.stderr)
            resources[name] = values[0]

        for name, texts in android.items():
            if name.startswith("_"):
                continue
            base = lang.split("-")[0]
            text = texts.get(lang, texts.get(base if base != lang else lang))
            if text is None:
                errors.append(f"{lang}: no Android text for {name}")
                continue
            resources[name] = text

        # A text is a plural everywhere as soon as it is one in English.
        for name in list(resources):
            english = [translation(catalogue[k], k, "en") for k in names.get(name, [])]
            if english and isinstance(english[0], dict) and isinstance(resources[name], str):
                # Both numbers look the same in these languages, but Android expects to be told so.
                quantities = ("one", "other") if lang in ("nb", "sv") else ("other",)
                resources[name] = {quantity: resources[name] for quantity in quantities}

        # Same arguments as English, whatever the language.
        for name, value in resources.items():
            if name in android:
                reference = android[name]["en"]
            else:
                reference = translation(catalogue[names[name][0]], names[name][0], "en")
            if isinstance(value, dict):
                if "other" not in value:
                    errors.append(f"{lang}: {name} has no 'other' form")
                if arguments(value.get("other", "")) != arguments(reference["other"]):
                    errors.append(f"{lang}: {name} arguments differ: {value}")
            elif arguments(value) != arguments(reference):
                errors.append(f"{lang}: {name} arguments differ: {value!r}")

        lines = ['<?xml version="1.0" encoding="utf-8"?>',
                 "<!-- Generated by tools/localization/import_ios_strings.py. Do not edit by hand. -->",
                 "<resources>",
                 "    <!-- Tells the app which of its translations Android has picked. -->",
                 f'    <string name="language_tag">{TAGS.get(lang, lang)}</string>',
                 ""]
        current = None
        for section, name in order + [("Android only", n) for n in android
                                      if not n.startswith("_") and n not in names]:
            if name not in resources:
                continue
            if section != current:
                if current is not None:
                    lines.append("")
                lines.append(f"    <!-- {section} -->")
                current = section
            value = resources[name]
            if isinstance(value, dict):
                lines.append(f'    <plurals name="{name}">')
                for quantity in PLURAL_ORDER:
                    if quantity in value:
                        lines.append(f'        <item quantity="{quantity}">{to_resource(value[quantity])}</item>')
                lines.append("    </plurals>")
            else:
                lines.append(f'    <string name="{name}">{to_resource(value)}</string>')
        lines.append("</resources>")

        suffix = qualifier(lang)
        folder = RES / ("values" if not suffix else f"values-{suffix}")
        folder.mkdir(parents=True, exist_ok=True)
        (folder / "strings.xml").write_text("\n".join(lines) + "\n", encoding="utf-8")

    locales = "\n".join(f'    <locale android:name="{TAGS.get(lang, lang)}" />' for lang in languages)
    (RES / "xml" / "locales_config.xml").write_text(
        '<?xml version="1.0" encoding="utf-8"?>\n'
        "<!-- Generated by tools/localization/import_ios_strings.py. Do not edit by hand. -->\n"
        '<locale-config xmlns:android="http://schemas.android.com/apk/res/android">\n'
        f"{locales}\n</locale-config>\n", encoding="utf-8")

    if errors:
        print("\n".join(errors), file=sys.stderr)
        sys.exit(f"{len(errors)} problem(s)")
    print(f"{len(languages)} languages, {len(order) + sum(1 for n in android if not n.startswith('_') and n not in names)} texts each")


if __name__ == "__main__":
    main()
