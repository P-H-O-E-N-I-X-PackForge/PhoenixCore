package net.phoenix.core.integration.gregpacks.common.util;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.phoenix.core.PhoenixCore;
import net.phoenix.core.integration.gregpacks.common.inventory.OmniPackInventory;
import net.phoenix.core.integration.gregpacks.common.item.OmniPackTier;
import net.phoenix.core.integration.gregpacks.common.upgrade.UpgradeEffects;

/** Void modules: an item the player is about to pick up that is on the filter is destroyed instead. */
@EventBusSubscriber(modid = PhoenixCore.MOD_ID)
public class VoidPickupHandler {

    @SubscribeEvent
    public static void onTagsUpdated(TagsUpdatedEvent event) {
        VoidConfigHelper.clearMatchCache();
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPickup(ItemEntityPickupEvent.Pre event) {
        Player player = event.getPlayer();
        if (player.level().isClientSide) return;

        ItemEntity entity = event.getItemEntity();
        if (entity.hasPickUpDelay()) return;

        ItemStack stack = entity.getItem();
        if (stack.isEmpty()) return;
        if (WornPackHelper.getTier(stack) != null) return; // packs are never voided

        ItemStack pack = WornPackHelper.find(player);
        if (pack.isEmpty()) return;
        OmniPackTier tier = WornPackHelper.getTier(pack);
        if (tier == null) return;

        UpgradeEffects effects = new UpgradeEffects(tier,
                OmniPackInventory.fromUpgradeItem(pack, tier.defaultMaxUpgrades));
        if (!effects.hasVoid) return;

        if (VoidConfigHelper.voidFilter(effects.voidModule, effects.voidSlots, effects.voidRules,
                effects.hasVoidInverse).test(stack)) {
            event.setCanPickup(TriState.FALSE);
            entity.discard();
        }
    }
}
