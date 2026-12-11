package net.phoenix.core.integration.gregpacks.common.inventory;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.phoenix.core.integration.gregpacks.common.energy.OmniPackCharger;
import net.phoenix.core.integration.gregpacks.common.item.OmniPackTier;
import net.phoenix.core.integration.gregpacks.common.toolbelt.ToolbeltHelper;
import net.phoenix.core.integration.gregpacks.common.upgrade.UpgradeEffects;

import org.jetbrains.annotations.NotNull;

public class OpenPackHelper {

    public static void open(ServerPlayer player, ItemStack stack, OmniPackTier tier, int slotIndex) {
        OmniPackInventory upgradeInv = OmniPackInventory.fromUpgradeItem(stack, tier.defaultMaxUpgrades);
        UpgradeEffects effects = new UpgradeEffects(tier, upgradeInv);

        OmniPackInventory inv = OmniPackInventory.fromItem(stack, effects.totalSlots);
        OmniPackInventory chargingInv = OmniPackInventory.fromChargingItem(stack, OmniPackCharger.MAX_SLOTS);
        OmniPackInventory toolbeltInv = OmniPackInventory.fromToolbeltItem(stack, ToolbeltHelper.SLOTS);
        OmniPackInventory stonecutterInv = OmniPackInventory.fromStonecutterItem(stack);

        player.openMenu(new MenuProvider() {

            @Override
            public @NotNull Component getDisplayName() {
                return Component.translatable("container.gregpacks.omnipack");
            }

            @Override
            public AbstractContainerMenu createMenu(int windowId, @NotNull Inventory playerInv, @NotNull Player p) {
                OmniPackMenu menu = new OmniPackMenu(windowId, playerInv, inv, upgradeInv, chargingInv, toolbeltInv,
                        stonecutterInv, tier);
                menu.setPackSlotIndex(slotIndex);
                menu.setSourceStack(stack);
                menu.setServerPlayer((ServerPlayer) p);
                return menu;
            }
        }, buf -> {
            buf.writeShort(effects.totalSlots);
            buf.writeByte(tier.defaultMaxUpgrades);
            buf.writeByte(tier.ordinal());
            buf.writeBoolean(effects.hasCrafting);
            buf.writeByte(UpgradeEffects.chargingSlotsFor(tier));
            buf.writeInt(slotIndex);
        });
    }

    public static int findSlot(Player player, ItemStack stack) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i) == stack) return i;
        }
        return -1;
    }
}
