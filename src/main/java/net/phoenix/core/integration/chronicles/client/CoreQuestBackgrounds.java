package net.phoenix.core.integration.chronicles.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.phoenix.core.PhoenixCore;
import net.phoenix.core.integration.chronicles.ChroniclesLink;
import net.phoenixvine.chronicles.client.render.IQuestBackground;
import net.phoenixvine.chronicles.client.render.background.BackgroundRenderUtil;
import net.phoenixvine.chronicles.common.model.QuestNode;
import net.phoenixvine.chronicles.common.registry.QuestBackgroundRegistry;

import java.util.function.Supplier;

@EventBusSubscriber(modid = PhoenixCore.MOD_ID, value = Dist.CLIENT)
public final class CoreQuestBackgrounds {

    private CoreQuestBackgrounds() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        if (!ChroniclesLink.present()) return;
        event.enqueueWork(() -> {
            QuestBackgroundRegistry.register("sculk", new ShaderBackground(() -> CoreQuestShaders.SCULK, 1.0f));
            QuestBackgroundRegistry.register("void", new ShaderBackground(() -> CoreQuestShaders.VOID, 1.0f));
            QuestBackgroundRegistry.register("phoenix", new ShaderBackground(() -> CoreQuestShaders.PHOENIX, 1.0f));
            PhoenixCore.LOGGER.info("[Chronicles] Registered sculk, void, phoenix quest backgrounds");
        });
    }

    private record ShaderBackground(Supplier<ShaderInstance> shader, float speed) implements IQuestBackground {

        @Override
        public void render(GuiGraphics g, QuestNode node, int x, int y, int size, long animTick) {
            ResourceLocation mask = BackgroundRenderUtil.maskTextureFor(node.getShapeType());
            BackgroundRenderUtil.drawShaderQuad(g, shader.get(), mask, x, y, size,
                    BackgroundRenderUtil.wrappedSeconds(animTick) * speed);
        }
    }
}
