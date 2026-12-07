package net.phoenix.core.integration.gregpacks.common.inventory;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import net.phoenix.core.integration.gregpacks.network.CPacketJetpackControl;
import net.phoenix.core.integration.gregpacks.network.CPacketKeyState;
import net.phoenix.core.integration.gregpacks.network.CPacketOpenOmniPack;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

import java.util.Arrays;

@OnlyIn(Dist.CLIENT)
public class OmniPackKeybind {

    private static boolean[] lastKeys = new boolean[6];

    public static final KeyMapping OPEN_PACK = new KeyMapping(
            "key.gregpacks.open_omnipack",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_B,
            "key.categories.gregpacks");

    public static final KeyMapping RESTOCK_HOTBAR = new KeyMapping(
            "key.gregpacks.restock_hotbar",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_UNKNOWN,
            "key.categories.gregpacks");

    public static final KeyMapping TOGGLE_JETPACK = new KeyMapping(
            "key.gregpacks.toggle_jetpack",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            "key.categories.gregpacks");

    // two space presses within this many ticks count as a double tap
    private static final int DOUBLE_TAP_TICKS = 7;
    private static boolean jumpWasDown = false;
    private static int lastJumpPressTick = -100;

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_JETPACK);
        event.register(OPEN_PACK);
        event.register(RESTOCK_HOTBAR);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            Options o = mc.options;
            boolean[] keys = {
                    o.keyJump.isDown(),
                    o.keyUp.isDown(),
                    o.keyDown.isDown(),
                    o.keyLeft.isDown(),
                    o.keyRight.isDown(),
                    o.keyShift.isDown()
            };
            if (!Arrays.equals(keys, lastKeys)) {
                lastKeys = keys.clone();
                PacketDistributor.sendToServer(new CPacketKeyState(keys));
            }

            // double tap on space; sent after the key state, so the server sees both in order. The server decides
            // whether it does anything (the jetpack has to have been running for a while).
            boolean jump = mc.options.keyJump.isDown();
            if (jump && !jumpWasDown && mc.isWindowActive() && mc.screen == null) {
                int now = mc.player.tickCount;
                if (now - lastJumpPressTick <= DOUBLE_TAP_TICKS) {
                    lastJumpPressTick = -100;
                    PacketDistributor.sendToServer(new CPacketJetpackControl(CPacketJetpackControl.DOUBLE_TAP));
                } else {
                    lastJumpPressTick = now;
                }
            }
            jumpWasDown = jump;

            while (TOGGLE_JETPACK.consumeClick()) {
                PacketDistributor.sendToServer(new CPacketJetpackControl(CPacketJetpackControl.TOGGLE));
            }

            while (RESTOCK_HOTBAR.consumeClick()) {
                PacketDistributor.sendToServer(new net.phoenix.core.integration.gregpacks.network.CPacketPackAction(
                        net.phoenix.core.integration.gregpacks.common.PackActions.RESTOCK));
            }

            while (OPEN_PACK.consumeClick()) {
                PacketDistributor.sendToServer(new CPacketOpenOmniPack());
            }
        }
    }
}
