package net.phoenix.core.common.data.item;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import net.phoenix.core.shop.ShopStore;
import net.phoenix.core.shop.network.S2CShopSyncPacket;

import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

/** The shop's currency. Sneak + right-click opens the shop. */
public class PhoenixFeatherItem extends TooltipItem {

    @SafeVarargs
    public PhoenixFeatherItem(Properties properties, Supplier<Component>... tooltipBuilders) {
        super(properties, tooltipBuilders);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player,
                                                           @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) return InteractionResultHolder.pass(stack);
        if (player instanceof ServerPlayer serverPlayer) {
            ShopStore store = ShopStore.get(serverPlayer.serverLevel());
            PacketDistributor.sendToPlayer(serverPlayer, new S2CShopSyncPacket(store.getEntries(), serverPlayer));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
