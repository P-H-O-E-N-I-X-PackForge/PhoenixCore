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
import net.phoenix.core.integration.gregpacks.common.util.DisabledModules;
import net.phoenix.core.integration.gregpacks.common.util.ToolbeltConfigHelper;

/** Changes the Toolbelt module's settings of the pack the player has open. */
public class CPacketToolbeltConfig implements CustomPacketPayload {

    public static final int TOGGLE_AUTO_SWAP = 0;

    public static final Type<CPacketToolbeltConfig> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("phoenixcore", "c_packet_toolbelt_config"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CPacketToolbeltConfig> STREAM_CODEC = StreamCodec
            .of((buf, msg) -> encode(msg, buf), CPacketToolbeltConfig::decode);

    private final int action;

    public CPacketToolbeltConfig(int action) {
        this.action = action;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void encode(CPacketToolbeltConfig msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.action);
    }

    public static CPacketToolbeltConfig decode(FriendlyByteBuf buf) {
        return new CPacketToolbeltConfig(buf.readByte());
    }

    public static void handle(CPacketToolbeltConfig msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            if (!(player.containerMenu instanceof OmniPackMenu menu)) return;

            OmniPackInventory upgrades = menu.getUpgradeInventory();
            ItemStack module = ToolbeltConfigHelper.findModule(upgrades);
            if (module.isEmpty() || DisabledModules.isDisabled(module)) return;

            if (msg.action == TOGGLE_AUTO_SWAP) {
                ToolbeltConfigHelper.setAutoSwap(module, !ToolbeltConfigHelper.isAutoSwap(module));
            } else {
                return;
            }

            upgrades.setChanged();
            menu.syncModuleChange();
        });
    }
}
