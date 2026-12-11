package net.phoenix.core.integration.gregpacks.integration.emi;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.phoenix.core.integration.gregpacks.client.PackTopUpClient;
import net.phoenix.core.integration.gregpacks.common.PackTopUp;
import net.phoenix.core.integration.gregpacks.common.util.WornPackHelper;
import net.phoenix.core.integration.gregpacks.network.CPacketPackTopUp;

import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.StandardRecipeHandler;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The crafting table, counting the worn pack as somewhere ingredients can come from. */
public class PackCraftingMenuHandler implements StandardRecipeHandler<CraftingMenu> {

    private static final int GRID_START = 1;
    private static final int GRID_END = 10;

    @Override
    public boolean supportsRecipe(EmiRecipe recipe) {
        return recipe.getCategory() == VanillaEmiRecipeCategories.CRAFTING && recipe.supportsRecipeTree();
    }

    @Override
    public List<Slot> getInputSources(CraftingMenu menu) {
        return new ArrayList<>(menu.slots.subList(GRID_START, menu.slots.size()));
    }

    @Override
    public List<Slot> getCraftingSlots(CraftingMenu menu) {
        return new ArrayList<>(menu.slots.subList(GRID_START, GRID_END));
    }

    @Override
    public @Nullable Slot getOutputSlot(CraftingMenu menu) {
        return menu.slots.get(0);
    }

    @Override
    public EmiPlayerInventory getInventory(AbstractContainerScreen<CraftingMenu> screen) {
        List<EmiStack> stacks = new ArrayList<>();
        for (Slot slot : getInputSources(screen.getMenu())) stacks.add(EmiStack.of(slot.getItem()));
        for (ItemStack stack : packStacks()) stacks.add(EmiStack.of(stack));
        return new EmiPlayerInventory(stacks);
    }

    @Override
    public boolean craft(EmiRecipe recipe, EmiCraftContext<CraftingMenu> context) {
        if (PackTopUpClient.isPending()) return true;
        CraftingMenu menu = context.getScreenHandler();
        List<PackTopUp.Request> requests = requests(recipe, context.getAmount(), menu, packStacks());
        if (requests.isEmpty()) return fill(recipe, context);

        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(context.getScreen());
        PackTopUpClient.begin(menu.containerId, () -> {
            if (mc.screen == context.getScreen() && mc.player != null && mc.player.containerMenu == menu) {
                fill(recipe, context);
            }
        });
        PacketDistributor.sendToServer(new CPacketPackTopUp(menu.containerId, requests));
        return true;
    }

    private boolean fill(EmiRecipe recipe, EmiCraftContext<CraftingMenu> context) {
        return StandardRecipeHandler.super.craft(recipe, context);
    }

    private static List<ItemStack> packStacks() {
        var player = Minecraft.getInstance().player;
        if (player == null || player.isCreative()) return List.of();
        ItemStack worn = WornPackHelper.find(player);
        return worn.isEmpty() ? List.of() : PackTopUp.readPackStacks(worn, WornPackHelper.getTier(worn));
    }

    private static final class Group {

        final Set<Item> items;
        long need;

        Group(Set<Item> items) {
            this.items = items;
        }
    }

    /** One request per distinct ingredient, only where the table is short and the pack has some. */
    private List<PackTopUp.Request> requests(EmiRecipe recipe, int amount, CraftingMenu menu,
                                             List<ItemStack> inPack) {
        if (inPack.isEmpty()) return List.of();
        Map<Set<Item>, Group> groups = new LinkedHashMap<>();
        for (EmiIngredient ingredient : recipe.getInputs()) {
            if (ingredient.isEmpty()) continue;
            Set<Item> items = new LinkedHashSet<>();
            for (EmiStack option : ingredient.getEmiStacks()) {
                ItemStack stack = option.getItemStack();
                if (!stack.isEmpty()) items.add(stack.getItem());
            }
            if (items.isEmpty()) continue;
            groups.computeIfAbsent(items, Group::new).need += Math.max(1L, ingredient.getAmount()) * amount;
        }

        List<PackTopUp.Request> out = new ArrayList<>();
        for (Group group : groups.values()) {
            long have = 0;
            for (Slot slot : getInputSources(menu)) {
                if (group.items.contains(slot.getItem().getItem())) have += slot.getItem().getCount();
            }
            if (have >= group.need) continue;

            List<Item> candidates = inPack.stream().map(ItemStack::getItem).filter(group.items::contains)
                    .distinct()
                    .sorted((a, b) -> Integer.compare(BuiltInRegistries.ITEM.getId(a),
                            BuiltInRegistries.ITEM.getId(b)))
                    .limit(PackTopUp.MAX_ITEMS)
                    .toList();
            if (candidates.isEmpty()) continue;
            out.add(new PackTopUp.Request(candidates, (int) Math.min(group.need, PackTopUp.MAX_NEED)));
            if (out.size() >= PackTopUp.MAX_REQUESTS) break;
        }
        return out;
    }
}
