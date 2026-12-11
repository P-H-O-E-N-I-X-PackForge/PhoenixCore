package net.phoenix.core.integration.gregpacks.common.inventory;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import net.phoenix.core.configs.PhoenixConfigs;
import net.phoenix.core.integration.gregpacks.common.PackActions;
import net.phoenix.core.integration.gregpacks.common.toolbelt.ToolbeltHelper;
import net.phoenix.core.integration.gregpacks.common.upgrade.UpgradeEffects;
import net.phoenix.core.integration.gregpacks.common.util.FeedingConfigHelper;
import net.phoenix.core.integration.gregpacks.common.util.MagnetConfigHelper;
import net.phoenix.core.integration.gregpacks.common.util.PackSettings;
import net.phoenix.core.integration.gregpacks.common.util.TagExpression;
import net.phoenix.core.integration.gregpacks.common.util.ToolbeltConfigHelper;
import net.phoenix.core.integration.gregpacks.common.util.VoidConfigHelper;
import net.phoenix.core.integration.gregpacks.network.CPacketFeedingConfig;
import net.phoenix.core.integration.gregpacks.network.CPacketFluidInteract;
import net.phoenix.core.integration.gregpacks.network.CPacketJetpackConfig;
import net.phoenix.core.integration.gregpacks.network.CPacketMagnetConfig;
import net.phoenix.core.integration.gregpacks.network.CPacketPackAction;
import net.phoenix.core.integration.gregpacks.network.CPacketToolbeltConfig;
import net.phoenix.core.integration.gregpacks.network.CPacketVoidConfig;
import net.phoenixvine.wiki.theme.PhoenixTheme;

import com.mojang.blaze3d.systems.RenderSystem;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class OmniPackScreen extends AbstractContainerScreen<OmniPackMenu> {

    private static final int C_FLUID = 0xFF0099FF;
    private static final int C_EU = 0xFFFFD700;

    private int cBg, cDark, cLight, cSlot, cText, cBar;

    private float uiScale = 1f;
    private int vw, vh;

    private static final int PAD = 7;
    private static final int COLS = 9;
    private static final int SS = 18;

    private static final int BAR_W = 10;
    private static final int BAR_SEP = 4;
    private static final int BAR_GAP = 3;
    private static final int BAR_FRAME = 3;
    private static final int BARS_W = 2 * BAR_FRAME + 2 * BAR_W + BAR_SEP;

    private static final int SORT_W = 26, SORT_H = 10;

    private static final int RAIL_BTN = 20;
    private static final int RAIL_GAP = 2;
    private static final int ICON = 16;
    private static final int POPUP_GAP = 4;
    private static final int UP_COLS = 2;
    private static final int UP_PAD = 6;
    private static final int ARROW_GAP = 24;
    private static final int CRAFT_W = UP_PAD + 3 * SS + ARROW_GAP + SS + UP_PAD;
    private static final int CRAFT_TOGGLE_Y = UP_PAD + 3 * SS + 4;
    private static final int CRAFT_H = CRAFT_TOGGLE_Y + 12 + UP_PAD;
    private static final int UPGRADE_W = 100;
    private static final int JETPACK_W = 96, JETPACK_H = 44;
    private static final int MAGNET_W = 100, MAGNET_H = 120;
    private static final int MAGNET_GRID_Y = 60;
    private static final int MAX_PANEL_W = 140;
    private static final int SMALL = 10;
    private static final int WIDE_H = 12;
    private static final int TOG_W = 30, TOG_H = 12;
    private static final int FILTER_BTN_W = 40, MODE_BTN_W = 52;

    private static final int FEEDING_W = 140, FEEDING_H = 172;
    private static final int CHARGE_COLS = 3;
    private static final int CHARGE_PANEL_W = 100;
    private static final int CHARGE_HEADER_H = 28;
    private static final int VOID_MIN_W = 100;
    private static final int VOID_MAX_COLS = 9;
    private static final int VOID_HEADER_1 = 22;
    private static final int VOID_HEADER_2 = 40;
    private static final int VOID_BTN_W = 40;
    private static final int VOID_MODE_W = 52;
    private static final int RULE_MIN_W = 130;
    private static final int RULES_GAP = 4;
    private static final int RULE_LABEL_H = 12;
    private static final int RULE_H = 14;
    private static final int RULE_BOX_H = 12;
    private static final int RULES_VISIBLE = 4;
    private static final int C_RULE_OK = 0xFFE0E0E0;
    private static final int C_RULE_BAD = 0xFFFF5555;
    private static final int TB_COLS = 4;
    private static final int TB_PANEL_W = 112;
    private static final int TB_HEADER_H = 22;
    private static final int TB_BTN_W = 36;

    private enum Panel {

        UPGRADES("upgrades", "container.gregpacks.tab.upgrades", "U", 0xFF3B6FD4),
        CRAFTING("crafting", "container.gregpacks.tab.crafting", "C", 0xFF8A5A2B),
        FEEDING("feeding", "container.gregpacks.tab.feeding", "F", 0xFF4F9A2B),
        CHARGING("charging", "container.gregpacks.tab.charging", "E", 0xFFC7A800),
        JETPACK("jetpack", "container.gregpacks.tab.jetpack", "J", 0xFFC0392B),
        MAGNET("magnet", "container.gregpacks.tab.magnet", "M", 0xFF7A3FBF),
        VOID("voiding", "container.gregpacks.tab.voiding", "V", 0xFF444444),
        TOOLBELT("toolbelt", "container.gregpacks.tab.toolbelt", "T", 0xFF2B8A6E),
        STONECUTTER("stonecutting", "container.gregpacks.tab.stonecutting", "S", 0xFF707070);

        final ResourceLocation icon;
        final String langKey;
        final String letter;
        final int color;

        Panel(String name, String langKey, String letter, int color) {
            // the feeding tab shows the feeding module's own item texture
            this.icon = ResourceLocation.fromNamespaceAndPath("phoenixcore",
                    name.equals("feeding") ? "textures/item/feeding_module.png" :
                            "textures/gui/icons/" + name + ".png");
            this.langKey = langKey;
            this.letter = letter;
            this.color = color;
        }
    }

    private static Panel lastSelected = null;

    private Panel selected = lastSelected;
    private Panel shown = null;
    private boolean forceRelayout = true;
    private boolean railLeft;
    private int railX;
    private int panelX, panelY, panelW, panelH;
    private int upGridH;
    private final List<PackSettings.Module> togList = new ArrayList<>();

    private int pressedId = -1;
    private long pressedUntil = 0;

    private final int packRows;

    private static final int INV_BAND = 14;

    private static final int STONE_COLS = 5, STONE_ROWS = 3;
    private static final int STONE_W = UP_PAD + STONE_COLS * SS + UP_PAD;
    private static final int STONE_LIST_Y = UP_PAD + SS + 4;
    private static final int STONE_TOGGLE_Y = STONE_LIST_Y + STONE_ROWS * SS + 4;
    private static final int STONE_H = STONE_TOGGLE_Y + 12 + UP_PAD;
    private int stoneScroll = 0;

    private int packGridBottom() {
        return PAD + 10 + packRows * SS;
    }

    public OmniPackScreen(OmniPackMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        packRows = (int) Math.ceil(menu.getPackSlots() / (double) COLS);
        imageWidth = PAD + COLS * SS + PAD;

        imageHeight = packGridBottom() + INV_BAND + 3 * SS + 4 + SS + PAD;
    }

    private void recomputeScale() {
        int neededW = imageWidth + BAR_GAP + BARS_W + 40;
        int neededH = imageHeight + 40;

        float reserve = net.phoenixvine.wiki.ui.PixelScale.bottomReserve();
        float usableH = height - reserve;
        uiScale = (width < neededW || usableH < neededH) ?
                Math.min((float) width / neededW, usableH / neededH) : 1f;
        uiScale = net.phoenixvine.wiki.ui.PixelScale.snap(Math.max(0.1f, uiScale));
        vw = Math.round(width / uiScale);
        vh = Math.round(height / uiScale);
        leftPos = (vw - imageWidth) / 2;
        topPos = (vh - imageHeight) / 2;
        if ((vh - topPos - imageHeight) * uiScale < reserve) {
            topPos = Math.max(0, Math.round((usableH / uiScale - imageHeight) / 2f));
        }
        layoutPanels();
    }

    @Override
    protected void init() {
        super.init();
        forceRelayout = true;
        shown = null;
        recomputeScale();
        refreshTheme();
        applyMainLayout();
    }

    private boolean isAvailable(Panel p) {
        return switch (p) {
            case UPGRADES -> true;
            case CRAFTING -> menu.hasCrafting();
            case FEEDING -> menu.hasFeeding();
            case CHARGING -> menu.hasCharging();
            case JETPACK -> menu.hasPackItem() && menu.hasJetpack2();
            case MAGNET -> menu.hasMagnet2();
            case VOID -> menu.hasVoid();
            case TOOLBELT -> menu.hasToolbelt();
            case STONECUTTER -> menu.hasStonecutter();
        };
    }

    private Panel effectivePanel() {
        return selected != null && isAvailable(selected) ? selected : null;
    }

    private List<Panel> visiblePanels() {
        List<Panel> list = new ArrayList<>();
        for (Panel p : Panel.values()) if (isAvailable(p)) list.add(p);
        return list;
    }

    private void refreshToggles() {
        togList.clear();
        if (!menu.hasPackItem()) return;
        UpgradeEffects eff = new UpgradeEffects(menu.getTier(), menu.getUpgradeInventory());
        if (eff.magnetRadius > 0) togList.add(PackSettings.Module.MAGNET);
        if (eff.hasFeeding) togList.add(PackSettings.Module.FEEDING);
        if (eff.hasJetpack1 || eff.hasJetpack2) togList.add(PackSettings.Module.JETPACK);
        if (eff.hasMaintenance) togList.add(PackSettings.Module.MAINTENANCE);
        if (eff.hasCharging) togList.add(PackSettings.Module.CHARGING);
    }

    private int[] panelSize(Panel p) {
        return switch (p) {
            case UPGRADES -> {
                int rows = (int) Math.ceil(menu.getMaxUpgrades() / (double) UP_COLS);
                upGridH = UP_PAD + rows * SS + UP_PAD;
                yield new int[] { UPGRADE_W, upGridH + (togList.isEmpty() ? 0 : 3 + togList.size() * (TOG_H + 2) + 4) };
            }
            case CRAFTING -> new int[] { CRAFT_W, CRAFT_H };
            case FEEDING -> new int[] { FEEDING_W, FEEDING_H };
            case CHARGING -> new int[] { CHARGE_PANEL_W, CHARGE_HEADER_H + chargeRows() * SS + UP_PAD };
            case JETPACK -> new int[] { JETPACK_W, JETPACK_H };
            case MAGNET -> {
                int w = MAGNET_W, h = MAGNET_H;
                int n = ruleCount(Panel.MAGNET);
                if (n > 0) {
                    w = Math.max(w, RULE_MIN_W);
                    h += RULES_GAP + RULE_LABEL_H + Math.min(n, RULES_VISIBLE) * RULE_H + 2;
                }
                yield new int[] { w, h };
            }
            case VOID -> {
                int w = Math.max(VOID_MIN_W, UP_PAD * 2 + voidCols() * SS);
                int h = voidHeader() + voidRows() * SS + UP_PAD;
                int n = ruleCount(Panel.VOID);
                if (n > 0) {
                    w = Math.max(w, RULE_MIN_W);
                    h += RULES_GAP + RULE_LABEL_H + Math.min(n, RULES_VISIBLE) * RULE_H + 2;
                }
                yield new int[] { w, h };
            }
            case TOOLBELT -> new int[] { TB_PANEL_W, TB_HEADER_H + (ToolbeltHelper.SLOTS / TB_COLS) * SS + UP_PAD };
            case STONECUTTER -> new int[] { STONE_W, STONE_H };
        };
    }

    private void layoutPanels() {
        refreshToggles();
        Panel eff = effectivePanel();

        railLeft = leftPos - POPUP_GAP - RAIL_BTN - POPUP_GAP - MAX_PANEL_W >= 2;
        railX = railLeft ? leftPos - POPUP_GAP - RAIL_BTN :
                leftPos + imageWidth + BAR_GAP + BARS_W + POPUP_GAP;

        if (eff != null) {
            int[] size = panelSize(eff);
            panelW = size[0];
            panelH = size[1];
            panelY = topPos;
            panelX = railLeft ? railX - POPUP_GAP - panelW : railX + RAIL_BTN + POPUP_GAP;
        }

        if (eff == Panel.UPGRADES) placeUpgradeSlots();
        if (eff == Panel.CRAFTING) placeCraftSlots();
        if (eff == Panel.CHARGING) placeGrid(menu.getChargingSlotStart(), menu.getChargingSlots(), CHARGE_COLS,
                panelX + (panelW - CHARGE_COLS * SS) / 2, panelY + CHARGE_HEADER_H);
        if (eff == Panel.TOOLBELT) placeGrid(menu.getToolbeltSlotStart(), ToolbeltHelper.SLOTS, TB_COLS,
                panelX + (panelW - TB_COLS * SS) / 2, panelY + TB_HEADER_H);
        if (eff == Panel.STONECUTTER) {
            placeGrid(menu.getStonecutterSlotStart(), 1, 1, panelX + UP_PAD, panelY + UP_PAD);
            placeGrid(menu.getStonecutterSlotStart() + 1, 1, 1, panelX + panelW - UP_PAD - SS, panelY + UP_PAD);
        }

        if (forceRelayout || eff != shown) {
            hideUpSlots();
            hideCraftSlots();
            setRangeVisible(menu.getChargingSlotStart(), menu.getChargingSlots(), false);
            setRangeVisible(menu.getToolbeltSlotStart(), ToolbeltHelper.SLOTS, false);
            setRangeVisible(menu.getStonecutterSlotStart(), 2, eff == Panel.STONECUTTER);
            if (eff == Panel.UPGRADES) showUpgradeSlots();
            if (eff == Panel.CRAFTING) showCraftSlots();
            if (eff == Panel.CHARGING) setRangeVisible(menu.getChargingSlotStart(), menu.getChargingSlots(), true);
            if (eff == Panel.TOOLBELT) setRangeVisible(menu.getToolbeltSlotStart(), ToolbeltHelper.SLOTS, true);
            shown = eff;
            forceRelayout = false;
        }

        syncRuleBoxes(eff);
        syncFeedTagBox(eff);
    }

    private void placeGrid(int start, int count, int cols, int gx, int gy) {
        if (start < 0) return;
        for (int i = 0; i < count; i++) {
            menu.getHideableSlot(start + i).moveTo(gx - leftPos + (i % cols) * SS, gy - topPos + (i / cols) * SS);
        }
    }

    private void setRangeVisible(int start, int count, boolean visible) {
        if (start < 0) return;
        for (int i = 0; i < count; i++) {
            if (visible) menu.getHideableSlot(start + i).show();
            else menu.getHideableSlot(start + i).hide();
        }
    }

    private int chargeRows() {
        return Math.max(1, (menu.getChargingSlots() + CHARGE_COLS - 1) / CHARGE_COLS);
    }

    private int voidCols() {
        int n = Math.max(1, menu.getVoidSlots());
        return Math.min(VOID_MAX_COLS, Math.max(4, (int) Math.ceil(Math.sqrt(n))));
    }

    private int voidRows() {
        return Math.max(1, (menu.getVoidSlots() + voidCols() - 1) / voidCols());
    }

    private int voidHeader() {
        return menu.hasVoid2() ? VOID_HEADER_2 : VOID_HEADER_1;
    }

    private int voidGridX() {
        return panelX + (panelW - voidCols() * SS) / 2;
    }

    private int voidGridY() {
        return panelY + voidHeader();
    }

    // ---------------------------------------------------------------- pattern rule fields

    private final List<EditBox> ruleBoxes = new ArrayList<>();
    private Panel ruleBoxPanel = null;
    private int ruleScroll = 0;
    private boolean suppressRuleEvents = false;

    /** How many pattern rule lines the open panel has (the server's config, synced to the client). */
    private int ruleCount(Panel p) {
        if (p == Panel.MAGNET)
            return menu.hasMagnet2() ? Math.min(menu.getMagnetRules(), VoidConfigHelper.MAX_RULES) : 0;
        if (p == Panel.VOID) return menu.hasVoid2() ? Math.min(menu.getVoidRules(), VoidConfigHelper.MAX_RULES) : 0;
        return 0;
    }

    private int ruleAreaTop(Panel p) {
        if (p == Panel.MAGNET) return panelY + MAGNET_H + RULES_GAP;
        return panelY + voidHeader() + voidRows() * SS + UP_PAD + RULES_GAP;
    }

    private String ruleText(Panel p, int index) {
        return p == Panel.VOID ? VoidConfigHelper.getRule(menu.getVoidModule(), index) :
                MagnetConfigHelper.getRule(menu.getMagnetModule(), index);
    }

    private void syncRuleBoxes(Panel eff) {
        if (font == null) return;
        int count = ruleCount(eff);
        int visible = Math.min(count, RULES_VISIBLE);

        if (eff != ruleBoxPanel || visible != ruleBoxes.size()) {
            for (EditBox box : ruleBoxes) removeWidget(box);
            ruleBoxes.clear();
            ruleBoxPanel = eff;
            ruleScroll = Math.max(0, Math.min(ruleScroll, Math.max(0, count - visible)));
            for (int k = 0; k < visible; k++) {
                final int slot = k;
                EditBox box = new EditBox(font, 0, 0, 100, RULE_BOX_H, Component.empty());
                box.setMaxLength(VoidConfigHelper.MAX_RULE_LENGTH);
                box.setHint(Component.translatable("container.gregpacks.void.rules.hint").withStyle(
                        net.minecraft.ChatFormatting.DARK_GRAY));
                box.setResponder(text -> {
                    if (!suppressRuleEvents) onRuleEdited(slot, text);
                });
                addWidget(box);
                ruleBoxes.add(box);
            }
            reloadRuleTexts();
        }

        if (eff == null || ruleBoxes.isEmpty()) return;
        int top = ruleAreaTop(eff) + RULE_LABEL_H;
        int w = panelW - 2 * UP_PAD - (count > visible ? 8 : 0);
        for (int k = 0; k < ruleBoxes.size(); k++) {
            EditBox box = ruleBoxes.get(k);
            box.setX(panelX + UP_PAD);
            box.setY(top + k * RULE_H);
            box.setWidth(w);
        }
    }

    private void reloadRuleTexts() {
        if (ruleBoxPanel == null) return;
        suppressRuleEvents = true;
        for (int k = 0; k < ruleBoxes.size(); k++) {
            EditBox box = ruleBoxes.get(k);
            box.setValue(ruleText(ruleBoxPanel, ruleScroll + k));
            updateRuleColor(box);
        }
        suppressRuleEvents = false;
    }

    private void updateRuleColor(EditBox box) {
        String text = box.getValue();
        boolean bad = !text.isBlank() && VoidConfigHelper.parseRule(text).isEmpty();
        box.setTextColor(bad ? C_RULE_BAD : C_RULE_OK);
    }

    private void onRuleEdited(int slot, String text) {
        if (ruleBoxPanel == null || slot >= ruleBoxes.size()) return;
        updateRuleColor(ruleBoxes.get(slot));
        int index = ruleScroll + slot;
        if (ruleBoxPanel == Panel.VOID) {
            PacketDistributor.sendToServer(new CPacketVoidConfig(CPacketVoidConfig.SET_RULE, index, text));
        } else {
            PacketDistributor.sendToServer(new CPacketMagnetConfig(CPacketMagnetConfig.SET_RULE, index, text));
        }
    }

    private void setRuleScroll(int value) {
        int max = Math.max(0, ruleCount(ruleBoxPanel) - ruleBoxes.size());
        int v = Math.max(0, Math.min(max, value));
        if (v == ruleScroll) return;
        ruleScroll = v;
        reloadRuleTexts();
    }

    private static final int RULE_TRACK_W = 6;
    private boolean draggingRuleScroll = false;

    private boolean ruleNeedsScroll() {
        Panel p = effectivePanel();
        return p != null && !ruleBoxes.isEmpty() && ruleCount(p) > ruleBoxes.size();
    }

    private int ruleTrackX() {
        return panelX + panelW - UP_PAD - RULE_TRACK_W;
    }

    private int ruleTrackY() {
        return ruleAreaTop(effectivePanel()) + RULE_LABEL_H;
    }

    private int ruleTrackH() {
        return ruleBoxes.size() * RULE_H - 2;
    }

    private int ruleThumbH() {
        return Math.max(8, ruleTrackH() * ruleBoxes.size() / Math.max(1, ruleCount(effectivePanel())));
    }

    private boolean inRuleTrack(double mx, double my) {
        return ruleNeedsScroll() && in(mx, my, ruleTrackX(), ruleTrackY(), RULE_TRACK_W, ruleTrackH());
    }

    /** Moves the thumb to where the mouse is, while the scrollbar is being dragged. */
    private void dragRuleScrollTo(double my) {
        int max = ruleCount(effectivePanel()) - ruleBoxes.size();
        int room = Math.max(1, ruleTrackH() - ruleThumbH());
        double frac = (my - ruleTrackY() - ruleThumbH() / 2.0) / room;
        setRuleScroll((int) Math.round(Math.max(0.0, Math.min(1.0, frac)) * max));
    }

    private boolean inRuleArea(double mx, double my) {
        Panel p = effectivePanel();
        if (p == null || ruleBoxes.isEmpty()) return false;
        int top = ruleAreaTop(p);
        return in(mx, my, panelX, top, panelW, RULE_LABEL_H + ruleBoxes.size() * RULE_H);
    }

    private void renderRuleArea(GuiGraphics g, int mx, int my, float pt) {
        Panel p = effectivePanel();
        if (p == null || ruleBoxes.isEmpty()) return;
        int top = ruleAreaTop(p);
        g.fill(panelX + UP_PAD, top - 2, panelX + panelW - UP_PAD, top - 1, cDark);
        g.drawString(font, Component.translatable("container.gregpacks.void.rules.label"), panelX + UP_PAD, top + 2,
                cText, false);
        for (EditBox box : ruleBoxes) box.render(g, mx, my, pt);

        int count = ruleCount(p);
        if (count > ruleBoxes.size()) {
            int trackX = ruleTrackX();
            int trackY = ruleTrackY();
            int trackH = ruleTrackH();
            g.fill(trackX, trackY, trackX + RULE_TRACK_W, trackY + trackH, cSlot);
            int thumbH = ruleThumbH();
            int thumbY = trackY + (trackH - thumbH) * ruleScroll / Math.max(1, count - ruleBoxes.size());
            boolean hot = draggingRuleScroll || in(mx, my, trackX, trackY, RULE_TRACK_W, trackH);
            g.fill(trackX, thumbY, trackX + RULE_TRACK_W, thumbY + thumbH, hot ? 0xFFFFFFFF : cLight);
        }

        if (in(mx, my, panelX + UP_PAD, top, panelW - 2 * UP_PAD, RULE_LABEL_H)) {
            deferredTooltip = List.of(
                    Component.translatable("container.gregpacks.void.rules.help.title"),
                    Component.translatable("container.gregpacks.void.rules.help.case"),
                    Component.translatable("container.gregpacks.void.rules.help.item"),
                    Component.translatable("container.gregpacks.void.rules.help.tag"),
                    Component.translatable("container.gregpacks.void.rules.help.full"),
                    Component.translatable("container.gregpacks.void.rules.help.union"));
        }
    }

    private void placeUpgradeSlots() {
        int uStart = menu.getPackSlots(), uEnd = uStart + menu.getMaxUpgrades();
        for (int i = uStart; i < uEnd; i++) {
            int idx = i - uStart;
            menu.getHideableSlot(i).moveTo(
                    panelX - leftPos + UP_PAD + (idx % UP_COLS) * SS,
                    panelY - topPos + UP_PAD + (idx / UP_COLS) * SS);
        }
    }

    private void showUpgradeSlots() {
        int uStart = menu.getPackSlots(), uEnd = uStart + menu.getMaxUpgrades();
        for (int i = uStart; i < uEnd; i++) menu.getHideableSlot(i).show();
    }

    private void placeCraftSlots() {
        if (menu.getCraftingGridStart() < 0) return;
        int g0 = menu.getCraftingGridStart();
        for (int i = 0; i < 9; i++) {
            menu.getHideableSlot(g0 + i).moveTo(
                    panelX - leftPos + UP_PAD + (i % 3) * SS,
                    panelY - topPos + UP_PAD + (i / 3) * SS);
        }
        menu.getCraftingResultSlotObj().moveTo(
                panelX - leftPos + UP_PAD + 3 * SS + ARROW_GAP,
                panelY - topPos + UP_PAD + SS);
    }

    private void showCraftSlots() {
        if (menu.getCraftingGridStart() < 0) return;
        int g0 = menu.getCraftingGridStart();
        for (int i = 0; i < 9; i++) menu.getHideableSlot(g0 + i).show();
        menu.getCraftingResultSlotObj().show();
    }

    private void hideUpSlots() {
        int uStart = menu.getPackSlots(), uEnd = uStart + menu.getMaxUpgrades();
        for (int i = uStart; i < uEnd; i++) menu.getHideableSlot(i).hide();
    }

    private void hideCraftSlots() {
        if (menu.getCraftingGridStart() < 0) return;
        int g0 = menu.getCraftingGridStart();
        for (int i = 0; i < 9; i++) menu.getHideableSlot(g0 + i).hide();
        menu.getCraftingResultSlotObj().hide();
    }

    private void applyMainLayout() {
        int uStart = menu.getPackSlots(), uEnd = uStart + menu.getMaxUpgrades();

        for (int i = 0; i < uStart; i++)
            show(i, PAD + (i % COLS) * SS, PAD + 10 + (i / COLS) * SS);

        int invY = packGridBottom() + INV_BAND;
        for (int i = 0; i < 27; i++)
            show(uEnd + i, PAD + (i % 9) * SS, invY + (i / 9) * SS);

        int hotY = invY + 3 * SS + 4;
        for (int i = 0; i < 9; i++)
            show(uEnd + 27 + i, PAD + i * SS, hotY);
    }

    private void show(int i, int x, int y) {
        menu.getHideableSlot(i).moveTo(x, y);
        menu.getHideableSlot(i).show();
    }

    public int getX() {
        return getFullBoundsPx().getX();
    }

    public int getY() {
        return getFullBoundsPx().getY();
    }

    public int getBackgroundWidth() {
        return getFullBoundsPx().getWidth();
    }

    public int getBackgroundHeight() {
        return getFullBoundsPx().getHeight();
    }

    @Override
    public int getGuiLeft() {
        return getFullBoundsPx().getX();
    }

    @Override
    public int getGuiTop() {
        return getFullBoundsPx().getY();
    }

    @Override
    public int getXSize() {
        return getFullBoundsPx().getWidth();
    }

    @Override
    public int getYSize() {
        return getFullBoundsPx().getHeight();
    }

    public Rect2i getFullBoundsPx() {
        recomputeScale();

        int left = leftPos, top = topPos;
        int right = leftPos + imageWidth + BAR_GAP + BARS_W;
        int bottom = topPos + imageHeight;

        int railH = visiblePanels().size() * (RAIL_BTN + RAIL_GAP);
        left = Math.min(left, railX);
        right = Math.max(right, railX + RAIL_BTN);
        bottom = Math.max(bottom, topPos + railH);

        if (effectivePanel() != null) {
            left = Math.min(left, panelX);
            right = Math.max(right, panelX + panelW);
            bottom = Math.max(bottom, panelY + panelH);
        }

        return new Rect2i(Math.round(left * uiScale), Math.round(top * uiScale),
                Math.round((right - left) * uiScale), Math.round((bottom - top) * uiScale));
    }

    private void refreshTheme() {
        PhoenixTheme t = PhoenixTheme.current();
        cBg = t.panel.getColor();
        cDark = t.border.getColor();
        cLight = t.textDim.getColor();
        cSlot = (t.bg.getColor() & 0x00FFFFFF) | 0xFF000000;
        cText = t.text.getColor();
        cBar = (t.bg.getColor() & 0x00FFFFFF) | 0xFF000000;
    }

    private java.util.List<Component> deferredTooltip;

    @Override
    public void render(@NotNull GuiGraphics g, int rmx, int rmy, float pt) {
        recomputeScale();
        refreshTheme();

        int mx = Math.round(rmx / uiScale);
        int my = Math.round(rmy / uiScale);

        renderTransparentBackground(g);
        NeoForge.EVENT_BUS.post(new ContainerScreenEvent.Render.Background(this, g, rmx, rmy));

        deferredTooltip = null;

        g.pose().pushPose();
        g.pose().scale(uiScale, uiScale, 1f);
        renderBg(g, pt, mx, my);

        RenderSystem.disableDepthTest();
        g.pose().pushPose();
        g.pose().translate((float) leftPos, (float) topPos, 0f);
        hoveredSlot = null;
        for (Slot slot : menu.slots) {
            if (slot.isActive()) renderSlot(g, slot);
            if (slot.isActive() && isHovering(slot.x, slot.y, 16, 16, mx, my)) {
                hoveredSlot = slot;
                renderSlotHighlight(g, slot, mx, my, pt);
            }
        }
        renderLabels(g, mx, my);
        g.pose().popPose();

        renderSortButton(g, mx, my);
        renderRail(g, mx, my);
        renderPanel(g, mx, my);
        renderBars(g, mx, my);

        ItemStack carried = menu.getCarried();
        if (!carried.isEmpty()) {
            g.pose().pushPose();
            g.pose().translate(0f, 0f, 232f);
            g.renderItem(carried, mx - 8, my - 8);
            g.renderItemDecorations(font, carried, mx - 8, my - 8);
            g.pose().popPose();
        }
        g.pose().popPose();
        RenderSystem.enableDepthTest();

        g.pose().pushPose();
        g.pose().translate((float) getGuiLeft(), (float) getGuiTop(), 0f);
        NeoForge.EVENT_BUS.post(new ContainerScreenEvent.Render.Foreground(this, g, rmx, rmy));
        g.pose().popPose();

        if (deferredTooltip != null) g.renderComponentTooltip(font, deferredTooltip, rmx, rmy);
        else renderTooltip(g, rmx, rmy);
    }

    @Override
    public void mouseMoved(double rmx, double rmy) {
        super.mouseMoved(rmx / uiScale, rmy / uiScale);
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, cBg);
        bevel(g, x, y, imageWidth, imageHeight);

        int divY = y + packGridBottom() + 2;
        g.fill(x + PAD, divY, x + imageWidth - PAD, divY + 1, cDark);

        int uStart = menu.getPackSlots(), uEnd = uStart + menu.getMaxUpgrades();
        for (int i = 0; i < uEnd + 36; i++) {
            if (i >= uStart && i < uEnd) continue;
            HideableSlot s = menu.getHideableSlot(i);
            if (s.isVisible()) slotInset(g, x + s.x - 1, y + s.y - 1);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, PAD, PAD, cText, false);
        int labelY = packGridBottom() + 4;
        g.drawString(font, Component.translatable("container.inventory"), PAD, labelY, cText, false);
    }

    private int sortX() {
        return leftPos + imageWidth - PAD - SORT_W;
    }

    private int sortY() {
        return topPos + PAD - 1;
    }

    private void renderSortButton(GuiGraphics g, int mx, int my) {
        boolean hot = in(mx, my, sortX(), sortY(), SORT_W, SORT_H);
        g.fill(sortX(), sortY(), sortX() + SORT_W, sortY() + SORT_H, hot ? cLight : cSlot);
        bevel(g, sortX(), sortY(), SORT_W, SORT_H);
        g.drawString(font, "Sort", sortX() + (SORT_W - font.width("Sort")) / 2, sortY() + 1, cText, false);
        if (hot) deferredTooltip = List.of(Component.literal("Sort and merge the pack contents"));
    }

    private int railY(int index) {
        return topPos + index * (RAIL_BTN + RAIL_GAP);
    }

    private void renderRail(GuiGraphics g, int mx, int my) {
        int row = 0;
        Panel open = effectivePanel();
        for (Panel p : Panel.values()) {
            if (!isAvailable(p)) continue;
            int bx = railX, by = railY(row++);
            boolean active = p == open;
            boolean hot = in(mx, my, bx, by, RAIL_BTN, RAIL_BTN);

            g.fill(bx, by, bx + RAIL_BTN, by + RAIL_BTN, active ? cDark : (hot ? cLight : cBg));
            if (active) sunken(g, bx, by, RAIL_BTN, RAIL_BTN);
            else bevel(g, bx, by, RAIL_BTN, RAIL_BTN);

            int off = active ? 1 : 0;
            int ix = bx + (RAIL_BTN - ICON) / 2 + off, iy = by + (RAIL_BTN - ICON) / 2 + off;
            if (iconPresent(p)) {
                g.blit(p.icon, ix, iy, 0, 0, ICON, ICON, ICON, ICON);
            } else {
                g.fill(ix, iy, ix + ICON, iy + ICON, p.color);
                g.drawString(font, p.letter, ix + (ICON - font.width(p.letter)) / 2, iy + (ICON - 8) / 2,
                        0xFFFFFFFF, false);
            }

            if (hot) deferredTooltip = List.of(Component.translatable(p.langKey));
        }
    }

    private final java.util.Map<Panel, Boolean> iconCache = new java.util.EnumMap<>(Panel.class);

    private boolean iconPresent(Panel p) {
        return iconCache.computeIfAbsent(p, k -> net.minecraft.client.Minecraft.getInstance().getResourceManager()
                .getResource(k.icon).isPresent());
    }

    private Panel railButtonAt(double mx, double my) {
        int row = 0;
        for (Panel p : Panel.values()) {
            if (!isAvailable(p)) continue;
            if (in(mx, my, railX, railY(row), RAIL_BTN, RAIL_BTN)) return p;
            row++;
        }
        return null;
    }

    private void renderPanel(GuiGraphics g, int mx, int my) {
        Panel p = effectivePanel();
        if (p == null) return;
        g.fill(panelX, panelY, panelX + panelW, panelY + panelH, cBg);
        bevel(g, panelX, panelY, panelW, panelH);

        switch (p) {
            case UPGRADES -> renderUpgradesPanel(g, mx, my);
            case CRAFTING -> renderCraftPanel(g, mx, my);
            case FEEDING -> renderFeedingPanel(g, mx, my);
            case CHARGING -> renderChargePanel(g);
            case JETPACK -> renderJetpackPanel(g, mx, my);
            case MAGNET -> renderMagnetPanel(g, mx, my);
            case VOID -> renderVoidPanel(g, mx, my);
            case TOOLBELT -> renderToolbeltPanel(g, mx, my);
            case STONECUTTER -> renderStonecutterPanel(g, mx, my);
        }
        renderRuleArea(g, mx, my, 0f);
    }

    private void renderUpgradesPanel(GuiGraphics g, int mx, int my) {
        int uStart = menu.getPackSlots(), uEnd = uStart + menu.getMaxUpgrades();
        for (int i = uStart; i < uEnd; i++) {
            HideableSlot s = menu.getHideableSlot(i);
            if (s.isVisible()) slotInset(g, leftPos + s.x - 1, topPos + s.y - 1);
        }

        if (togList.isEmpty()) return;
        g.fill(panelX + UP_PAD, panelY + upGridH - 1, panelX + panelW - UP_PAD, panelY + upGridH, cDark);
        for (int k = 0; k < togList.size(); k++) {
            PackSettings.Module m = togList.get(k);
            int ty = togY(k);
            boolean on = menu.isModuleEnabled(m);
            g.drawString(font, m.label, panelX + UP_PAD, ty + 2, cText, false);
            int bx = togX();
            boolean hot = in(mx, my, bx, ty, TOG_W, TOG_H);
            g.fill(bx, ty, bx + TOG_W, ty + TOG_H, hot ? cLight : cSlot);
            bevel(g, bx, ty, TOG_W, TOG_H);
            String t = on ? "ON" : "OFF";
            g.drawString(font, t, bx + (TOG_W - font.width(t)) / 2, ty + 2, on ? 0xFF55FF55 : 0xFFFF5555, false);
            if (hot) deferredTooltip = List.of(Component.literal(m.label + (on ? " is on" : " is off")),
                    Component.literal("§7Click to switch"));
        }
    }

    private int togX() {
        return panelX + panelW - UP_PAD - TOG_W;
    }

    private int togY(int k) {
        return panelY + upGridH + 3 + k * (TOG_H + 2);
    }

    private void renderCraftPanel(GuiGraphics g, int mx, int my) {
        int g0 = menu.getCraftingGridStart();
        for (int i = 0; i < 9; i++) {
            HideableSlot s = menu.getHideableSlot(g0 + i);
            if (s.isVisible()) slotInset(g, leftPos + s.x - 1, topPos + s.y - 1);
        }
        HideableResultSlot res = menu.getCraftingResultSlotObj();
        if (res.isVisible()) slotInset(g, leftPos + res.x - 1, topPos + res.y - 1);

        int ax = panelX + UP_PAD + 3 * SS + 4;
        int ay = panelY + UP_PAD + SS + SS / 2;
        g.fill(ax, ay - 1, ax + ARROW_GAP - 12, ay + 1, cText);
        for (int k = 0; k < 4; k++) {
            g.fill(ax + ARROW_GAP - 12 + k, ay - 1 - (3 - k), ax + ARROW_GAP - 12 + k + 1, ay + 1 + (3 - k), cText);
        }

        for (int k = 0; k < 2; k++) {
            int by = k == 0 ? refillY() : clearY();
            boolean hot = in(mx, my, craftBtnX(), by, SS, SMALL + 4);
            g.fill(craftBtnX(), by, craftBtnX() + SS, by + SMALL + 4, hot ? cLight : cSlot);
            bevel(g, craftBtnX(), by, SS, SMALL + 4);
            String t = k == 0 ? "+" : "x";
            g.drawString(font, t, craftBtnX() + (SS - font.width(t)) / 2, by + 3, cText, false);
            if (hot) {
                deferredTooltip = List.of(Component.literal(k == 0 ?
                        "Refill the grid from the pack and your inventory" : "Move the grid contents into the pack"));
            }
        }

        int ty = panelY + CRAFT_TOGGLE_Y;
        g.drawString(font, Component.translatable("container.gregpacks.crafting.replace_items"), panelX + UP_PAD,
                ty + 2, cText, false);
        boolean on = menu.isReplaceItems();
        int bx = replaceBtnX();
        boolean hot = in(mx, my, bx, ty, TOG_W, TOG_H);
        g.fill(bx, ty, bx + TOG_W, ty + TOG_H, hot ? cLight : cSlot);
        bevel(g, bx, ty, TOG_W, TOG_H);
        String t = on ? "ON" : "OFF";
        g.drawString(font, t, bx + (TOG_W - font.width(t)) / 2, ty + 2, on ? 0xFF55FF55 : 0xFFFF5555, false);
        if (in(mx, my, panelX + UP_PAD, ty, panelW - 2 * UP_PAD, TOG_H)) {
            deferredTooltip = List.of(Component.translatable("container.gregpacks.crafting.replace_items"),
                    Component.translatable("container.gregpacks.crafting.tooltip.replace.1"),
                    Component.translatable("container.gregpacks.crafting.tooltip.replace.2"));
        }
    }

    private int replaceBtnX() {
        return panelX + panelW - UP_PAD - TOG_W;
    }

    private void renderFeedingPanel(GuiGraphics g, int mx, int my) {
        boolean on = menu.isModuleEnabled(PackSettings.Module.FEEDING);
        g.drawString(font, Component.translatable("container.gregpacks.feeding.state"), panelX + UP_PAD, panelY + 6,
                cText, false);
        int bx = panelX + panelW - UP_PAD - VOID_BTN_W;
        wideButton(g, bx, panelY + 4, VOID_BTN_W, on ? "On" : "Off", on ? 0xFF55FF55 : cText, 12, mx, my);
        if (in(mx, my, bx, panelY + 4, VOID_BTN_W, WIDE_H)) {
            deferredTooltip = List.of(Component.translatable("container.gregpacks.feeding.tooltip.toggle"));
        }

        int threshold = FeedingConfigHelper.getThreshold(menu.getFeedingModule());
        g.drawString(font, Component.translatable("container.gregpacks.feeding.threshold", threshold),
                panelX + UP_PAD, panelY + 28, cText, false);
        smallButton(g, smallMinusX(), panelY + 26, "-", 13, mx, my);
        smallButton(g, smallPlusX(), panelY + 26, "+", 14, mx, my);
        if (in(mx, my, panelX + UP_PAD, panelY + 26, panelW - 2 * UP_PAD, SMALL)) {
            deferredTooltip = List.of(Component.translatable("container.gregpacks.feeding.tooltip.threshold.1"),
                    Component.translatable("container.gregpacks.feeding.tooltip.threshold.2"));
        }

        ItemStack module = menu.getFeedingModule();
        int bw = MODE_BTN_W + 10;
        int bx2 = panelX + panelW - UP_PAD - bw;

        int mode = FeedingConfigHelper.getMode(module);
        g.drawString(font, "Foods:", panelX + UP_PAD, panelY + 46, cText, false);
        wideButton(g, bx2, panelY + 44, bw, new String[] { "Any", "Only match", "Not match" }[mode], cText, 15, mx,
                my);
        if (in(mx, my, panelX + UP_PAD, panelY + 44, panelW - 2 * UP_PAD, WIDE_H)) {
            deferredTooltip = List.of(Component.literal("Which foods the pack may eat"),
                    Component.literal("\u00a77Any, only those matching the tags or items below,"),
                    Component.literal("\u00a77or everything except them"));
        }

        int prio = FeedingConfigHelper.getPriority(module);
        g.drawString(font, "Prefer:", panelX + UP_PAD, panelY + 62, cText, false);
        wideButton(g, bx2, panelY + 60, bw, new String[] { "Pack order", "Smallest", "Biggest", "Saturation" }[prio],
                cText, 16, mx, my);
        if (in(mx, my, panelX + UP_PAD, panelY + 60, panelW - 2 * UP_PAD, WIDE_H)) {
            deferredTooltip = List.of(Component.literal("Which food to eat first"),
                    Component.literal("\u00a77Pack order, smallest or biggest nutrition,"),
                    Component.literal("\u00a77or most saturation"));
        }

        boolean safe = FeedingConfigHelper.isSafeOnly(module);
        g.drawString(font, "Safe foods:", panelX + UP_PAD, panelY + 78, cText, false);
        wideButton(g, bx2, panelY + 76, bw, safe ? "On" : "Off", safe ? 0xFF55FF55 : cText, 17, mx, my);
        if (in(mx, my, panelX + UP_PAD, panelY + 76, panelW - 2 * UP_PAD, WIDE_H)) {
            deferredTooltip = List.of(Component.literal("Skip foods with harmful effects"),
                    Component.literal("\u00a77Rotten flesh, spider eyes, pufferfish..."));
        }

        boolean noWaste = FeedingConfigHelper.isNoWaste(module);
        g.drawString(font, "No waste:", panelX + UP_PAD, panelY + 94, cText, false);
        wideButton(g, bx2, panelY + 92, bw, noWaste ? "On" : "Off", noWaste ? 0xFF55FF55 : cText, 18, mx, my);
        if (in(mx, my, panelX + UP_PAD, panelY + 92, panelW - 2 * UP_PAD, WIDE_H)) {
            deferredTooltip = List.of(Component.literal("Only eat food that fits"),
                    Component.literal("\u00a77Skips food that would overfill your hunger bar"));
        }

        g.fill(panelX + UP_PAD, panelY + 108, panelX + panelW - UP_PAD, panelY + 109, cDark);
        g.drawString(font, "Tags:", panelX + UP_PAD, panelY + 112, cText, false);
        if (feedTagBox != null) {
            syncFeedTagText();
            feedTagBox.render(g, mx, my, 0f);
        }
        if (in(mx, my, panelX + UP_PAD, panelY + 110, panelW - 2 * UP_PAD, 26)) {
            deferredTooltip = List.of(Component.literal("§fc:foods/fruit & !c:foods/golden"),
                    Component.literal("§7& and, | or, ! not, ( ), * any"));
        }

        g.drawString(font, "Items:", panelX + UP_PAD, panelY + 142, cText, false);
        for (int i = 0; i < FeedingConfigHelper.ITEM_SLOTS; i++) {
            int x = feedGhostX() + i * SS;
            int y = feedGhostY();
            slotInset(g, x, y);
            ItemStack f = FeedingConfigHelper.getFilterItem(module, i);
            if (!f.isEmpty()) g.renderItem(f, x + 1, y + 1);
            if (in(mx, my, x, y, SS, SS)) {
                g.fill(x + 1, y + 1, x + SS - 1, y + SS - 1, 0x40FFFFFF);
                deferredTooltip = f.isEmpty() ?
                        List.of(Component.literal("Click with an item to add it"),
                                Component.literal("\u00a77The item is not used up")) :
                        List.of(f.getHoverName(),
                                Component.literal("\u00a77Click empty-handed or right-click to clear"));
            }
        }
    }

    private void renderChargePanel(GuiGraphics g) {
        g.drawString(font, Component.translatable("container.gregpacks.charging.per_item"), panelX + UP_PAD,
                panelY + 5, cText, false);
        g.drawString(font, Component.translatable("container.gregpacks.charging.rate",
                String.format("%,d", menu.getSyncedChargeRate())), panelX + UP_PAD, panelY + 16, cText, false);
        drawSlotInsets(g, menu.getChargingSlotStart(), menu.getChargingSlots());
    }

    private void drawSlotInsets(GuiGraphics g, int start, int count) {
        if (start < 0) return;
        for (int i = 0; i < count; i++) {
            HideableSlot s = menu.getHideableSlot(start + i);
            if (s.isVisible()) slotInset(g, leftPos + s.x - 1, topPos + s.y - 1);
        }
    }

    private void renderToolbeltPanel(GuiGraphics g, int mx, int my) {
        g.drawString(font, Component.translatable("container.gregpacks.toolbelt.auto_swap"), panelX + UP_PAD,
                panelY + 6, cText, false);
        boolean on = ToolbeltConfigHelper.isAutoSwap(menu.getToolbeltModule());
        int bx = panelX + panelW - UP_PAD - TB_BTN_W;
        wideButton(g, bx, panelY + 4, TB_BTN_W, on ? "On" : "Off", on ? 0xFF55FF55 : cText, 11, mx, my);
        if (in(mx, my, panelX + UP_PAD, panelY + 4, panelW - 2 * UP_PAD, WIDE_H)) {
            deferredTooltip = List.of(Component.translatable("container.gregpacks.toolbelt.auto_swap"),
                    Component.translatable("container.gregpacks.toolbelt.tooltip.auto_swap.1"),
                    Component.translatable("container.gregpacks.toolbelt.tooltip.auto_swap.2"));
        }
        drawSlotInsets(g, menu.getToolbeltSlotStart(), ToolbeltHelper.SLOTS);
    }

    private void renderStonecutterPanel(GuiGraphics g, int mx, int my) {
        drawSlotInsets(g, menu.getStonecutterSlotStart(), 2);

        List<RecipeHolder<StonecutterRecipe>> recipes = stoneRecipes();
        stoneScroll = Math.max(0, Math.min(stoneScroll, stoneMaxScroll(recipes.size())));
        for (int cell = 0; cell < STONE_COLS * STONE_ROWS; cell++) {
            int index = stoneScroll * STONE_COLS + cell;
            int x = stoneCellX(cell), y = stoneCellY(cell);
            if (index >= recipes.size()) {
                slotInset(g, x, y);
                continue;
            }
            ItemStack made = recipes.get(index).value().getResultItem(minecraft.level.registryAccess());
            boolean picked = index == menu.getStonecutterPick();
            boolean hot = in(mx, my, x, y, SS, SS);
            g.fill(x, y, x + SS, y + SS, picked ? cDark : (hot ? cLight : cSlot));
            if (picked) sunken(g, x, y, SS, SS);
            else bevel(g, x, y, SS, SS);
            g.renderItem(made, x + 1, y + 1);
            g.renderItemDecorations(font, made, x + 1, y + 1);
            if (hot) deferredTooltip = List.of(made.getHoverName());
        }

        // how far down the list the grid is, when it does not all fit
        if (stoneMaxScroll(recipes.size()) > 0) {
            String more = (stoneScroll + 1) + "/" + (stoneMaxScroll(recipes.size()) + 1);
            g.drawString(font, more, panelX + (panelW - font.width(more)) / 2, panelY + UP_PAD + 5, cText, false);
        }

        int ty = panelY + STONE_TOGGLE_Y;
        g.drawString(font, Component.translatable("container.gregpacks.stonecutting.refill"), panelX + UP_PAD,
                ty + 2, cText, false);
        boolean on = menu.isStonecutterRefill();
        int bx = panelX + panelW - UP_PAD - TOG_W;
        g.fill(bx, ty, bx + TOG_W, ty + TOG_H, in(mx, my, bx, ty, TOG_W, TOG_H) ? cLight : cSlot);
        bevel(g, bx, ty, TOG_W, TOG_H);
        String text = on ? "ON" : "OFF";
        g.drawString(font, text, bx + (TOG_W - font.width(text)) / 2, ty + 2, on ? 0xFF55FF55 : 0xFFFF5555, false);
        if (in(mx, my, panelX + UP_PAD, ty, panelW - 2 * UP_PAD, TOG_H)) {
            deferredTooltip = List.of(Component.translatable("container.gregpacks.stonecutting.tooltip.refill"));
        }
    }

    private List<RecipeHolder<StonecutterRecipe>> stoneRecipes() {
        return minecraft == null || minecraft.level == null ? List.of() : menu.getStonecutterRecipes(minecraft.level);
    }

    private static int stoneMaxScroll(int recipes) {
        return Math.max(0, (recipes + STONE_COLS - 1) / STONE_COLS - STONE_ROWS);
    }

    private int stoneCellX(int cell) {
        return panelX + UP_PAD + (cell % STONE_COLS) * SS;
    }

    private int stoneCellY(int cell) {
        return panelY + STONE_LIST_Y + (cell / STONE_COLS) * SS;
    }

    private boolean clickStonecutterPanel(double mx, double my) {
        if (minecraft == null || minecraft.gameMode == null) return false;
        if (in(mx, my, panelX + panelW - UP_PAD - TOG_W, panelY + STONE_TOGGLE_Y, TOG_W, TOG_H)) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, OmniPackMenu.BUTTON_TOGGLE_STONE_REFILL);
            return true;
        }
        int recipes = stoneRecipes().size();
        for (int cell = 0; cell < STONE_COLS * STONE_ROWS; cell++) {
            int index = stoneScroll * STONE_COLS + cell;
            if (index >= recipes || !in(mx, my, stoneCellX(cell), stoneCellY(cell), SS, SS)) continue;
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, OmniPackMenu.BUTTON_STONE_RECIPE + index);
            return true;
        }
        return false;
    }

    private void renderVoidPanel(GuiGraphics g, int mx, int my) {
        ItemStack module = menu.getVoidModule();

        g.drawString(font, Component.translatable("container.gregpacks.void.state"), panelX + UP_PAD, panelY + 6,
                cText, false);
        boolean on = VoidConfigHelper.isOn(module);
        int bx = panelX + panelW - UP_PAD - VOID_BTN_W;
        wideButton(g, bx, panelY + 4, VOID_BTN_W, Component.translatable(on ? "container.gregpacks.void.on" :
                "container.gregpacks.void.off").getString(), on ? 0xFF55FF55 : cText, 8, mx, my);
        if (in(mx, my, bx, panelY + 4, VOID_BTN_W, WIDE_H)) {
            deferredTooltip = List.of(Component.translatable("container.gregpacks.void.tooltip.toggle"));
        }

        if (menu.hasVoid2()) {
            boolean inverse = VoidConfigHelper.isInverse(module);
            g.drawString(font, Component.translatable("container.gregpacks.void.mode"), panelX + UP_PAD,
                    panelY + 24, cText, false);
            int mxx = panelX + panelW - UP_PAD - VOID_MODE_W;
            wideButton(g, mxx, panelY + 22, VOID_MODE_W, Component.translatable(inverse ?
                    "container.gregpacks.void.inverse" : "container.gregpacks.void.normal").getString(), cText, 9, mx,
                    my);
            if (in(mx, my, mxx, panelY + 22, VOID_MODE_W, WIDE_H)) {
                deferredTooltip = List.of(Component.translatable(inverse ? "container.gregpacks.void.tooltip.inverse" :
                        "container.gregpacks.void.tooltip.normal"));
            }
        }

        int cols = voidCols();
        for (int i = 0; i < menu.getVoidSlots(); i++) {
            int x = voidGridX() + (i % cols) * SS;
            int y = voidGridY() + (i / cols) * SS;
            slotInset(g, x, y);
            ItemStack f = VoidConfigHelper.getFilterItem(module, i);
            if (!f.isEmpty()) g.renderItem(f, x + 1, y + 1);
            if (in(mx, my, x, y, SS, SS)) {
                g.fill(x + 1, y + 1, x + SS - 1, y + SS - 1, 0x40FFFFFF);
                deferredTooltip = f.isEmpty() ?
                        List.of(Component.translatable("container.gregpacks.void.tooltip.add")) :
                        List.of(f.getHoverName(), Component.translatable("container.gregpacks.void.tooltip.clear"));
            }
        }
    }

    private int craftBtnX() {
        return panelX + UP_PAD + 3 * SS + ARROW_GAP;
    }

    private int refillY() {
        return panelY + UP_PAD + 2;
    }

    private int clearY() {
        return panelY + UP_PAD + 2 * SS + 2;
    }

    private EditBox feedTagBox;

    private int feedGhostX() {
        return panelX + UP_PAD;
    }

    private int feedGhostY() {
        return panelY + 152;
    }

    private void syncFeedTagText() {
        if (feedTagBox == null || feedTagBox.isFocused()) return;
        String want = FeedingConfigHelper.getTags(menu.getFeedingModule());
        if (!feedTagBox.getValue().equals(want)) {
            suppressRuleEvents = true;
            feedTagBox.setValue(want);
            suppressRuleEvents = false;
        }
    }

    private void updateFeedTagColor() {
        String text = feedTagBox.getValue();
        boolean bad = !text.isBlank() && TagExpression.parse(text).isEmpty();
        feedTagBox.setTextColor(bad ? C_RULE_BAD : C_RULE_OK);
    }

    private void syncFeedTagBox(Panel eff) {
        if (font == null) return;
        if (eff != Panel.FEEDING) {
            if (feedTagBox != null) {
                removeWidget(feedTagBox);
                feedTagBox = null;
            }
            return;
        }
        if (feedTagBox == null) {
            feedTagBox = new EditBox(font, 0, 0, 100, RULE_BOX_H, Component.empty());
            feedTagBox.setMaxLength(TagExpression.MAX_LENGTH);
            feedTagBox.setHint(Component.literal("c:foods/fruit & !c:foods/golden").withStyle(
                    net.minecraft.ChatFormatting.DARK_GRAY));
            feedTagBox.setResponder(text -> {
                if (suppressRuleEvents) return;
                updateFeedTagColor();
                PacketDistributor.sendToServer(new CPacketFeedingConfig(CPacketFeedingConfig.SET_TAGS, 0, text));
            });
            addWidget(feedTagBox);
            suppressRuleEvents = true;
            feedTagBox.setValue(FeedingConfigHelper.getTags(menu.getFeedingModule()));
            suppressRuleEvents = false;
            updateFeedTagColor();
        }
        feedTagBox.setX(panelX + UP_PAD);
        feedTagBox.setY(panelY + 124);
        feedTagBox.setWidth(panelW - 2 * UP_PAD);
    }

    private int smallMinusX() {
        return panelX + panelW - UP_PAD - 22;
    }

    private int smallPlusX() {
        return panelX + panelW - UP_PAD - 10;
    }

    private void renderJetpackPanel(GuiGraphics g, int mx, int my) {
        g.drawString(font, "Speed: " + menu.getJetpackSpeed(), panelX + UP_PAD, panelY + 6, cText, false);
        smallButton(g, smallMinusX(), panelY + 4, "-", 0, mx, my);
        smallButton(g, smallPlusX(), panelY + 4, "+", 1, mx, my);

        g.drawString(font, "Thrust: " + menu.getJetpackThrust(), panelX + UP_PAD, panelY + 24, cText, false);
        smallButton(g, smallMinusX(), panelY + 22, "-", 2, mx, my);
        smallButton(g, smallPlusX(), panelY + 22, "+", 3, mx, my);
    }

    private int ghostX() {
        return panelX + (panelW - 3 * SS) / 2;
    }

    private int ghostY() {
        return panelY + MAGNET_GRID_Y;
    }

    private void renderMagnetPanel(GuiGraphics g, int mx, int my) {
        ItemStack module = menu.getMagnetModule();
        int maxRange = PhoenixConfigs.INSTANCE.ModuleValues.magnetModule2Radius;

        g.drawString(font, "Range: " + MagnetConfigHelper.getRange(module, maxRange), panelX + UP_PAD, panelY + 6,
                cText, false);
        smallButton(g, smallMinusX(), panelY + 4, "-", 4, mx, my);
        smallButton(g, smallPlusX(), panelY + 4, "+", 5, mx, my);

        boolean on = MagnetConfigHelper.isFilterOn(module);
        g.drawString(font, "Filter:", panelX + UP_PAD, panelY + 24, cText, false);
        wideButton(g, panelX + panelW - UP_PAD - FILTER_BTN_W, panelY + 22, FILTER_BTN_W, on ? "On" : "Off",
                on ? 0xFF55FF55 : cText, 6, mx, my);

        boolean whitelist = MagnetConfigHelper.isWhitelist(module);
        g.drawString(font, "Mode:", panelX + UP_PAD, panelY + 42, cText, false);
        wideButton(g, panelX + panelW - UP_PAD - MODE_BTN_W, panelY + 40, MODE_BTN_W,
                whitelist ? "Whitelist" : "Blacklist", cText, 7, mx, my);

        for (int i = 0; i < MagnetConfigHelper.FILTER_SLOTS; i++) {
            int x = ghostX() + (i % 3) * SS;
            int y = ghostY() + (i / 3) * SS;
            slotInset(g, x, y);
            ItemStack f = MagnetConfigHelper.getFilterItem(module, i);
            if (!f.isEmpty()) g.renderItem(f, x + 1, y + 1);
            if (in(mx, my, x, y, SS, SS)) {
                g.fill(x + 1, y + 1, x + SS - 1, y + SS - 1, 0x40FFFFFF);
                deferredTooltip = f.isEmpty() ?
                        List.of(Component.literal("Click with an item to add it to the filter")) :
                        List.of(f.getHoverName(), Component.literal("§7Click empty-handed or right-click to clear"));
            }
        }
    }

    private boolean pressed(int id) {
        return pressedId == id && System.currentTimeMillis() < pressedUntil;
    }

    private void smallButton(GuiGraphics g, int x, int y, String label, int id, int mx, int my) {
        boolean pr = pressed(id);
        boolean hot = in(mx, my, x, y, SMALL, SMALL);
        g.fill(x, y, x + SMALL, y + SMALL, pr ? cDark : (hot ? cLight : cSlot));
        if (pr) sunken(g, x, y, SMALL, SMALL);
        else bevel(g, x, y, SMALL, SMALL);
        g.drawString(font, label, x + (label.equals("+") ? 2 : 3), y + (pr ? 2 : 1), cText, false);
    }

    private void wideButton(GuiGraphics g, int x, int y, int w, String label, int color, int id, int mx, int my) {
        boolean pr = pressed(id);
        boolean hot = in(mx, my, x, y, w, WIDE_H);
        g.fill(x, y, x + w, y + WIDE_H, pr ? cDark : (hot ? cLight : cSlot));
        if (pr) sunken(g, x, y, w, WIDE_H);
        else bevel(g, x, y, w, WIDE_H);
        g.drawString(font, label, x + (w - font.width(label)) / 2, y + (WIDE_H - 8) / 2 + (pr ? 1 : 0), color, false);
    }

    private void renderBars(GuiGraphics g, int mx, int my) {
        int frameX = leftPos + imageWidth + BAR_GAP;
        g.fill(frameX, topPos, frameX + BARS_W, topPos + imageHeight, cBg);
        bevel(g, frameX, topPos, BARS_W, imageHeight);

        int bx1 = frameX + BAR_FRAME;
        int bx2 = bx1 + BAR_W + BAR_SEP;
        int by = topPos + BAR_FRAME;
        int bh = imageHeight - 2 * BAR_FRAME;

        bar(g, bx1, by, BAR_W, bh);
        int amt = menu.getSyncedFluidAmount(), cap = menu.getSyncedFluidCapacity();
        if (amt > 0 && cap > 0) {
            int fh = (int) ((float) amt / cap * (bh - 2));
            renderFluidFill(g, bx1 + 1, by + bh - 1 - fh, BAR_W - 2, fh, menu.getSyncedFluid());
        }
        barTicks(g, bx1, by, bh);
        if (mx >= bx1 && mx < bx1 + BAR_W && my >= by && my < by + bh) {
            Fluid fl = menu.getSyncedFluid();
            String nm = fl != null ? fl.getFluidType().getDescription().getString() : "Empty";
            deferredTooltip = java.util.List.of(
                    Component.literal("§bFluid: " + nm),
                    Component.literal(amt + " / " + cap + " mB"),
                    Component.literal("§7Left-click to fill, Right-click to drain"));
        }

        bar(g, bx2, by, BAR_W, bh);
        long eu = menu.getSyncedEU(), euMax = menu.getSyncedMaxEU();
        if (eu > 0 && euMax > 0) {
            int fh = (int) ((float) eu / euMax * (bh - 2));
            g.fill(bx2 + 1, by + bh - 1 - fh, bx2 + BAR_W - 1, by + bh - 1, C_EU);
        }
        barTicks(g, bx2, by, bh);
        if (mx >= bx2 && mx < bx2 + BAR_W && my >= by && my < by + bh) {
            deferredTooltip = java.util.List.of(
                    Component.literal("§6Energy (EU)"),
                    Component.literal(eu + " / " + euMax + " EU"));
        }
    }

    // the fluid's own animated texture, tiled up from the bottom of the bar (ported from upstream GregPacks)
    private void renderFluidFill(GuiGraphics g, int x, int top, int w, int h, Fluid fluid) {
        if (h <= 0) return;
        IClientFluidTypeExtensions ext = fluid == null ? null :
                IClientFluidTypeExtensions.of(fluid.getFluidType());
        ResourceLocation still = ext == null ? null : ext.getStillTexture();
        if (still == null) {
            g.fill(x, top, x + w, top + h, C_FLUID);
            return;
        }
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(still);
        int tint = ext.getTintColor();
        int bottom = top + h;

        // scissor ignores the pose, so apply the UI scale by hand
        g.enableScissor(Math.round(x * uiScale), Math.round(top * uiScale), Math.round((x + w) * uiScale),
                Math.round(bottom * uiScale));
        g.setColor((tint >> 16 & 0xFF) / 255f, (tint >> 8 & 0xFF) / 255f, (tint & 0xFF) / 255f, 1f);
        for (int y = bottom - 16; y > top - 16; y -= 16) g.blit(x, y, 0, w, 16, sprite);
        g.setColor(1f, 1f, 1f, 1f);
        g.disableScissor();
    }

    // quarter marks, drawn over the fill
    private void barTicks(GuiGraphics g, int x, int y, int h) {
        for (int i = 1; i < 4; i++) {
            int ty = y + h * i / 4;
            g.fill(x + BAR_W - 5, ty, x + BAR_W - 1, ty + 1, cLight);
        }
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void press(int id) {
        pressedId = id;
        pressedUntil = System.currentTimeMillis() + 100;
    }

    @Override
    public boolean mouseClicked(double rmx, double rmy, int btn) {
        double mx = rmx / uiScale;
        double my = rmy / uiScale;

        if (feedTagBox != null) {
            boolean over = in(mx, my, feedTagBox.getX(), feedTagBox.getY(), feedTagBox.getWidth(),
                    feedTagBox.getHeight());
            if (over && btn == 0) {
                setFocused(feedTagBox);
                feedTagBox.setFocused(true);
                feedTagBox.mouseClicked(mx, my, btn);
                return true;
            }
            if (feedTagBox.isFocused()) feedTagBox.setFocused(false);
        }

        if (btn == 0 && inRuleTrack(mx, my)) {
            draggingRuleScroll = true;
            dragRuleScrollTo(my);
            return true;
        }

        if (btn == 0) {
            Panel railHit = railButtonAt(mx, my);
            if (railHit != null) {
                selected = effectivePanel() == railHit ? null : railHit;
                lastSelected = selected;
                layoutPanels();
                return true;
            }

            if (in(mx, my, sortX(), sortY(), SORT_W, SORT_H)) {
                PacketDistributor.sendToServer(new CPacketPackAction(PackActions.SORT));
                return true;
            }
        }

        Panel open = effectivePanel();

        if (open == Panel.UPGRADES && btn == 0) {
            for (int k = 0; k < togList.size(); k++) {
                if (in(mx, my, togX(), togY(k), TOG_W, TOG_H)) {
                    PacketDistributor.sendToServer(new CPacketPackAction(PackActions.TOGGLE, togList.get(k).ordinal()));
                    return true;
                }
            }
        }

        if (open == Panel.CRAFTING && btn == 0) {
            if (in(mx, my, craftBtnX(), refillY(), SS, SMALL + 4)) {
                PacketDistributor.sendToServer(new CPacketPackAction(PackActions.CRAFT_REFILL));
                return true;
            }
            if (in(mx, my, craftBtnX(), clearY(), SS, SMALL + 4)) {
                PacketDistributor.sendToServer(new CPacketPackAction(PackActions.CRAFT_CLEAR));
                return true;
            }
        }

        if (open == Panel.STONECUTTER && btn == 0 && clickStonecutterPanel(mx, my)) return true;

        if (open == Panel.JETPACK && btn == 0) {
            int[][] spots = { { smallMinusX(), panelY + 4 }, { smallPlusX(), panelY + 4 },
                    { smallMinusX(), panelY + 22 }, { smallPlusX(), panelY + 22 } };
            for (int i = 0; i < 4; i++) {
                if (in(mx, my, spots[i][0], spots[i][1], SMALL, SMALL)) {
                    PacketDistributor.sendToServer(new CPacketJetpackConfig(i < 2, i % 2 == 0 ? -1 : 1));
                    press(i);
                    return true;
                }
            }
        }

        if (open == Panel.CRAFTING && btn == 0 &&
                in(mx, my, replaceBtnX(), panelY + CRAFT_TOGGLE_Y, TOG_W, TOG_H) && minecraft != null &&
                minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, OmniPackMenu.BUTTON_TOGGLE_REPLACE);
            return true;
        }

        if (open == Panel.FEEDING) {
            if (in(mx, my, panelX + panelW - UP_PAD - VOID_BTN_W, panelY + 4, VOID_BTN_W, WIDE_H)) {
                PacketDistributor.sendToServer(new CPacketPackAction(PackActions.TOGGLE,
                        PackSettings.Module.FEEDING.ordinal()));
                press(12);
                return true;
            }
            if (btn == 0 || btn == 1) {
                for (int i = 0; i < FeedingConfigHelper.ITEM_SLOTS; i++) {
                    if (in(mx, my, feedGhostX() + i * SS, feedGhostY(), SS, SS)) {
                        boolean set = btn == 0 && !menu.getCarried().isEmpty();
                        PacketDistributor.sendToServer(new CPacketFeedingConfig(
                                set ? CPacketFeedingConfig.SET_ITEM : CPacketFeedingConfig.CLEAR_ITEM, i, ""));
                        return true;
                    }
                }
            }
            if (btn != 0) return super.mouseClicked(mx, my, btn);
            int fbw = MODE_BTN_W + 10;
            int fbx = panelX + panelW - UP_PAD - fbw;
            int[] fy = { 44, 60, 76, 92 };
            int[] fact = { CPacketFeedingConfig.MODE, CPacketFeedingConfig.PRIORITY, CPacketFeedingConfig.SAFE,
                    CPacketFeedingConfig.NO_WASTE };
            for (int k = 0; k < fy.length; k++) {
                if (in(mx, my, fbx, panelY + fy[k], fbw, WIDE_H)) {
                    PacketDistributor.sendToServer(new CPacketFeedingConfig(fact[k], 0, ""));
                    press(15 + k);
                    return true;
                }
            }
            if (in(mx, my, smallMinusX(), panelY + 26, SMALL, SMALL)) {
                PacketDistributor.sendToServer(new CPacketFeedingConfig(-1));
                press(13);
                return true;
            }
            if (in(mx, my, smallPlusX(), panelY + 26, SMALL, SMALL)) {
                PacketDistributor.sendToServer(new CPacketFeedingConfig(1));
                press(14);
                return true;
            }
        }

        if (open == Panel.TOOLBELT && btn == 0 &&
                in(mx, my, panelX + panelW - UP_PAD - TB_BTN_W, panelY + 4, TB_BTN_W, WIDE_H)) {
            PacketDistributor.sendToServer(new CPacketToolbeltConfig(CPacketToolbeltConfig.TOGGLE_AUTO_SWAP));
            press(11);
            return true;
        }

        if (open == Panel.VOID) {
            if (btn == 0) {
                if (in(mx, my, panelX + panelW - UP_PAD - VOID_BTN_W, panelY + 4, VOID_BTN_W, WIDE_H)) {
                    PacketDistributor.sendToServer(new CPacketVoidConfig(CPacketVoidConfig.TOGGLE_ON, 0));
                    press(8);
                    return true;
                }
                if (menu.hasVoid2() &&
                        in(mx, my, panelX + panelW - UP_PAD - VOID_MODE_W, panelY + 22, VOID_MODE_W, WIDE_H)) {
                    PacketDistributor.sendToServer(new CPacketVoidConfig(CPacketVoidConfig.TOGGLE_INVERSE, 0));
                    press(9);
                    return true;
                }
            }
            if (btn == 0 || btn == 1) {
                int cols = voidCols();
                for (int i = 0; i < menu.getVoidSlots(); i++) {
                    int x = voidGridX() + (i % cols) * SS;
                    int y = voidGridY() + (i / cols) * SS;
                    if (in(mx, my, x, y, SS, SS)) {
                        boolean set = btn == 0 && !menu.getCarried().isEmpty();
                        PacketDistributor.sendToServer(new CPacketVoidConfig(
                                set ? CPacketVoidConfig.SET_SLOT : CPacketVoidConfig.CLEAR_SLOT, i));
                        return true;
                    }
                }
            }
        }

        if (open == Panel.MAGNET) {
            if (btn == 0) {
                if (in(mx, my, smallMinusX(), panelY + 4, SMALL, SMALL)) {
                    sendMagnet(CPacketMagnetConfig.RANGE, -1, 4);
                    return true;
                }
                if (in(mx, my, smallPlusX(), panelY + 4, SMALL, SMALL)) {
                    sendMagnet(CPacketMagnetConfig.RANGE, 1, 5);
                    return true;
                }
                if (in(mx, my, panelX + panelW - UP_PAD - FILTER_BTN_W, panelY + 22, FILTER_BTN_W, WIDE_H)) {
                    sendMagnet(CPacketMagnetConfig.TOGGLE_FILTER, 0, 6);
                    return true;
                }
                if (in(mx, my, panelX + panelW - UP_PAD - MODE_BTN_W, panelY + 40, MODE_BTN_W, WIDE_H)) {
                    sendMagnet(CPacketMagnetConfig.TOGGLE_MODE, 0, 7);
                    return true;
                }
            }
            if (btn == 0 || btn == 1) {
                for (int i = 0; i < MagnetConfigHelper.FILTER_SLOTS; i++) {
                    int x = ghostX() + (i % 3) * SS;
                    int y = ghostY() + (i / 3) * SS;
                    if (in(mx, my, x, y, SS, SS)) {
                        boolean set = btn == 0 && !menu.getCarried().isEmpty();
                        sendMagnet(set ? CPacketMagnetConfig.SET_SLOT : CPacketMagnetConfig.CLEAR_SLOT, i, -1);
                        return true;
                    }
                }
            }
        }

        int bx1 = leftPos + imageWidth + BAR_GAP + BAR_FRAME;
        if (mx >= bx1 && mx < bx1 + BAR_W && my >= topPos + BAR_FRAME && my < topPos + imageHeight - BAR_FRAME) {
            if (btn == 0 || btn == 1) {
                PacketDistributor.sendToServer(new CPacketFluidInteract(btn == 0));
                return true;
            }
        }

        return super.mouseClicked(mx, my, btn);
    }

    private void sendMagnet(int action, int value, int pressedButton) {
        PacketDistributor.sendToServer(new CPacketMagnetConfig(action, value));
        if (pressedButton >= 0) press(pressedButton);
    }

    @Override
    public boolean mouseScrolled(double rmx, double rmy, double scrollX, double scrollY) {
        double mx = rmx / uiScale;
        double my = rmy / uiScale;
        if (effectivePanel() == Panel.STONECUTTER && in(mx, my, panelX, panelY, panelW, panelH)) {
            // clamped when drawn
            stoneScroll = Math.max(0, stoneScroll + (scrollY > 0 ? -1 : 1));
            return true;
        }
        if (inRuleArea(mx, my)) {
            setRuleScroll(ruleScroll + (scrollY > 0 ? -1 : 1));
            return true;
        }
        return super.mouseScrolled(mx, my, scrollX, scrollY);
    }

    /** While a pattern field has focus, typing goes to it: otherwise the E key would close the screen. */
    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (feedTagBox != null && feedTagBox.isFocused()) {
            if (key == 256) {
                feedTagBox.setFocused(false);
                setFocused(null);
                return true;
            }
            feedTagBox.keyPressed(key, scanCode, modifiers);
            return true;
        }
        for (EditBox box : ruleBoxes) {
            if (box.isFocused() && box.canConsumeInput()) {
                if (key == 256) { // escape leaves the field
                    box.setFocused(false);
                    setFocused(null);
                    return true;
                }
                box.keyPressed(key, scanCode, modifiers);
                return true;
            }
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (feedTagBox != null && feedTagBox.isFocused()) return feedTagBox.charTyped(codePoint, modifiers);
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean mouseDragged(double rmx, double rmy, int button, double dragX, double dragY) {
        if (draggingRuleScroll) {
            dragRuleScrollTo(rmy / uiScale);
            return true;
        }
        return super.mouseDragged(rmx / uiScale, rmy / uiScale, button, dragX / uiScale, dragY / uiScale);
    }

    @Override
    public boolean mouseReleased(double rmx, double rmy, int button) {
        draggingRuleScroll = false;
        return super.mouseReleased(rmx / uiScale, rmy / uiScale, button);
    }

    @Override
    protected boolean hasClickedOutside(double mx, double my, int guiLeft, int guiTop, int mouseButton) {
        int bx1 = guiLeft + imageWidth + BAR_GAP;
        int bx2 = bx1 + BARS_W;
        if (mx >= bx1 && mx <= bx2 && my >= guiTop && my < guiTop + imageHeight) return false;

        int railH = visiblePanels().size() * (RAIL_BTN + RAIL_GAP);
        if (in(mx, my, railX, guiTop, RAIL_BTN, railH)) return false;
        if (effectivePanel() != null && in(mx, my, panelX, panelY, panelW, panelH)) return false;

        return super.hasClickedOutside(mx, my, guiLeft, guiTop, mouseButton);
    }

    private void bevel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + 1, cDark);
        g.fill(x, y, x + 1, y + h, cDark);
        g.fill(x, y + h - 1, x + w, y + h, cLight);
        g.fill(x + w - 1, y, x + w, y + h, cLight);
    }

    private void sunken(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + 1, cLight);
        g.fill(x, y, x + 1, y + h, cLight);
        g.fill(x, y + h - 1, x + w, y + h, cDark);
        g.fill(x + w - 1, y, x + w, y + h, cDark);
    }

    private void slotInset(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + SS, y + 1, cDark);
        g.fill(x, y, x + 1, y + SS, cDark);
        g.fill(x, y + SS - 1, x + SS, y + SS, cLight);
        g.fill(x + SS - 1, y, x + SS, y + SS, cLight);
        g.fill(x + 1, y + 1, x + SS - 1, y + SS - 1, cSlot);
    }

    private void bar(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, cBar);
        bevel(g, x, y, w, h);
    }
}
