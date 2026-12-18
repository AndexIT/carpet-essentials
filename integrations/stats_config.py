"""Run before MinecraftStats, using a fresh generated config for every update."""
import argparse
import os
import tempfile
import json
from pathlib import Path
from uuid import UUID


def merge(config, export):
    if not isinstance(export, dict) or set(export) - {'exclude'}:
        raise ValueError('Unexpected bot export')
    manual = config['players']['excludeUUIDs']
    automatic = export.get('exclude', [])
    if not isinstance(manual, list) or not isinstance(automatic, list):
        raise ValueError('Expected UUID arrays')
    combined = list(dict.fromkeys(str(UUID(value)) for value in manual + automatic))
    return {**config, 'players': {**config['players'], 'excludeUUIDs': combined}}


def local_worlds(config):
    """Support the 26.3 players/stats layout without changing older paths."""
    updated = []
    for source in config['server']['sources']:
        world = Path(source['path']) / source['worldName']
        if (world / 'players' / 'stats').is_dir():
            if (world / 'stats').is_dir():
                raise ValueError(f'Ambiguous stats folders at {world}, select one explicitly')
            source = {**source, 'worldName': (Path(source['worldName']) / 'players').as_posix()}
        updated.append(source)
    return {**config, 'server': {**config['server'], 'sources': updated}}


def save_generated(destination, config, inputs):
    if destination.resolve() in {p.resolve() for p in inputs}:
        raise ValueError('Output must differ from the manual config and the bot export')
    tmp = None
    try:
        with tempfile.NamedTemporaryFile('w', dir=destination.parent, delete=False, encoding='utf-8') as out:
            tmp = Path(out.name)
            json.dump(config, out, indent=2)
        os.replace(tmp, destination)
    finally:
        if tmp is not None:
            tmp.unlink(missing_ok=True)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('base', type=Path)
    parser.add_argument('export', type=Path)
    parser.add_argument('--local-worlds', action='store_true')
    parser.add_argument('--output', type=Path)
    args = parser.parse_args()
    base = json.loads(args.base.read_text(encoding='utf-8-sig'))
    export = json.loads(args.export.read_text(encoding='utf-8-sig'))
    result = merge(base, export)
    if args.local_worlds:
        result = local_worlds(result)
    if args.output:
        save_generated(args.output, result, [args.base, args.export])
    else:
        print(json.dumps(result, indent=2))
