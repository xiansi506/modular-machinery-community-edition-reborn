"""Check release contents and the Forge GameTest baseline using only Python's stdlib."""
import argparse
import re
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
TEST = ROOT / "src/gameTest"
MIN_REQUIRED = 38
CRITICAL = {
    "fullBeforePayment", "fluidAdmission", "failedMultiResourceCommit",
    "paidFactoryRecovery", "paidInputRecovery", "willSnapshotMerge",
    "parallelPowerLoss", "hundredFactories", "editorExport", "structureExport",
    "meFluidPersistence", "blockedOutputRepair", "checkReloadBoundary",
}


def check_jar(path):
    version = re.search(r"^mod_version=(\S+)", (ROOT / "gradle.properties").read_text(
        encoding="utf-8"), re.MULTILINE).group(1)
    test_classes = {p.stem for p in (TEST / "java").rglob("*.java")}
    resources = TEST / "resources"
    test_assets = {p.relative_to(resources).as_posix() for p in resources.rglob("*") if p.is_file()}
    with ZipFile(path) as jar:
        if jar.testzip() is not None:
            raise SystemExit("Invalid production JAR")
        metadata = jar.read("META-INF/mods.toml").decode()
        if not re.search(r'(?m)^version\s*=\s*"' + re.escape(version) + r'"\s*$', metadata):
            raise SystemExit(f"Expected mod_version {version}")
        leaks = [n for n in jar.namelist() if n in test_assets or n.startswith("data/mmcer_test/")
                 or (n.endswith(".class") and Path(n).stem.split("$")[0] in test_classes)]
        if leaks:
            raise SystemExit(f"Test files in production JAR: {leaks}")
    print(f"Verified production JAR {version}")


def check_tests(path):
    log = path.read_text(encoding="utf-8", errors="replace")
    summary = re.findall(r"\bAll (\d+) required tests passed\b", log)
    # Forge reports a total, not individual passing names. Check critical declarations separately.
    required = []
    for source in (TEST / "java").rglob("*.java"):
        code = re.sub(r"/\*.*?\*/|//[^\n]*", "", source.read_text(encoding="utf-8"), flags=re.S)
        for options, name in re.findall(
                r"@GameTest\b\s*(\([^)]*\))?\s*public\s+static\s+void\s+(\w+)\s*\(", code):
            if not re.search(r"required\s*=\s*false", options):
                required.append(name)
    missing = CRITICAL.difference(required)
    if missing:
        raise SystemExit(f"Missing required GameTests: {sorted(missing)}")
    minimum = max(MIN_REQUIRED, len(required))
    if len(summary) != 1 or int(summary[0]) < minimum:
        raise SystemExit(f"Expected one summary with at least {minimum} required passes, got {summary}")
    print(f"Verified {summary[0]} required passes and {len(CRITICAL)} critical declarations")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("check", choices=["jar", "tests"])
    parser.add_argument("path", type=Path)
    args = parser.parse_args()
    (check_jar if args.check == "jar" else check_tests)(args.path)
