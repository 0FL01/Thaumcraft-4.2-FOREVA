# Named focus upgrades — breaking API and save migration

Focus upgrades now use a Forge registry named `thaumcraft:focus_upgrades`.
Their identity is an explicit, immutable `ResourceLocation`, not a number, an
icon path, a translation key, or their position in a focus's option array.
This is a **hard replacement**, not a backwards-compatible numeric facade.

## Addon migration

Old binaries using the integer constructor, `FocusUpgradeType.id`,
`FocusUpgradeType.types`, `findById`, or the `short[]` applied-upgrade API must
be rebuilt. In particular, unmodified Forbidden Magic Reborn 1.0.x is not
compatible with this API. Its first-free-ID workaround must not be retained.

Create definitions and register them in `RegistryEvent.Register<FocusUpgradeType>`:

```java
@Mod.EventBusSubscriber(modid = "example")
public final class Upgrades {
    public static FocusUpgradeType hellfire;

    @SubscribeEvent
    public static void register(RegistryEvent.Register<FocusUpgradeType> event) {
        hellfire = new FocusUpgradeType(
                new ResourceLocation("example", "hellfire"),
                new ResourceLocation("example", "textures/foci/hellfire.png"),
                "example.upgrade.hellfire.name", "example.upgrade.hellfire.text",
                new AspectList().add(Aspect.FIRE, 1));
        event.getRegistry().register(hellfire);
    }
}
```

Do not create/register types lazily in tooltips, item use, or the manipulator
GUI. Aspects required by a definition must exist before this registry event
(normally preInit). Forge freezes registration before gameplay. Conflicting
definitions for one key are rejected; different namespaces may use the same
path. Keys are canonical lowercase `namespace:path`, at most 256 ASCII
characters. Definitions require a nonempty positive aspect cost. The server
and GUI both respect each aspect's amount and the existing per-rank multiplier.

Return the registered objects from `getPossibleUpgradesByRank`. This method
and `canApplyUpgrade` still determine availability. Merely registering a type
does not make it selectable on another focus. Unregistered lookalikes are not
accepted, even when their keys match a registered definition.

- `FocusUpgradeType.get(key)` resolves a registered definition or returns null.
- `FocusUpgradeType.find(options, key)` additionally requires that the registered
  object is advertised in `options`.
- `ItemFocusBasic.getAppliedUpgrades(stack)` returns **`ResourceLocation[5]`**.
  Missing named definitions still retain their keys. Null does not establish
  that a slot is vacant when unresolved legacy/malformed data exists.
- Use `getNextUpgradeRank`, `isUpgradeSlotOccupied`, and
  `hasUnresolvedUpgrades` rather than counting nulls or inventing numeric IDs.
- `applyUpgrade`, `getUpgradeLevel`, and `isUpgradedWith` take registered
  definitions; numeric equality is gone.

No numeric runtime index is exposed by this API or used in saved data/selection
packets. Forge's internal registry indices are implementation details.
Updating an upgrade's icon or translation does not change its identity; changing
its key is a data migration and must never be done casually.

## Current save format

The existing item `upgrade` list contains up to five rank compounds. An empty
compound is an unused rank. For example, the item tag contains:

```snbt
{focusUpgradeVersion:1,upgrade:[{key:"thaumcraft:frugal"},{key:"example:hellfire"},{},{},{}]}
```

The manipulator retains `Inventory`, remaining aspects, `size`, and `rank`.
Its `upgrade` field is now a **string** key instead of an integer. Completed or
cancelled crafts omit the field. A missing definition pauses an occupied craft
without draining vis, spending XP again, or changing its stored selection.
Extracting the focus still cancels the craft through the normal failure path.

Unknown item keys are displayed as unavailable and kept intact. They occupy
their rank and block further upgrades, since subsequent choices may depend on
their meaning. Restoring the definition restores interpretation without any
renumbering. No key is substituted with whichever type happens to occupy a
numeric registry index.

The GUI marks unavailable installed ranks and paused crafts with a red `?`;
hovering a paused craft shows its preserved selection, including unresolved
numeric migration data.

## Upgrading an existing 1.12 port world

1. Back up the entire world, player data and mod/config set. Upgrade the server,
   clients and dependent addons together. Do not downgrade the upgraded world:
   earlier builds do not understand keyed data.
2. The one-way `FocusUpgradeMigration` decoder handles the exact old port format:
   short `id` entries on the ten known `thaumcraft:focus*` items and integer
   manipulator selections backed by those items. It removes a numeric item ID
   only after replacing it with a known built-in key. Empty `-1` slots become
   empty compounds. Item migration is marked with `focusUpgradeVersion:1`.
   This includes foci embedded in wands when their upgrades are read.
3. The frozen built-in mapping is:
   `0 potency`, `1 frugal`, `2 treasure`, `3 enlarge`, `4 alchemistsfire`,
   `5 alchemistsfrost`, `6 architect`, `7 extend`, `8 silktouch`, `9 fireball`,
   `10 firebeam`, `11 scattershot`, `12 iceboulder`, `13 batbombs`, `14 devilbats`,
   `15 nightshade`, `16 seeker`, `17 chainlightning`, `18 earthshock`,
   `19 vampirebats`, `20 dowsing`; all use namespace `thaumcraft`.
4. Numeric addon data is **not** mapped using that global table, including small
   numbers such as 1, 9 or 10. It stays in its original rank/selection compound
   and is unavailable, not overwritten. The addon author must supply an explicit
   owner-scoped migration using the actual previous mapping. Convert each known
   item entry to `key`, remove its `id`, and convert corresponding active craft
   selections, preserving inventory, rank, remaining aspects and unknown data.
   Existing schema1 marking does not authorize discarding an unresolved `id`.
5. For FMR's dynamically allocated IDs, obtain the previous registry mapping or
   backup **before** changing the addon/mod set. A number such as 22 cannot tell
   us whether it meant Hellfire or Pandemonium after registration order changed.
   Never bulk-rewrite 21/22, infer from the current free slots, or assume every
   occurrence of 9/10 belongs to Blink. Without a trustworthy old mapping,
   lossless automatic recovery is impossible.

This decoder is not a retained numeric registration/gameplay API. Unresolved
numeric NBT is quarantined evidence for an explicit migration. Original
Minecraft 1.7.10 worlds/data remain unsupported.

Removing the whole item-providing addon is subject to Minecraft/Forge's normal
missing-item handling. Key preservation applies when the item itself still
exists; it does not promise to recover items removed by Forge.

## Network and validation

Keyed selections use serverbound `PacketFocusUpgradeToServer`, discriminator39
on channel `thaumcraft`. Original discriminators0..38 are unchanged. The packet
contains an integer window ID/rank and a bounded canonical string key. The
vanilla enchant-button packet is no longer a selection route. The server
checks the open container, window, tile identity/reach, current rank, advertised
registered option, restrictions, busy state and XP before mutation.

The source addon fixture is deliberately not shipped in the production jar:

```sh
./scripts/dev.sh gradle focusUpgradeProbeJar
./scripts/dev.sh smoke-modset focus-upgrades
```

It registers `probea:burst` and `probeb:burst`, checks native item/tile persistence,
packet handling/XP/weighted cost, built-in migration (including embedded foci),
and late-registration rejection. Optional JVM properties `focusProbe.reverse`,
`focusProbe.load`, `focusProbe.missing`, `focusProbe.padding`, and
`focusProbe.snapshots` support cross-process reverse-order/missing-definition
experiments. Use an isolated snapshot directory when experimenting; default
snapshots are under workspace-root `.tmp/focus-upgrades-probe/` for dev runs.
