package net.phoenix.core.integration.gregpacks.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.phoenix.core.integration.gregpacks.common.PackActions;

public class CPacketPackAction implements CustomPacketPayload {

    public static final Type<CPacketPackAction> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixcore", "c_packet_pack_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CPacketPackAction> STREAM_CODEC = StreamCodec
            .of((buf, msg) -> encode(msg, buf), CPacketPackAction::decode);

    private final int action;
    private final int arg;

    public CPacketPackAction(int action) {
        this(action, 0);
    }

    public CPacketPackAction(int action, int arg) {
        this.action = action;
        this.arg = arg;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void encode(CPacketPackAction msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.action);
        buf.writeByte(msg.arg);
    }

    public static CPacketPackAction decode(FriendlyByteBuf buf) {
        return new CPacketPackAction(buf.readByte(), buf.readByte());
    }

    public static void handle(CPacketPackAction msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) PackActions.run(player, msg.action, msg.arg);
        });
    }
}
