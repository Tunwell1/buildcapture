"""Verify copies of real legacy test worlds using legacy and candidate mod classes.

Legacy directories are required input; never mutates them. Original captures,
backup history and blueprints are compared by SHA-256 before/after migration.
"""
import argparse
import copy
import hashlib
import importlib.util
import json
import os
from pathlib import Path
import shutil

spec = importlib.util.spec_from_file_location("release_network", Path(__file__).with_name("release-network.py"))
network = importlib.util.module_from_spec(spec)
spec.loader.exec_module(network)
ROOT, WORK = network.ROOT, network.WORK


def hashes(game):
    roots = [game / "buildcapture_structures", game / "saves/legacy/datapacks",
             game / "saves/legacy/buildcapture_backups", game / "saves/legacy/buildcapture_blueprints"]
    return {str(p.relative_to(game)): hashlib.sha256(p.read_bytes()).hexdigest()
            for root in roots if root.exists() for p in root.rglob("*.nbt")}


def legacy_config(config, classes, resources):
    result = copy.deepcopy(config)
    replacements = {
        (WORK / "classes-build/classes/java/main").resolve(): classes.resolve(),
        (WORK / "classes-build/resources/main").resolve(): resources.resolve(),
    }
    result["classpath"] = os.pathsep.join(str(replacements.get(Path(p).resolve(), p)) for p in config["classpath"].split(os.pathsep))
    for key, value in result["environment"].items():
        for source, dest in replacements.items():
            value = value.replace(str(source), str(dest)).replace(source.as_posix(), dest.as_posix())
        result["environment"][key] = value
    return result


def run(java, directory, mode, version, config):
    (directory / "options.txt").write_text("lang:en_us\nguiScale:2\nrenderDistance:3\nmipmapLevels:0\n"
                                          "soundCategory_master:0.0\ntutorialStep:none\n")
    marker = directory / "upgrade-pass.txt"
    marker.unlink(missing_ok=True)
    process = network.launch(java, "runClient", directory,
                             {"buildcapture.upgradeMode": mode, "buildcapture.expectedVersion": version},
                             username="Tester", config=config)
    try:
        code = process.wait(timeout=240)
        if code or not marker.exists():
            raise RuntimeError("Upgrade probe failed in " + str(directory))
    finally:
        if process.poll() is None:
            process.terminate()
            process.wait(timeout=10)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--java", required=True, type=Path)
    parser.add_argument("--candidate", required=True)
    args = parser.parse_args()
    current = json.loads((WORK / "runClient.json").read_text())
    results = []
    for short, version, world in [
        ("verify13", "1.3.0", "verify41176146771200"),
        ("verify14", "1.4.0-alpha.5", "verify50345021903900"),
    ]:
        legacy = ROOT / "build" / short
        old_classes = legacy / "classes-build/classes/java/main"
        old_resources = legacy / "classes-build/resources/main"
        source = legacy / "run/saves" / world
        if not old_classes.is_dir() or not old_resources.is_dir() or not source.is_dir():
            raise RuntimeError("Legacy fixture is unavailable: " + short)
        original = {str(p.relative_to(source)): hashlib.sha256(p.read_bytes()).hexdigest()
                    for p in source.rglob("*.nbt")}
        fixture = network.fresh("upgrade-" + short + "-legacy")
        classes = fixture / "classes"
        shutil.copytree(old_classes, classes, ignore=shutil.ignore_patterns("Verify*.class"))
        package = classes / "com/tunwell/buildcapture/client"
        for p in (WORK / "classes-build/classes/java/main/com/tunwell/buildcapture/client").glob("UpgradeProbe*.class"):
            shutil.copy2(p, package / p.name)
        shutil.copytree(source, fixture / "saves/legacy")
        shutil.copytree(legacy / "run/buildcapture_structures", fixture / "buildcapture_structures")
        run(args.java, fixture, "fixture", version, legacy_config(current, classes, old_resources))
        before = hashes(fixture)
        assert any("buildcapture_blueprints" in name for name in before), "No genuine legacy blueprint"
        candidate = network.fresh("upgrade-" + short + "-candidate")
        shutil.copytree(fixture / "saves", candidate / "saves")
        shutil.copytree(fixture / "buildcapture_structures", candidate / "buildcapture_structures")
        run(args.java, candidate, "verify", args.candidate, current)
        assert hashes(candidate) == before, "Migration changed captures, backups or the pinned blueprint"
        assert original == {str(p.relative_to(source)): hashlib.sha256(p.read_bytes()).hexdigest()
                            for p in source.rglob("*.nbt")}, "Original source was changed"
        result = {"from": version, "to": args.candidate, "nbtFilesUnchanged": len(before),
                  "blueprint": "resumed with materials, origin and manual layer", "original": "untouched"}
        results.append(result)
        print(json.dumps(result), flush=True)
    (WORK / "upgrade-results.json").write_text(json.dumps(results, indent=2))
    print("RELEASE UPGRADE DRIVER PASS", flush=True)


if __name__ == "__main__":
    main()
