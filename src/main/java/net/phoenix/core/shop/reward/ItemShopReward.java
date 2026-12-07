package net.phoenix.core.shop.reward;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.phoenix.core.shop.RewardSpec;
import net.phoenix.core.shop.ShopJson;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.DynamicOps;

public class ItemShopReward implements ShopReward {

    public static final String TYPE = "item";

    private final ItemStack stack;

    public ItemShopReward(ItemStack stack) {
        this.stack = stack;
    }

    @Override
    public void grant(ServerPlayer player) {
        ItemStack give = stack.copy();
        if (!player.getInventory().add(give)) {
            player.drop(give, false);
        }
    }

    @Override
    public Component describe() {
        return Component.literal(stack.getCount() + "x ").append(stack.getHoverName());
    }

    @Override
    public String typeId() {
        return TYPE;
    }

    @Override
    public JsonObject save(DynamicOps<JsonElement> ops) {
        JsonObject json = new JsonObject();
        json.add("stack", ShopJson.writeStack(stack, ops));
        return json;
    }

    public static ItemShopReward load(JsonObject json, DynamicOps<JsonElement> ops) {
        return new ItemShopReward(ShopJson.readStack(json.get("stack"), ops));
    }

    @Override
    public RewardSpec toSpec() {
        return new RewardSpec(TYPE, "", stack.copy());
    }
}
