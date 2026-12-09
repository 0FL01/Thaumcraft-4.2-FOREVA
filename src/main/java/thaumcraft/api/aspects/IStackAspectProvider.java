package thaumcraft.api.aspects;

import net.minecraft.item.ItemStack;

/**
 * Implement on an Item whose intrinsic aspects depend on the complete stack,
 * for example a subtype selected by NBT rather than by metadata.
 */
public interface IStackAspectProvider {

    /**
     * Return the stack's intrinsic aspects, or null to use normal tag lookup.
     * An empty list explicitly supplies no intrinsic aspects. This lookup must
     * not modify the stack or call back into aspect lookup for the same item.
     */
    AspectList getStackAspects(ItemStack stack);
}
