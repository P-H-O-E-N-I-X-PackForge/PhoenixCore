package net.phoenix.core.integration.gregpacks.integration.emi;

import net.phoenix.core.integration.gregpacks.common.inventory.GregPacksMenus;
import net.phoenix.core.integration.gregpacks.common.util.DisabledModules;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;

@EmiEntrypoint
public class PackEmiPlugin implements EmiPlugin {

    @Override
    public void register(EmiRegistry registry) {
        registry.addRecipeHandler(GregPacksMenus.OMNIPACK_MENU.get(), new PackCraftingRecipeHandler());

        // modules switched off in the config disappear from EMI, and so do the recipes that make them
        registry.removeEmiStacks(stack -> DisabledModules.isDisabled(stack.getItemStack()));
        registry.removeRecipes(recipe -> recipe.getOutputs().stream()
                .anyMatch(out -> DisabledModules.isDisabled(out.getItemStack())));
    }
}
