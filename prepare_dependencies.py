"""Prepare a private build dependency cache without touching the Minecraft launcher."""
import argparse
import hashlib
import json
import urllib.request
import urllib.parse
import zipfile
from pathlib import Path

DEPENDENCIES = {
    "26.3": ("yt9oDFOj", "fabric-carpet-26.3+v260915.jar",
             "7c40b93e807ed914064176898037117097446c6cc76e6a80a856c8bf7f7659f9"),
    "26.4": ("njLz4gX0", "fabric-carpet-26.4+v261209.jar",
             "fee2a4e4671e6eb259698990bb52aa86ff0c9add2416f842146c9b6b595a79ba"),
}
FABRIC = {
    "fabric-loader/0.20.1/fabric-loader-0.20.1.jar":
        "d0c5a082e07410aaff9de7ab196aa6b4236002870f9ba3ad5c1260fcce5110ad",
    "sponge-mixin/0.17.5+mixin.0.8.7/sponge-mixin-0.17.5+mixin.0.8.7.jar":
        "03f0065023bfc3045d71bfb99872451d9ad5a0800a5a0dac34ab8c7d5c134f5d",
}


def fetch(url, target, digest, algorithm="sha256"):
    if target.is_file() and hashlib.new(algorithm, target.read_bytes()).hexdigest() == digest:
        return
    with urllib.request.urlopen(url, timeout=30) as response:
        payload = response.read()
    if hashlib.new(algorithm, payload).hexdigest() != digest:
        raise ValueError(f"Hash mismatch for {url}")
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_bytes(payload)


def prepare(version, dest):
    release_id, filename, carpet_hash = DEPENDENCIES[version]
    dest.mkdir(parents=True, exist_ok=True)
    with urllib.request.urlopen("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json", timeout=15) as response:
        index = json.load(response)
    entry = next(item for item in index["versions"] if item["id"] == version)
    manifest = dest / "version.json"
    fetch(entry["url"], manifest, entry["sha1"], "sha1")
    vendor = json.loads(manifest.read_bytes())
    for item in ("client", "server"):
        resource = vendor["downloads"][item]
        fetch(resource["url"], dest / (item + ".jar"), resource["sha1"], "sha1")
    for path, digest in FABRIC.items():
        fetch("https://maven.fabricmc.net/net/fabricmc/" + path,
              dest / Path(path).name, digest)
    fetch("https://cdn.modrinth.com/data/TQTTVgYE/versions/" + release_id + "/" + urllib.parse.quote(filename),
          dest / "carpet.jar", carpet_hash)
    with zipfile.ZipFile(dest / "server.jar") as server:
        for name in server.namelist():
            if name.startswith("META-INF/libraries/") and name.endswith(".jar"):
                server.extract(name, dest)
    print(f"Verified build dependency cache for {version} at {dest}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("version", choices=DEPENDENCIES)
    parser.add_argument("directory", type=Path)
    opts = parser.parse_args()
    prepare(opts.version, opts.directory.resolve())
