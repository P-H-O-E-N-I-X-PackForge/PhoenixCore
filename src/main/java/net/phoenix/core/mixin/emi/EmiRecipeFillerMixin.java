package net.phoenix.core.mixin.emi;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.phoenix.core.integration.gregpacks.integration.emi.PackCraftingMenuHandler;

import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import dev.emi.emi.registry.EmiRecipeFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/**
 * EMI takes the first handler that fits, and its own crafting table one is registered before any plugin's, so the
 * pack's has to be moved to the front.
 */
@Mixin(value = EmiRecipeFiller.class, remap = false)
public class EmiRecipeFillerMixin {

    @Inject(method = "getAllHandlers", at = @At("RETURN"), cancellable = true, require = 0)
    private static <T extends net.minecraft.world.inventory.AbstractContainerMenu> void phoenixcore$packFirst(
                                                                                                              AbstractContainerScreen<T> screen,
                                                                                                              CallbackInfoReturnable<List<EmiRecipeHandler<T>>> cir) {
        List<EmiRecipeHandler<T>> handlers = cir.getReturnValue();
        for (int i = 1; i < handlers.size(); i++) {
            if (!(handlers.get(i) instanceof PackCraftingMenuHandler)) continue;
            List<EmiRecipeHandler<T>> reordered = new ArrayList<>(handlers);
            reordered.add(0, reordered.remove(i));
            cir.setReturnValue(reordered);
            return;
        }
    }
}
