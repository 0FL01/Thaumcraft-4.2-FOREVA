package thaumcraft.common.lib.network.misc;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import thaumcraft.api.wands.FocusUpgradeType;
import thaumcraft.common.container.ContainerFocalManipulator;
import thaumcraft.common.lib.network.PacketBase;

/** Keyed focus selection, discriminator39. Strings are canonical and bounded at decode. */
public final class PacketFocusUpgradeToServer extends PacketBase {
    private int windowId;
    private int rank;
    private ResourceLocation key;

    public PacketFocusUpgradeToServer() { }

    public PacketFocusUpgradeToServer(int windowId, int rank, ResourceLocation key) {
        this.windowId = windowId;
        this.rank = rank;
        this.key = key;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        PacketBuffer packet = new PacketBuffer(buf);
        this.windowId = packet.readInt();
        this.rank = packet.readInt();
        this.key = FocusUpgradeType.parseKey(packet.readString(256));
    }

    @Override
    public void toBytes(ByteBuf buf) {
        PacketBuffer packet = new PacketBuffer(buf);
        packet.writeInt(this.windowId);
        packet.writeInt(this.rank);
        packet.writeString(this.key == null ? "" : this.key.toString());
    }

    @Override
    public IMessage onMessage(MessageContext ctx) {
        scheduleServer(ctx, player -> handle(player));
        return null;
    }

    public boolean handle(EntityPlayer player) {
        if (key == null || rank < 1 || rank > 5 || player == null
                || !(player.openContainer instanceof ContainerFocalManipulator)
                || player.openContainer.windowId != windowId) return false;
        return ((ContainerFocalManipulator) player.openContainer).selectUpgrade(player, key, rank);
    }
}
