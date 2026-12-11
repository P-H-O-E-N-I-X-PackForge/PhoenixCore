package net.phoenix.core.integration.gregpacks.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.phoenix.core.integration.gregpacks.client.PackTopUpClient;

/** The items asked for are in the inventory now, so the recipe can be filled. */
public class SPacketPackTopUp implements CustomPacketPayload {

    public static final Type<SPacketPackTopUp> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixcore", "s_packet_pack_top_up"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SPacketPackTopUp> STREAM_CODEC = StreamCodec
            .of((buf, msg) -> encode(msg, buf), SPacketPackTopUp::decode);

    private final int containerId;

    public SPacketPackTopUp(int containerId) {
        this.containerId = containerId;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void encode(SPacketPackTopUp msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.containerId);
    }

    public static SPacketPackTopUp decode(FriendlyByteBuf buf) {
        return new SPacketPackTopUp(buf.readVarInt());
    }

    public static void handle(SPacketPackTopUp msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> PackTopUpClient.onReply(msg.containerId));
    }
}
