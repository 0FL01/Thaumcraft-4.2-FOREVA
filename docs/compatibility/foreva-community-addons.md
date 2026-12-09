# FOREVA community add-on qualification

Scope: one FOREVA core plus the two independently maintained psi-bit add-ons. This is a server-side test record, not a blanket compatibility claim.

## Frozen baseline

- Minecraft 1.12.2, Forge 14.23.5.2860, Temurin 8, empty disposable worlds, no network available to the game server.
- FOREVA [c91e683 published universal JAR](https://github.com/0FL01/Thaumcraft-4.2-FOREVA/releases/tag/release-20261129-c91e683), SHA-256 `2a59aabbbc75eeac2a8f66aed01283bf0924a00b2637e22600e2f4d30777cd0f`.
- [Thaumic Tinkerer Reborn v1.0.4](https://github.com/psi-bit/Thaumic_Tinkerer_Reborn/releases/tag/V1.0.4), SHA-256 `8fe0fe28e0b5bb3ba3375a91a50a48ab1a6153946eb4ee6f1986bac8237373a2`.
- [Forbidden Magic Reborn v1.1.0](https://github.com/psi-bit/Forbidden_Magic_Reborn/releases/tag/V1.1.0), SHA-256 `9677605fbac5db0d8638e1064e99b0567d05d76583a53ac2b59cb03df9659906`.
- One [BaublesEX 2.3.7](https://www.curseforge.com/minecraft/mc-mods/baubles-ex/files/8769637) and [MixinBooter 12.5](https://modrinth.com/mod/mixinbooter/version/12.5). The Botania-present cases used [Botania CEu r1.10-374](https://www.curseforge.com/minecraft/mc-mods/botania-ceu/files/8461084), SHA-256 `5cd8078a94c28172ee62e15b727aa7bb08612f3af86176b07bfbf2adaaafa6e5`.

| Released add-on configuration | Result with published core |
| --- | --- |
| No add-ons, with or without Botania | Dedicated server reached `Done` and shut down normally. |
| Tinkerer, no Botania | Server reached `Done`, but dropped `FIRE_TERRA`. Bottomless Pouch research and its actual infusion recipe passed. AIR and FIRE normal soul stacks each reported zero of both aspects. |
| Forbidden Magic without Botania | Startup failed during the add-on's pre-init: `NoClassDefFoundError` for `vazkii/botania/api/subtile/signature/SubTileSignature`. |
| Forbidden Magic with Botania | Server reached `Done`; Blink Focus infusion and both named focus-upgrade NBT round trips passed. |
| Both add-ons with Botania | Server reached `Done`, with the same missing Terra Fire research. Without Botania, the Forbidden Magic pre-init failure stopped startup. |

## Keep the fixes at the right boundary

- **Stack-specific aspect tags:** Normal Tinkerer soul variants share an item and metadata value; their aspect is an NBT field. The legacy `registerComplexObjectTag` contract cannot represent that distinction. Use the public `IStackAspectProvider` on an item whose intrinsic scan tags depend on stack data. Returning `null` falls back to existing item/metadata tag lookup; an empty list supplies no base tags. The core copies the result, does not cache it as an item-wide tag, and keeps normal bonus handling. This is opt-in: the released Tinkerer JAR does not call it. The API does not change item discovery keys, recipe inference or old saves.
- **Research coordinates:** In Tinkerer v1.0.4, `KAMI` and `FIRE_TERRA` both request cell (4,4). The core correctly refuses the second visible node rather than making two nodes unselectable in the same cell. The add-on can move `KAMI` to (1,6), directly beneath its own parent `ICHORIUM`, keeping the six elemental fire entries, all keys and all recipes intact. Do not silently auto-move research in the core.
- **Botania optionality:** Forbidden Magic must check for Botania before entering any class that uses its types. The check inside the callee cannot prevent JVM verification of a Botania method descriptor. A Botania-free dispatch boundary in the add-on should guard both pre-init and recipe registration. Do not add fake Botania classes to FOREVA or catch and suppress real errors with Botania installed.
- **Focus upgrades:** Keep namespaced upgrade IDs. An unknown legacy numeric upgrade must not be assigned to an unrelated registered upgrade. The NBT round trip here applies to newly named Hellfire/Pandemonium data, not migration from v1.0.9.

## Candidate result

One rebuilt FOREVA core plus the two local add-on prototypes reached `Done` and shut down normally both with and without Botania. The probe verified Bottomless Pouch's infusion, Terra Fire's crucible page and parent, Kami retained, AIR/FIRE soul tags `[8,0]` and `[0,8]`, the Blink Focus infusion, and both named upgrade NBT round trips. Botania integration registered research and recipes when present and stayed out of startup when absent. The candidates are not upstream releases.

The FOREVA candidate also passed the full 1,225-test Gradle suite and core-only dedicated startup on both Forge 14.23.5.2847 and .2860. Tinkerer was rebuilt from its tagged sources with the layout/provider changes; the Forbidden Magic candidate used a targeted recompiled and reobfuscated three-class overlay on the released JAR. The [machine-readable receipt](receipts/foreva-addons-20261209.json) pins artifacts and outcomes. The [probe source](../../scripts/smoke-probes/ForevaAddonProbe.java) is test-only: compile against Forge and the FOREVA dev JAR, remap Minecraft member names from MCP stable_39 to SRG, then place the result alongside the tested JARs in a disposable dedicated server. Inspect `failures=0` and normal server readiness; the probe reports failed assertions through the log even if the server still starts.

## Next qualification gates

1. Confirm upstream adopts the add-on-side changes, then rerun the released JARs separately and together, with Botania absent and present. Require `Done`, no crash or fatal registration error, and the feature checks above; startup alone is not enough.
2. On a real client, open both Thaumonomicon tabs, verify Terra Fire and Bottomless Pouch navigation, and test focus switching and actual cast against the same server. Tinkerer v1.0.4 redirects internal client and packet-handler methods; an ABI scan and server startup do not establish GUI/mixin behavior.
3. Separately test discovery of multiple dropped soul variants, scan bookkeeping, and dense/infused soul inference. Do not change discovery/save identity based solely on a successful direct aspect lookup.
