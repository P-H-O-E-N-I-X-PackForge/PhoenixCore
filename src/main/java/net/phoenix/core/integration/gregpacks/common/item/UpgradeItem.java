package net.phoenix.core.integration.gregpacks.common.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.phoenix.core.configs.PhoenixConfigs;
import net.phoenix.core.integration.gregpacks.common.util.DisabledModules;
import net.phoenix.core.integration.gregpacks.common.util.FeedingConfigHelper;
import net.phoenix.core.integration.gregpacks.common.util.JetpackConfigHelper;
import net.phoenix.core.integration.gregpacks.common.util.MagnetConfigHelper;
import net.phoenix.core.integration.gregpacks.common.util.ToolbeltConfigHelper;
import net.phoenix.core.integration.gregpacks.common.util.VoidConfigHelper;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.util.List;

public class UpgradeItem extends Item {

    private final UpgradeType upgradeType;
    private final String descriptionKey;

    public UpgradeItem(UpgradeType upgradeType, String descriptionKey) {
        super(new Properties().stacksTo(1));
        this.upgradeType = upgradeType;
        this.descriptionKey = descriptionKey;
    }

    public UpgradeType getUpgradeType() {
        return upgradeType;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, Item.TooltipContext context,
                                @NotNull List<Component> tooltipComponents, @NotNull TooltipFlag isAdvanced) {
        tooltipComponents.add(Component.translatable(descriptionKey));
        Component effect = effectLine(stack);
        if (effect != null) tooltipComponents.add(effect);

        if (upgradeType == UpgradeType.MAGNET_II) {
            tooltipComponents.add(Component.translatable(MagnetConfigHelper.isFilterOn(stack) ?
                    "item.gregpacks.module.tooltip.filter_active" : "item.gregpacks.module.tooltip.filter_inactive"));
        }

        if (upgradeType == UpgradeType.TOOLBELT) {
            tooltipComponents.add(Component.translatable(ToolbeltConfigHelper.isAutoSwap(stack) ?
                    "item.gregpacks.module.tooltip.auto_swap_on" : "item.gregpacks.module.tooltip.auto_swap_off"));
        }

        if (upgradeType == UpgradeType.JETPACK_II && PhoenixConfigs.INSTANCE != null) {
            int cost = PhoenixConfigs.INSTANCE.ModuleValues.jetpackModule2EUCost;
            int speed = JetpackConfigHelper.getSpeed(stack);
            int thrust = JetpackConfigHelper.getThrust(stack);
            tooltipComponents.add(Component.translatable("item.gregpacks.module.tooltip.jetpack_ascend",
                    String.valueOf(JetpackConfigHelper.ascendCost(cost, speed, thrust))));
            tooltipComponents.add(Component.translatable("item.gregpacks.module.tooltip.jetpack_hover",
                    String.valueOf(JetpackConfigHelper.hoverCost(cost, speed, thrust))));
        }

        if (DisabledModules.isDisabled(stack)) {
            tooltipComponents.add(Component.translatable("message.gregpacks.module_disabled"));
        }
    }

    @Nullable
    private Component effectLine(ItemStack stack) {
        if (PhoenixConfigs.INSTANCE == null) return null;
        PhoenixConfigs.UpgradeConfigs cfg = PhoenixConfigs.INSTANCE.ModuleValues;

        return switch (upgradeType) {
            case ITEM_CAPACITY_I -> slots(cfg.itemModule1Bonus);
            case ITEM_CAPACITY_II -> slots(cfg.itemModule2Bonus);
            case ITEM_CAPACITY_III -> slots(cfg.itemModule3Bonus);

            case FLUID_CAPACITY_I -> fluid(cfg.fluidModule1Bonus);
            case FLUID_CAPACITY_II -> fluid(cfg.fluidModule2Bonus);
            case FLUID_CAPACITY_III -> fluid(cfg.fluidModule3Bonus);

            case ENERGY_CAPACITY_I -> energy(cfg.energyModule1Bonus);
            case ENERGY_CAPACITY_II -> energy(cfg.energyModule2Bonus);
            case ENERGY_CAPACITY_III -> energy(cfg.energyModule3Bonus);

            case MAGNET_I -> radius(cfg.magnetModule1Radius);
            case MAGNET_II -> radius(MagnetConfigHelper.getRange(stack, cfg.magnetModule2Radius));

            case JETPACK_I -> cost(cfg.jetpackModule1EUCost);

            case FEEDING -> Component.translatable("item.gregpacks.module.tooltip.feeding_threshold",
                    String.valueOf(FeedingConfigHelper.getThreshold(stack)));

            case CHARGING_I -> chargeMult(cfg.chargingModule1Multiplier);
            case CHARGING_II -> chargeMult(cfg.chargingModule2Multiplier);
            case CHARGING_III -> chargeMult(cfg.chargingModule3Multiplier);

            case VOID_I -> voidSlots(cfg.voidModule1Slots);
            case VOID_II -> voidSlots(cfg.voidModule2Slots);

            default -> null;
        };
    }

    private static Component slots(int v) {
        return Component.translatable("item.gregpacks.module.tooltip.item_slots", String.valueOf(v));
    }

    private static Component fluid(double v) {
        return Component.translatable("item.gregpacks.module.tooltip.fluid_multiplier", fmt(v));
    }

    private static Component energy(double v) {
        return Component.translatable("item.gregpacks.module.tooltip.energy_multiplier", fmt(v));
    }

    private static Component radius(int v) {
        return Component.translatable("item.gregpacks.module.tooltip.magnet_radius", String.valueOf(v));
    }

    private static Component chargeMult(double v) {
        return Component.translatable("item.gregpacks.module.tooltip.charge_multiplier", fmt(v));
    }

    private static Component voidSlots(int v) {
        return Component.translatable("item.gregpacks.module.tooltip.void_slots",
                String.valueOf(VoidConfigHelper.clampSlots(v)));
    }

    private static Component cost(int v) {
        return Component.translatable("item.gregpacks.module.tooltip.energy_cost", String.valueOf(v));
    }

    private static String fmt(double v) {
        String s = BigDecimal.valueOf(v).stripTrailingZeros().toPlainString();
        return s.contains(".") ? s : s + ".0";
    }
}
