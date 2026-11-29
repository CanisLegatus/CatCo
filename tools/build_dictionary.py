#!/usr/bin/env python3
"""Build the CatCo Room seed from a checksum-pinned Kaikki Russian Wiktionary dump."""
import argparse
import gzip
import hashlib
import json
from pathlib import Path
import re
import sqlite3
import unicodedata
from urllib.request import Request, urlopen

ROOT = Path(__file__).resolve().parents[1]
URL = "https://kaikki.org/ruwiktionary/raw-wiktextract-data.jsonl.gz"
SOURCE = ROOT / "data/sources/ruwiktionary.jsonl.gz"
IPA_URL = "https://kaikki.org/dictionary/English/kaikki.org-dictionary-English.jsonl.gz"
IPA_SOURCE = ROOT / "data/sources/enwiktionary.jsonl.gz"
OUTPUT = ROOT / "android/app/src/main/assets/dictionary.db"
LEMMA = re.compile(r"[a-z]+(?:[-' ][a-z]+)*", re.IGNORECASE | re.ASCII)
CYRILLIC = re.compile(r"[а-яё]", re.IGNORECASE)
UK = {"великобритания", "британия", "брит.", "англия", "британское произношение",
      "uk", "received-pronunciation", "british", "rp", "general-british",
      "standard-southern-british", "standard-southern-british-english"}
RP = {"received-pronunciation", "rp", "general-british", "standard-southern-british",
      "standard-southern-british-english"}
PARTS = {"noun", "verb", "adj", "adv", "num", "pron", "prep", "conj", "intj", "det", "phrase"}
GRAMMAR = {"noun": "Существительные", "verb": "Глаголы", "adj": "Прилагательные",
           "adv": "Наречия", "num": "Числительные", "pron": "Местоимения", "prep": "Предлоги",
           "conj": "Союзы", "intj": "Междометия", "det": "Определители", "phrase": "Выражения"}
META = re.compile(
    r"^(статьи|омонимы|слова|фразеологизмы|английск|заимств|корень|лексем|многознач|"
    r"требуется|имена собственные|singularia|pluralia|устойчивые сочетания)", re.I
)
ROOM_SCHEMA = ROOT / "android/app/schemas/com.catco.app.data.DictionaryDatabase/1.json"
BEGINNER_GROUPS = {
    "Животные": "animal cat dog kitten puppy beaver bird rabbit fox wolf bear duck horse cow sheep goat fish mouse rat",
    "Еда и напитки": "food water tea coffee milk apple banana bread cheese rice potato egg sugar salt cake fruit juice",
    "Дом": "house home room bedroom bathroom kitchen table chair bed door window floor wall roof garden book",
    "Семья": "family child parent mother father son daughter sister brother grandmother grandfather aunt uncle cousin",
    "Школа": "school teacher pupil student lesson pen pencil paper notebook book classroom study learn read write",
    "Цвета": "colour red green blue black white yellow pink brown orange purple grey",
    "Природа": "flower tree grass sun moon star sky cloud rain snow river sea mountain wind forest",
    "Приветствия": "hello please goodbye welcome thanks sorry",
}
BEGINNER = {word: label for label, words in BEGINNER_GROUPS.items() for word in words.split()}
# Three manually checked common headwords where source dialect tags or inflection were ambiguous.
REVIEWED_IPA = {
    ("kitten", "noun"): "/ˈkɪtən/",
    ("milk", "noun"): "/mɪlk/",
    ("read", "verb"): "/riːd/",
}
SENSE_PREFIX = re.compile(
    r"^(?:(?:зоол|ботан|орнитол|разг|перен|истор|книжн|устар|редк|брит|амер|"
    r"поэт|исч|неисч|собир|техн|шутл|муз|спорт|архит|анат)\.\s*,?\s*)+", re.I
)


def create_schema(db):
    schema = json.loads(ROOM_SCHEMA.read_text(encoding="utf-8"))["database"]
    for entity in schema["entities"]:
        name = entity["tableName"]
        db.execute(entity["createSql"].replace("${TABLE_NAME}", name))
        for index in entity.get("indices", []):
            db.execute(index["createSql"].replace("${TABLE_NAME}", name))
    db.execute(f"PRAGMA user_version={schema['version']}")



def normalize(text):
    return " ".join(unicodedata.normalize("NFC", text).split())


def british_pronunciations(row):
    accepted = {}
    for sound in row.get("sounds", []):
        tags = {str(tag).casefold() for tag in sound.get("tags", []) + sound.get("raw_tags", [])}
        ipa = normalize(sound.get("ipa", ""))
        if tags & UK and "plural" not in tags and re.fullmatch(r"(?:/[^/]+/|\[[^\[\]]+\])", ipa):
            normalized = f"/{ipa[1:-1].replace('.', '')}/"
            rank = (0 if tags & RP else 1) + (2 if ipa.startswith("[") else 0)
            accepted[normalized] = min(rank, accepted.get(normalized, rank))
    return accepted


def best_ipa(candidates, core_word):
    if candidates:
        minimum_rank = min(candidates.values())
        best = sorted(ipa for ipa, rank in candidates.items() if rank == minimum_rank)
        if len(best) == 1 or core_word:
            return best[0]
    return None


def collect_english(source, russian_records):
    pronunciations, extra_records = {}, {}
    british_markers = re.compile(
        rb'British|Received-Pronunciation|"UK"|"RP"|Standard-Southern-British', re.I
    )
    with gzip.open(source, "rb") as dump:
        for line in dump:
            if b'"ipa"' not in line or not british_markers.search(line):
                continue
            row = json.loads(line)
            word, pos = row.get("word", ""), row.get("pos")
            if row.get("lang_code") != "en" or pos not in PARTS or not LEMMA.fullmatch(word):
                continue
            if {"form-of", "alt-of", "US", "American", "offensive", "vulgar", "obsolete"}.intersection(
                    row.get("tags", [])):
                continue
            key = (word, pos)
            values = british_pronunciations(row)
            if not values:
                continue
            if key in russian_records:
                existing = pronunciations.setdefault(key, {})
                for ipa, rank in values.items():
                    existing[ipa] = min(rank, existing.get(ipa, rank))
            selected = best_ipa(values, word in BEGINNER)
            if not selected or key in russian_records:
                continue
            senses = {}
            for item in row.get("translations", []):
                if item.get("code", item.get("lang_code")) != "ru" or not item.get("sense"):
                    continue
                if {"vulgar", "offensive", "slang"}.intersection(item.get("tags", [])):
                    continue
                translation = normalize(item.get("word", "")).replace("\u0301", "")
                if re.fullmatch(r"[А-Яа-яЁё]+(?:[- ][А-Яа-яЁё]+){0,5}", translation):
                    senses.setdefault(item["sense"], set()).add(translation)
            if not senses:
                continue
            topics = {c["name"] for c in row.get("categories", [])
                      if isinstance(c, dict) and c.get("kind") in {"topic", "set"}
                      and c.get("name") and len(c["name"]) <= 80}
            glosses = [", ".join(sorted(words)) for words in senses.values()]
            previous = extra_records.get(key)
            if previous is not None and selected != previous["selected"]:
                continue
            record = extra_records.setdefault(key, {"selected": selected, "senses": [], "topics": set()})
            record["senses"].extend(glosses)
            record["topics"].update(topics)
    return pronunciations, extra_records


def collect(source):
    records = {}
    with gzip.open(source, "rt", encoding="utf-8") as dump:
        for line in dump:
            row = json.loads(line)
            if row.get("lang_code") != "en" or row.get("pos") not in PARTS:
                continue
            word, pos = normalize(row["word"]), row["pos"]
            if not LEMMA.fullmatch(word) or {"form-of", "alt-of", "US", "American"}.intersection(row.get("tags", [])):
                continue
            pronunciations = british_pronunciations(row)
            senses = []
            for sense in row.get("senses", []):
                if {"form-of", "alt-of", "obsolete", "vulgar", "offensive", "slang"}.intersection(sense.get("tags", [])):
                    continue
                for gloss in sense.get("glosses", []):
                    gloss = normalize(gloss)
                    if re.search(r"(^|[,.]\s*)(?:вульг|бран|амер|жарг)\.|^(?:сленг|презр)", gloss, flags=re.I):
                        continue
                    gloss = re.split(r"(?<=[А-Яа-яЁё])\s+[a-z]+(?:\s+[a-z]+){2,}", gloss,
                                     maxsplit=1, flags=re.I)[0]
                    gloss = re.sub(r"^исч\. и неисч\.\s*", "", gloss, flags=re.I)
                    gloss = re.sub(r" во всех значениях$", "", gloss, flags=re.I)
                    if re.match(r"^(?:брит\.\s*)?то же, что [a-z-]+;", gloss, flags=re.I):
                        gloss = gloss.partition(";")[2].strip()
                    gloss = SENSE_PREFIX.sub("", gloss)
                    if CYRILLIC.search(gloss) and not re.search(r"[{}\[\]<>]", gloss):
                        senses.append(gloss)
            if not senses:
                continue
            topics = {x.removesuffix("/en") for x in row.get("categories", [])
                      if x.endswith("/en") and not META.search(x)}
            key = (word, pos)
            record = records.setdefault(key, {"ipa": set(), "senses": [], "topics": set()})
            record["ipa"].update(pronunciations)
            record["senses"].extend(senses)
            record["topics"].update(topics)
    return records


def build(source, output, digest, ipa_source, ipa_digest):
    records = collect(source)
    pronunciations, english_records = collect_english(ipa_source, records) if ipa_source else ({}, {})
    output.parent.mkdir(parents=True, exist_ok=True)
    temporary = output.with_suffix(".db.tmp")
    temporary.unlink(missing_ok=True)
    topics = set()
    included = set()
    en_pronunciations = 0
    en_translations = 0
    reviewed_count = 0
    with sqlite3.connect(temporary) as db:
        create_schema(db)
        for word, pos in sorted(records.keys() | english_records.keys()):
            key = (word, pos)
            russian = records.get(key)
            record = russian or english_records[key]
            if russian:
                ipa = (best_ipa(pronunciations.get(key, {}), word in BEGINNER)
                       if word in BEGINNER else None)
                ipa_origin = "en" if ipa else "ru"
                if not ipa and russian["ipa"]:
                    ipa = sorted(russian["ipa"])[0]
                if not ipa:
                    ipa = best_ipa(pronunciations.get(key, {}), word in BEGINNER)
                    ipa_origin = "en"
            else:
                ipa = record["selected"]
                ipa_origin = "en"
            if key in REVIEWED_IPA:
                ipa = REVIEWED_IPA[key]
                ipa_origin = "reviewed"
                reviewed_count += 1
            if not ipa:
                continue
            en_pronunciations += int(ipa_origin == "en")
            en_translations += int(russian is None)
            identity = f"wk:{word}:{pos}"
            senses = list(dict.fromkeys(record["senses"]))
            page = word.replace(" ", "_")
            ru_page = f"https://ru.wiktionary.org/wiki/{page}#Английский"
            en_page = f"https://en.wiktionary.org/wiki/{page}#English"
            source_url = ru_page if russian else en_page
            ipa_url = ru_page if ipa_origin == "ru" else en_page
            if ipa_origin == "reviewed":
                ipa_url = f"https://dictionary.cambridge.org/pronunciation/english/{page}"
            db.execute("INSERT INTO entries VALUES (?,?,?,?,?,?,?)",
                       (identity, word, ipa, json.dumps(senses, ensure_ascii=False),
                        pos, source_url, ipa_url))
            db.execute("INSERT INTO entry_search(entryId,word,russian) VALUES (?,?,?)",
                       (identity, word, " ".join(senses)))
            categories = record["topics"] | {GRAMMAR[pos]}
            if word in BEGINNER:
                categories.update({BEGINNER[word], "Базовая лексика"})
            topics.update(record["topics"])
            if record["topics"]:
                included.add(identity)
            db.executemany("INSERT INTO entry_categories VALUES (?,?)",
                           ((identity, category) for category in sorted(categories)))
        count, lemmas = db.execute("SELECT count(*), count(DISTINCT word) FROM entries").fetchone()
        if not count or db.execute("PRAGMA integrity_check").fetchone() != ("ok",):
            raise RuntimeError("Empty or invalid dictionary")
        assert db.execute("SELECT count(*) FROM entry_search").fetchone() == (count,)
        assert db.execute("SELECT count(DISTINCT entryId) FROM entry_categories").fetchone() == (count,)
    temporary.replace(output)
    with output.open("rb") as seed:
        database_sha256 = hashlib.file_digest(seed, "sha256").hexdigest()
    report = dict(source=URL, sha256=digest, database_sha256=database_sha256,
                  entries=count, lemmas=lemmas,
                  entries_with_source_topics=len(included), source_topics=len(topics),
                  supplemental_ipa_source=IPA_URL if ipa_source else None,
                  supplemental_ipa_sha256=ipa_digest, supplemental_ipa_entries=en_pronunciations,
                  entries_with_english_source_translations=en_translations,
                  manually_reviewed_ipa_entries=reviewed_count,
                  ipa_policy="Explicitly British or Received Pronunciation only")
    (ROOT / "data/dictionary-report.json").write_text(
        json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
    )
    print(json.dumps(report, ensure_ascii=False))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source", type=Path, default=SOURCE)
    parser.add_argument("--output", type=Path, default=OUTPUT)
    parser.add_argument("--download", action="store_true")
    parser.add_argument("--sha256", required=True)
    parser.add_argument("--ipa-source", type=Path, default=IPA_SOURCE)
    parser.add_argument("--ipa-sha256")
    args = parser.parse_args()
    checked_source(URL, args.source, args.sha256, args.download)
    if args.ipa_sha256:
        checked_source(IPA_URL, args.ipa_source, args.ipa_sha256, args.download)
    build(args.source, args.output, args.sha256,
          args.ipa_source if args.ipa_sha256 else None, args.ipa_sha256)


def checked_source(url, path, expected, download):
    if download:
        path.parent.mkdir(parents=True, exist_ok=True)
        temporary = path.with_suffix(".part")
        request = Request(url, headers={"User-Agent": "CatCo dictionary build (github.com/CanisLegatus/CatCo)"})
        with urlopen(request, timeout=120) as response, temporary.open("wb") as target:
            while chunk := response.read(1024 * 1024):
                target.write(chunk)
        temporary.replace(path)
    with path.open("rb") as source:
        digest = hashlib.file_digest(source, "sha256").hexdigest()
    if digest != expected.lower():
        raise SystemExit(f"Source checksum mismatch for {path.name}: {digest}")


if __name__ == "__main__":
    main()
