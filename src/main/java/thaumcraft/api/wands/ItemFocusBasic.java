package thaumcraft.api.wands;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import java.text.DecimalFormat;
import java.util.List;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.translation.I18n;
import net.minecraft.world.World;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;

public class ItemFocusBasic
extends Item {
    public TextureAtlasSprite icon;

    public ItemFocusBasic() {
        this.maxStackSize = 1;
        this.canRepair = false;
        this.setMaxDamage(0);
    }

    @SideOnly(value=Side.CLIENT)
    public TextureAtlasSprite getSpriteNumber() {
        return this.icon;
    }

    public boolean isRepairable() {
        return false;
    }

    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, World worldIn, List<String> list, ITooltipFlag flagIn) {
        AspectList al = this.getVisCost(stack);
        if (al != null && al.size() > 0) {
            list.add(I18n.translateToLocal((String)(this.isVisCostPerTick(stack) ? "item.Focus.cost2" : "item.Focus.cost1")));
            for (Aspect aspect : al.getAspectsSorted()) {
                DecimalFormat myFormatter = new DecimalFormat("#####.##");
                String amount = myFormatter.format((float)al.getAmount(aspect) / 100.0f);
                list.add(" \u00a7" + aspect.getChatcolor() + aspect.getName() + "\u00a7r x " + amount);
            }
        }
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        this.addFocusInformation(stack, mc.player, list, flagIn.isAdvanced());
    }

    public void addFocusInformation(ItemStack focusstack, EntityPlayer player, List<String> list, boolean advanced) {
        ResourceLocation[] applied = this.getAppliedUpgrades(focusstack);
        FocusUpgradeType[] types = new FocusUpgradeType[applied.length];
        for (int i = 0; i < applied.length; ++i) {
            types[i] = FocusUpgradeType.get(applied[i]);
            if (types[i] == null && isUpgradeSlotOccupied(focusstack, i + 1)) {
                list.add(TextFormatting.RED + I18n.translateToLocal("focus.upgrade.unavailable") + ": " + getUpgradeLabel(focusstack, i + 1));
            }
        }
        for (int i = 0; i < types.length; ++i) {
            FocusUpgradeType type = types[i];
            if (type == null) continue;
            int level = 1;
            for (int j = i + 1; j < types.length; ++j) {
                if (types[j] == type) {
                    ++level;
                    types[j] = null;
                }
            }
            list.add(TextFormatting.DARK_PURPLE + type.getLocalizedName()
                    + (level > 1 ? " " + I18n.translateToLocal("enchantment.level." + level) : ""));
        }
    }

    public boolean isVisCostPerTick(ItemStack focusstack) {
        return false;
    }

    public EnumRarity getRarity(ItemStack focusstack) {
        return EnumRarity.RARE;
    }

    public int getFocusColor(ItemStack focusstack) {
        return 0;
    }

    public TextureAtlasSprite getOrnament(ItemStack focusstack) {
        return null;
    }

    public TextureAtlasSprite getFocusDepthLayerIcon(ItemStack focusstack) {
        return null;
    }

    public WandFocusAnimation getAnimation(ItemStack focusstack) {
        return WandFocusAnimation.WAVE;
    }

    public String getSortingHelper(ItemStack focusstack) {
        String out = "";
        for (ResourceLocation key : this.getAppliedUpgrades(focusstack)) {
            out = out + (key == null ? "" : key.toString()) + ";";
        }
        return out;
    }

    public AspectList getVisCost(ItemStack focusstack) {
        return null;
    }

    public int getActivationCooldown(ItemStack focusstack) {
        return 0;
    }

    public int getMaxAreaSize(ItemStack focusstack) {
        return 1;
    }

    public FocusUpgradeType[] getPossibleUpgradesByRank(ItemStack focusstack, int rank) {
        return null;
    }

    public ResourceLocation[] getAppliedUpgrades(ItemStack focusstack) {
        ResourceLocation[] l = new ResourceLocation[5];
        NBTTagList nbttaglist = this.getFocusUpgradeTagList(focusstack);
        if (nbttaglist == null) {
            return l;
        }
        for (int j = 0; j < nbttaglist.tagCount() && j < 5; ++j) {
            l[j] = FocusUpgradeType.parseKey(nbttaglist.getCompoundTagAt(j).getString("key"));
        }
        return l;
    }

    public boolean applyUpgrade(ItemStack focusstack, FocusUpgradeType type, int rank) {
        if (rank < 1 || rank > 5 || type == null || FocusUpgradeType.get(type.getRegistryName()) != type
                || hasUnresolvedUpgrades(focusstack) || isUpgradeSlotOccupied(focusstack, rank)) {
            return false;
        }
        if (!focusstack.hasTagCompound()) focusstack.setTagCompound(new NBTTagCompound());
        NBTTagList upgrades = getFocusUpgradeTagList(focusstack);
        if (upgrades == null) upgrades = new NBTTagList();
        while (upgrades.tagCount() < 5) upgrades.appendTag(new NBTTagCompound());
        upgrades.getCompoundTagAt(rank - 1).setString("key", type.getRegistryName().toString());
        focusstack.getTagCompound().setTag("upgrade", upgrades);
        focusstack.getTagCompound().setInteger("focusUpgradeVersion", 1);
        return true;
    }

    public boolean canApplyUpgrade(ItemStack focusstack, EntityPlayer player, FocusUpgradeType type, int rank) {
        return true;
    }

    public boolean isUpgradedWith(ItemStack focusstack, FocusUpgradeType focusUpgradetype) {
        return this.getUpgradeLevel(focusstack, focusUpgradetype) > 0;
    }

    public int getUpgradeLevel(ItemStack focusstack, FocusUpgradeType focusUpgradetype) {
        int level = 0;
        if (focusUpgradetype == null || FocusUpgradeType.get(focusUpgradetype.getRegistryName()) != focusUpgradetype) return 0;
        NBTTagList tags = getFocusUpgradeTagList(focusstack);
        if (tags == null) return 0;
        String key = focusUpgradetype.getRegistryName().toString();
        for (int i = 0; i < tags.tagCount() && i < 5; ++i)
            if (key.equals(tags.getCompoundTagAt(i).getString("key"))) ++level;
        return level;
    }

    public ItemStack onFocusRightClick(ItemStack wandstack, World world, EntityPlayer player, RayTraceResult movingobjectposition) {
        return null;
    }

    public void onUsingFocusTick(ItemStack wandstack, EntityPlayer player, int count) {
    }

    public void onPlayerStoppedUsingFocus(ItemStack wandstack, World world, EntityPlayer player, int count) {
    }

    public boolean onFocusBlockStartBreak(ItemStack wandstack, int x, int y, int z, EntityPlayer player) {
        return false;
    }

    private NBTTagList getFocusUpgradeTagList(ItemStack focusstack) {
        FocusUpgradeMigration.migrate(focusstack);
        return focusstack.getTagCompound() == null ? null : focusstack.getTagCompound().getTagList("upgrade", 10);
    }

    public boolean isUpgradeSlotOccupied(ItemStack stack, int rank) {
        NBTTagList list = getFocusUpgradeTagList(stack);
        return list != null && rank >= 1 && rank <= list.tagCount() && !list.getCompoundTagAt(rank - 1).isEmpty();
    }

    public boolean hasUnresolvedUpgrades(ItemStack stack) {
        NBTTagList tags = getFocusUpgradeTagList(stack);
        NBTTagCompound root = stack.getTagCompound();
        if (root != null && (root.hasKey("focusUpgradeVersion") && root.getInteger("focusUpgradeVersion") != 1
                || root.hasKey("upgrade") && !root.hasKey("upgrade", 9))) return true;
        if (tags == null) return false;
        if (root != null && root.hasKey("upgrade", 9)) {
            NBTTagList raw = (NBTTagList) root.getTag("upgrade");
            if (raw.tagCount() > 0 && raw.getTagType() != 10) return true;
        }
        if (tags.tagCount() > 5) return true;
        for (int i = 0; i < tags.tagCount(); ++i) {
            NBTTagCompound tag = tags.getCompoundTagAt(i);
            if (!tag.isEmpty() && FocusUpgradeType.get(FocusUpgradeType.parseKey(tag.getString("key"))) == null) return true;
        }
        return false;
    }

    public int getNextUpgradeRank(ItemStack stack) {
        if (hasUnresolvedUpgrades(stack)) return -1;
        for (int rank = 1; rank <= 5; ++rank) if (!isUpgradeSlotOccupied(stack, rank)) return rank;
        return -1;
    }

    public String getUpgradeLabel(ItemStack stack, int rank) {
        NBTTagList tags = getFocusUpgradeTagList(stack);
        if (tags == null || rank < 1 || rank > tags.tagCount()) return "";
        NBTTagCompound entry = tags.getCompoundTagAt(rank - 1);
        return entry.hasKey("key", 8) ? entry.getString("key") : entry.toString();
    }

    public boolean acceptsEnchant(int id) {
        return true;
    }

    public void onUpdate(ItemStack stack, World world, Entity entity, int p_77663_4_, boolean p_77663_5_) {
        if (stack.getTagCompound() != null && stack.getTagCompound().hasKey("ench")) {
            stack.getTagCompound().removeTag("ench");
        }
        super.onUpdate(stack, world, entity, p_77663_4_, p_77663_5_);
    }

    public static enum WandFocusAnimation {
        WAVE,
        CHARGE;

    }
}
