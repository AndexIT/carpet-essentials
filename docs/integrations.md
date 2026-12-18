# Integrations

## BlueMap

Install BlueMap's own dependencies for the relevant game version. Carpet Essentials works without BlueMap or Fabric Networking. The default `completeFakeDisconnect true` completes the Fabric network addon's disconnect lifecycle through an internal reflective bridge. Check for an existing persisted false override.

If the rule was disabled, the last eight disconnections can be recovered for 60 seconds of monotonic time, followed by weak-reference-only recovery. Enabling the rule drains the queue once, on a server tick. A new login with the same UUID, an online player or server shutdown invalidates recovery. Unlink does not cancel the queue. Recovery after garbage collection or restart is not guaranteed. A stale marker may require BlueMap reload during maintenance. Check logs for "Fabric fake player disconnect bridge unavailable" if an integration is incompatible.

## MinecraftStats on Linux

1. Enable `exportBotStatsIds` before spawn. The world file `carpet-lab-stats.json` contains an `exclude` array of bot UUIDs. Registration alone does not generate an exclusion; spawn with export enabled. Exclusions remain after unlink so historical bot statistics stay excluded. Vanilla statistics are not rewritten.
2. Copy your complete working CLI configuration to `/opt/minecraftstats/config.base.json`. Set server.sources, players.excludeUUIDs (including manual exclusions) and data.documentRoot appropriately. Example source: `[{"path":"/srv/minecraft","worldName":"world"}]`. Preserve all other configuration.
3. Copy `integrations/stats_config.py` and `integrations/update.sh` next to it. Adapt the Java classpath to your installed CLI. Requires Python 3, Java and flock. The job user needs read access to the world and write access to the working/output directories.
4. Preview the merged configuration, then run manually:

```sh
python3 stats_config.py config.base.json /srv/minecraft/world/carpet-lab-stats.json --local-worlds --output config.preview.json
sh update.sh
```

5. Compare the original and filtered leaderboards, checking that bots are absent, real players remain and manual exclusions are preserved. Run twice. Verify that a malformed export fails without invoking the CLI.
6. Only after a successful manual run, schedule the job under the service account, for example:

```cron
PATH=/usr/local/bin:/usr/bin:/bin
*/15 * * * * /bin/sh /opt/minecraftstats/update.sh >> /opt/minecraftstats/update.log 2>&1
```

The script generates a temporary merged file per run, prevents concurrent execution and fails closed on adapter errors. It cannot detect a stale but valid export. Inspect the first scheduled run and server export logs. For rollback, restore the previous job/configuration and regenerate the site; preserve the exclusions file.

## Karpet migration

The historical related-accounts.json name registry is read alongside Carpet Essentials's UUID-based registry. Legacy names are reserved case-insensitively. The list command counts UUID assignments only. Work on a stopped-server backup.

Prepare owners.json and bots.json as exact name-to-verified-UUID maps and humans.json as an array of human UUIDs. Generate a preview:

```sh
python3 integrations/migrate_links.py related-accounts.json owners.json bots.json --human-ids humans.json > preview.json
```

Check exit status, spelling, identity, inventory and duplicates. Never use failed output. Merge the reviewed preview into the copied UUID registry manually, retaining retired and existing assignments. Remove only migrated pairs from the copied legacy registry. Do not rename playerdata files. Compare login, control, inventory, disconnection and statistics before and after the migration. Restore the entire backup if anything differs.
