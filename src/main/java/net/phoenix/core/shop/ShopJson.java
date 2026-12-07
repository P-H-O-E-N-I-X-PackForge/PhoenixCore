package net.phoenix.core.shop;

import net.minecraft.world.item.ItemStack;

import com.google.gson.JsonElement;
import com.mojang.serialization.DynamicOps;

public final class ShopJson {

    public static JsonElement writeStack(ItemStack stack, DynamicOps<JsonElement> ops) {
        return ItemStack.OPTIONAL_CODEC.encodeStart(ops, stack).getOrThrow();
    }

    public static ItemStack readStack(JsonElement json, DynamicOps<JsonElement> ops) {
        if (json == null) return ItemStack.EMPTY;
        return ItemStack.OPTIONAL_CODEC.parse(ops, json).getOrThrow();
    }

    private ShopJson() {}
}
