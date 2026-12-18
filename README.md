# Carpet Essentials

A server-side Fabric Carpet extension for technical Minecraft servers. Manage fake players, keep empty shulker stacks synchronized with vanilla clients, and support directional block placement for compatible Tweakeroo and Litematica clients.

## Features

- Persistent bot ownership, self-service registration with configurable limits, and administrator-managed assignments.
- Configurable public bot removal, offline and owner-inactivity timeouts, and a sustained MSPT guard for new spawns.
- Optional [bot] labels in the TAB list and human-only multiplayer server-list counts.
- Bot UUID export for MinecraftStats integration, including retired bot identities.
- Empty shulker inventory synchronization without a client-side mod; stacking itself uses Carpet.
- Accurate Block Placement v2 for compatible modded clients.
- Optional completion of Fabric fake-player disconnections, including a bounded recovery window for integrations such as BlueMap.
- Optional End pillar behavior inherited from the Karpet compatibility work.

Every feature is configurable. Bots can be disabled completely for a server that only needs the inventory and placement features.

## Installation

This is the first public preview (alpha channel), based on the tested Alpha 13. Back up the entire world (including player data and statistics), configuration, and mods before upgrading or migrating.

| Minecraft | Fabric Carpet | Carpet Essentials file |
| --- | --- | --- |
| 26.3 | 26.3+v260915 | `carpet-essentials-0.1.0.jar` |
| 26.4 | 26.4+v261209 | `carpet-essentials-0.1.0+mc26.4.jar` |

Both builds require Java 25 and Fabric Loader 0.20.1 or later. Install the matching Carpet and Carpet Essentials JARs in the server's mods directory, then review the configuration. Do not install both Carpet Essentials versions or combine Carpet Essentials with Karpet; overlapping Carpet Extra features may also conflict. Carpet Essentials itself is not required on clients. Fabric API is only relevant for integrations that require it.

- [Configuration and commands](docs/configuration.md)
- [BlueMap, MinecraftStats and Karpet migration](docs/integrations.md)
- [Testing and known limitations](docs/testing.md)
- [Credits and upstream references](docs/upstream.md)
- [Changelog](CHANGELOG.md)

Existing Alpha 13 installations retain their world files, bot UUID namespace and internal mod ID (`carpet_lab`). Some diagnostic log messages still use the former name. Back up your world before replacement. The 0.1.0 artifacts reuse the tested Alpha 13 class files unchanged; only the Fabric metadata was updated.

## Roadmap

- Independent bot chunk loading and simulation distances, with comparative benchmarks and compatibility testing for multi-dimensional farms. Not available in 0.1.0.

## Building from source

Use Python 3.11+, JDK 25, and JUnit 4.13.2 with Hamcrest Core 1.3 in the same directory. The dependency preparer verifies downloads against published or pinned hashes; dependencies are kept outside the repository. The build runs standalone Java checks and JUnit. The Gradle wrapper provides a convenience entry point for the local build; Python is the main build process.

```sh
export LAB_JDK=/opt/jdk25 LAB_JUNIT_LIB=/opt/junit LAB_REQUIRE_JUNIT=1
for v in 26.3 26.4
do
  python3 prepare_dependencies.py "$v" "$HOME/.cache/carpetlab/$v" || exit 1
  LAB_MC_VERSION="$v" LAB_DEPENDENCY_CACHE="$HOME/.cache/carpetlab/$v" python3 build.py || exit 1
done
python3 -B integrations/test_pipeline.py
```

Artifacts appear in `build/`. The integration test exercises the Linux adapter with a stub CLI. Do not redistribute the dependency cache or Minecraft binaries.

## License

GPL-3.0-only. See [LICENSE](LICENSE) and [upstream credits](docs/upstream.md).
