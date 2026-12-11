# Thaumcraft 4.2.3.5 — Forge 1.12.2 Clean-Room Implementation

A clean-room implementation inspired by Azanor's Thaumcraft 4.2.3.5 for Minecraft 1.12.2. All code is written from scratch for Forge 1.12.2; it is not an unofficial port and contains no original binaries or sources.

> ## Implementation is ~90% complete
> Most features are working; only hidden bugs remain to be found and fixed.
>
> See [community add-ons](#community-add-ons-for-foreva) for Forge 1.12.2 ports that target FOREVA.

## Showcase

<p align="center">
  <img src="raw/showcase-thaumonomicon.jpg" width="48%" alt="Thaumonomicon research tree">
  <img src="raw/showcase-research.jpg" width="48%" alt="Research system">
  <br>
  <img src="raw/showcase-world.jpg" width="80%" alt="In-game showcase">
</p>

## Status

The implementation is approximately 90% complete and remains under active development. Most gameplay systems are fully functional, with the remaining work focused on finding and fixing hidden bugs.

- Research, scanning, and the Thaumonomicon
- Arcane crafting, crucible alchemy, and infusion
- Aura nodes, wands, foci, and warp
- Golems, essentia storage and transport, and magical devices
- World generation, mobs, taint ecology, and the Outer Lands
- TC4-style client rendering, particles, and native JEI recipe browsing

**Current limitations**
- Some item behavior and edge cases require parity validation
- Infusion gameplay requires broader runtime coverage
- Some models, UVs, display transforms, and renderer routes differ from TC4

## Requirements

Minecraft 1.12.2, Forge 14.23.5.2847, Java 8, and Baubles. JEI 4.16.1.1012 is optional.

## Installation

1. Install Forge and Baubles.
2. Download `Thaumcraft-1.0.0-universal.jar` from the [latest release](https://github.com/0FL01/Thaumcraft-4.2-FOREVA/releases/latest).
3. Place the jar in the Minecraft `mods/` directory.

## Modpacks and Addons

You may include this implementation in modpacks and create addons or other modifications based on it under the terms of the [MIT License](LICENSE).

**Breaking focus-upgrade API:** upgrades now require registered namespaced keys,
not numeric IDs. Existing addon binaries must be updated; upgrade clients and
servers together and back up existing worlds before migrating. See the
[API and save-migration guide](docs/focus-upgrades.md), including the limits of
recovering old dynamically numbered addon data.


### Community add-ons for FOREVA

These are independently maintained ports by [psi-bit](https://github.com/psi-bit), not bundled components or an official compatibility guarantee. Both add-ons target Minecraft 1.12.2 and document Forge 14.23.5.2860.

| Add-on | Source and releases | What it adds |
| --- | --- | --- |
| Thaumic Tinkerer Reborn | [Source](https://github.com/psi-bit/Thaumic_Tinkerer_Reborn) · [v1.0.4](https://github.com/psi-bit/Thaumic_Tinkerer_Reborn/releases/tag/V1.0.4) | Tinkerer research and recipes, including the Bottomless Pouch, Shadowbeam and Recall foci, and levitational platforms. |
| Forbidden Magic Reborn | [Source](https://github.com/psi-bit/Forbidden_Magic_Reborn) · [v1.1.0](https://github.com/psi-bit/Forbidden_Magic_Reborn/releases/tag/V1.1.0) | Sin aspects, dark enchantments, wand rods, the Wrath Cage, and optional Botania integration. This release uses namespaced Hellfire and Pandemonium focus upgrades. |

Use **one Thaumcraft core JAR**. [Thaumcraft4Reborn](https://github.com/psi-bit/Thaumcraft4Reborn) is psi-bit's separate core repository, not a third add-on to install alongside FOREVA. [BaublesEX](https://github.com/psi-bit/BaublesEX) is a Baubles replacement used in Tinkerer's documented test setup, not an additional Baubles JAR. [Botanical Machinery Reborn](https://github.com/psi-bit/Botanical_Machinery_Reborn) targets Botania, not FOREVA.

Check the add-on release notes for dependencies and migration warnings. In our dedicated-server tests, Forbidden Magic v1.1.0 needed Botania to start, and Tinkerer v1.0.4 lost its Terra Fire research page. See the [compatibility matrix and API guidance](docs/compatibility/foreva-community-addons.md) for the tested combinations and prototype fixes.

## Development

```bash
./scripts/dev.sh image && ./scripts/dev.sh build
```

Original Thaumcraft JARs are not included and are not needed to build, test the
port with Gradle, or run it. The checked-in TC4 reference assets still serve
the existing parity tests. If you need the original binaries for manual
comparison, obtain them from the author's listings for
[TC4 4.2.3.5](https://www.curseforge.com/minecraft/mc-mods/thaumcraft/files/2232793)
and [TC6 6.1.BETA26](https://www.curseforge.com/minecraft/mc-mods/thaumcraft/files/2629023)
and keep them outside Git.

For the optional live TC6 ABI check, place the donor in
`.references/Thaumcraft-1.12.2-6.1.BETA26.jar` or set `FOREVA_TC6_JAR` to an
absolute path. Then run `./scripts/dev.sh compat-validate` after building.
It verifies the donor against the checked-in ABI snapshot, including its
SHA-256. Other compatibility inputs are documented in
[TC6 validation](docs/compatibility/tc6-validation.md).

## License

MIT License. See [LICENSE](LICENSE). Thaumcraft 4.2.3.5 is by Azanor.
