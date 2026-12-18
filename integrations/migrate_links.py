"""Build a self-service registry from an explicitly verified legacy UUID mapping.

This command emits a preview JSON to stdout and leaves the input files intact.
"""
import argparse
import hashlib
import json
from pathlib import Path
from uuid import UUID


def offline_uuid(name):
    value = hashlib.md5(f"OfflinePlayer:{name}".encode("utf-8")).digest()
    return UUID(bytes=value, version=3)


def migrate(legacy, owners, fake_ids, reserved=()):
    if not all(isinstance(obj, dict) for obj in (legacy, owners, fake_ids)):
        raise ValueError("Expected three JSON objects")
    real_ids = {UUID(uid) for uid in [*owners.values(), *reserved]}
    grouped = {}
    seen_names = set()
    seen_ids = set()
    for owner, names in legacy.items():
        owner_id = str(UUID(owners[owner]))
        if not isinstance(names, list):
            raise ValueError(f"{owner}: expected an array of bot names")
        for name in names:
            if not isinstance(name, str) or not name or len(name) > 16:
                raise ValueError(f"Invalid bot name in links for {owner}")
            key = name.casefold()
            bot_id = UUID(fake_ids[name])
            if bot_id in real_ids or bot_id not in {offline_uuid(name), offline_uuid(name.lower())}:
                raise ValueError(f"{name}: confirm the offline bot UUID and every human exclusion")
            if key in seen_names or bot_id in seen_ids:
                raise ValueError(f"{name}: duplicated name or UUID, resolve the legacy conflict first")
            seen_names.add(key)
            seen_ids.add(bot_id)
            grouped.setdefault(owner_id, []).append(name)
    return grouped


def read(path):
    return json.loads(path.read_text(encoding="utf-8-sig"))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("links", type=Path)
    parser.add_argument("owners", type=Path, help="Verified mapping from historical owner names to UUIDs")
    parser.add_argument("bots", type=Path, help="Verified mapping from bot names to UUIDs")
    parser.add_argument("--human-ids", type=Path, help="Optional JSON array of other known human UUIDs")
    args = parser.parse_args()
    print(json.dumps(migrate(read(args.links), read(args.owners), read(args.bots),
                             read(args.human_ids) if args.human_ids else ()), indent=2))
