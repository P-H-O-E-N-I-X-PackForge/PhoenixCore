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
import net.phoenix.core.integration.gregpacks.common.util.FeedingConfigHelper;
import net.phoenix.core.integration.gregpacks.common.util.TagExpression;

/** Changes the food level at which the Feeding module of the open pack starts eating. */
public class CPacketFeedingConfig implements CustomPacketPayload {

    public static final Type<CPacketFeedingConfig> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixcore", "c_packet_feeding_config"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CPacketFeedingConfig> STREAM_CODEC = StreamCodec
            .of((buf, msg) -> encode(msg, buf), CPacketFeedingConfig::decode);

    public static final int THRESHOLD = 0, MODE = 1, PRIORITY = 2, SAFE = 3, NO_WASTE = 4, SET_TAGS = 5, SET_ITEM = 6,
            CLEAR_ITEM = 7;

    private final int action;
    private final int value;
    private final String text;

    public CPacketFeedingConfig(int delta) {
        this(THRESHOLD, delta, "");
    }

    public CPacketFeedingConfig(int action, int value, String text) {
        this.action = action;
        this.value = value;
        String t = text == null ? "" : text;
        this.text = t.length() > TagExpression.MAX_LENGTH ? t.substring(0, TagExpression.MAX_LENGTH) :
                t;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void encode(CPacketFeedingConfig msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.action);
        buf.writeVarInt(msg.value);
        buf.writeUtf(msg.text, TagExpression.MAX_LENGTH);
    }

    public static CPacketFeedingConfig decode(FriendlyByteBuf buf) {
        return new CPacketFeedingConfig(buf.readByte(), buf.readVarInt(),
                buf.readUtf(TagExpression.MAX_LENGTH));
    }

    public static void handle(CPacketFeedingConfig msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            if (!(player.containerMenu instanceof OmniPackMenu menu)) return;

            ItemStack module = FeedingConfigHelper.findModule(menu.getUpgradeInventory());
            if (module.isEmpty()) return;

            switch (msg.action) {
                case THRESHOLD -> FeedingConfigHelper.setThreshold(module,
                        FeedingConfigHelper.getThreshold(module) + Integer.signum(msg.value));
                case MODE -> FeedingConfigHelper.cycleMode(module);
                case PRIORITY -> FeedingConfigHelper.cyclePriority(module);
                case SAFE -> FeedingConfigHelper.toggleSafeOnly(module);
                case NO_WASTE -> FeedingConfigHelper.toggleNoWaste(module);
                case SET_TAGS -> FeedingConfigHelper.setTags(module, msg.text);
                case SET_ITEM -> {
                    ItemStack carried = menu.getCarried();
                    if (carried.isEmpty()) return;
                    FeedingConfigHelper.setFilterItem(module, msg.value, carried);
                }
                case CLEAR_ITEM -> FeedingConfigHelper.setFilterItem(module, msg.value, ItemStack.EMPTY);
                default -> {
                    return;
                }
            }
            menu.getUpgradeInventory().setChanged();
            menu.syncModuleChange();
        });
    }
}
