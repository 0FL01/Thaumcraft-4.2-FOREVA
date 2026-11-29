package thaumcraft.api.wands;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;

/** One-way decoder for saves produced by earlier versions of this 1.12 port, not a numeric API. */
public final class FocusUpgradeMigration {
    private static final Set<String> BUILTIN_FOCI = new HashSet<>(Arrays.asList(
            "focusfire", "focusfrost", "focusshock", "focusexcavation", "focusprimal",
            "focuswarding", "focushellbat", "focuspech", "focustrade", "focusportablehole"));
    private static final String[] OLD_KEYS = {"potency", "frugal", "treasure", "enlarge",
            "alchemistsfire", "alchemistsfrost", "architect", "extend", "silktouch",
            "fireball", "firebeam", "scattershot", "iceboulder", "batbombs", "devilbats",
            "nightshade", "seeker", "chainlightning", "earthshock", "vampirebats", "dowsing"};

    private FocusUpgradeMigration() { }

    public static ResourceLocation builtinKey(ItemStack focus, int oldId) {
        ResourceLocation item = focus.isEmpty() ? null : focus.getItem().getRegistryName();
        if (item == null || !"thaumcraft".equals(item.getNamespace()) || !BUILTIN_FOCI.contains(item.getPath())
                || oldId < 0 || oldId >= OLD_KEYS.length) return null;
        return new ResourceLocation("thaumcraft", OLD_KEYS[oldId]);
    }

    public static void migrate(ItemStack focus) {
        NBTTagCompound root = focus.getTagCompound();
        if (root == null || !root.hasKey("upgrade", 9) || root.hasKey("focusUpgradeVersion")) return;
        NBTTagList upgrades = root.getTagList("upgrade", 10);
        for (int i = 0; i < upgrades.tagCount(); ++i) {
            NBTTagCompound entry = upgrades.getCompoundTagAt(i);
            if (entry.hasKey("key") || !entry.hasKey("id", 2)) continue;
            int id = entry.getShort("id");
            ResourceLocation key = builtinKey(focus, id);
            if (key != null) {
                entry.setString("key", key.toString());
                entry.removeTag("id");
            } else if (id == -1) {
                entry.removeTag("id");
            }
            // Unknown addon numbers remain quarantined in place, never interpreted as a builtin.
        }
        root.setInteger("focusUpgradeVersion", 1);
    }
}
