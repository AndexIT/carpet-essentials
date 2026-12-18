# Testing and limitations

## Alpha 13 validation

The pre-existing alpha 13 build report records 40 standalone Java checks and 10 JUnit tests for each Minecraft version. Dedicated offline loopback servers were probed using unmodded protocol clients, covering:

- Administration with self-service disabled, and denial for non-OP users.
- TAB suggestions, list, remote spawn, owner controls, public kill and limits.
- Original spelling, case-insensitive conflicts and reassignment.
- Inventory retention after restart for isolated UUIDs and legacy alpha 12 registrations.
- Real-player login priority and distinct UUID data files.
- Bot UUID export and human profile exclusion.

Earlier alpha 12 tests covered runtime timeout changes, MSPT recovery, human-only ping, placement v2, empty and full shulker stacks, slot packets, hoppers, dispensers and live BlueMap markers (5.30/5.31).

The original alpha 13 tests simulated Minecraft Services responses. Live authenticated account validation remains outstanding in the supplied report. The integration script test uses a stub CLI; a real MinecraftStats comparison was performed in the earlier 26.3 test, but scheduled production cron execution is not established by that comparison.

## Before wider deployment

- Test on a world copy and back up the original data.
- Verify startup and interactions with the actual mod set and authenticated accounts.
- Manually compare vanilla inventory and Tweakeroo/Litematica placement on 26.4 if not already done.
- Verify owner inactivity using real movement and interactions, rather than assuming a fixed bot lifetime.
- Test the installed BlueMap version, MinecraftStats CLI and scheduled updates.
- Test Karpet migration on verified data before changing a live world.
- For performance, compare baseline MSPT and chunk counts with/without bots under the same world and distance settings; do not infer savings from reducing view distance alone.
- Verify End pillar behavior on a disposable copy if enabling that optional rule.

Report your exact Minecraft, loader, Carpet Essentials and Carpet versions, relevant rules, commands, expected/observed behavior and sanitized logs.
