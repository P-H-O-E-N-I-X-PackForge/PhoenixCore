package net.phoenix.core.integration.gregvaults.common.events;

import com.gregtechceu.gtceu.api.item.IGTTool;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.phoenix.core.PhoenixCore;
import net.phoenix.core.integration.gregvaults.common.multiblock.VaultMachine;

/**
 * Opens the vault UI when any block of a formed vault is right-clicked without sneaking.
 * GregTech tools are ignored, so the blocks can still be worked on with them.
 */
@EventBusSubscriber(modid = PhoenixCore.MOD_ID)
public final class VaultInteractionHandler {

    private VaultInteractionHandler() {}

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (event.getLevel().isClientSide) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.isShiftKeyDown() || player.isSpectator()) return;
        if (player.getMainHandItem().getItem() instanceof IGTTool) return;

        VaultMachine vault = VaultMachine.findFormedVault(event.getLevel(), event.getPos());
        if (vault == null) return;

        InteractionResult result = vault.openUiFor(player);
        if (result == InteractionResult.PASS) return;

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }
}
