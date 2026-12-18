# Upstream

Carpet Essentials uses Fabric Carpet and implements ownership semantics compared against Karpet 0.3.1 by Kikugie. The historical source remains external. The repository does not include Minecraft, Fabric Carpet, Karpet, BlueMap, or MinecraftStats binaries.

- Fabric Carpet by gnembon and contributors, MIT. https://github.com/gnembon/fabric-carpet
- Karpet by Kikugie. https://github.com/kikugie/karpet
- Carpet Extra by gnembon, altrisi and contributors, LGPL-3.0. Reference for the directional placement v2 wire format and legacy state properties. https://github.com/gnembon/carpet-extra
- Litematica and Tweakeroo by masa and contributors. Their 26.4 placement code was consulted to compare what client versions encode. https://github.com/sakura-ryoko/litematica and https://github.com/sakura-ryoko/tweakeroo
- Fabric API, Apache-2.0. The optional disconnect bridge uses the Fabric Networking addon's idempotent disconnect path. https://github.com/FabricMC/fabric
- BlueMap, MIT. The marker reproduction corresponds to issues https://github.com/BlueMap-Minecraft/BlueMap/issues/598 and https://github.com/gnembon/fabric-carpet/issues/1962
- MinecraftStats by pdinklag and contributors. https://github.com/pdinklag/MinecraftStats

## License review scope

The earlier project review checked upstream repository license files for Karpet (GPL-3.0), Fabric Carpet (MIT), Carpet Extra (LGPL-3.0), Fabric API (Apache-2.0), BlueMap (MIT) and MinecraftStats (CC BY-SA 4.0). These references identify external dependencies or comparisons, not bundled binaries. This was not a line-by-line provenance audit. Preserve applicable source notices, credits, the GPL license and corresponding source in distribution.
