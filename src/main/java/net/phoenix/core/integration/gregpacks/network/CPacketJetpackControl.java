package net.phoenix.core.integration.gregpacks.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.phoenix.core.integration.gregpacks.common.OmniPackTickHandler;

/**
 * Client to server: jetpack on/off requests.
 * DOUBLE_TAP: the player tapped space twice quickly (the server only honours it after the jetpack has been running
 * for a while). TOGGLE: the toggle jetpack key was pressed.
 */
public class CPacketJetpackControl implements CustomPacketPayload {

    public static final int DOUBLE_TAP = 0;
    public static final int TOGGLE = 1;

    public static final Type<CPacketJetpackControl> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixcore", "c_packet_jetpack_control"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CPacketJetpackControl> STREAM_CODEC = StreamCodec
            .of((buf, msg) -> encode(msg, buf), CPacketJetpackControl::decode);

    private final int action;

    public CPacketJetpackControl(int action) {
        this.action = action;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void encode(CPacketJetpackControl msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.action);
    }

    public static CPacketJetpackControl decode(FriendlyByteBuf buf) {
        return new CPacketJetpackControl(buf.readByte());
    }

    public static void handle(CPacketJetpackControl msg, IPayloadContext ctx) {
        // enqueueWork, like the key state packet, so both run in order and the key state is current
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player)
                OmniPackTickHandler.handleJetpackControl(player, msg.action);
        });
    }
}
