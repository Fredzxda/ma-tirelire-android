"""Small, read-only gate for Ma Tirelire; never print candidate secret values."""
import re
import subprocess
import sys
from pathlib import PurePosixPath

BLOCKED_SUFFIXES = {".apk", ".aab", ".jks", ".keystore", ".p12", ".pfx", ".mtbk",
                    ".db", ".db-wal", ".db-shm", ".sqlite", ".sqlite3", ".pem", ".key"}
BLOCKED_FILES = {"local.properties", "device.local.json", "gradle-daemon-jvm.properties"}
BLOCKED_DIRS = {".pr-work", "build", ".gradle", ".kotlin", ".idea", "captures"}
SIGNATURES = (
    re.compile(rb"-----BEGIN (?:[A-Z ]+ )?PRIVATE KEY-----"),
    re.compile(rb"\b(?:ghp_|github_pat_|gh[ousr]_|sk-proj-)[a-zA-Z0-9_-]{20,}\b"),
    re.compile(rb"\b(?:AKIA|ASIA)[A-Z0-9]{16}\b"),
    re.compile(rb"""(?i)\b(?:password|passwd|secret|api[_-]?key|access[_-]?token)\s*[:=]\s*['"][^'"]{12,}['"]"""),
)


def git(*args):
    return subprocess.run(["git", *args], check=True, stdout=subprocess.PIPE,
                          stderr=subprocess.PIPE).stdout


def blocked(path):
    item = PurePosixPath(path.lower())
    return (any(part in BLOCKED_DIRS for part in item.parts[:-1])
            or item.name in BLOCKED_FILES or item.name == ".env"
            or (item.name.startswith(".env.") and item.name not in {".env.example", ".env.template"})
            or item.suffix in BLOCKED_SUFFIXES)


def findings():
    names = git("diff", "--cached", "--name-only", "-z", "--no-renames", "--diff-filter=ACMT")
    for raw_path in filter(None, names.split(b"\0")):
        path = raw_path.decode("utf-8", "surrogateescape")
        if blocked(path):
            yield "fichier prive ou genere", ascii(path)
            continue
        patch = git("--literal-pathspecs", "diff", "--cached", "--no-color", "--no-renames",
                    "--no-ext-diff", "--no-textconv", "--unified=0", "--", path)
        in_hunk = False
        for line in patch.splitlines():
            if line.startswith(b"@@"):
                in_hunk = True
            elif in_hunk and line.startswith(b"+") and any(p.search(line[1:]) for p in SIGNATURES):
                yield "secret potentiel dans une ligne ajoutee", ascii(path)
                break


def main():
    try:
        problems = list(findings())
    except (OSError, subprocess.CalledProcessError):
        print("Impossible de verifier l'index Git.", file=sys.stderr)
        return 2
    for reason, path in problems:
        print(f"Blocage : {reason} : {path}", file=sys.stderr)
    if problems:
        return 1
    print("Index OK (controle heuristique).")
    return 0


if __name__ == "__main__":
    sys.exit(main())
