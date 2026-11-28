package net.phoenix.core.integration.gregpacks.integration.emi;

import net.phoenix.core.integration.gregpacks.common.inventory.GregPacksMenus;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;

@EmiEntrypoint
public class PackEmiPlugin implements EmiPlugin {

    @Override
    public void register(EmiRegistry registry) {
        registry.addRecipeHandler(GregPacksMenus.OMNIPACK_MENU.get(), new PackCraftingRecipeHandler());
    }
}
