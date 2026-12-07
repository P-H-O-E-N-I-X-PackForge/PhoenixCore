package net.phoenix.core.integration.gregpacks.common.toolbelt;

import com.gregtechceu.gtceu.api.capability.GTCapability;
import com.gregtechceu.gtceu.api.capability.IElectricItem;
import com.gregtechceu.gtceu.api.item.IGTTool;
import com.gregtechceu.gtceu.api.item.tool.GTToolType;
import com.gregtechceu.gtceu.api.item.tool.ToolHelper;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.phoenix.core.PhoenixCore;
import net.phoenix.core.integration.gregpacks.common.inventory.OmniPackInventory;
import net.phoenix.core.integration.gregpacks.common.inventory.OmniPackMenu;
import net.phoenix.core.integration.gregpacks.common.inventory.PackTags;
import net.phoenix.core.integration.gregpacks.common.item.OmniPackTier;
import net.phoenix.core.integration.gregpacks.common.upgrade.UpgradeEffects;
import net.phoenix.core.integration.gregpacks.common.util.ToolbeltConfigHelper;

import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The toolbelt's auto-swap: when the tool in a player's hand breaks, a tool of the same kind is taken from the
 * toolbelt, then the inventory, then the pack, and put in that hand slot.
 */
@EventBusSubscriber(modid = PhoenixCore.MOD_ID)
public final class ToolbeltAutoSwap {

    private static final ItemAbility[] VANILLA_ACTIONS = {
            ItemAbilities.PICKAXE_DIG, ItemAbilities.AXE_DIG, ItemAbilities.SHOVEL_DIG,
            ItemAbilities.SWORD_DIG, ItemAbilities.SHEARS_DIG, ItemAbilities.HOE_DIG
    };

    private static final Map<UUID, Tracked> TRACKED = new HashMap<>();

    private ToolbeltAutoSwap() {}

    private static final class Tracked {

        final int slot;
        final Item item;
        final ToolKey key;
        int broken;

        Tracked(int slot, Item item, ToolKey key, int broken) {
            this.slot = slot;
            this.item = item;
            this.key = key;
            this.broken = broken;
        }
    }

    /** What kind of tool something is, so a pickaxe is replaced by a pickaxe. */
    private record ToolKey(@Nullable GTToolType gt, @Nullable ItemAbility action, @Nullable Class<?> cls) {

        boolean matches(ToolKey o) {
            if (gt != null && gt == o.gt) return true;
            if (action != null && action == o.action) return true;
            return gt == null && action == null && o.gt == null && o.action == null &&
                    cls != null && cls == o.cls;
        }

        @Nullable
        static ToolKey of(ItemStack s) {
            if (s.isEmpty()) return null;
            if (s.getItem() instanceof IGTTool g) {
                GTToolType t = g.getToolType();
                return new ToolKey(t, baseAction(t), null);
            }
            if (!s.isDamageableItem()) return null;
            for (ItemAbility a : VANILLA_ACTIONS) {
                if (s.canPerformAction(a)) return new ToolKey(null, a, null);
            }
            if (s.is(PackTags.TOOLBELT_ALLOWED)) return new ToolKey(null, null, s.getItem().getClass());
            return null;
        }

        @Nullable
        private static ItemAbility baseAction(GTToolType t) {
            if (t == GTToolType.PICKAXE) return ItemAbilities.PICKAXE_DIG;
            if (t == GTToolType.AXE) return ItemAbilities.AXE_DIG;
            if (t == GTToolType.SHOVEL) return ItemAbilities.SHOVEL_DIG;
            if (t == GTToolType.SWORD) return ItemAbilities.SWORD_DIG;
            if (t == GTToolType.HOE) return ItemAbilities.HOE_DIG;
            if (t == GTToolType.SHEARS) return ItemAbilities.SHEARS_DIG;
            return null;
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        UUID id = player.getUUID();
        ItemStack hand = player.getMainHandItem();
        int slot = player.getInventory().selected;
        Tracked t = TRACKED.get(id);

        if (t != null && t.slot == slot && (hand.isEmpty() || hand.getItem() != t.item) &&
                brokenCount(player, t.item) > t.broken) {
            replace(player, t);
            hand = player.getMainHandItem();
        }

        if (hand.isEmpty()) {
            TRACKED.remove(id);
            return;
        }
        if (t != null && t.slot == slot && t.item == hand.getItem()) {
            t.broken = brokenCount(player, t.item);
            return;
        }
        ToolKey key = ToolKey.of(hand);
        if (key == null) {
            TRACKED.remove(id);
            return;
        }
        TRACKED.put(id, new Tracked(slot, hand.getItem(), key, brokenCount(player, hand.getItem())));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TRACKED.remove(event.getEntity().getUUID());
    }

    private static int brokenCount(ServerPlayer player, Item item) {
        return player.getStats().getValue(Stats.ITEM_BROKEN.get(item));
    }

    private static void replace(ServerPlayer player, Tracked t) {
        if (!player.isAlive() || player.containerMenu instanceof OmniPackMenu) return;

        ToolbeltHelper.WornPack worn = ToolbeltHelper.findWornPack(player);
        if (worn == null) return;
        OmniPackTier tier = worn.tier();
        OmniPackInventory upgrades = OmniPackInventory.fromUpgradeItem(worn.stack(), tier.defaultMaxUpgrades);
        UpgradeEffects fx = new UpgradeEffects(tier, upgrades);
        if (!fx.hasToolbelt || !ToolbeltConfigHelper.isAutoSwap(ToolbeltConfigHelper.findModule(upgrades))) return;

        Inventory inv = player.getInventory();
        ItemStack replacement = ItemStack.EMPTY;

        OmniPackInventory belt = OmniPackInventory.fromToolbeltItem(worn.stack(), ToolbeltHelper.SLOTS);
        int idx = find(belt, t.key);
        if (idx >= 0) {
            replacement = belt.removeItemNoUpdate(idx);
            belt.saveToolbeltToItem(worn.stack());
            worn.commit().run();
        }

        if (replacement.isEmpty()) {
            for (int i = 0; i < inv.items.size(); i++) {
                if (i == t.slot) continue;
                ItemStack s = inv.items.get(i);
                if (matches(s, t.key)) {
                    replacement = s;
                    inv.items.set(i, ItemStack.EMPTY);
                    break;
                }
            }
        }

        if (replacement.isEmpty()) {
            OmniPackInventory packInv = OmniPackInventory.fromItem(worn.stack(), fx.totalSlots);
            idx = find(packInv, t.key);
            if (idx >= 0) {
                replacement = packInv.removeItemNoUpdate(idx);
                packInv.saveToItem(worn.stack());
                worn.commit().run();
            }
        }

        if (replacement.isEmpty()) return;

        ItemStack leftover = inv.getItem(t.slot);
        inv.setItem(t.slot, replacement);
        if (!leftover.isEmpty()) inv.placeItemBackInInventory(leftover);
        inv.setChanged();
    }

    private static int find(Container c, ToolKey key) {
        for (int i = 0; i < c.getContainerSize(); i++) {
            if (matches(c.getItem(i), key)) return i;
        }
        return -1;
    }

    private static boolean matches(ItemStack s, ToolKey key) {
        if (s.isEmpty()) return false;
        ToolKey k = ToolKey.of(s);
        return k != null && key.matches(k) && usable(s);
    }

    private static boolean usable(ItemStack s) {
        if (s.getItem() instanceof IGTTool g) {
            if (!ToolHelper.canUse(s)) return false;
            if (g.isElectric()) {
                IElectricItem e = s.getCapability(GTCapability.CAPABILITY_ELECTRIC_ITEM);
                return e != null && e.getCharge() > 0;
            }
            return true;
        }
        return s.getDamageValue() < s.getMaxDamage();
    }
}
