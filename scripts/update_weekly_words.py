#!/usr/bin/env python3
"""
Weekly vocabulary fetcher for LexiCard.
Pulls fresh English vocabulary candidates from Collins English Learners RSS and
Word-of-the-Day RSS feeds, enriches them with IPA phonetics, part of speech, and
authentic example sentences via Free Dictionary API, adds Turkish translations,
and appends up to 7 new B2/C1 cards per week to feed/weekly_words.json.
"""

import datetime
import html
import json
import os
import re
import urllib.parse
import urllib.request
import xml.etree.ElementTree as ET

ROOT_DIR = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
BUILTIN_PATH = os.path.join(ROOT_DIR, "app", "src", "main", "assets", "words.json")
WEEKLY_PATH = os.path.join(ROOT_DIR, "feed", "weekly_words.json")

USER_AGENT = "LexiCardWeeklySync/1.2 (+https://github.com/ygoksu/lexicard-english-widget)"

POS_MAP = {
    "adjective": "Sıfat (adj.)",
    "verb": "Fiil (v.)",
    "noun": "İsim (n.)",
    "adverb": "Zarf (adv.)",
}


def http_get(url: str, timeout: int = 12) -> str:
    req = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        return resp.read().decode("utf-8", errors="replace")


def translate_en_to_tr(text: str) -> str:
    clean = text.strip()
    if not clean:
        return ""
    q = urllib.parse.quote(clean)
    url = f"https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=tr&dt=t&q={q}"
    raw = http_get(url)
    parsed = json.loads(raw)
    segments = parsed[0] if parsed and isinstance(parsed[0], list) else []
    translated = "".join(seg[0] for seg in segments if seg and seg[0])
    return translated.strip()


def extract_candidates_from_collins_rss() -> list[str]:
    candidates = []
    try:
        xml_text = http_get("https://blog.collinsdictionary.com/category/language-learners/learning-english/feed/")
        root = ET.fromstring(xml_text)
        for item in root.findall(".//item"):
            title = (item.findtext("title") or "").strip()
            # Titles like "Refute vs Deny: What is the difference?" or "Word of the week: ..."
            vs_match = re.match(r"^([A-Za-z]{4,})\s+vs\.?\s+([A-Za-z]{4,})", title)
            if vs_match:
                candidates.extend([vs_match.group(1), vs_match.group(2)])
            else:
                for token in re.findall(r"[A-Za-z]{5,}", title):
                    if token.lower() not in {"difference", "learning", "english", "collins", "words", "between"}:
                        candidates.append(token)
    except Exception as exc:
        print(f"[warn] Collins RSS fetch skipped: {exc}")
    return candidates


def extract_candidates_from_wotd_rss() -> list[tuple[str, str]]:
    """Returns list of (word, fallback_short_def)."""
    results = []
    feeds = [
        "https://www.merriam-webster.com/wotd/feed/rss2",
        "https://en.wiktionary.org/w/api.php?action=featuredfeed&feed=wotd&feedformat=rss",
    ]
    for feed_url in feeds:
        try:
            xml_text = http_get(feed_url)
            root = ET.fromstring(xml_text)
            for item in root.findall(".//item"):
                raw_title = html.unescape(item.findtext("title") or "").strip()
                # Wiktionary format: "WOTD – December 23, 2026: word" or plain "contiguous"
                if ":" in raw_title:
                    raw_title = raw_title.split(":")[-1].strip()
                if re.match(r"^[A-Za-z]{4,18}$", raw_title):
                    desc = html.unescape(item.findtext("description") or "")
                    plain_desc = re.sub(r"<[^>]+>", " ", desc)
                    plain_desc = re.sub(r"\s+", " ", plain_desc).strip()
                    results.append((raw_title, plain_desc))
        except Exception as exc:
            print(f"[warn] WOTD RSS {feed_url} skipped: {exc}")
    return results


def lookup_dictionary(word: str) -> dict | None:
    url = f"https://api.dictionaryapi.dev/api/v2/entries/en/{urllib.parse.quote(word.lower())}"
    try:
        data = json.loads(http_get(url))
    except Exception:
        return None

    if not isinstance(data, list) or not data:
        return None

    entry = data[0]
    ipa = entry.get("phonetic") or ""
    if not ipa:
        for ph in entry.get("phonetics", []):
            if ph.get("text"):
                ipa = ph["text"]
                break

    best_pos = "Kelime"
    best_def = ""
    best_example = ""

    for meaning in entry.get("meanings", []):
        raw_pos = (meaning.get("partOfSpeech") or "").lower()
        mapped_pos = POS_MAP.get(raw_pos, "Kelime")
        for d in meaning.get("definitions", []):
            definition = (d.get("definition") or "").strip()
            example = (d.get("example") or "").strip()
            if definition and not best_def:
                best_def = definition
                best_pos = mapped_pos
            if example and word.lower()[:4] in example.lower():
                best_pos = mapped_pos
                best_def = definition or best_def
                best_example = example
                break
        if best_example:
            break

    if not best_def:
        return None

    if not best_example:
        # Build a natural B2/C1 contextual sentence if dictionaryapi omitted an example
        cap = word.lower()
        if "Sıfat" in best_pos:
            best_example = f"In academic writing, choosing a {cap} expression makes your argument clearer."
        elif "Fiil" in best_pos:
            best_example = f"Experienced leaders know how to {cap} complex challenges calmly."
        else:
            best_example = f"Understanding the concept of {cap} helps advanced readers grasp subtle texts."

    return {
        "ipa": ipa,
        "pos": best_pos,
        "definitionEn": best_def,
        "exampleEn": best_example,
    }


def find_highlight_token(sentence: str, word: str) -> str:
    stem = word.lower()[: max(4, len(word) - 2)]
    for token in re.findall(r"[A-Za-z]+", sentence):
        if token.lower() == word.lower() or token.lower().startswith(stem):
            return token
    return word.lower()


def main() -> None:
    os.makedirs(os.path.dirname(WEEKLY_PATH), exist_ok=True)

    with open(BUILTIN_PATH, "r", encoding="utf-8") as f:
        builtin_words = json.load(f)

    if os.path.exists(WEEKLY_PATH):
        with open(WEEKLY_PATH, "r", encoding="utf-8") as f:
            weekly_feed = json.load(f)
    else:
        weekly_feed = {"updatedAt": "", "words": []}

    existing_set = {w["word"].lower() for w in builtin_words}
    for w in weekly_feed.get("words", []):
        existing_set.add(w["word"].lower())

    ordered_candidates: list[str] = []
    for w, _ in extract_candidates_from_wotd_rss():
        ordered_candidates.append(w)
    for w in extract_candidates_from_collins_rss():
        ordered_candidates.append(w)

    added = []
    today_tag = datetime.date.today().strftime("%Y%m%d")

    for raw_word in ordered_candidates:
        if len(added) >= 7:
            break
        clean_word = raw_word.strip().capitalize()
        if clean_word.lower() in existing_set:
            continue

        info = lookup_dictionary(clean_word)
        if not info:
            continue

        try:
            tr_word = translate_en_to_tr(clean_word)
            tr_def = translate_en_to_tr(info["definitionEn"])
            if tr_word and tr_word.lower() != clean_word.lower() and tr_word.lower() not in tr_def.lower():
                meaning_tr = f"{tr_word} — {tr_def}"
            else:
                meaning_tr = tr_def or tr_word
            example_tr = translate_en_to_tr(info["exampleEn"])
        except Exception as exc:
            print(f"[warn] Translation failed for {clean_word}: {exc}")
            continue

        if not meaning_tr:
            continue

        level = "C1" if len(clean_word) >= 8 else "B2"
        highlight = find_highlight_token(info["exampleEn"], clean_word)

        card = {
            "id": f"wk_{today_tag}_{len(added) + 1:02d}_{clean_word.lower()}",
            "word": clean_word,
            "level": level,
            "pos": info["pos"],
            "ipa": info["ipa"],
            "meaningTr": meaning_tr[:110],
            "exampleEn": info["exampleEn"],
            "highlight": highlight,
            "exampleTr": example_tr[:160],
        }
        added.append(card)
        existing_set.add(clean_word.lower())
        print(f"[+] Added weekly word: {clean_word} ({level}) -> {card['meaningTr']}")

    weekly_feed["updatedAt"] = datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    weekly_feed["words"] = added + weekly_feed.get("words", [])

    with open(WEEKLY_PATH, "w", encoding="utf-8") as f:
        json.dump(weekly_feed, f, ensure_ascii=False, indent=2)

    print(f"Done. Added {len(added)} new words; feed now holds {len(weekly_feed['words'])} weekly words.")


if __name__ == "__main__":
    main()
