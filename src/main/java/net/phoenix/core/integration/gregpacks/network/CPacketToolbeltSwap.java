package net.phoenix.core.integration.gregpacks.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.phoenix.core.integration.gregpacks.common.toolbelt.ToolbeltHelper;

/** From the radial menu: swap the item in the main hand with one slot of the toolbelt. */
public class CPacketToolbeltSwap implements CustomPacketPayload {

    public static final Type<CPacketToolbeltSwap> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixcore", "c_packet_toolbelt_swap"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CPacketToolbeltSwap> STREAM_CODEC = StreamCodec
            .of((buf, msg) -> encode(msg, buf), CPacketToolbeltSwap::decode);

    private final int slot;

    public CPacketToolbeltSwap(int slot) {
        this.slot = slot;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void encode(CPacketToolbeltSwap msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.slot);
    }

    public static CPacketToolbeltSwap decode(FriendlyByteBuf buf) {
        return new CPacketToolbeltSwap(buf.readByte());
    }

    public static void handle(CPacketToolbeltSwap msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) ToolbeltHelper.swap(player, msg.slot);
        });
    }
}
