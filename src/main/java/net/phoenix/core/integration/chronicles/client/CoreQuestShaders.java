package net.phoenix.core.integration.chronicles.client;

import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.phoenix.core.PhoenixCore;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;

import java.io.IOException;

@EventBusSubscriber(modid = PhoenixCore.MOD_ID, value = Dist.CLIENT)
public final class CoreQuestShaders {

    private CoreQuestShaders() {}

    public static ShaderInstance SCULK;
    public static ShaderInstance VOID;
    public static ShaderInstance PHOENIX;

    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), "phoenixcore:quest_bg_sculk",
                    DefaultVertexFormat.POSITION_TEX), s -> SCULK = s);
            event.registerShader(new ShaderInstance(event.getResourceProvider(), "phoenixcore:quest_bg_void",
                    DefaultVertexFormat.POSITION_TEX), s -> VOID = s);
            event.registerShader(new ShaderInstance(event.getResourceProvider(), "phoenixcore:quest_bg_phoenix",
                    DefaultVertexFormat.POSITION_TEX), s -> PHOENIX = s);
        } catch (IOException e) {
            PhoenixCore.LOGGER.error("[Chronicles] Failed to register quest background shaders", e);
        }
    }
}
