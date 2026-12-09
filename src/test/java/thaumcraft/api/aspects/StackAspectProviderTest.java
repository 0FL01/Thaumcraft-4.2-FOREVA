package thaumcraft.api.aspects;

import java.util.Arrays;
import java.util.List;
import net.minecraft.init.Bootstrap;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import org.junit.BeforeClass;
import org.junit.Test;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.common.lib.crafting.ThaumcraftCraftingManager;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class StackAspectProviderTest {
    @BeforeClass
    public static void bootstrap() {
        Bootstrap.register();
    }

    @Test
    public void sameItemAndMetadataExposeDistinctStackAspectsWithoutCaching() {
        VariantItem item = new VariantItem();
        ItemStack air = stack(item, "aer", 1);
        ItemStack fire = stack(item, "ignis", 9);
        NBTTagCompound originalTag = air.getTagCompound().copy();
        assertAmount(air, Aspect.AIR, 8);
        assertAmount(air, Aspect.FIRE, 0);
        assertAmount(fire, Aspect.FIRE, 8);
        assertAmount(fire, Aspect.AIR, 0);
        assertAmount(air, Aspect.AIR, 8);
        assertEquals(originalTag, air.getTagCompound());
        assertFalse(ThaumcraftApi.exists(item, 0));
    }

    @Test
    public void nullFallsBackButEmptyDoesNotAndResultDoesNotAliasProvider() {
        VariantItem item = new VariantItem();
        ItemStack fallback = new ItemStack(item);
        List<Object> key = Arrays.asList(item, 0);
        ThaumcraftApi.registerObjectTag(fallback, new AspectList().add(Aspect.EARTH, 2));
        try {
            assertAmount(fallback, Aspect.EARTH, 2);
            ItemStack empty = stack(item, "invalid", 0);
            assertTrue(tags(empty).size() == 0);
            ItemStack air = stack(item, "aer", 0);
            tags(air).add(Aspect.AIR, 4);
            assertAmount(air, Aspect.AIR, 8);
            assertAmount(air, Aspect.EARTH, 0);
        } finally {
            ThaumcraftApi.objectTags.remove(key);
        }
    }

    private static AspectList tags(ItemStack stack) {
        return ThaumcraftCraftingManager.getObjectTags(stack);
    }

    private static void assertAmount(ItemStack stack, Aspect aspect, int expected) {
        assertEquals(expected, tags(stack).getAmount(aspect));
    }

    private static ItemStack stack(Item item, String taggedAspect, int uses) {
        ItemStack stack = new ItemStack(item);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("aspect", taggedAspect);
        tag.setInteger("uses", uses);
        stack.setTagCompound(tag);
        return stack;
    }

    private static final class VariantItem extends Item implements IStackAspectProvider {
        private final AspectList air = new AspectList().add(Aspect.AIR, 8);

        @Override
        public AspectList getStackAspects(ItemStack stack) {
            if (!stack.hasTagCompound()) return null;
            Aspect aspect = Aspect.getAspect(stack.getTagCompound().getString("aspect"));
            if (aspect == null) return new AspectList();
            return aspect == Aspect.AIR ? air : new AspectList().add(aspect, 8);
        }
    }
}
