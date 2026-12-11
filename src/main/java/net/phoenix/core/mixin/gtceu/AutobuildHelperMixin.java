package net.phoenix.core.mixin.gtceu;

import com.gregtechceu.gtceu.api.multiblock.util.AutobuildHelper;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.phoenix.core.integration.gregpacks.common.PackAutobuild;

import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/** Lets the terminal build from the worn pack, after the player's inventory and before the AE network. */
@Mixin(value = AutobuildHelper.class, remap = false)
public class AutobuildHelperMixin {

    // the Maps in scope there: 0 the blocks to place, 1 wanted, 2 already fetched, 3 still missing
    // the full signature: the shorter overload only passes on to this one and has nothing to hook
    @Inject(method = "autobuild(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/item/ItemStack;" +
            "Lcom/gregtechceu/gtceu/api/machine/MultiblockMachineDefinition;" +
            "Lcom/gregtechceu/gtceu/api/machine/multiblock/MultiblockControllerMachine;Ljava/util/Map;" +
            "Lcom/gregtechceu/gtceu/api/multiblock/util/AbstractStructureHelper;ZLjava/lang/String;)V",
            at = @At(value = "INVOKE", target = "Lcom/gregtechceu/gtceu/GTCEu$Mods;isAE2Loaded()Z"),
            require = 0)
    private static void phoenixcore$takeFromPack(CallbackInfo ci, @Local(argsOnly = true) ServerPlayer player,
                                                 @Local(ordinal = 2) Map<Item, Integer> have,
                                                 @Local(ordinal = 3) Map<Item, Integer> missing) {
        PackAutobuild.take(player, have, missing);
    }
}
