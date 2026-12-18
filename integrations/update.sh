#!/bin/sh
set -eu
cd "${STATS_HOME:-/opt/minecraftstats}"
exec 9>.update.lock
flock -n 9 || exit 75
cfg=$(mktemp "$PWD/config.generated.XXXXXXXX.json")
trap 'rm -f "$cfg"' EXIT
trap 'exit 1' HUP INT TERM
python3 stats_config.py config.base.json "${BOT_EXPORT:-/srv/minecraft/world/carpet-lab-stats.json}" --local-worlds --output "$cfg"
test -s "$cfg"
java -cp 'classes-official:json-original.jar' de.pdinklag.mcstats.cli.MinecraftStatsCLI "$cfg"
