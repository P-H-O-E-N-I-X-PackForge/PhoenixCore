package net.phoenix.core.integration.gregpacks.network;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.phoenix.core.integration.gregpacks.common.PackTopUp;

import java.util.ArrayList;
import java.util.List;

/** Asks for missing crafting ingredients from the worn pack. Always answered, even when nothing moved. */
public class CPacketPackTopUp implements CustomPacketPayload {

    public static final Type<CPacketPackTopUp> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixcore", "c_packet_pack_top_up"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CPacketPackTopUp> STREAM_CODEC = StreamCodec
            .of((buf, msg) -> encode(msg, buf), CPacketPackTopUp::decode);

    private final int containerId;
    private final List<PackTopUp.Request> requests;

    public CPacketPackTopUp(int containerId, List<PackTopUp.Request> requests) {
        this.containerId = containerId;
        this.requests = requests;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void encode(CPacketPackTopUp msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.containerId);
        buf.writeVarInt(msg.requests.size());
        for (PackTopUp.Request request : msg.requests) {
            buf.writeVarInt(request.need());
            buf.writeVarInt(request.items().size());
            for (Item item : request.items()) buf.writeVarInt(BuiltInRegistries.ITEM.getId(item));
        }
    }

    public static CPacketPackTopUp decode(FriendlyByteBuf buf) {
        int containerId = buf.readVarInt();
        int count = buf.readVarInt();
        if (count < 0 || count > PackTopUp.MAX_REQUESTS) throw new IllegalArgumentException("Too many requests");
        List<PackTopUp.Request> requests = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            int need = buf.readVarInt();
            int size = buf.readVarInt();
            if (size < 0 || size > PackTopUp.MAX_ITEMS) throw new IllegalArgumentException("Too many items");
            List<Item> items = new ArrayList<>(size);
            for (int j = 0; j < size; j++) items.add(BuiltInRegistries.ITEM.byId(buf.readVarInt()));
            requests.add(new PackTopUp.Request(items, need));
        }
        return new CPacketPackTopUp(containerId, requests);
    }

    public static void handle(CPacketPackTopUp msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            PackTopUp.perform(player, msg.containerId, msg.requests);
            PacketDistributor.sendToPlayer(player, new SPacketPackTopUp(msg.containerId));
        });
    }
}
