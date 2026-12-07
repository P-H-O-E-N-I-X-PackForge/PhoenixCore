package net.phoenix.core.shop;

import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.phoenix.core.shop.reward.ShopReward;
import net.phoenix.core.shop.reward.ShopRewardTypes;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.DynamicOps;

import java.util.List;
import java.util.UUID;

public class ShopEntry {

    public static final String DEFAULT_CATEGORY = "General";

    public final UUID id;
    public final String name;
    public final ItemStack icon;
    public final int cost;
    public final List<ShopReward> rewards;
    public final String category;

    public final String requires;

    public ShopEntry(UUID id, String name, ItemStack icon, int cost, List<ShopReward> rewards, String category) {
        this(id, name, icon, cost, rewards, category, "");
    }

    public ShopEntry(UUID id, String name, ItemStack icon, int cost, List<ShopReward> rewards, String category,
                     String requires) {
        this.id = id;
        this.name = name;
        this.icon = icon;
        this.cost = cost;
        this.rewards = rewards;
        this.category = category == null || category.isBlank() ? DEFAULT_CATEGORY : category;
        this.requires = requires == null ? "" : requires.trim();
    }

    public ShopEntry withRequires(String expression) {
        return new ShopEntry(id, name, icon, cost, rewards, category, expression);
    }

    public static ShopEntry create(String name, ItemStack icon, int cost, List<ShopReward> rewards,
                                   String category) {
        return new ShopEntry(UUID.randomUUID(), name, icon, cost, rewards, category);
    }

    public JsonObject save(DynamicOps<JsonElement> ops) {
        JsonObject json = new JsonObject();
        json.addProperty("id", id.toString());
        json.addProperty("name", name);
        json.addProperty("category", category);
        json.addProperty("cost", cost);
        if (!requires.isEmpty()) json.addProperty("requires", requires);
        json.add("icon", ShopJson.writeStack(icon, ops));
        JsonArray rewardList = new JsonArray();
        for (ShopReward reward : rewards) rewardList.add(ShopRewardTypes.save(reward, ops));
        json.add("rewards", rewardList);
        return json;
    }

    public static ShopEntry load(JsonObject json, DynamicOps<JsonElement> ops) {
        List<ShopReward> rewards = new java.util.ArrayList<>();
        for (JsonElement reward : GsonHelper.getAsJsonArray(json, "rewards")) {
            rewards.add(ShopRewardTypes.load(GsonHelper.convertToJsonObject(reward, "reward"), ops));
        }
        String id = GsonHelper.getAsString(json, "id", "");
        return new ShopEntry(
                id.isBlank() ? UUID.randomUUID() : UUID.fromString(id),
                GsonHelper.getAsString(json, "name"),
                ShopJson.readStack(json.get("icon"), ops),
                GsonHelper.getAsInt(json, "cost"),
                rewards,
                GsonHelper.getAsString(json, "category", DEFAULT_CATEGORY),
                GsonHelper.getAsString(json, "requires", ""));
    }
}
