package thaumcraft.probe;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.io.*;
import java.util.UUID;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.wands.FocusUpgradeType;
import thaumcraft.api.wands.ItemFocusBasic;
import thaumcraft.common.container.ContainerFocalManipulator;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.config.ConfigItems;
import thaumcraft.common.items.wands.foci.FocusFire;
import thaumcraft.common.lib.network.misc.PacketFocusUpgradeToServer;
import thaumcraft.common.tiles.TileFocalManipulator;

/** Two independent addon namespaces, same upgrade path, optional reverse registration order. */
@Mod(modid = "focusupgradeprobe", name = "Keyed focus upgrade probe", version = "1", dependencies = "required-after:thaumcraft")
@Mod.EventBusSubscriber(modid = "focusupgradeprobe")
public final class KeyedFocusProbe {
    private static final ResourceLocation A = new ResourceLocation("probea:burst");
    private static final ResourceLocation B = new ResourceLocation("probeb:burst");
    private static final File SNAPSHOTS = new File(System.getProperty("focusProbe.snapshots", "../.tmp/focus-upgrades-probe/snapshots"));
    private static final ItemFocusBasic FOCUS = new ItemFocusBasic() {
        @Override
        public FocusUpgradeType[] getPossibleUpgradesByRank(ItemStack stack, int rank) {
            return new FocusUpgradeType[]{FocusUpgradeType.frugal, FocusUpgradeType.get(A), FocusUpgradeType.get(B)};
        }
    };

    @SubscribeEvent
    public static void items(RegistryEvent.Register<Item> event) {
        FOCUS.setRegistryName("focusupgradeprobe:focus");
        event.getRegistry().register(FOCUS);
    }

    @SubscribeEvent
    public static void upgrades(RegistryEvent.Register<FocusUpgradeType> event) {
        for (int i = 0; i < Integer.getInteger("focusProbe.padding", 0); ++i)
            event.getRegistry().register(definition(new ResourceLocation("padding:unused/" + i), Aspect.AIR));
        FocusUpgradeType a = definition(A, Aspect.FIRE), b = definition(B, Aspect.WATER);
        if (Boolean.getBoolean("focusProbe.missing")) event.getRegistry().register(a);
        else if (Boolean.getBoolean("focusProbe.reverse")) event.getRegistry().registerAll(b, a);
        else event.getRegistry().registerAll(a, b);
    }

    private static FocusUpgradeType definition(ResourceLocation key, Aspect aspect) {
        return new FocusUpgradeType(key, new ResourceLocation("thaumcraft:textures/foci/frugal.png"),
                key.toString(), key.toString(), new AspectList().add(aspect, 2));
    }

    @Mod.EventHandler
    public void started(FMLServerStartedEvent event) throws Exception {
        FakePlayer player = FakePlayerFactory.get(FMLCommonHandler.instance().getMinecraftServerInstance().getWorld(0),
                new GameProfile(UUID.fromString("7f600000-0029-4000-8000-000000000001"), "KeyedFocusProbe"));
        player.setPosition(0.5D, 200.5D, 0.5D);
        SNAPSHOTS.mkdirs();
        for (ResourceLocation key : new ResourceLocation[]{A, B}) {
            FocusUpgradeType type = FocusUpgradeType.get(key);
            if (type == null) {
                ItemStack unavailable = new ItemStack(read(new File(SNAPSHOTS, key.getNamespace() + "-item.nbt")));
                check(FOCUS.hasUnresolvedUpgrades(unavailable), "unknown item not quarantined");
                NBTTagCompound snapshot = unavailable.getTagCompound().copy();
                check(!FOCUS.applyUpgrade(unavailable, FocusUpgradeType.potency, 3), "unknown item overwritten");
                check(snapshot.equals(unavailable.getTagCompound()), "unknown item data changed");
                NBTTagCompound active = read(new File(SNAPSHOTS, key.getNamespace() + "-active.nbt"));
                TileFocalManipulator paused = attach(player, ItemStack.EMPTY);
                paused.readCustomNBT(active);
                int size = paused.size;
                for (int i = 0; i < 10; ++i) paused.update();
                check(paused.size == size && key.equals(paused.upgrade), "missing definition did not pause");
                NBTTagCompound preserved = new NBTTagCompound();
                paused.writeCustomNBT(preserved);
                check(active.equals(preserved), "unknown craft data changed");
                System.out.println("FOCUS_UPGRADES_PROBE missing=" + key + " item/active/preservation=PASS");
                continue;
            }
            ItemStack input = new ItemStack(FOCUS);
            check(FOCUS.applyUpgrade(input, FocusUpgradeType.frugal, 1), "frugal");
            TileFocalManipulator tile = attach(player, input);
            ContainerFocalManipulator container = new ContainerFocalManipulator(player.inventory, tile);
            container.windowId = 256;
            player.openContainer = container;
            player.experienceLevel = 99;
            player.capabilities.isCreativeMode = false;
            PacketFocusUpgradeToServer decoded = new PacketFocusUpgradeToServer();
            ByteBuf wire = Unpooled.buffer();
            try {
                new PacketFocusUpgradeToServer(256, 2, key).toBytes(wire);
                decoded.fromBytes(wire);
            } finally { wire.release(); }
            check(decoded.handle(player), "keyed packet refused " + key);
            check(player.experienceLevel == 83, "wrong XP");
            Aspect aspect = key.equals(A) ? Aspect.FIRE : Aspect.WATER;
            check(tile.aspects.getAmount(aspect) == 800 && tile.size == 800, "wrong weighted cost");
            check(!decoded.handle(player) && player.experienceLevel == 83, "replayed request");

            File activeFile = new File(SNAPSHOTS, key.getNamespace() + "-active.nbt");
            NBTTagCompound active = new NBTTagCompound();
            tile.writeCustomNBT(active);
            if (Boolean.getBoolean("focusProbe.load")) {
                active = read(activeFile);
                tile.readCustomNBT(active);
                check(key.equals(tile.upgrade), "active key changed across processes");
            } else write(activeFile, active);
            tile.aspects = new AspectList();
            for (int i = 0; i < 5; ++i) tile.update();
            ItemStack upgraded = tile.getStackInSlot(0);
            check(FOCUS.getUpgradeLevel(upgraded, type) == 1, "wrong completed upgrade");
            check(FOCUS.getUpgradeLevel(upgraded, FocusUpgradeType.get(key.equals(A) ? B : A)) == 0, "namespace collision");
            File itemFile = new File(SNAPSHOTS, key.getNamespace() + "-item.nbt");
            if (Boolean.getBoolean("focusProbe.load")) upgraded = new ItemStack(read(itemFile));
            else write(itemFile, upgraded.writeToNBT(new NBTTagCompound()));
            check(FOCUS.getUpgradeLevel(upgraded, type) == 1, "persisted item changed across processes");
            System.out.println("FOCUS_UPGRADES_PROBE identity=" + key + " reverse=" + Boolean.getBoolean("focusProbe.reverse")
                    + " load=" + Boolean.getBoolean("focusProbe.load") + " item/active/packet/cost=PASS");
        }
        ItemStack legacy = new ItemStack(ConfigItems.focusFire);
        NBTTagCompound old = new NBTTagCompound();
        net.minecraft.nbt.NBTTagList slots = new net.minecraft.nbt.NBTTagList();
        for (int id : new int[]{1, 0, -1, -1, -1}) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setShort("id", (short) id);
            slots.appendTag(entry);
        }
        old.setTag("upgrade", slots);
        NBTTagCompound embeddedOld = old.copy();
        legacy.setTagCompound(old);
        TileFocalManipulator migration = attach(player, legacy);
        NBTTagCompound oldActive = new NBTTagCompound();
        migration.writeCustomNBT(oldActive);
        oldActive.setInteger("size", 3200);
        oldActive.setInteger("rank", 3);
        oldActive.setInteger("upgrade", 9);
        migration.readCustomNBT(oldActive);
        check(FocusFire.fireball.getRegistryName().equals(migration.upgrade), "builtin active migration");
        migration.aspects = new AspectList();
        for (int i = 0; i < 5; ++i) migration.update();
        ItemStack migrated = migration.getStackInSlot(0);
        check(ConfigItems.focusFire.getUpgradeLevel(migrated, FocusFire.fireball) == 1, "builtin migrated completion");
        check(ConfigItems.focusFire.getUpgradeLevel(migrated, FocusUpgradeType.frugal) == 1, "builtin item migration");
        ItemStack embedded = new ItemStack(ConfigItems.focusFire);
        embedded.setTagCompound(embeddedOld);
        ItemStack wand = new ItemStack(ConfigItems.itemWandCasting);
        ConfigItems.itemWandCasting.setFocus(wand, embedded);
        check(thaumcraft.common.items.wands.ItemWandCasting.getFocusFrugal(wand) == 1, "embedded legacy upgrade");
        check("thaumcraft:frugal".equals(wand.getTagCompound().getCompoundTag("focus").getCompoundTag("tag")
                .getTagList("upgrade", 10).getCompoundTagAt(0).getString("key")), "embedded migration did not persist");
        System.out.println("FOCUS_UPGRADES_PROBE builtin-port-migration=PASS");
        boolean frozen = false;
        try { GameRegistry.findRegistry(FocusUpgradeType.class).register(definition(new ResourceLocation("late:burst"), Aspect.AIR)); }
        catch (IllegalStateException expected) { frozen = true; }
        check(frozen, "registry not frozen");
        System.out.println("FOCUS_UPGRADES_PROBE PASS");
    }

    private static TileFocalManipulator attach(FakePlayer player, ItemStack stack) {
        BlockPos pos = new BlockPos(0, 200, 0);
        TileFocalManipulator tile = new TileFocalManipulator();
        player.world.setBlockState(pos, ConfigBlocks.blockStoneDevice.getStateFromMeta(13), 3);
        player.world.setTileEntity(pos, tile);
        tile.setWorld(player.world);
        tile.setPos(pos);
        tile.setInventorySlotContents(0, stack);
        return tile;
    }

    private static void write(File path, NBTTagCompound tag) throws Exception {
        try (FileOutputStream out = new FileOutputStream(path)) { CompressedStreamTools.writeCompressed(tag, out); }
    }
    private static NBTTagCompound read(File path) throws Exception {
        try (FileInputStream in = new FileInputStream(path)) { return CompressedStreamTools.readCompressed(in); }
    }
    private static void check(boolean good, String message) {
        if (!good) throw new IllegalStateException("Keyed focus probe failed: " + message);
    }
}
