package net.phoenix.core.mixin.iris;

import net.irisshaders.iris.gl.uniform.UniformHolder;
import net.irisshaders.iris.shaderpack.properties.PackDirectives;
import net.irisshaders.iris.uniforms.CommonUniforms;
import net.irisshaders.iris.uniforms.FrameUpdateNotifier;
import net.phoenix.core.client.shader.PftUniforms;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Iris has no API for extra uniforms, so ours are added where it adds its own. */
@Mixin(value = CommonUniforms.class, remap = false)
public class CommonUniformsMixin {

    @Inject(method = "generalCommonUniforms", at = @At("TAIL"))
    private static void phoenixcore$addPftUniforms(UniformHolder uniforms, FrameUpdateNotifier notifier,
                                                   PackDirectives directives, CallbackInfo ci) {
        PftUniforms.register(uniforms);
    }
}
