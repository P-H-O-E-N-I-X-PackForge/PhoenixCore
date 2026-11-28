package net.phoenix.core.integration.gregpacks.common.item;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.phoenix.core.integration.gregpacks.common.OmniPackTickHandler;
import net.phoenix.core.integration.gregpacks.common.inventory.OmniPackInventory;
import net.phoenix.core.integration.gregpacks.common.inventory.OpenPackHelper;
import net.phoenix.core.integration.gregpacks.common.upgrade.UpgradeEffects;

import org.jetbrains.annotations.NotNull;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.List;

public class OmniPackItem extends Item implements ICurioItem, net.minecraft.world.item.Equipable {

    private final OmniPackTier tier;
    private ItemStack sourceStack = null;

    public OmniPackItem(OmniPackTier tier) {
        super(new Properties().stacksTo(1));
        this.tier = tier;
    }

    public OmniPackTier getTier() {
        return tier;
    }

    public ItemStack getSourceStack() {
        return sourceStack;
    }

    @Override
    public net.minecraft.world.entity.EquipmentSlot getEquipmentSlot() {
        return net.minecraft.world.entity.EquipmentSlot.CHEST;
    }

    @Override
    public boolean canEquip(SlotContext slotContext, ItemStack stack) {
        return slotContext.identifier().equals("back");
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(
                                                           @NotNull Level level, @NotNull Player player,
                                                           @NotNull InteractionHand hand) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            ItemStack stack = player.getItemInHand(hand);
            int slotIndex = OpenPackHelper.findSlot(player, stack);
            OpenPackHelper.open(serverPlayer, stack, tier, slotIndex);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, Item.TooltipContext context,
                                @NotNull List<Component> tooltipComponents, @NotNull TooltipFlag isAdvanced) {
        OmniPackInventory upgradeInv = OmniPackInventory.fromUpgradeItem(stack, tier.defaultMaxUpgrades);
        UpgradeEffects effects = new UpgradeEffects(tier, upgradeInv);

        int installed = 0;
        for (int i = 0; i < upgradeInv.getContainerSize(); i++) {
            if (!upgradeInv.getItem(i).isEmpty()) installed++;
        }

        tooltipComponents.add(Component.translatable("item.gregpacks.omnipack.tooltip.slots", effects.totalSlots));
        tooltipComponents
                .add(Component.translatable("item.gregpacks.omnipack.tooltip.fluid", effects.totalFluidStorage));
        tooltipComponents
                .add(Component.translatable("item.gregpacks.omnipack.tooltip.energy", effects.totalEnergyStorage));
        tooltipComponents
                .add(Component.translatable("item.gregpacks.omnipack.tooltip.upgrades", tier.defaultMaxUpgrades));

        long storedEU = OmniPackTickHandler.getStoredEU(stack);
        if (storedEU > 0) {
            tooltipComponents.add(Component.literal("§aEU: " + storedEU + " / " + effects.totalEnergyStorage));
        }

        if (installed > 0) {
            tooltipComponents.add(Component.literal(
                    "§bInstalled upgrades (" + installed + "/" + tier.defaultMaxUpgrades + "):"));
            for (int i = 0; i < upgradeInv.getContainerSize(); i++) {
                ItemStack upgrade = upgradeInv.getItem(i);
                if (!upgrade.isEmpty()) {
                    tooltipComponents.add(Component.literal("§7  - ").append(upgrade.getHoverName()));
                }
            }
        }

        tooltipComponents.add(Component.literal("§7Shift-click to equip as chestplate"));
    }
}
