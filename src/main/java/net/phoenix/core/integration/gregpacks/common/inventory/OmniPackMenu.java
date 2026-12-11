package net.phoenix.core.integration.gregpacks.common.inventory;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.phoenix.core.configs.PhoenixConfigs;
import net.phoenix.core.integration.gregpacks.common.OmniPackTickHandler;
import net.phoenix.core.integration.gregpacks.common.block.OmniPackBlockEntity;
import net.phoenix.core.integration.gregpacks.common.energy.OmniPackCharger;
import net.phoenix.core.integration.gregpacks.common.fluid.FluidNBTHelper;
import net.phoenix.core.integration.gregpacks.common.item.OmniPackTier;
import net.phoenix.core.integration.gregpacks.common.item.UpgradeCategory;
import net.phoenix.core.integration.gregpacks.common.item.UpgradeItem;
import net.phoenix.core.integration.gregpacks.common.item.UpgradeType;
import net.phoenix.core.integration.gregpacks.common.toolbelt.ToolbeltHelper;
import net.phoenix.core.integration.gregpacks.common.upgrade.UpgradeEffects;
import net.phoenix.core.integration.gregpacks.common.util.CraftingToolHelper;
import net.phoenix.core.integration.gregpacks.common.util.DisabledModules;
import net.phoenix.core.integration.gregpacks.common.util.FeedingConfigHelper;
import net.phoenix.core.integration.gregpacks.common.util.JetpackConfigHelper;
import net.phoenix.core.integration.gregpacks.common.util.MagnetConfigHelper;
import net.phoenix.core.integration.gregpacks.common.util.PackSettings;
import net.phoenix.core.integration.gregpacks.common.util.ToolbeltConfigHelper;
import net.phoenix.core.integration.gregpacks.common.util.VoidConfigHelper;
import net.phoenix.core.util.StackNbt;

import lombok.Setter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

public class OmniPackMenu extends AbstractContainerMenu {

    public static final int SLOT_SIZE = 18;
    public static final int PACK_START_X = 8;
    public static final int PACK_START_Y = 22;
    public static final int COLS = 9;
    private final int packSlots;
    private final int maxUpgrades;
    private int packSlotIndex = -1;
    private final OmniPackInventory packInventory;
    private final OmniPackInventory upgradeInventory;
    private final OmniPackTier tier;
    private final ContainerData fluidData = new SimpleContainerData(4);
    private final ContainerData energyData = new SimpleContainerData(4);

    private ServerPlayer serverPlayer = null;
    private OmniPackBlockEntity sourceBlockEntity = null;

    @Setter
    private String syncedFluidKey = "";

    private final ContainerData chargeData = new SimpleContainerData(2);
    // 0 = void filter slots, 1 = void pattern rule lines (both come from the server's config)
    private final ContainerData voidData = new SimpleContainerData(2);
    // 0 = magnet II pattern rule lines
    private final ContainerData magnetData = new SimpleContainerData(1);
    // 0 = the crafting module's "Replace Items" option (1 = on)
    private final ContainerData craftData = new SimpleContainerData(1);
    public static final int BUTTON_TOGGLE_REPLACE = 100;
    private static final String TAG_REPLACE_ITEMS = "CraftingReplaceItems";
    private boolean replaceItems = false;
    private final OmniPackInventory chargingInventory;
    private final int chargingSlots;
    private int chargingSlotStart = -1;
    private final OmniPackInventory toolbeltInventory;
    private int toolbeltSlotStart = -1;

    public static final int BUTTON_TOGGLE_STONE_REFILL = 101;
    /** Add the index of the recipe to pick. */
    public static final int BUTTON_STONE_RECIPE = 200;
    private static final String TAG_STONE_REFILL = "StonecutterRefill";
    // 0 = the picked stonecutter recipe plus one (0 = none), 1 = refill from the pack (1 = on)
    private final ContainerData stoneData = new SimpleContainerData(2);
    private final OmniPackInventory stonecutterInventory;
    private final ResultContainer stonecutterResult = new ResultContainer();
    private int stonecutterSlotStart = -1;
    private Item stonecutterInput = Items.AIR;
    private boolean takingStonecut = false;

    private final OmniPackCraftingContainer craftingContainer;
    private final ResultContainer craftingResult = new ResultContainer();
    private int craftingGridStart = -1;
    private int craftingResultIndex = -1;

    public OmniPackMenu(int containerId, Inventory playerInventory,
                        OmniPackInventory packInventory, OmniPackInventory upgradeInventory,
                        OmniPackInventory chargingInventory, OmniPackInventory toolbeltInventory,
                        OmniPackInventory stonecutterInventory, OmniPackTier tier) {
        this(containerId, playerInventory, packInventory, upgradeInventory, chargingInventory, toolbeltInventory,
                stonecutterInventory, tier,
                new UpgradeEffects(tier, upgradeInventory).hasCrafting, UpgradeEffects.chargingSlotsFor(tier));
    }

    private OmniPackMenu(int containerId, Inventory playerInventory,
                         OmniPackInventory packInventory, OmniPackInventory upgradeInventory,
                         OmniPackInventory chargingInventory, OmniPackInventory toolbeltInventory,
                         OmniPackInventory stonecutterInventory, OmniPackTier tier, boolean craftingInstalled,
                         int chargingSlotCount) {
        super(GregPacksMenus.OMNIPACK_MENU.get(), containerId);
        this.tier = tier;
        this.upgradeInventory = upgradeInventory;
        this.maxUpgrades = upgradeInventory.getContainerSize();
        this.packSlots = packInventory.getContainerSize();
        this.packInventory = packInventory;
        this.chargingInventory = chargingInventory;
        this.toolbeltInventory = toolbeltInventory;
        this.stonecutterInventory = stonecutterInventory;
        this.chargingSlots = Math.max(0, Math.min(chargingSlotCount, OmniPackCharger.MAX_SLOTS));
        this.craftingContainer = new OmniPackCraftingContainer(ItemStack.EMPTY);

        addPackSlots();
        addUpgradeSlots();
        addPlayerSlots(playerInventory);
        addCraftingSlots(playerInventory.player);
        addChargingSlots();
        addDataSlots(fluidData);
        addDataSlots(energyData);
        addDataSlots(jetpackData);
        addDataSlots(settingsData);
        addDataSlots(chargeData);
        addDataSlots(voidData);
        addDataSlots(magnetData);
        addDataSlots(craftData);
        addDataSlots(stoneData);
        upgradeInventory.addListener(c -> {
            if (serverPlayer != null) slotsChanged(upgradeInventory);
        });
        // Every change is written to the pack right away, not only when the screen closes. A screen that is
        // closed some other way (leaving the world, a crash) would otherwise lose what was put in it.
        packInventory.addListener(c -> saveAllToStack());
        chargingInventory.addListener(c -> saveAllToStack());
        toolbeltInventory.addListener(c -> saveAllToStack());
        stonecutterInventory.addListener(c -> {
            saveAllToStack();
            updateStonecutterResult();
        });
        syncFluidData();
    }

    /** The client side: reads what OpenPackHelper and the pack block wrote, in the same order. */
    public OmniPackMenu(int containerId, Inventory playerInventory, FriendlyByteBuf buf) {
        this(containerId, playerInventory,
                new OmniPackInventory(buf.readShort()),
                new OmniPackInventory(buf.readByte()),
                new OmniPackInventory(OmniPackCharger.MAX_SLOTS),
                new OmniPackInventory(ToolbeltHelper.SLOTS),
                new OmniPackInventory(1),
                OmniPackTier.values()[buf.readByte()],
                buf.readBoolean(),
                buf.readByte());

        this.packSlotIndex = buf.readInt();
    }

    private final ContainerData jetpackData = new SimpleContainerData(2);

    private final ContainerData settingsData = new SimpleContainerData(1);

    public boolean hasPackItem() {
        return (settingsData.get(0) & 0x100) != 0;
    }

    public boolean isModuleEnabled(PackSettings.Module module) {
        return (settingsData.get(0) & (1 << module.ordinal())) == 0;
    }

    private void syncSettingsData() {
        if (serverPlayer == null) return;
        ItemStack pack = getActiveStack();
        boolean has = pack != null && !pack.isEmpty();
        settingsData.set(0, has ? (PackSettings.offMask(pack) & 0xFF) | 0x100 : 0);
    }

    private void addCraftingSlots(Player player) {
        craftingGridStart = slots.size();
        for (int i = 0; i < 9; i++) {
            addSlot(new HideableSlot(craftingContainer, i, 0, 0));
        }
        craftingResultIndex = slots.size();
        addSlot(new HideableResultSlot(player, craftingContainer, craftingResult, 0, 0, 0) {

            @Override
            public void onTake(Player p, ItemStack stack) {
                CraftingToolHelper.Tool[] tools = replaceItems && p instanceof ServerPlayer ?
                        CraftingToolHelper.snapshot(craftingContainer) : null;
                super.onTake(p, stack);
                if (tools != null) CraftingToolHelper.replaceDestroyed(craftingContainer, tools, packInventory);
                craftingContainer.save();
                updateCraftingResult();
            }
        });
        craftingContainer.setChangeListener(() -> {
            craftingContainer.save();
            updateCraftingResult();
        });
    }

    private void updateCraftingResult() {
        if (!hasCrafting() || serverPlayer == null || craftingResultIndex < 0) return;
        net.minecraft.world.level.Level level = serverPlayer.level();
        net.minecraft.world.item.crafting.CraftingInput input = craftingContainer.asCraftInput();
        ItemStack result = ItemStack.EMPTY;
        Optional<net.minecraft.world.item.crafting.RecipeHolder<net.minecraft.world.item.crafting.CraftingRecipe>> found = level
                .getRecipeManager()
                .getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level);
        if (found.isPresent()) {
            net.minecraft.world.item.crafting.RecipeHolder<net.minecraft.world.item.crafting.CraftingRecipe> holder = found
                    .get();
            if (craftingResult.setRecipeUsed(level, serverPlayer, holder)) {
                ItemStack assembled = holder.value().assemble(input, level.registryAccess());
                if (assembled.isItemEnabled(level.enabledFeatures())) result = assembled;
            }
        }
        craftingResult.setItem(0, result);
        setRemoteSlot(craftingResultIndex, result);
        serverPlayer.connection.send(new net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket(
                containerId, incrementStateId(), craftingResultIndex, result));
    }

    public boolean hasCrafting() {
        return hasEnabledOf(UpgradeCategory.CRAFTING);
    }

    public int getCraftingGridStart() {
        return craftingGridStart;
    }

    public int getCraftingResultIndex() {
        return craftingResultIndex;
    }

    public HideableResultSlot getCraftingResultSlotObj() {
        return craftingResultIndex < 0 ? null : (HideableResultSlot) slots.get(craftingResultIndex);
    }

    public OmniPackCraftingContainer getCraftingContainer() {
        return hasCrafting() ? craftingContainer : null;
    }

    public int getJetpackSpeed() {
        return jetpackData.get(0);
    }

    public int getJetpackThrust() {
        return jetpackData.get(1);
    }

    public ItemStack getMagnetModule() {
        return MagnetConfigHelper.findModule(upgradeInventory);
    }

    public boolean hasMagnet2() {
        return !getMagnetModule().isEmpty();
    }

    public void syncModuleChange() {
        if (serverPlayer == null) return;
        ItemStack live = sourceStack != null ? sourceStack :
                (packSlotIndex >= 0 ? serverPlayer.getInventory().getItem(packSlotIndex) : ItemStack.EMPTY);
        if (!live.isEmpty()) {
            upgradeInventory.saveUpgradesToItem(live);
            serverPlayer.getInventory().setChanged();
        }
        if (sourceBlockEntity != null) sourceBlockEntity.setChanged();
        broadcastChanges();
    }

    public boolean hasJetpack2() {
        return new UpgradeEffects(tier, upgradeInventory).hasJetpack2;
    }

    private void syncJetpackData() {
        if (serverPlayer == null) return;
        ItemStack module = JetpackConfigHelper.findModule(upgradeInventory);
        jetpackData.set(0, JetpackConfigHelper.getSpeed(module));
        jetpackData.set(1, JetpackConfigHelper.getThrust(module));
    }

    private void addChargingSlots() {
        chargingSlotStart = slots.size();
        for (int i = 0; i < chargingSlots; i++) {
            addSlot(new HideableSlot(chargingInventory, i, 0, 0) {

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return hasCharging() && !stack.is(PackTags.CURIOS_BACK) &&
                            OmniPackCharger.isChargeable(stack) && super.mayPlace(stack);
                }
            });
        }
        addToolbeltSlots();
    }

    private void addToolbeltSlots() {
        toolbeltSlotStart = slots.size();
        for (int i = 0; i < ToolbeltHelper.SLOTS; i++) {
            addSlot(new HideableSlot(toolbeltInventory, i, 0, 0) {

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return hasToolbelt() && ToolbeltHelper.isAllowed(stack) && super.mayPlace(stack);
                }
            });
        }
        addStonecutterSlots();
    }

    // the input and then the result, after every other slot so that none of their numbers move
    private void addStonecutterSlots() {
        stonecutterSlotStart = slots.size();
        addSlot(new HideableSlot(stonecutterInventory, 0, 0, 0) {

            @Override
            public boolean mayPlace(ItemStack stack) {
                return hasStonecutter() && !stack.is(PackTags.CURIOS_BACK) && super.mayPlace(stack);
            }
        });
        addSlot(new HideableSlot(stonecutterResult, 0, 0, 0) {

            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player player) {
                return hasStonecutter() && super.mayPickup(player);
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                if (serverPlayer != null) consumeStonecutterInput(player, stack);
                super.onTake(player, stack);
            }
        });
    }

    private void consumeStonecutterInput(Player player, ItemStack made) {
        made.onCraftedBy(player.level(), player, made.getCount());
        ItemStack used = stonecutterInventory.getItem(0).copy();
        takingStonecut = true;
        try {
            stonecutterInventory.removeItem(0, 1);
            if (stonecutterInventory.getItem(0).isEmpty() && isStonecutterRefill()) refillStonecutter(used);
        } finally {
            takingStonecut = false;
        }
        updateStonecutterResult();
    }

    private void refillStonecutter(ItemStack used) {
        for (int i = 0; i < packInventory.getContainerSize(); i++) {
            ItemStack stored = packInventory.getItem(i);
            if (stored.isEmpty() || !ItemStack.isSameItemSameComponents(stored, used)) continue;
            stonecutterInventory.setItem(0, packInventory.removeItem(i, stored.getMaxStackSize()));
            return;
        }
    }

    /** What the stonecutter can make from what is on it, in the same order on the server and the client. */
    public List<RecipeHolder<StonecutterRecipe>> getStonecutterRecipes(Level level) {
        ItemStack input = stonecutterInventory.getItem(0);
        if (input.isEmpty()) return List.of();
        List<RecipeHolder<StonecutterRecipe>> recipes = new ArrayList<>(level.getRecipeManager()
                .getRecipesFor(RecipeType.STONECUTTING, new SingleRecipeInput(input), level));
        recipes.sort(Comparator
                .comparing((RecipeHolder<StonecutterRecipe> holder) -> holder.value()
                        .getResultItem(level.registryAccess()).getDescriptionId())
                .thenComparing(holder -> holder.id().toString()));
        return recipes;
    }

    private void updateStonecutterResult() {
        if (serverPlayer == null || takingStonecut) return;
        Level level = serverPlayer.level();
        ItemStack input = stonecutterInventory.getItem(0);
        if (input.getItem() != stonecutterInput || input.isEmpty()) stoneData.set(0, 0);
        stonecutterInput = input.getItem();

        ItemStack result = ItemStack.EMPTY;
        int picked = stoneData.get(0) - 1;
        if (picked >= 0 && hasStonecutter()) {
            List<RecipeHolder<StonecutterRecipe>> recipes = getStonecutterRecipes(level);
            if (picked < recipes.size()) {
                result = recipes.get(picked).value().assemble(new SingleRecipeInput(input), level.registryAccess());
            }
        }
        stonecutterResult.setItem(0, result);
    }

    // Removing or disabling the module sends what was on the stonecutter to the player
    private void ejectUnusableStonecutterItem() {
        if (serverPlayer == null || hasStonecutter()) return;
        ItemStack input = stonecutterInventory.removeItemNoUpdate(0);
        if (input.isEmpty()) return;
        serverPlayer.getInventory().placeItemBackInInventory(input);
        stonecutterInventory.setChanged();
    }

    /** True while an enabled stonecutter module is installed. */
    public boolean hasStonecutter() {
        return hasEnabledOf(UpgradeCategory.STONECUTTER);
    }

    public int getStonecutterSlotStart() {
        return stonecutterSlotStart;
    }

    public OmniPackInventory getStonecutterInventory() {
        return stonecutterInventory;
    }

    /** The picked recipe's index, or -1. */
    public int getStonecutterPick() {
        return stoneData.get(0) - 1;
    }

    public boolean isStonecutterRefill() {
        return stoneData.get(1) != 0;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != stonecutterResult && super.canTakeItemForPickAll(stack, slot);
    }

    private boolean hasEnabledOf(UpgradeCategory category) {
        for (int i = 0; i < maxUpgrades; i++) {
            ItemStack s = upgradeInventory.getItem(i);
            if (!s.isEmpty() && s.getItem() instanceof UpgradeItem u && u.getUpgradeType().category() == category &&
                    !DisabledModules.isDisabled(s)) {
                return true;
            }
        }
        return false;
    }

    /** True while an enabled charging module is installed. Reads the slots directly, so it works on the client. */
    public boolean hasCharging() {
        return hasEnabledOf(UpgradeCategory.CHARGING);
    }

    /** True while an enabled toolbelt module is installed. */
    public boolean hasToolbelt() {
        return hasEnabledOf(UpgradeCategory.TOOLBELT);
    }

    public boolean hasFeeding() {
        return hasEnabledOf(UpgradeCategory.FEEDING);
    }

    public ItemStack getFeedingModule() {
        return FeedingConfigHelper.findModule(upgradeInventory);
    }

    public ItemStack getToolbeltModule() {
        return ToolbeltConfigHelper.findModule(upgradeInventory);
    }

    /** True while an enabled Void module is installed. */
    public boolean hasVoid() {
        return hasEnabledOf(UpgradeCategory.VOIDING);
    }

    /** True while an enabled Void Module II (inverse mode and pattern rules) is installed. */
    public boolean hasVoid2() {
        for (int i = 0; i < maxUpgrades; i++) {
            ItemStack s = upgradeInventory.getItem(i);
            if (!s.isEmpty() && s.getItem() instanceof UpgradeItem u && u.getUpgradeType() == UpgradeType.VOID_II &&
                    !DisabledModules.isDisabled(s)) {
                return true;
            }
        }
        return false;
    }

    public ItemStack getVoidModule() {
        return VoidConfigHelper.findModule(upgradeInventory);
    }

    /** Filter slot count, synced from the server (0 while no Void module is installed). */
    public int getVoidSlots() {
        return voidData.get(0);
    }

    /** Pattern rule line count, synced from the server (0 unless a Void Module II is installed). */
    public int getVoidRules() {
        return voidData.get(1);
    }

    /** Magnet II pattern rule line count, synced from the server (0 unless a Magnet Module II is installed). */
    public int getMagnetRules() {
        return magnetData.get(0);
    }

    // Items in charging slots the pack can no longer use go to the player's inventory (dropped if it is full).
    private void ejectUnusableChargingItems() {
        if (serverPlayer == null) return;
        int usable = hasCharging() ? chargingSlots : 0;
        boolean moved = false;
        for (int i = usable; i < chargingInventory.getContainerSize(); i++) {
            ItemStack s = chargingInventory.getItem(i);
            if (s.isEmpty()) continue;
            chargingInventory.setItem(i, ItemStack.EMPTY);
            serverPlayer.getInventory().placeItemBackInInventory(s);
            moved = true;
        }
        if (moved) saveChargingInventory();
    }

    // Removing or disabling the toolbelt module sends its items to the player (dropped if full, never voided)
    private void ejectUnusableToolbeltItems() {
        if (serverPlayer == null || hasToolbelt()) return;
        boolean moved = false;
        for (int i = 0; i < toolbeltInventory.getContainerSize(); i++) {
            ItemStack s = toolbeltInventory.getItem(i);
            if (s.isEmpty()) continue;
            toolbeltInventory.setItem(i, ItemStack.EMPTY);
            serverPlayer.getInventory().placeItemBackInInventory(s);
            moved = true;
        }
        if (moved) saveToolbeltInventory();
    }

    private void saveToolbeltInventory() {
        if (sourceBlockEntity != null) {
            sourceBlockEntity.setChanged();
            return;
        }
        ItemStack packStack = getActiveStack();
        if (!packStack.isEmpty()) toolbeltInventory.saveToolbeltToItem(packStack);
    }

    private void saveChargingInventory() {
        if (sourceBlockEntity != null) {
            sourceBlockEntity.setChanged();
            return;
        }
        ItemStack packStack = getActiveStack();
        if (!packStack.isEmpty()) chargingInventory.saveChargingToItem(packStack);
    }

    private void syncChargeData() {
        if (serverPlayer == null) return;
        long rate = new UpgradeEffects(tier, upgradeInventory).chargeRatePerItem;
        int rt = (int) Math.min(rate, Integer.MAX_VALUE);
        chargeData.set(0, (rt >> 16) & 0xFFFF);
        chargeData.set(1, rt & 0xFFFF);
    }

    private void syncVoidData() {
        if (serverPlayer == null) return;
        UpgradeEffects effects = new UpgradeEffects(tier, upgradeInventory);
        voidData.set(0, effects.voidSlots);
        voidData.set(1, effects.voidRules);
        magnetData.set(0, hasMagnet2() ? MagnetConfigHelper.configuredRules() : 0);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BUTTON_TOGGLE_STONE_REFILL && hasStonecutter()) {
            boolean on = !isStonecutterRefill();
            if (sourceStack != null && !sourceStack.isEmpty()) {
                if (on) StackNbt.getOrCreateTag(sourceStack).putBoolean(TAG_STONE_REFILL, true);
                else if (StackNbt.hasTag(sourceStack)) StackNbt.removeTagKey(sourceStack, TAG_STONE_REFILL);
                player.getInventory().setChanged();
            }
            stoneData.set(1, on ? 1 : 0);
            return true;
        }
        if (id >= BUTTON_STONE_RECIPE && hasStonecutter()) {
            int index = id - BUTTON_STONE_RECIPE;
            if (index >= getStonecutterRecipes(player.level()).size()) return false;
            stoneData.set(0, index + 1);
            updateStonecutterResult();
            return true;
        }
        if (id == BUTTON_TOGGLE_REPLACE && hasCrafting()) {
            replaceItems = !replaceItems;
            if (sourceStack != null && !sourceStack.isEmpty()) {
                if (replaceItems) StackNbt.getOrCreateTag(sourceStack).putBoolean(TAG_REPLACE_ITEMS, true);
                else if (StackNbt.hasTag(sourceStack)) StackNbt.removeTagKey(sourceStack, TAG_REPLACE_ITEMS);
                player.getInventory().setChanged();
            }
            craftData.set(0, replaceItems ? 1 : 0);
            return true;
        }
        return super.clickMenuButton(player, id);
    }

    /** True while the crafting module's Replace Items option is on (synced from the server). */
    public boolean isReplaceItems() {
        return craftData.get(0) != 0;
    }

    public OmniPackInventory getChargingInventory() {
        return chargingInventory;
    }

    public int getChargingSlots() {
        return chargingSlots;
    }

    public int getChargingSlotStart() {
        return chargingSlotStart;
    }

    public OmniPackInventory getToolbeltInventory() {
        return toolbeltInventory;
    }

    public int getToolbeltSlotStart() {
        return toolbeltSlotStart;
    }

    /** The charge rate per item in EU/t, synced from the server. */
    public long getSyncedChargeRate() {
        return ((long) ((chargeData.get(0) << 16) | (chargeData.get(1) & 0xFFFF))) & 0xFFFFFFFFL;
    }

    private void returnCraftingGrid(Player player) {
        for (int i = 0; i < 9; i++) {
            ItemStack s = craftingContainer.removeItemNoUpdate(i);
            if (!s.isEmpty()) player.getInventory().placeItemBackInInventory(s);
        }
        craftingContainer.forceSave();
    }

    /** Writes everything this screen holds onto the pack item (or tells the placed block it changed). */
    private void saveAllToStack() {
        if (serverPlayer == null) return;
        if (sourceBlockEntity != null) {
            sourceBlockEntity.setChanged();
            return;
        }
        ItemStack pack = getActiveStack();
        if (pack == null || pack.isEmpty()) return;
        packInventory.saveToItem(pack);
        upgradeInventory.saveUpgradesToItem(pack);
        chargingInventory.saveChargingToItem(pack);
        toolbeltInventory.saveToolbeltToItem(pack);
        stonecutterInventory.saveStonecutterToItem(pack);
        serverPlayer.getInventory().setChanged();
    }

    @Override
    public void removed(Player player) {
        if (!player.level().isClientSide) saveAllToStack();
        super.removed(player);
        if (!player.level().isClientSide) {
            if (sourceBlockEntity != null) returnCraftingGrid(player);
            else craftingContainer.forceSave();
        }
    }

    private void addPackSlots() {
        for (int i = 0; i < packSlots; i++) {
            int col = i % COLS;
            int row = i / COLS;
            addSlot(new HideableSlot(packInventory, i,
                    PACK_START_X + col * SLOT_SIZE,
                    PACK_START_Y + row * SLOT_SIZE) {

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return !stack.is(PackTags.CURIOS_BACK) && super.mayPlace(stack);
                }
            });
        }
    }

    private void addUpgradeSlots() {
        final OmniPackInventory upgradeInvRef = upgradeInventory;
        for (int i = 0; i < maxUpgrades; i++) {
            final int slotIdx = i;
            addSlot(new HideableSlot(upgradeInventory, i, 0, 0) {

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof UpgradeItem && !DisabledModules.isDisabled(stack) &&
                            !conflictsWithInstalled(stack, slotIdx);
                }

                @Override
                public boolean mayPickup(Player player) {
                    ItemStack current = upgradeInvRef.getItem(slotIdx);
                    if (current.isEmpty() || !(current.getItem() instanceof UpgradeItem upgradeItem))
                        return true;

                    PhoenixConfigs.UpgradeConfigs cfg = PhoenixConfigs.INSTANCE.ModuleValues;

                    int thisBonus = switch (upgradeItem.getUpgradeType()) {
                        case ITEM_CAPACITY_I -> cfg.itemModule1Bonus;
                        case ITEM_CAPACITY_II -> cfg.itemModule2Bonus;
                        case ITEM_CAPACITY_III -> cfg.itemModule3Bonus;
                        default -> 0;
                    };
                    if (thisBonus == 0) return true;
                    int slotsWithout = tier.defaultSlots;
                    for (int j = 0; j < maxUpgrades; j++) {
                        if (j == slotIdx) continue;
                        ItemStack other = upgradeInvRef.getItem(j);
                        if (other.isEmpty() || !(other.getItem() instanceof UpgradeItem otherUpgrade))
                            continue;
                        slotsWithout += switch (otherUpgrade.getUpgradeType()) {
                            case ITEM_CAPACITY_I -> cfg.itemModule1Bonus;
                            case ITEM_CAPACITY_II -> cfg.itemModule2Bonus;
                            case ITEM_CAPACITY_III -> cfg.itemModule3Bonus;
                            default -> 0;
                        };
                    }

                    for (int j = slotsWithout; j < packSlots; j++) {
                        if (!OmniPackMenu.this.packInventory.getItem(j).isEmpty())
                            return false;
                    }
                    return true;
                }
            });
        }
    }

    private boolean conflictsWithInstalled(ItemStack stack, int ignoreSlot) {
        if (!(stack.getItem() instanceof UpgradeItem incomingItem)) return false;
        var category = incomingItem.getUpgradeType().category();
        if (!category.isExclusive()) return false;
        for (int j = 0; j < maxUpgrades; j++) {
            if (j == ignoreSlot) continue;
            ItemStack other = upgradeInventory.getItem(j);
            if (!other.isEmpty() && other.getItem() instanceof UpgradeItem otherUpgrade &&
                    otherUpgrade.getUpgradeType().category() == category) {
                return true;
            }
        }
        return false;
    }

    private void notifyModuleDisabled(Player player) {
        player.displayClientMessage(Component.translatable("message.gregpacks.module_disabled"), true);
    }

    private void notifyModuleLimit(Player player) {
        player.displayClientMessage(Component.translatable("message.gregpacks.module_limit"), true);
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);

        if (serverPlayer == null) return;
        if (container != upgradeInventory) return;

        clampStorageToUpgrades();
        ejectUnusableChargingItems();
        ejectUnusableToolbeltItems();
        ejectUnusableStonecutterItem();
        updateStonecutterResult();

        ItemStack liveStack = sourceStack != null ? sourceStack :
                (packSlotIndex >= 0 ? serverPlayer.getInventory().getItem(packSlotIndex) : ItemStack.EMPTY);
        if (!liveStack.isEmpty()) {
            upgradeInventory.saveUpgradesToItem(liveStack);
            serverPlayer.getInventory().setChanged();
        }

        // taking the crafting module out hands back what was in its grid
        if (!hasCrafting() && !craftingContainer.isEmpty()) returnCraftingGrid(serverPlayer);

        int newSlotCount = computeCurrentSlotCount();
        if (newSlotCount == packSlots) return;

        int slot = packSlotIndex;
        if (slot < 0) return;

        ItemStack packStack = sourceStack != null ? sourceStack :
                (packSlotIndex >= 0 ? serverPlayer.getInventory().getItem(packSlotIndex) : ItemStack.EMPTY);
        if (packStack.isEmpty()) return;

        packInventory.saveToItem(packStack);
        upgradeInventory.saveUpgradesToItem(packStack);
        chargingInventory.saveChargingToItem(packStack);
        toolbeltInventory.saveToolbeltToItem(packStack);
        stonecutterInventory.saveStonecutterToItem(packStack);
        serverPlayer.getInventory().setChanged();

        serverPlayer.getServer().execute(() -> OpenPackHelper.open(serverPlayer, packStack, tier, packSlotIndex));
    }

    private void clampStorageToUpgrades() {
        UpgradeEffects effects = new UpgradeEffects(tier, upgradeInventory);
        int fluidCap = Math.max(1000, effects.totalFluidStorage);
        long euCap = effects.totalEnergyStorage;

        if (sourceBlockEntity != null) {
            FluidStack fluid = sourceBlockEntity.getFluid();
            if (!fluid.isEmpty() && fluid.getAmount() > fluidCap) {
                sourceBlockEntity.setFluid(fluid.copyWithAmount(fluidCap));
            }
            if (sourceBlockEntity.getStoredEU() > euCap) sourceBlockEntity.setStoredEUDirect(euCap);
        } else {
            ItemStack packStack = sourceStack != null ? sourceStack :
                    (packSlotIndex >= 0 ? serverPlayer.getInventory().getItem(packSlotIndex) : ItemStack.EMPTY);
            if (packStack.isEmpty()) return;
            FluidStack fluid = FluidNBTHelper.getFluid(packStack);
            if (!fluid.isEmpty() && fluid.getAmount() > fluidCap) {
                FluidNBTHelper.setFluid(packStack, fluid.copyWithAmount(fluidCap));
            }
            long storedEU = OmniPackTickHandler.getStoredEU(packStack);
            if (storedEU > euCap) OmniPackTickHandler.setStoredEU(packStack, euCap, euCap);
            serverPlayer.getInventory().setChanged();
        }
        broadcastChanges();
    }

    private int computeCurrentSlotCount() {
        PhoenixConfigs.UpgradeConfigs cfg = PhoenixConfigs.INSTANCE.ModuleValues;
        int total = tier.defaultSlots;
        for (int i = 0; i < maxUpgrades; i++) {
            ItemStack stack = upgradeInventory.getItem(i);
            if (stack.isEmpty() || !(stack.getItem() instanceof UpgradeItem upgradeItem)) continue;
            total += switch (upgradeItem.getUpgradeType()) {
                case ITEM_CAPACITY_I -> cfg.itemModule1Bonus;
                case ITEM_CAPACITY_II -> cfg.itemModule2Bonus;
                case ITEM_CAPACITY_III -> cfg.itemModule3Bonus;
                default -> 0;
            };
        }
        return total;
    }

    private HideableSlot playerSlot(Inventory inv, int invIndex, int x, int y) {
        return new HideableSlot(inv, invIndex, x, y) {

            private boolean isLockedPack() {
                return invIndex == OmniPackMenu.this.packSlotIndex;
            }

            @Override
            public boolean mayPickup(Player player) {
                return !isLockedPack() && super.mayPickup(player);
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return !isLockedPack() && super.mayPlace(stack);
            }
        };
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (clickType == ClickType.SWAP && packSlotIndex >= 0 && button == packSlotIndex) return;

        if (!player.level().isClientSide && slotId >= packSlots && slotId < packSlots + maxUpgrades) {
            ItemStack incoming = ItemStack.EMPTY;
            if (clickType == ClickType.PICKUP) {
                incoming = getCarried();
            } else if (clickType == ClickType.SWAP && ((button >= 0 && button < 9) || button == 40)) {
                incoming = player.getInventory().getItem(button);
            }
            if (DisabledModules.isDisabled(incoming)) notifyModuleDisabled(player);
            else if (conflictsWithInstalled(incoming, slotId - packSlots)) notifyModuleLimit(player);
        }

        if (!player.level().isClientSide && toolbeltSlotStart >= 0 && hasToolbelt() &&
                slotId >= toolbeltSlotStart && slotId < toolbeltSlotStart + ToolbeltHelper.SLOTS) {
            ItemStack incoming = ItemStack.EMPTY;
            if (clickType == ClickType.PICKUP) {
                incoming = getCarried();
            } else if (clickType == ClickType.SWAP && ((button >= 0 && button < 9) || button == 40)) {
                incoming = player.getInventory().getItem(button);
            }
            if (!incoming.isEmpty() && !ToolbeltHelper.isAllowed(incoming)) ToolbeltHelper.notifyBlocked(player);
        }

        super.clicked(slotId, button, clickType, player);
    }

    private void addPlayerSlots(Inventory playerInventory) {
        int packRows = (int) Math.ceil(packSlots / (double) COLS);
        int playerInvY = PACK_START_Y + packRows * SLOT_SIZE + 8;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(playerSlot(playerInventory,
                        col + row * 9 + 9,
                        PACK_START_X + col * SLOT_SIZE,
                        playerInvY + row * SLOT_SIZE));
            }
        }
        int hotbarY = playerInvY + 3 * SLOT_SIZE + 4;
        for (int col = 0; col < 9; col++) {
            addSlot(playerSlot(playerInventory, col,
                    PACK_START_X + col * SLOT_SIZE, hotbarY));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot.hasItem()) {
            ItemStack slotStack = slot.getItem();
            result = slotStack.copy();

            int upgradeStart = packSlots;
            int upgradeEnd = packSlots + maxUpgrades;
            int playerEnd = upgradeEnd + 36;
            boolean isResult = craftingResultIndex >= 0 && index == craftingResultIndex;
            boolean isGrid = craftingGridStart >= 0 && index >= craftingGridStart && index < craftingGridStart + 9;

            boolean isStoneInput = stonecutterSlotStart >= 0 && index == stonecutterSlotStart;
            boolean isStoneResult = stonecutterSlotStart >= 0 && index == stonecutterSlotStart + 1;

            if (isStoneInput) {
                if (!moveItemStackTo(slotStack, upgradeEnd, playerEnd, false)) return ItemStack.EMPTY;
            } else if (isStoneResult) {
                if (!moveItemStackTo(slotStack, upgradeEnd, playerEnd, true)) return ItemStack.EMPTY;
            } else if (isResult) {
                slotStack.getItem().onCraftedBy(slotStack, player.level(), player);
                if (!moveItemStackTo(slotStack, upgradeEnd, playerEnd, true)) return ItemStack.EMPTY;
                slot.onQuickCraft(slotStack, result);
            } else if (isGrid) {
                if (!moveItemStackTo(slotStack, upgradeEnd, playerEnd, false)) return ItemStack.EMPTY;
            } else if (chargingSlotStart >= 0 && index >= chargingSlotStart &&
                    index < chargingSlotStart + chargingSlots) {
                        if (!moveItemStackTo(slotStack, upgradeEnd, playerEnd, true)) return ItemStack.EMPTY;
                    } else
                if (toolbeltSlotStart >= 0 && index >= toolbeltSlotStart &&
                        index < toolbeltSlotStart + ToolbeltHelper.SLOTS) {
                            if (!moveItemStackTo(slotStack, upgradeEnd, playerEnd, true))
                                return ItemStack.EMPTY;
                        } else
                    if (index < upgradeStart) {
                        if (!moveItemStackTo(slotStack, upgradeEnd, playerEnd, true))
                            return ItemStack.EMPTY;
                    } else if (index < upgradeEnd) {
                        if (!moveItemStackTo(slotStack, upgradeEnd, playerEnd, true))
                            return ItemStack.EMPTY;
                    } else {
                        if (slotStack.getItem() instanceof UpgradeItem) {
                            if (!moveItemStackTo(slotStack, upgradeStart, upgradeEnd, false)) {
                                if (!player.level().isClientSide) {
                                    if (DisabledModules.isDisabled(slotStack)) notifyModuleDisabled(player);
                                    else if (conflictsWithInstalled(slotStack, -1)) notifyModuleLimit(player);
                                }
                                return ItemStack.EMPTY;
                            }
                        } else {
                            if (!moveItemStackTo(slotStack, 0, upgradeStart, false))
                                return ItemStack.EMPTY;
                        }
                    }

            if (slotStack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else slot.setChanged();

            if (isResult || isStoneResult) {
                if (slotStack.getCount() == result.getCount()) return ItemStack.EMPTY;
                slot.onTake(player, slotStack);
                // the next craft takes over the slot, so whatever did not fit has to go somewhere
                if (!slotStack.isEmpty()) player.drop(slotStack, false);
            }
        }
        return result;
    }

    private String lastSentFluidKey = null;

    private void syncFluidData() {
        if (serverPlayer == null) return;

        FluidStack fluid;
        if (sourceBlockEntity != null) {
            fluid = sourceBlockEntity.getFluid();
        } else {
            ItemStack packStack = getActiveStack();
            if (packStack.isEmpty()) return;
            fluid = FluidNBTHelper.getFluid(packStack);
        }

        int amount = fluid.getAmount();
        int capacity = getTankCapacity();

        fluidData.set(0, (amount >> 16) & 0xFFFF);
        fluidData.set(1, amount & 0xFFFF);
        fluidData.set(2, (capacity >> 16) & 0xFFFF);
        fluidData.set(3, capacity & 0xFFFF);

        String key = fluid.isEmpty() ? "" :
                BuiltInRegistries.FLUID
                        .getKey(fluid.getFluid()).toString();
        if (!key.equals(lastSentFluidKey)) {
            lastSentFluidKey = key;
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(serverPlayer,
                    new net.phoenix.core.integration.gregpacks.network.SPacketFluidSync(key));
        }
    }

    @Nullable
    public IFluidHandler getFluidHandler() {
        if (sourceBlockEntity != null) {
            return sourceBlockEntity.getFluidHandler();
        }
        ItemStack stack = getActiveStack();
        return Optional.ofNullable(stack.getCapability(Capabilities.FluidHandler.ITEM)).orElse(null);
    }

    private void syncEnergyData() {
        if (serverPlayer == null) return;

        long storedEU;
        long maxEU;

        if (sourceBlockEntity != null) {
            storedEU = sourceBlockEntity.getStoredEU();
            maxEU = new UpgradeEffects(tier, sourceBlockEntity.getUpgradeInventory()).totalEnergyStorage;
        } else {
            ItemStack packStack = getActiveStack();
            if (packStack.isEmpty()) return;
            storedEU = OmniPackTickHandler.getStoredEU(packStack);
            maxEU = new UpgradeEffects(tier, upgradeInventory).totalEnergyStorage;
        }

        int euScaled = (int) Math.min(storedEU / 100, Integer.MAX_VALUE);
        int maxScaled = (int) Math.min(maxEU / 100, Integer.MAX_VALUE);

        energyData.set(0, (euScaled >> 16) & 0xFFFF);
        energyData.set(1, euScaled & 0xFFFF);
        energyData.set(2, (maxScaled >> 16) & 0xFFFF);
        energyData.set(3, maxScaled & 0xFFFF);
    }

    public ItemStack getActiveStack() {
        if (sourceStack != null && !sourceStack.isEmpty()) return sourceStack;
        if (packSlotIndex >= 0) return serverPlayer.getInventory().getItem(packSlotIndex);
        return ItemStack.EMPTY;
    }

    public long getActiveStoredEU() {
        if (sourceBlockEntity != null) return sourceBlockEntity.getStoredEU();
        ItemStack stack = getActiveStack();
        return stack.isEmpty() ? 0L : OmniPackTickHandler.getStoredEU(stack);
    }

    public int getTankCapacity() {
        UpgradeEffects effects = new UpgradeEffects(tier, upgradeInventory);
        return effects.totalFluidStorage;
    }

    public int getSyncedFluidAmount() {
        return (fluidData.get(0) << 16) | (fluidData.get(1) & 0xFFFF);
    }

    public int getSyncedFluidCapacity() {
        return (fluidData.get(2) << 16) | (fluidData.get(3) & 0xFFFF);
    }

    public long getSyncedEU() {
        return ((long) ((energyData.get(0) << 16) | (energyData.get(1) & 0xFFFF))) * 100L;
    }

    public long getSyncedMaxEU() {
        return ((long) ((energyData.get(2) << 16) | (energyData.get(3) & 0xFFFF))) * 100L;
    }

    public Fluid getSyncedFluid() {
        if (syncedFluidKey.isEmpty()) return null;
        return BuiltInRegistries.FLUID.get(ResourceLocation.parse(syncedFluidKey));
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void broadcastChanges() {
        syncFluidData();
        syncEnergyData();
        syncJetpackData();
        syncSettingsData();
        if (serverPlayer != null) craftData.set(0, replaceItems ? 1 : 0);
        syncChargeData();
        syncVoidData();
        super.broadcastChanges();
    }

    public void setServerPlayer(ServerPlayer player) {
        this.serverPlayer = player;
        // a grid with items but no crafting module (the module was taken out some other way) is handed back
        if (!hasCrafting() && !craftingContainer.isEmpty()) returnCraftingGrid(player);
        updateCraftingResult();
        ejectUnusableStonecutterItem();
        updateStonecutterResult();
    }

    private ItemStack sourceStack = null;

    public void setSourceStack(ItemStack stack) {
        this.sourceStack = stack;
        this.replaceItems = stack != null && StackNbt.hasTag(stack) &&
                StackNbt.getTag(stack).getBoolean(TAG_REPLACE_ITEMS);
        craftingContainer.rebind(stack);
        stoneData.set(1, stack != null && StackNbt.hasTag(stack) &&
                StackNbt.getTag(stack).getBoolean(TAG_STONE_REFILL) ? 1 : 0);
        updateCraftingResult();
    }

    public ItemStack getSourceStack() {
        return sourceStack;
    }

    public void setSourceBlockEntity(OmniPackBlockEntity be) {
        this.sourceBlockEntity = be;
    }

    public OmniPackBlockEntity getSourceBlockEntity() {
        return sourceBlockEntity;
    }

    public OmniPackInventory getPackInventory() {
        return packInventory;
    }

    public OmniPackInventory getUpgradeInventory() {
        return upgradeInventory;
    }

    public OmniPackTier getTier() {
        return tier;
    }

    public int getPackSlots() {
        return packSlots;
    }

    public int getMaxUpgrades() {
        return maxUpgrades;
    }

    public int getPackSlotIndex() {
        return packSlotIndex;
    }

    public void setPackSlotIndex(int index) {
        this.packSlotIndex = index;
    }

    public HideableSlot getHideableSlot(int index) {
        return (HideableSlot) slots.get(index);
    }

    public Container getContainer() {
        return this.packInventory;
    }
}
