"""Validate the index or working tree selected by check_project.py."""
import json
import re
import subprocess
from xml.etree import ElementTree as ET

PROVIDER = "app/src/main/java/com/lexicard/vocabwidget/widget/VocabWidgetProvider.kt"
LAYOUTS = ["app/src/main/res/layout/widget_vocab_" + size + ".xml"
           for size in ("compact", "card", "expanded")]
WORDS = "app/src/main/assets/words.json"
FEED = "feed/weekly_words.json"


def check(read, paths, full):
    errors = []
    try:
        if full or paths.intersection([PROVIDER, *LAYOUTS]):
            ids = set(re.findall(r"\bR\.id\.(\w+)", read(PROVIDER).decode()))
            android = "{http://schemas.android.com/apk/res/android}"
            for path in LAYOUTS:
                nodes = {n.get(android + "id", "").split("/")[-1]: n
                         for n in ET.fromstring(read(path)).iter()}
                missing = (ids | {"btn_quick_add", "widget_root"}) - nodes.keys()
                if missing:
                    errors.append(f"{path}: missing IDs {sorted(missing)}")
                elif nodes["widget_root"].get(android + "layout_height") != "match_parent":
                    errors.append(f"{path}: widget_root must fill launcher height")
        for path in (WORDS, FEED):
            if not full and path not in paths:
                continue
            rows = json.loads(read(path))
            if path == FEED:
                rows = rows["words"]
            seen = set()
            for i, row in enumerate(rows):
                fields = ("id", "word", "meaningTr", "exampleEn", "highlight")
                if not all(isinstance(row.get(k), str) and row[k].strip() for k in fields):
                    errors.append(f"{path}[{i}]: incomplete card")
                    continue
                if row["id"] in seen or row["highlight"].casefold() not in row["exampleEn"].casefold():
                    errors.append(f"{path}[{i}]: duplicate id or missing highlight")
                seen.add(row["id"])
    except (KeyError, ValueError, TypeError, AttributeError, OSError, ET.ParseError,
            subprocess.CalledProcessError) as error:
        errors.append(f"LexiCard validation failed: {error}")
    return errors
