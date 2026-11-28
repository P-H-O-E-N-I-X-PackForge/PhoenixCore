package net.phoenix.core.integration.gregpacks.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.phoenix.core.integration.gregpacks.common.inventory.OmniPackMenu;
import net.phoenix.core.integration.gregpacks.common.util.JetpackConfigHelper;

public class CPacketJetpackConfig implements CustomPacketPayload {

    public static final Type<CPacketJetpackConfig> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixcore", "c_packet_jetpack_config"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CPacketJetpackConfig> STREAM_CODEC = StreamCodec
            .of((buf, msg) -> encode(msg, buf), CPacketJetpackConfig::decode);

    private final boolean isSpeed;
    private final int delta;

    public CPacketJetpackConfig(boolean isSpeed, int delta) {
        this.isSpeed = isSpeed;
        this.delta = delta;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void encode(CPacketJetpackConfig msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.isSpeed);
        buf.writeByte(msg.delta);
    }

    public static CPacketJetpackConfig decode(FriendlyByteBuf buf) {
        return new CPacketJetpackConfig(buf.readBoolean(), buf.readByte());
    }

    public static void handle(CPacketJetpackConfig msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            if (!(player.containerMenu instanceof OmniPackMenu menu)) return;

            ItemStack module = JetpackConfigHelper.findModule(menu.getUpgradeInventory());
            if (module.isEmpty()) return;

            int delta = Integer.signum(msg.delta);
            if (msg.isSpeed) JetpackConfigHelper.setSpeed(module, JetpackConfigHelper.getSpeed(module) + delta);
            else JetpackConfigHelper.setThrust(module, JetpackConfigHelper.getThrust(module) + delta);

            menu.getUpgradeInventory().setChanged();
            menu.syncModuleChange();
        });
    }
}
