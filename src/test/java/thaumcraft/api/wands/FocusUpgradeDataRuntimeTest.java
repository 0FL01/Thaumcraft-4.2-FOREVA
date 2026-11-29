package thaumcraft.api.wands;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.init.Bootstrap;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.GameRegistry;
import org.junit.BeforeClass;
import org.junit.Test;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import static org.junit.Assert.*;

public class FocusUpgradeDataRuntimeTest {
    @BeforeClass
    public static void bootstrap() {
        Bootstrap.register();
        FocusUpgradeTestRegistry.bootstrap();
    }

    @Test
    public void keyedDataSurvivesRoundTripAndUnknownDefinitionsWithoutSubstitution() {
        ItemFocusBasic focus = new ItemFocusBasic();
        ItemStack original = new ItemStack(focus);
        assertTrue(focus.applyUpgrade(original, FocusUpgradeType.frugal, 1));
        ItemStack loaded = new ItemStack(focus);
        loaded.setTagCompound(original.getTagCompound().copy());
        assertEquals(FocusUpgradeType.frugal.getRegistryName(), focus.getAppliedUpgrades(loaded)[0]);
        assertEquals(1, focus.getUpgradeLevel(loaded, FocusUpgradeType.frugal));
        NBTTagCompound rank = loaded.getTagCompound().getTagList("upgrade", 10).getCompoundTagAt(0);
        assertEquals("thaumcraft:frugal", rank.getString("key"));
        assertFalse(rank.hasKey("id"));
        rank.setString("key", "removedaddon:frugal");
        NBTTagCompound before = loaded.getTagCompound().copy();
        assertEquals(0, focus.getUpgradeLevel(loaded, FocusUpgradeType.frugal));
        assertTrue(focus.hasUnresolvedUpgrades(loaded));
        assertEquals(-1, focus.getNextUpgradeRank(loaded));
        assertFalse(focus.applyUpgrade(loaded, FocusUpgradeType.potency, 2));
        List<String> tooltip = new ArrayList<>();
        focus.addFocusInformation(loaded, null, tooltip, false);
        assertTrue(tooltip.toString().contains("removedaddon:frugal"));
        assertEquals(before, loaded.getTagCompound());
    }

    @Test
    public void onlyKnownPortBuiltinOwnersMayMigrateNumericData() {
        ItemFocusBasic builtin = (ItemFocusBasic) new ItemFocusBasic().setRegistryName("thaumcraft:focusfire");
        ItemStack stack = numeric(builtin, 9);
        assertEquals(new ResourceLocation("thaumcraft:fireball"), builtin.getAppliedUpgrades(stack)[0]);
        assertFalse(stack.getTagCompound().getTagList("upgrade", 10).getCompoundTagAt(0).hasKey("id"));
        assertFalse(builtin.isUpgradeSlotOccupied(stack, 2));
        NBTTagCompound migrated = stack.getTagCompound().copy();
        builtin.getAppliedUpgrades(stack);
        assertEquals(migrated, stack.getTagCompound());

        ItemFocusBasic addon = (ItemFocusBasic) new ItemFocusBasic().setRegistryName("addon:blink");
        for (int id : new int[]{1, 9, 10, 21, 22}) {
            ItemStack unknown = numeric(addon, id);
            assertNull(addon.getAppliedUpgrades(unknown)[0]);
            assertTrue(addon.hasUnresolvedUpgrades(unknown));
            assertEquals(id, unknown.getTagCompound().getTagList("upgrade", 10).getCompoundTagAt(0).getShort("id"));
        }
    }

    @Test
    public void malformedOrFutureDataCannotBeOverwrittenAndBadRanksAreRejected() {
        ItemFocusBasic focus = new ItemFocusBasic();
        for (String invalid : new String[]{"frugal", "Addon:frugal", "addon:bad key", ""}) {
            ItemStack stack = new ItemStack(focus);
            NBTTagCompound root = new NBTTagCompound();
            NBTTagList list = new NBTTagList();
            NBTTagCompound rank = new NBTTagCompound();
            rank.setString("key", invalid);
            list.appendTag(rank);
            root.setTag("upgrade", list);
            root.setInteger("focusUpgradeVersion", 1);
            stack.setTagCompound(root);
            assertTrue(focus.hasUnresolvedUpgrades(stack));
            assertFalse(focus.applyUpgrade(stack, FocusUpgradeType.frugal, 1));
            assertEquals(invalid, rank.getString("key"));
        }
        ItemStack stack = new ItemStack(focus);
        NBTTagCompound root = new NBTTagCompound();
        NBTTagList badList = new NBTTagList();
        badList.appendTag(new NBTTagString("do not discard"));
        root.setTag("upgrade", badList);
        stack.setTagCompound(root);
        assertTrue(focus.hasUnresolvedUpgrades(stack));
        assertFalse(focus.applyUpgrade(stack, FocusUpgradeType.frugal, 1));
        assertEquals(badList, root.getTag("upgrade"));
        root.setInteger("focusUpgradeVersion", 2);
        assertTrue(focus.hasUnresolvedUpgrades(stack));
        assertFalse(focus.applyUpgrade(new ItemStack(focus), FocusUpgradeType.frugal, 0));
        assertFalse(focus.applyUpgrade(new ItemStack(focus), FocusUpgradeType.frugal, 6));
    }

    @Test
    public void duplicateKeyAndRenamingAreRejectedInsteadOfSilentlyReplacingDefinitions() {
        FocusUpgradeType fake = new FocusUpgradeType(FocusUpgradeType.frugal.getRegistryName(),
                FocusUpgradeType.frugal.icon, "fake", "fake", new AspectList().add(Aspect.FIRE, 1));
        try {
            GameRegistry.findRegistry(FocusUpgradeType.class).register(fake);
            fail("duplicate key accepted");
        } catch (IllegalArgumentException expected) { }
        assertSame(FocusUpgradeType.frugal, FocusUpgradeType.get(fake.getRegistryName()));
        try {
            fake.setRegistryName(new ResourceLocation("fake:renamed"));
            fail("renaming accepted");
        } catch (IllegalStateException expected) { }
    }

    @Test
    public void invalidCostAndWrongNumericNbtTypeAreNotSilentlyAccepted() {
        try {
            new FocusUpgradeType(new ResourceLocation("test:free"), FocusUpgradeType.frugal.icon,
                    "free", "free", new AspectList());
            fail("zero cost would create an orphan size-zero craft");
        } catch (IllegalArgumentException expected) { }
        ItemFocusBasic focus = (ItemFocusBasic) new ItemFocusBasic().setRegistryName("thaumcraft:focusfire");
        ItemStack corrupted = numeric(focus, 9);
        NBTTagCompound entry = corrupted.getTagCompound().getTagList("upgrade", 10).getCompoundTagAt(0);
        entry.setInteger("id", 65545);
        assertTrue(focus.hasUnresolvedUpgrades(corrupted));
        assertEquals(65545, entry.getInteger("id"));
        assertFalse(entry.hasKey("key"));
    }

    private static ItemStack numeric(ItemFocusBasic focus, int id) {
        ItemStack stack = new ItemStack(focus);
        NBTTagCompound root = new NBTTagCompound();
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < 5; ++i) {
            NBTTagCompound rank = new NBTTagCompound();
            rank.setShort("id", (short)(i == 0 ? id : -1));
            list.appendTag(rank);
        }
        root.setTag("upgrade", list);
        stack.setTagCompound(root);
        return stack;
    }
}
