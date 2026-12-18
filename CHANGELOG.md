# Changelog

## 0.1.0

- First public preview of Carpet Essentials, based on Alpha 13.
- New display name and release metadata; unchanged compiled gameplay code.
- English documentation, installation and integration guides.
- Existing mod ID, stored bot identities and world filenames retained for compatibility.

## 0.1.0-alpha.13

- Make the bot- prefix optional while preserving original name spelling and case-insensitive collision checks.
- Isolate new unprefixed bot UUIDs; check name availability through Minecraft Services on authenticated servers and prioritize real player logins.
- Preserve existing bot identities and inventories.
- Allow OP and console ownership changes with self-service disabled.
- Add dedicated-server regression tests for Minecraft 26.3 and 26.4.

## 0.1.0-alpha.12

- Fix command-tree construction and TAB suggestion contexts on Minecraft 26.4.
- Extend dedicated-server validation.

## 0.1.0-alpha.11

- Preserve mixed-case identity, monitor offline sessions continuously and apply timeout rules at runtime.
- Add owner list, offline owner resolution and independent command suggestions/permissions.
- Default to protected ownership and complete fake-player disconnect; add bounded same-session recovery.
- Add Linux statistics adapter and error-path tests.

## 0.1.0-alpha.10

- Add directional v2 placement and optional Fabric disconnect bridge.
- Pin build dependency hashes for both supported versions.

## 0.1.0-alpha.8

- Add self-service bot registration, global spawn switch, offline and optional AFK timeout, TAB labels and configurable public kill.
- Separate game-version builds.

## 0.1.0-alpha.6–7

- Add empty shulker inventory synchronization and initial compatibility testing.
