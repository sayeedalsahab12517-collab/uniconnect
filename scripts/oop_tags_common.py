"""Shared helpers for the OOP tag scripts (scan the Java sources for `// OOP[Concept]: text` comments)."""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SOURCE_DIR = ROOT / "src" / "main" / "java"

CONCEPTS = [
    "Classes and objects", "Encapsulation", "Inheritance", "Polymorphism-Overriding", "Polymorphism-Overloading",
    "Runtime Polymorphism", "Abstraction", "Interfaces", "Constructors", "this and super", "Static Members",
    "Final Keyword", "Access Modifiers", "Exception Handling", "Packages and Imports", "Collections", "Generics",
    "Enums", "Composition and Aggregation", "Nested Classes", "Lambdas and Streams", "Comparable and Comparator",
    "equals hashCode toString", "instanceof and Casting", "Design Patterns", "SOLID", "Cloning and Snapshot",
    "Varargs and Switch Expressions", "Multithreading", "File IO",
]

TAG_LINE = re.compile(r"^\s*// OOP\[([^\]]+)\]: (\S.*)$")
LOOSE_TAG = re.compile(r"//\s*OOP\[")


def scan():
    """Return (tags, malformed). tags: list of (concept, relative_path, line_number, text)."""
    tags, malformed = [], []
    for path in sorted(SOURCE_DIR.rglob("*.java")):
        relative = path.relative_to(ROOT).as_posix()
        for number, line in enumerate(path.read_text(encoding="utf-8").splitlines(), start=1):
            match = TAG_LINE.match(line)
            if match:
                tags.append((match.group(1), relative, number, match.group(2).strip()))
            elif LOOSE_TAG.search(line):
                malformed.append((relative, number, line.strip()))
    return tags, malformed
