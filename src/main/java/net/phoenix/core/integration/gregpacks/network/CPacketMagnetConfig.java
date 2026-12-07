package net.phoenix.core.integration.gregpacks.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.phoenix.core.configs.PhoenixConfigs;
import net.phoenix.core.integration.gregpacks.common.inventory.OmniPackInventory;
import net.phoenix.core.integration.gregpacks.common.inventory.OmniPackMenu;
import net.phoenix.core.integration.gregpacks.common.util.MagnetConfigHelper;
import net.phoenix.core.integration.gregpacks.common.util.VoidConfigHelper;

public class CPacketMagnetConfig implements CustomPacketPayload {

    public static final int RANGE = 0;
    public static final int TOGGLE_FILTER = 1;
    public static final int TOGGLE_MODE = 2;
    public static final int SET_SLOT = 3;
    public static final int CLEAR_SLOT = 4;
    public static final int SET_RULE = 5; // value = rule line, text = pattern

    public static final Type<CPacketMagnetConfig> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixcore", "c_packet_magnet_config"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CPacketMagnetConfig> STREAM_CODEC = StreamCodec
            .of((buf, msg) -> encode(msg, buf), CPacketMagnetConfig::decode);

    private final int action;
    private final int value;
    private final String text;

    public CPacketMagnetConfig(int action, int value) {
        this(action, value, "");
    }

    public CPacketMagnetConfig(int action, int value, String text) {
        this.action = action;
        this.value = value;
        String t = text == null ? "" : text;
        this.text = t.length() > VoidConfigHelper.MAX_RULE_LENGTH ? t.substring(0, VoidConfigHelper.MAX_RULE_LENGTH) :
                t;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void encode(CPacketMagnetConfig msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.action);
        buf.writeInt(msg.value);
        buf.writeUtf(msg.text, VoidConfigHelper.MAX_RULE_LENGTH);
    }

    public static CPacketMagnetConfig decode(FriendlyByteBuf buf) {
        return new CPacketMagnetConfig(buf.readByte(), buf.readInt(), buf.readUtf(VoidConfigHelper.MAX_RULE_LENGTH));
    }

    public static void handle(CPacketMagnetConfig msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            if (!(player.containerMenu instanceof OmniPackMenu menu)) return;

            OmniPackInventory upgrades = menu.getUpgradeInventory();
            ItemStack module = MagnetConfigHelper.findModule(upgrades);
            if (module.isEmpty()) return;

            int maxRange = PhoenixConfigs.INSTANCE.ModuleValues.magnetModule2Radius;

            switch (msg.action) {
                case RANGE -> {
                    int delta = Math.max(-64, Math.min(64, msg.value));
                    int cur = MagnetConfigHelper.getRange(module, maxRange);
                    MagnetConfigHelper.setRange(module, cur + delta, maxRange);
                }
                case TOGGLE_FILTER -> MagnetConfigHelper.setFilterOn(module, !MagnetConfigHelper.isFilterOn(module));
                case TOGGLE_MODE -> MagnetConfigHelper.setWhitelist(module, !MagnetConfigHelper.isWhitelist(module));
                case SET_SLOT -> {
                    ItemStack carried = menu.getCarried();
                    if (carried.isEmpty()) return;
                    MagnetConfigHelper.setFilterItem(module, msg.value, carried);
                }
                case CLEAR_SLOT -> MagnetConfigHelper.setFilterItem(module, msg.value, ItemStack.EMPTY);
                case SET_RULE -> {
                    if (msg.value < 0 || msg.value >= MagnetConfigHelper.configuredRules()) return;
                    MagnetConfigHelper.setRule(module, msg.value, msg.text);
                }
                default -> {
                    return;
                }
            }

            upgrades.setChanged();
            menu.syncModuleChange();
        });
    }
}
