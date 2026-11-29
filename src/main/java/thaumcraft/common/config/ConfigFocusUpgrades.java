package thaumcraft.common.config;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.registries.RegistryBuilder;
import thaumcraft.api.wands.FocusUpgradeType;
import thaumcraft.common.items.wands.foci.*;

/** Forge owns registration and freeze; saved identity never depends on its internal numeric indices. */
@Mod.EventBusSubscriber(modid = "thaumcraft")
public final class ConfigFocusUpgrades {
    private ConfigFocusUpgrades() { }

    @SubscribeEvent
    public static void create(RegistryEvent.NewRegistry event) {
        new RegistryBuilder<FocusUpgradeType>()
                .setName(new ResourceLocation("thaumcraft", "focus_upgrades"))
                .setType(FocusUpgradeType.class).disableOverrides().disableSaving().create();
    }

    @SubscribeEvent
    public static void register(RegistryEvent.Register<FocusUpgradeType> event) {
        event.getRegistry().registerAll(builtins());
    }

    public static FocusUpgradeType[] builtins() {
        return new FocusUpgradeType[]{FocusUpgradeType.potency, FocusUpgradeType.frugal,
                FocusUpgradeType.treasure, FocusUpgradeType.enlarge, FocusUpgradeType.alchemistsfire,
                FocusUpgradeType.alchemistsfrost, FocusUpgradeType.architect, FocusUpgradeType.extend,
                FocusUpgradeType.silktouch, FocusFire.fireball, FocusFire.firebeam,
                FocusFrost.scattershot, FocusFrost.iceboulder, FocusHellbat.batbombs, FocusHellbat.devilbats,
                FocusPech.nightshade, FocusPrimal.seeker, FocusShock.chainlightning, FocusShock.earthshock,
                FocusHellbat.vampirebats, FocusExcavation.dowsing};
    }
}
