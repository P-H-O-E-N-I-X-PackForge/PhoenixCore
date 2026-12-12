package net.phoenix.core.mixin.iris;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.phoenix.core.client.shader.PftPack;

import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The PFT shader pack draws the Conflux skies, their planets and the black hole itself, so the mod's own sky draws
 * would only be painted over. Skip them while the pack is on.
 */
@Mixin(targets = "net.phoenix.conflux.common.dimension.sky.DisciplineSkyEffects", remap = false)
public class DisciplineSkyEffectsMixin {

    @Inject(method = "renderSky", at = @At("HEAD"), cancellable = true, require = 0)
    private void phoenixcore$skipWhenPftPack(ClientLevel level, int ticks, float partialTick, Matrix4f modelViewMatrix,
                                             Camera camera, Matrix4f projectionMatrix, boolean isFoggy,
                                             Runnable setupFog, CallbackInfoReturnable<Boolean> cir) {
        if (PftPack.active()) cir.setReturnValue(true);
    }
}
