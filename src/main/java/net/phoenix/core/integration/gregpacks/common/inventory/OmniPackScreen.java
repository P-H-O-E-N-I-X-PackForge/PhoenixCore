package net.phoenix.core.integration.gregpacks.common.inventory;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import net.phoenix.core.configs.PhoenixConfigs;
import net.phoenix.core.integration.gregpacks.common.PackActions;
import net.phoenix.core.integration.gregpacks.common.upgrade.UpgradeEffects;
import net.phoenix.core.integration.gregpacks.common.util.MagnetConfigHelper;
import net.phoenix.core.integration.gregpacks.common.util.PackSettings;
import net.phoenix.core.integration.gregpacks.network.CPacketFluidInteract;
import net.phoenix.core.integration.gregpacks.network.CPacketJetpackConfig;
import net.phoenix.core.integration.gregpacks.network.CPacketMagnetConfig;
import net.phoenix.core.integration.gregpacks.network.CPacketPackAction;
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

    private static final int SORT_W = 26, SORT_H = 10;

    private static final int RAIL_BTN = 20;
    private static final int RAIL_GAP = 2;
    private static final int ICON = 16;
    private static final int POPUP_GAP = 4;
    private static final int UP_COLS = 2;
    private static final int UP_PAD = 6;
    private static final int ARROW_GAP = 24;
    private static final int CRAFT_W = UP_PAD + 3 * SS + ARROW_GAP + SS + UP_PAD;
    private static final int CRAFT_H = UP_PAD + 3 * SS + UP_PAD;
    private static final int UPGRADE_W = 100;
    private static final int JETPACK_W = 96, JETPACK_H = 44;
    private static final int MAGNET_W = 100, MAGNET_H = 120;
    private static final int MAGNET_GRID_Y = 60;
    private static final int MAX_PANEL_W = 108;
    private static final int SMALL = 10;
    private static final int WIDE_H = 12;
    private static final int TOG_W = 30, TOG_H = 12;
    private static final int FILTER_BTN_W = 40, MODE_BTN_W = 52;

    private enum Panel {

        UPGRADES("container.gregpacks.tab.upgrades", "U", 0xFF3B6FD4),
        CRAFTING("container.gregpacks.tab.crafting", "C", 0xFF8A5A2B),
        JETPACK("container.gregpacks.tab.jetpack", "J", 0xFFC0392B),
        MAGNET("container.gregpacks.tab.magnet", "M", 0xFF7A3FBF);

        final String langKey;
        final String letter;
        final int color;

        Panel(String langKey, String letter, int color) {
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
        int neededW = imageWidth + BAR_GAP + BAR_W + BAR_SEP + BAR_W + 40;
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
            case JETPACK -> menu.hasPackItem() && menu.hasJetpack2();
            case MAGNET -> menu.hasMagnet2();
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
        if (eff.totalEnergyStorage > 0) togList.add(PackSettings.Module.CHARGING);
    }

    private int[] panelSize(Panel p) {
        return switch (p) {
            case UPGRADES -> {
                int rows = (int) Math.ceil(menu.getMaxUpgrades() / (double) UP_COLS);
                upGridH = UP_PAD + rows * SS + UP_PAD;
                yield new int[] { UPGRADE_W, upGridH + (togList.isEmpty() ? 0 : 3 + togList.size() * (TOG_H + 2) + 4) };
            }
            case CRAFTING -> new int[] { CRAFT_W, CRAFT_H };
            case JETPACK -> new int[] { JETPACK_W, JETPACK_H };
            case MAGNET -> new int[] { MAGNET_W, MAGNET_H };
        };
    }

    private void layoutPanels() {
        refreshToggles();
        Panel eff = effectivePanel();

        railLeft = leftPos - POPUP_GAP - RAIL_BTN - POPUP_GAP - MAX_PANEL_W >= 2;
        railX = railLeft ? leftPos - POPUP_GAP - RAIL_BTN :
                leftPos + imageWidth + BAR_GAP + 2 * BAR_W + BAR_SEP + POPUP_GAP;

        if (eff != null) {
            int[] size = panelSize(eff);
            panelW = size[0];
            panelH = size[1];
            panelY = topPos;
            panelX = railLeft ? railX - POPUP_GAP - panelW : railX + RAIL_BTN + POPUP_GAP;
        }

        if (eff == Panel.UPGRADES) placeUpgradeSlots();
        if (eff == Panel.CRAFTING) placeCraftSlots();

        if (forceRelayout || eff != shown) {
            hideUpSlots();
            hideCraftSlots();
            if (eff == Panel.UPGRADES) showUpgradeSlots();
            if (eff == Panel.CRAFTING) showCraftSlots();
            shown = eff;
            forceRelayout = false;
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
        if (!menu.hasCrafting()) return;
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
        if (!menu.hasCrafting()) return;
        int g0 = menu.getCraftingGridStart();
        for (int i = 0; i < 9; i++) menu.getHideableSlot(g0 + i).show();
        menu.getCraftingResultSlotObj().show();
    }

    private void hideUpSlots() {
        int uStart = menu.getPackSlots(), uEnd = uStart + menu.getMaxUpgrades();
        for (int i = uStart; i < uEnd; i++) menu.getHideableSlot(i).hide();
    }

    private void hideCraftSlots() {
        if (!menu.hasCrafting()) return;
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
        int right = leftPos + imageWidth + BAR_GAP + BAR_W + BAR_SEP + BAR_W;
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
            g.fill(ix, iy, ix + ICON, iy + ICON, p.color);
            g.drawString(font, p.letter, ix + (ICON - font.width(p.letter)) / 2, iy + (ICON - 8) / 2, 0xFFFFFFFF,
                    false);

            if (hot) deferredTooltip = List.of(Component.translatable(p.langKey));
        }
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
            case JETPACK -> renderJetpackPanel(g, mx, my);
            case MAGNET -> renderMagnetPanel(g, mx, my);
        }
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
        int bx1 = leftPos + imageWidth + BAR_GAP;
        int bx2 = bx1 + BAR_W + BAR_SEP;
        int by = topPos;
        int bh = imageHeight;

        bar(g, bx1, by, BAR_W, bh);
        int amt = menu.getSyncedFluidAmount(), cap = menu.getSyncedFluidCapacity();
        if (amt > 0 && cap > 0) {
            int fh = (int) ((float) amt / cap * (bh - 2));
            Fluid fl = menu.getSyncedFluid();
            int fc = fl != null ? IClientFluidTypeExtensions.of(fl.getFluidType()).getTintColor() | 0xFF000000 :
                    C_FLUID;
            g.fill(bx1 + 1, by + bh - 1 - fh, bx1 + BAR_W - 1, by + bh - 1, fc);
        }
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
        if (mx >= bx2 && mx < bx2 + BAR_W && my >= by && my < by + bh) {
            deferredTooltip = java.util.List.of(
                    Component.literal("§6Energy (EU)"),
                    Component.literal(eu + " / " + euMax + " EU"));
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

        int bx1 = leftPos + imageWidth + BAR_GAP;
        if (mx >= bx1 && mx < bx1 + BAR_W && my >= topPos && my < topPos + imageHeight) {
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
    public boolean mouseDragged(double rmx, double rmy, int button, double dragX, double dragY) {
        return super.mouseDragged(rmx / uiScale, rmy / uiScale, button, dragX / uiScale, dragY / uiScale);
    }

    @Override
    public boolean mouseReleased(double rmx, double rmy, int button) {
        return super.mouseReleased(rmx / uiScale, rmy / uiScale, button);
    }

    @Override
    protected boolean hasClickedOutside(double mx, double my, int guiLeft, int guiTop, int mouseButton) {
        int bx1 = guiLeft + imageWidth + BAR_GAP;
        int bx2 = bx1 + BAR_W + BAR_SEP + BAR_W;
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
