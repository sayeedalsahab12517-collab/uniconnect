#!/usr/bin/env python3
"""Fail (exit 1) unless all 30 OOP concepts are tagged in the code and docs/OOP_CONCEPTS.md matches the code.

Run from anywhere:  python3 scripts/verify_oop_tags.py
"""
import re
import sys

from oop_tags_common import CONCEPTS, ROOT, scan

DOC = ROOT / "docs" / "OOP_CONCEPTS.md"
ROW = re.compile(r"^\|\s*(?P<concept>[^|]+?)\s*\|\s*`(?P<file>[^`]+)`\s*\|[^|]*\|\s*(?P<line>\d+)\s*\|")


def main():
    tags, malformed = scan()
    counts = {name: 0 for name in CONCEPTS}
    unknown = set()
    for concept, _, _, _ in tags:
        if concept in counts:
            counts[concept] += 1
        else:
            unknown.add(concept)

    problems = []
    problems += [f"malformed tag at {f}:{n}: {text}" for f, n, text in malformed]
    problems += [f"unknown concept name in a tag: [{name}]" for name in sorted(unknown)]
    problems += [f"MISSING concept: {name}" for name in CONCEPTS if counts[name] == 0]
    problems += check_document(tags)

    print(f"{'Concept':35} Tags")
    for index, name in enumerate(CONCEPTS, start=1):
        print(f"{index:2}. {name:32} {counts[name]:3}  {'OK' if counts[name] else 'MISSING'}")
    print(f"\nTotal tags: {len(tags)} in {len({t[1] for t in tags})} files")
    if problems:
        print("\nFAILED:")
        for problem in problems:
            print(" -", problem)
        return 1
    print(f"PASS: all {len(CONCEPTS)} OOP concepts are tagged and docs/OOP_CONCEPTS.md matches the code")
    return 0


def check_document(tags):
    """Every table row must point at a real tag of that concept, and every concept needs a row."""
    if not DOC.exists():
        return ["docs/OOP_CONCEPTS.md does not exist (run scripts/generate_oop_concepts.py)"]
    at_line = {(file, line): concept for concept, file, line, _ in tags}
    documented, problems = set(), []
    for text in DOC.read_text(encoding="utf-8").splitlines():
        match = ROW.match(text)
        if not match:
            continue
        concept = re.sub(r"^\d+\.\s*", "", match["concept"])
        file, line = match["file"], int(match["line"])
        documented.add(concept)
        if at_line.get((file, line)) != concept:
            problems.append(f"table row [{concept}] {file}:{line} does not point at a [{concept}] tag")
    problems += [f"docs/OOP_CONCEPTS.md has no row for: {name}" for name in CONCEPTS if name not in documented]
    return problems


if __name__ == "__main__":
    sys.exit(main())
