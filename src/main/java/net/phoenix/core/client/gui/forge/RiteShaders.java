package net.phoenix.core.client.gui.forge;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.phoenix.core.PhoenixCore;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;

import java.io.IOException;

/** The animated backdrop shader behind the capstone screens: one shader, a handful of styles. */
@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = PhoenixCore.MOD_ID, value = Dist.CLIENT)
public final class RiteShaders {

    public static final int PLASMA = 0, HEX = 1, EMBERS = 2, STARS = 3, VEINS = 4, ARCS = 5;

    private static ShaderInstance backdrop;

    public static int styleFor(net.phoenix.core.rebirth.Capstone cap) {
        return switch (cap) {
            case TOKAMAK, PLASMA -> PLASMA;
            case ASCENSION_REACTOR, ENGINE -> HEX;
            case HONEY, PHOENIX_INFUSER -> EMBERS;
            case NULL_WELL, CONTINUUM, STELLAR_FORGE, ANTIMATTER_COLLIDER -> STARS;
            case AETHER_CRUCIBLE, SCULK_CORTEX -> VEINS;
            case TESLA -> ARCS;
        };
    }

    private RiteShaders() {}

    @SubscribeEvent
    public static void onRegister(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), "phoenixcore:rite_backdrop",
                    DefaultVertexFormat.POSITION_TEX), s -> backdrop = s);
        } catch (IOException e) {
            PhoenixCore.LOGGER.error("Failed to register the capstone backdrop shader", e);
        }
    }

    public static void draw(GuiGraphics g, int width, int height, float seconds, int style, int colorA, int colorB,
                            float strength) {
        ShaderInstance shader = backdrop;
        if (shader == null || style < 0 || strength <= 0f) return;
        g.flush();
        RenderSystem.enableBlend();
        RenderSystem.setShader(() -> shader);
        set(shader, "Time", seconds);
        set(shader, "Style", style);
        set(shader, "Aspect", height == 0 ? 1.7f : width / (float) height);
        set(shader, "Strength", strength);
        if (shader.safeGetUniform("ColorA") != null) {
            shader.safeGetUniform("ColorA").set(((colorA >> 16) & 0xFF) / 255f, ((colorA >> 8) & 0xFF) / 255f,
                    (colorA & 0xFF) / 255f);
        }
        if (shader.safeGetUniform("ColorB") != null) {
            shader.safeGetUniform("ColorB").set(((colorB >> 16) & 0xFF) / 255f, ((colorB >> 8) & 0xFF) / 255f,
                    (colorB & 0xFF) / 255f);
        }
        var pose = g.pose().last().pose();
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buf.addVertex(pose, 0, height, 0).setUv(0, 1);
        buf.addVertex(pose, width, height, 0).setUv(1, 1);
        buf.addVertex(pose, width, 0, 0).setUv(1, 0);
        buf.addVertex(pose, 0, 0, 0).setUv(0, 0);
        BufferUploader.drawWithShader(buf.buildOrThrow());
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionTexShader);
    }

    private static void set(ShaderInstance shader, String name, float value) {
        if (shader.safeGetUniform(name) != null) shader.safeGetUniform(name).set(value);
    }
}
