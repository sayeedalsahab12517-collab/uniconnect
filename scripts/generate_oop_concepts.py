#!/usr/bin/env python3
"""Write docs/OOP_CONCEPTS.md from the `// OOP[...]` tags found in src/main/java.

Run again after ANY code change that moves lines:  python3 scripts/generate_oop_concepts.py
"""
import re

from oop_tags_common import CONCEPTS, ROOT, SOURCE_DIR, scan

OUT = ROOT / "docs" / "OOP_CONCEPTS.md"
ROWS_PER_CONCEPT = 3
DECLARATION = re.compile(
    r"^\s*(?:@\w+(?:\([^)]*\))?\s*)*"
    r"(?:(?:public|protected|private|static|final|abstract|default|synchronized|sealed|record)\s+)*"
    r"(?:(?P<kind>class|interface|enum|record)\s+(?P<type>\w+)"
    r"|(?:<[^>]+>\s+)?[\w.<>\[\], ?]+?\s+(?P<method>\w+)\s*\()")


def owner_of(path, tag_line):
    """Find the declaration that follows a tag (class name or method name)."""
    lines = (ROOT / path).read_text(encoding="utf-8").splitlines()
    for text in lines[tag_line:tag_line + 8]:
        stripped = text.strip()
        if not stripped or stripped.startswith(("//", "/*", "*", "@")):
            continue
        match = DECLARATION.match(text)
        if match and match["type"]:
            return match["type"]
        if match and match["method"]:
            return f"{class_of(lines, tag_line)}.{match['method']}()"
        return f"{class_of(lines, tag_line)} (field or statement)"
    return class_of(lines, tag_line)


def class_of(lines, tag_line):
    for text in reversed(lines[:tag_line]):
        match = re.match(r"^\s*(?:public |protected |private |static |final |abstract )*"
                         r"(?:class|interface|enum|record)\s+(\w+)", text)
        if match:
            return match.group(1)
    return "package"


def sentence(concept, text):
    text = text.strip().rstrip(".")
    return text[0].upper() + text[1:] + "."


def pick(entries):
    """Choose up to ROWS_PER_CONCEPT tags, preferring different files."""
    chosen, seen_files = [], set()
    for entry in entries:
        if entry[1] not in seen_files:
            chosen.append(entry)
            seen_files.add(entry[1])
        if len(chosen) == ROWS_PER_CONCEPT:
            return chosen
    for entry in entries:
        if entry not in chosen and len(chosen) < ROWS_PER_CONCEPT:
            chosen.append(entry)
    return chosen


def main():
    tags, _ = scan()
    by_concept = {name: [] for name in CONCEPTS}
    for concept, file, line, text in tags:
        by_concept.setdefault(concept, []).append((concept, file, line, text))
    out = ["# OOP concepts: where to find each one", "",
           "Every concept of the course checklist is tagged in the code with a one-line comment of the form",
           "`// OOP[Concept]: what is shown here`, placed directly above the code that demonstrates it.",
           "To grade quickly, open the file in the table and jump to the line number (the tag is on that line, the",
           "code starts on the next one). `scripts/verify_oop_tags.py` checks this table against the real code, and",
           "`scripts/generate_oop_concepts.py` rebuilds it after the code changes.", "",
           f"Source root: `{SOURCE_DIR.relative_to(ROOT).as_posix()}`. All {len(tags)} tags: "
           "`grep -rn \"OOP\\[\" src/main/java`.", "",
           "| Concept | File | Class/method | Line | One-sentence explanation |",
           "|---|---|---|---|---|"]
    for index, name in enumerate(CONCEPTS, start=1):
        for concept, file, line, text in pick(by_concept[name]):
            out.append(f"| {index}. {concept} | `{file}` | {owner_of(file, line)} | {line} | {sentence(concept, text)} |")
    OUT.parent.mkdir(exist_ok=True)
    OUT.write_text("\n".join(out) + "\n", encoding="utf-8")
    print(f"wrote {OUT.relative_to(ROOT)} with {len(out) - 11} rows")


if __name__ == "__main__":
    main()
