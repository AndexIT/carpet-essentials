# Configuration and commands

Use `/carpet <rule> <value>` to change the current session, or `/carpet setDefault <rule> <value>` to persist it. Review existing settings after migration. The bot profile below is an example, not a mandatory server policy.

| Rule | Default | Bot profile | No-bot profile | Effect |
| --- | --- | --- | --- | --- |
| allowOnlyOwnedBots | true | true | true | Restricts players to assigned bots and blocks shadow. False restores legacy unrestricted-name behavior. |
| allowBotSpawn | true | true | false | Permits new spawns; disabling does not remove existing bots. |
| selfServiceBotLinks | false | true | false | Enables only /player link <bot>; admin assignments and existing registrations remain independent. |
| registeredBotsPerPlayer | 3 | 1 | 3 | Self-service registration limit per owner. Zero prevents new registrations. Lowering it preserves existing assignments. |
| limitBots | -1 | 3 | -1 | Global active-bot limit in protected mode. -1 unlimited, 0 blocks spawns; legacy admin bypass. |
| countPendingBots | false | true | false | Counts pending spawn requests toward the global limit. |
| automaticBotNames | false | false | false | Legacy three-name UUID-based generator, independent of self-service slots. |
| publicBotKill | true | true | true | Allows other users to remove fake players. |
| disconnectOfflineBots | false | true | false | Enables the owner-offline timeout. |
| botOfflineTimeout | 900 | 900 | 900 | Continuous owner absence in seconds, including an empty server if ticks continue. |
| disconnectAfkOwnersBots | false | false | false | Uses Minecraft's last-action timestamp for an online owner. |
| botAfkTimeout | 36000 | 36000 | 36000 | Owner inactivity threshold in seconds. |
| botMsptLimit | 0 | 45 | 0 | 0 disables. Threshold >5; pauses new spawns after 10 s at or above threshold, resumes after 15 s below threshold minus 5. |
| humanOnlyPing | false | true | false | Filters multiplayer ping count and sample to real players. |
| labelBotsInTab | false | true | false | Adds [bot] to TAB names. |
| completeFakeDisconnect | true | true | true | Completes the Fabric Networking disconnect lifecycle when available. |
| exportBotStatsIds | false | true | false | Exports known bot UUIDs on login. |
| accurateBlockPlacement | true | true | true | Interprets compatible directional v2 placement requests. |
| syncEmptyShulkers | false | true | true | Synchronizes empty stacks when Carpet stacking is enabled. |
| noEndPillarFill | false | false | false | Preserves surrounding blocks during End pillar regeneration. |

## Profiles

For bots, enable Carpet's `commandPlayer` and `allowSpawningOfflinePlayers` in a controlled environment. Preserve the target server's online-mode. For a no-bot setup, remove online fake players first and disable commandPlayer, allowBotSpawn and automaticBotNames. In either profile, enable Carpet's `stackableShulkerBoxes` for stacking (e.g. 64) and Carpet Essentials's syncEmptyShulkers for client synchronization. Assisted placement requires a compatible v2 client; normal vanilla placement is unchanged.

## Commands

| Syntax | Access and effect |
| --- | --- |
| `/player link FarmBot` | Real player with self-service enabled. Registers a name once. |
| `/player Alex list` | Alex, OP or Carpet administrator; lists UUID-linked bots, status and registration-slot use. Owner UUID is also accepted. |
| `/player Alex link FarmBot` | OP or console, even when self-service is disabled; can reassign retired names. Inspect retained inventory before transfer. |
| `/player Alex unlink FarmBot` | OP or console; bot must be disconnected. Frees the slot and retains retired identity and statistics exclusions. |
| `/player FarmBot spawn` | Owner or administrator; uses the saved spelling. Add Carpet's `at X Y Z` modifier for a remote spawn. |
| `/player FarmBot move forward` | Owner or administrator. Other actions follow Carpet. |
| `/player FarmBot stop` | Owner or administrator. |
| `/player FarmBot kill` | Anyone with command access if publicBotKill is enabled; otherwise normal ownership permissions apply. |
| `/mybots` | Legacy automatic name generator only, when enabled; not a list of UUID registrations. |

The administrative commands require Carpet's /player command to be enabled. An offline owner can be resolved by a name from a previous real login in carpet-lab-owner-names.json; use UUID for unknown, renamed or ambiguous owners.

Names may contain 1–16 ASCII letters, numbers or underscores. The optional lowercase bot- prefix permits a 1–12 character suffix. The name link is reserved. The registry preserves spelling and rejects case-insensitive duplicates. Use the saved spelling for spawn and control.

New unprefixed bot names have a separate UUID namespace, independent of Minecraft accounts. Authenticated servers query Minecraft Services before registration. If unavailable, retry or use bot-. Names of known real players remain reserved, and a real player subsequently logging in with the same name takes priority. Existing alpha 12 registrations preserve UUIDs and inventories.

## Timers

Owner absence is observed even when the offline rule is disabled. Enabling the rule compares elapsed time with the current threshold; an already expired session can be disconnected on the next tick. Returning resets absence. If the owner was absent at spawn, the initial observation starts the timer. Server pauses may delay checks.

The AFK rule uses the online owner's Minecraft last-action timestamp, not bot activity. Manual alpha 10 testing resembled a maximum session duration; it is not guaranteed to be a fixed duration from spawn. Leave it disabled if only the offline timeout is wanted.
