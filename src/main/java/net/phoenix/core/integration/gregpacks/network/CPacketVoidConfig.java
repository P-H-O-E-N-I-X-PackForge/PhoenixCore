package net.phoenix.core.integration.gregpacks.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.phoenix.core.integration.gregpacks.common.inventory.OmniPackInventory;
import net.phoenix.core.integration.gregpacks.common.inventory.OmniPackMenu;
import net.phoenix.core.integration.gregpacks.common.upgrade.UpgradeEffects;
import net.phoenix.core.integration.gregpacks.common.util.VoidConfigHelper;

/** Changes the Void module of the pack the player has open: switches, filter items and pattern rules. */
public class CPacketVoidConfig implements CustomPacketPayload {

    public static final int TOGGLE_ON = 0;
    public static final int TOGGLE_INVERSE = 1;
    public static final int SET_SLOT = 2;
    public static final int CLEAR_SLOT = 3;
    public static final int SET_RULE = 4;

    public static final Type<CPacketVoidConfig> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixcore", "c_packet_void_config"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CPacketVoidConfig> STREAM_CODEC = StreamCodec
            .of((buf, msg) -> encode(msg, buf), CPacketVoidConfig::decode);

    private final int action;
    private final int value;
    private final String text;

    public CPacketVoidConfig(int action, int value) {
        this(action, value, "");
    }

    public CPacketVoidConfig(int action, int value, String text) {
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

    public static void encode(CPacketVoidConfig msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.action);
        buf.writeVarInt(msg.value);
        buf.writeUtf(msg.text, VoidConfigHelper.MAX_RULE_LENGTH);
    }

    public static CPacketVoidConfig decode(FriendlyByteBuf buf) {
        return new CPacketVoidConfig(buf.readByte(), buf.readVarInt(), buf.readUtf(VoidConfigHelper.MAX_RULE_LENGTH));
    }

    public static void handle(CPacketVoidConfig msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            if (!(player.containerMenu instanceof OmniPackMenu menu)) return;

            OmniPackInventory upgrades = menu.getUpgradeInventory();
            UpgradeEffects effects = new UpgradeEffects(menu.getTier(), upgrades);
            if (!effects.hasVoid) return;

            ItemStack module = VoidConfigHelper.findModule(upgrades);
            if (module.isEmpty()) return;

            switch (msg.action) {
                case TOGGLE_ON -> VoidConfigHelper.setOn(module, !VoidConfigHelper.isOn(module));
                case TOGGLE_INVERSE -> {
                    if (!effects.hasVoidInverse) return;
                    VoidConfigHelper.setInverse(module, !VoidConfigHelper.isInverse(module));
                }
                case SET_SLOT -> {
                    if (msg.value < 0 || msg.value >= effects.voidSlots) return;
                    ItemStack carried = menu.getCarried();
                    if (carried.isEmpty()) return;
                    VoidConfigHelper.setFilterItem(module, msg.value, carried);
                }
                case CLEAR_SLOT -> {
                    if (msg.value < 0 || msg.value >= effects.voidSlots) return;
                    VoidConfigHelper.setFilterItem(module, msg.value, ItemStack.EMPTY);
                }
                case SET_RULE -> {
                    if (msg.value < 0 || msg.value >= effects.voidRules) return;
                    VoidConfigHelper.setRule(module, msg.value, msg.text);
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
