package net.phoenix.core.integration.gregpacks.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.phoenix.core.integration.gregpacks.common.registry.OmniPackBlockItem;

import com.mojang.blaze3d.vertex.PoseStack;

/** Draws a pack that is worn in the chest slot on the player's back, the way the Curios renderer does. */
public class OmniPackChestplate<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {

    public OmniPackChestplate(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, T entity,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof OmniPackBlockItem)) return;
        OmniPackCurioRenderer.renderPackOnBack(chest, poseStack, bufferSource, packedLight);
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new OmniPackChestplate(renderer));
            }
        }
    }
}
