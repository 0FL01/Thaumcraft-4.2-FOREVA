package thaumcraft.api.wands;

import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.registries.IForgeRegistry;
import thaumcraft.common.config.ConfigFocusUpgrades;

/** Unit tests run without FML's NewRegistry/Register lifecycle. */
public final class FocusUpgradeTestRegistry {
    private FocusUpgradeTestRegistry() { }

    public static void bootstrap() {
        if (GameRegistry.findRegistry(FocusUpgradeType.class) == null) ConfigFocusUpgrades.create(null);
        for (FocusUpgradeType type : ConfigFocusUpgrades.builtins()) register(type);
    }

    public static void register(FocusUpgradeType type) {
        IForgeRegistry<FocusUpgradeType> registry = GameRegistry.findRegistry(FocusUpgradeType.class);
        if (!registry.containsKey(type.getRegistryName())) registry.register(type);
    }
}
