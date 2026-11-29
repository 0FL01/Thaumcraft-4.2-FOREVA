package thaumcraft.common.tiles;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import thaumcraft.api.TileThaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.visnet.VisNetHandler;
import thaumcraft.api.wands.FocusUpgradeType;
import thaumcraft.api.wands.ItemFocusBasic;
import thaumcraft.api.wands.FocusUpgradeMigration;
import thaumcraft.common.Thaumcraft;
import thaumcraft.common.lib.TCSounds;

public class TileFocalManipulator extends TileThaumcraft implements ITickable, ISidedInventory {
    private static final int[] SLOTS = new int[]{0};
    public AspectList aspects = new AspectList();
    public int size = 0;
    public ResourceLocation upgrade;
    private NBTBase unresolvedUpgrade;
    public int rank = -1;
    public boolean reset = false;
    public static final int XP_MULT = 8;
    public static final int VIS_MULT = 200;

    private int ticks = 0;
    private ItemStack[] itemStacks = new ItemStack[]{ItemStack.EMPTY};

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos.getX(), this.pos.getY() - 1, this.pos.getZ(),
                this.pos.getX() + 1, this.pos.getY() + 1, this.pos.getZ() + 1);
    }

    @Override
    public void update() {
        if (this.world == null) return;
        if (this.world.isRemote) {
            if (this.size > 0) {
                Thaumcraft.proxy.drawGenericParticles(this.world,
                        this.pos.getX() + 0.5D + (this.world.rand.nextFloat() - this.world.rand.nextFloat()) * 0.3F,
                        this.pos.getY() + 1.25D + (this.world.rand.nextFloat() - this.world.rand.nextFloat()) * 0.3F,
                        this.pos.getZ() + 0.5D + (this.world.rand.nextFloat() - this.world.rand.nextFloat()) * 0.3F,
                        0.0D, 0.0D, 0.0D,
                        0.5F + this.world.rand.nextFloat() * 0.4F,
                        1.0F - this.world.rand.nextFloat() * 0.4F,
                        1.0F - this.world.rand.nextFloat() * 0.4F,
                        0.8F, false, 112, 9, 1, 6 + this.world.rand.nextInt(5), 0,
                        0.7F + this.world.rand.nextFloat() * 0.4F);
            }
            return;
        }

        // Missing definitions/data pause an occupied craft without consuming vis or changing identity.
        if (isCraftUnavailable()) return;

        boolean complete = false;
        boolean upgraded = false;
        if (this.rank < 0) this.rank = 0;
        ++this.ticks;

        if (this.ticks % 5 == 0) {
            if (this.size > 0 && (this.aspects.visSize() <= 0 || this.getStackInSlot(0).isEmpty())) {
                complete = true;
            }
            if (this.size > 0) {
                for (Aspect aspect : this.aspects.getAspectsSortedAmount()) {
                    int drained = VisNetHandler.drainVis(this.world, this.pos.getX(), this.pos.getY(), this.pos.getZ(),
                            aspect, Math.min(100, this.aspects.getAmount(aspect)));
                    if (drained <= 0) continue;
                    this.aspects.reduce(aspect, drained);
                    this.markDirtyAndSync();
                }
                if (this.aspects.visSize() <= 0 && !this.getStackInSlot(0).isEmpty()
                        && this.getStackInSlot(0).getItem() instanceof ItemFocusBasic) {
                    complete = true;
                    ItemFocusBasic focus = (ItemFocusBasic) this.getStackInSlot(0).getItem();
                    if (this.rank >= 1 && this.rank <= 5) {
                        ItemStack focusStack = this.getStackInSlot(0);
                        FocusUpgradeType selected = FocusUpgradeType.find(
                                focus.getPossibleUpgradesByRank(focusStack, this.rank), this.upgrade);
                        if (selected != null) upgraded = focus.applyUpgrade(focusStack, selected, this.rank);
                    }
                }
            }
        }

        if (complete) {
            if (upgraded) {
                this.world.playSound(null, this.pos, TCSounds.WAND, SoundCategory.BLOCKS, 1.0F, 1.0F);
            } else {
                this.world.playSound(null, this.pos, TCSounds.CRAFTFAIL, SoundCategory.BLOCKS, 0.33F, 1.0F);
            }
            this.size = 0;
            this.rank = -1;
            this.upgrade = null;
            this.unresolvedUpgrade = null;
            this.aspects = new AspectList();
            this.markDirtyAndSync();
        }
    }

    public boolean startCraft(ResourceLocation key, EntityPlayer player) {
        ItemStack focusStack = this.getStackInSlot(0);
        if (this.size > 0 || focusStack.isEmpty() || !(focusStack.getItem() instanceof ItemFocusBasic)) return false;

        ItemFocusBasic focus = (ItemFocusBasic) focusStack.getItem();
        int nextRank = focus.getNextUpgradeRank(focusStack);
        if (nextRank < 1 || nextRank > 5 || player == null) return false;

        int xp = nextRank * XP_MULT;
        if (player.experienceLevel < xp) return false;

        FocusUpgradeType selected = FocusUpgradeType.find(focus.getPossibleUpgradesByRank(focusStack, nextRank), key);
        if (selected == null || !focus.canApplyUpgrade(focusStack, player, selected, nextRank)) return false;

        int amount = VIS_MULT;
        for (int i = 1; i < nextRank; ++i) {
            amount *= 2;
        }

        AspectList cost = new AspectList();
        for (Aspect aspect : selected.aspects.getAspects()) {
            cost.add(aspect, selected.aspects.getAmount(aspect) * amount);
        }
        this.aspects = reduceToPrimals(cost);
        this.size = this.aspects.visSize();
        this.upgrade = key;
        this.unresolvedUpgrade = null;
        this.rank = nextRank;

        if (!player.capabilities.isCreativeMode) {
            player.addExperienceLevel(-xp);
        }
        this.markDirtyAndSync();
        this.world.playSound(null, this.pos, TCSounds.CRAFTSTART, SoundCategory.BLOCKS, 0.25F, 1.0F);
        return true;
    }

    public boolean isCraftUnavailable() {
        ItemStack input = getStackInSlot(0);
        return this.size > 0 && !input.isEmpty() && (FocusUpgradeType.get(this.upgrade) == null
                || !(input.getItem() instanceof ItemFocusBasic)
                || ((ItemFocusBasic) input.getItem()).hasUnresolvedUpgrades(input));
    }

    public String getUpgradeLabel() {
        return this.upgrade != null ? this.upgrade.toString() : this.unresolvedUpgrade == null ? "" : this.unresolvedUpgrade.toString();
    }

    private static AspectList reduceToPrimals(AspectList source) {
        AspectList out = new AspectList();
        for (Aspect aspect : source.getAspects()) {
            addPrimal(out, aspect, source.getAmount(aspect));
        }
        return out;
    }

    private static void addPrimal(AspectList out, Aspect aspect, int amount) {
        if (aspect == null || amount <= 0) return;
        if (aspect.isPrimal() || aspect.getComponents() == null) {
            out.add(aspect, amount);
            return;
        }
        for (Aspect component : aspect.getComponents()) {
            addPrimal(out, component, amount);
        }
    }

    @Override
    public void readCustomNBT(NBTTagCompound nbt) {
        this.itemStacks = new ItemStack[]{ItemStack.EMPTY};
        NBTTagList list = nbt.getTagList("Inventory", 10);
        if (list.tagCount() > 0) {
            NBTTagCompound itemTag = list.getCompoundTagAt(0);
            this.itemStacks[0] = new ItemStack(itemTag);
        }
        this.aspects.readFromNBT(nbt);
        this.size = nbt.getInteger("size");
        this.upgrade = null;
        this.unresolvedUpgrade = null;
        if (nbt.hasKey("upgrade", 8)) {
            this.upgrade = FocusUpgradeType.parseKey(nbt.getString("upgrade"));
        } else if (nbt.hasKey("upgrade", 3)) {
            this.upgrade = FocusUpgradeMigration.builtinKey(this.itemStacks[0], nbt.getInteger("upgrade"));
        }
        if (this.upgrade == null && nbt.hasKey("upgrade")) this.unresolvedUpgrade = nbt.getTag("upgrade").copy();
        this.rank = nbt.getInteger("rank");
    }

    @Override
    public void writeCustomNBT(NBTTagCompound nbt) {
        NBTTagList list = new NBTTagList();
        if (!this.itemStacks[0].isEmpty()) {
            NBTTagCompound itemTag = new NBTTagCompound();
            itemTag.setByte("Slot", (byte) 0);
            this.itemStacks[0].writeToNBT(itemTag);
            list.appendTag(itemTag);
        }
        nbt.setTag("Inventory", list);
        this.aspects.writeToNBT(nbt);
        nbt.setInteger("size", this.size);
        nbt.removeTag("upgrade");
        if (this.upgrade != null) nbt.setString("upgrade", this.upgrade.toString());
        else if (this.unresolvedUpgrade != null) nbt.setTag("upgrade", this.unresolvedUpgrade.copy());
        nbt.setInteger("rank", this.rank);
    }

    @Override
    public int getSizeInventory() {
        return 1;
    }

    @Override
    public ItemStack getStackInSlot(int index) {
        return index == 0 ? this.itemStacks[0] : ItemStack.EMPTY;
    }

    @Override
    public ItemStack decrStackSize(int index, int count) {
        if (index != 0 || this.itemStacks[0].isEmpty()) return ItemStack.EMPTY;
        ItemStack stack;
        if (this.itemStacks[0].getCount() <= count) {
            stack = this.itemStacks[0];
            this.itemStacks[0] = ItemStack.EMPTY;
        } else {
            stack = this.itemStacks[0].splitStack(count);
            if (this.itemStacks[0].getCount() <= 0) this.itemStacks[0] = ItemStack.EMPTY;
        }
        this.aspects = new AspectList();
        this.markDirty();
        return stack;
    }

    @Override
    public ItemStack removeStackFromSlot(int index) {
        if (index != 0 || this.itemStacks[0].isEmpty()) return ItemStack.EMPTY;
        ItemStack stack = this.itemStacks[0];
        this.itemStacks[0] = ItemStack.EMPTY;
        this.aspects = new AspectList();
        this.markDirty();
        return stack;
    }

    @Override
    public void setInventorySlotContents(int index, ItemStack stack) {
        if (index != 0 || (this.size > 0 && !stack.isEmpty())) return;
        this.itemStacks[0] = stack;
        this.aspects = new AspectList();
        this.reset = this.world != null && this.world.isRemote;
        this.markDirty();
    }

    @Override
    public String getName() {
        return "container.focalmanipulator";
    }

    @Override
    public boolean hasCustomName() {
        return false;
    }

    @Override
    public net.minecraft.util.text.ITextComponent getDisplayName() {
        return null;
    }

    @Override
    public int getInventoryStackLimit() {
        return 1;
    }

    @Override
    public boolean isUsableByPlayer(EntityPlayer player) {
        return this.world != null && this.world.getTileEntity(this.pos) == this
                && player.getDistanceSq((double) this.pos.getX() + 0.5D, (double) this.pos.getY() + 0.5D, (double) this.pos.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void openInventory(EntityPlayer player) {
    }

    @Override
    public void closeInventory(EntityPlayer player) {
    }

    @Override
    public boolean isItemValidForSlot(int index, ItemStack stack) {
        return this.size <= 0 && index == 0 && !stack.isEmpty() && stack.getItem() instanceof ItemFocusBasic;
    }

    @Override
    public int[] getSlotsForFace(EnumFacing side) {
        return SLOTS;
    }

    @Override
    public boolean canInsertItem(int index, ItemStack stack, EnumFacing direction) {
        return this.itemStacks[0].isEmpty() && this.isItemValidForSlot(index, stack);
    }

    @Override
    public boolean canExtractItem(int index, ItemStack stack, EnumFacing direction) {
        return index == 0;
    }

    @Override
    public int getField(int id) {
        switch (id) {
            case 0: return this.size;
            case 1: return this.rank;
            default: return 0;
        }
    }

    @Override
    public void setField(int id, int value) {
        switch (id) {
            case 0: this.size = value; break;
            case 1: this.rank = value; break;
            default: break;
        }
    }

    @Override
    public int getFieldCount() {
        return 2;
    }

    @Override
    public void clear() {
        this.itemStacks[0] = ItemStack.EMPTY;
    }

    @Override
    public boolean isEmpty() {
        return this.itemStacks[0].isEmpty();
    }

    private void markDirtyAndSync() {
        this.markDirty();
        if (this.world != null && !this.world.isRemote) {
            this.world.notifyBlockUpdate(this.pos, this.world.getBlockState(this.pos), this.world.getBlockState(this.pos), 3);
        }
    }
}
