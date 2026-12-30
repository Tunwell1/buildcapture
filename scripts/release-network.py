"""Run the dedicated acceptance suite on loopback using exported Forge launches.

Prepare with gradlew releaseLaunches -PreleaseChecks and a separate project cache.
Only this driver's own subprocesses and build/release-checks directories are used.
"""
import argparse
import importlib.util
import json
import os
from pathlib import Path
import socket
import shutil
import subprocess
import threading
import time


ROOT = Path(__file__).resolve().parents[1]
WORK = ROOT / "build" / "release-checks"


def option(args, key, value):
    args = list(args)
    if key in args:
        args[args.index(key) + 1] = str(value)
    else:
        args += [key, str(value)]
    return args


def fresh(name):
    path = WORK / name
    if path.exists():
        archive = WORK / "history"
        archive.mkdir(exist_ok=True)
        path.rename(archive / (name + "-" + str(time.time_ns())))
    path.mkdir(parents=True)
    return path


def launch(java, kind, directory, properties, username=None, ready=None, config=None):
    if config is None:
        config = json.loads((WORK / (kind + ".json")).read_text(encoding="utf-8"))
    args = option(config["args"], "--gameDir", directory)
    if username:
        args = option(args, "--username", username)
        args = option(args, "--width", 800)
        args = option(args, "--height", 450)
    jvm = [a for a in config["jvmArgs"] if not a.startswith(("-Xmx", "-Xms", "-Dbuildcapture.exportLaunch", "-Dforge.logging.console.level"))]
    jvm += ["-Xms128m", "-Xmx" + ("1400m" if not username else "1100m"), "-Dforge.logging.console.level=info"]
    jvm += ["-D" + key + "=" + str(value) for key, value in properties.items()]
    env = os.environ.copy()
    env.update(config["environment"])
    command = [str(java), *jvm, "-cp", config["classpath"], config["main"], *args]
    process = subprocess.Popen(command, cwd=directory, env=env, stdin=subprocess.DEVNULL,
                               stdout=subprocess.PIPE, stderr=subprocess.STDOUT)

    def output():
        with (directory / "console.log").open("wb") as log:
            for line in iter(process.stdout.readline, b""):
                log.write(line)
                log.flush()
                if ready is not None and b"RELEASE SERVER READY" in line:
                    ready.server_ready = True
                    ready.set()
                if b"RELEASE " in line:
                    print(directory.name + ": " + line.decode("utf-8", errors="replace").rstrip(), flush=True)
        if ready is not None:
            ready.set()

    threading.Thread(target=output, daemon=True).start()
    return process


def old_peer(java, port):
    path = fresh("old-peer")
    legacy = ROOT / "build/verify14/classes-build"
    classes = path / "classes"
    shutil.copytree(legacy / "classes/java/main", classes, ignore=shutil.ignore_patterns("Verify*.class"))
    package = classes / "com/tunwell/buildcapture/client"
    for source in (WORK / "classes-build/classes/java/main/com/tunwell/buildcapture/client").glob("OldPeerProbe*.class"):
        shutil.copy2(source, package / source.name)
    config = json.loads((WORK / "runClient.json").read_text())
    replacements = {
        str(WORK / "classes-build/classes/java/main"): str(classes),
        str(WORK / "classes-build/resources/main"): str(legacy / "resources/main"),
    }
    for source, dest in replacements.items():
        config["classpath"] = config["classpath"].replace(source, dest).replace(source.replace('\\', '/'), dest.replace('\\', '/'))
        for key, value in config["environment"].items():
            config["environment"][key] = value.replace(source, dest).replace(source.replace('\\', '/'), dest.replace('\\', '/'))
    (path / "options.txt").write_text("lang:en_us\nrenderDistance:2\nmipmapLevels:0\nsoundCategory_master:0.0\ntutorialStep:none\n")
    process = launch(java, "runClient", path, {"buildcapture.oldPeer": "true", "buildcapture.releaseAddress": f"127.0.0.1:{port}"},
                     username="ProbeOld", config=config)
    try:
        if process.wait(timeout=120) or not (path / "expected-rejection.txt").exists():
            raise RuntimeError("Actual alpha.5 peer was not rejected correctly")
    finally:
        if process.poll() is None:
            process.terminate(); process.wait(timeout=10)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--java", type=Path, required=True, help="Java 8 java executable")
    parsed = parser.parse_args()
    with socket.socket() as probe:
        probe.bind(("127.0.0.1", 0))
        port = probe.getsockname()[1]
    server = fresh("server")
    (server / "eula.txt").write_text("eula=true\n")
    (server / "server.properties").write_text(
        f"server-ip=127.0.0.1\nserver-port={port}\nonline-mode=false\n"
        "level-name=probe\nview-distance=3\nspawn-protection=0\n"
        "generate-structures=false\nspawn-monsters=false\nspawn-animals=false\nmax-tick-time=-1\n")
    marker = WORK / "network-pass.txt"
    marker.unlink(missing_ok=True)
    processes = []
    ready = threading.Event()
    try:
        dedicated = launch(parsed.java, "runServer", server, {"buildcapture.releaseServer": "true"}, ready=ready)
        processes.append(dedicated)
        if not ready.wait(180) or not getattr(ready, "server_ready", False) or dedicated.poll() is not None:
            raise RuntimeError("Dedicated server did not become ready; see server/console.log")
        module = importlib.util.spec_from_file_location("vanilla_probe", Path(__file__).with_name("vanilla-probe.py"))
        vanilla = importlib.util.module_from_spec(module)
        module.loader.exec_module(vanilla)
        print("RELEASE VANILLA " + json.dumps(vanilla.verify(port)), flush=True)
        old_peer(parsed.java, port)
        for who in ["Alice", "Bob"]:
            client = fresh("client-" + who.lower())
            (client / "options.txt").write_text(
                "lang:en_us\nguiScale:2\nrenderDistance:3\nmipmapLevels:0\nmaxFps:120\n"
                "pauseOnLostFocus:false\nsoundCategory_master:0.0\ntutorialStep:none\n")
            processes.append(launch(parsed.java, "runClient", client,
                                    {"buildcapture.releaseClient": "true", "buildcapture.releaseAddress": f"127.0.0.1:{port}"},
                                    username="Probe" + who))
        codes = []
        for who, process in zip(["alice", "bob"], processes[1:]):
            codes.append(process.wait(timeout=420))
            if codes[-1] or not (WORK / ("client-" + who) / "passed.txt").exists():
                raise RuntimeError("Network client failed: " + who + "; see its console.log")
        codes.append(dedicated.wait(timeout=60))
        if any(codes) or not marker.exists():
            raise RuntimeError("Network suite failed: " + repr(codes))
        print("RELEASE DRIVER PASS", flush=True)
    finally:
        for process in processes:
            if process.poll() is None:
                process.terminate()
                try:
                    process.wait(timeout=10)
                except subprocess.TimeoutExpired:
                    process.kill()


if __name__ == "__main__":
    main()
