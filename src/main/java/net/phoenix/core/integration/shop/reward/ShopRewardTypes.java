package net.phoenix.core.shop.reward;

import net.minecraft.util.GsonHelper;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.DynamicOps;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiFunction;

public final class ShopRewardTypes {

    private static final Map<String, BiFunction<JsonObject, DynamicOps<JsonElement>, ShopReward>> LOADERS = new HashMap<>();

    static {
        register(ItemShopReward.TYPE, ItemShopReward::load);
        register(CommandShopReward.TYPE, CommandShopReward::load);
        register(ResearchUnlockShopReward.TYPE, ResearchUnlockShopReward::load);
        register(ThreadShopReward.TYPE, ThreadShopReward::load);
    }

    public static void register(String typeId, BiFunction<JsonObject, DynamicOps<JsonElement>, ShopReward> loader) {
        LOADERS.put(typeId, loader);
    }

    public static ShopReward load(JsonObject json, DynamicOps<JsonElement> ops) {
        String type = GsonHelper.getAsString(json, "type");
        var loader = LOADERS.get(type);
        if (loader == null) throw new IllegalArgumentException("Unknown shop reward type: " + type);
        return loader.apply(json, ops);
    }

    public static JsonObject save(ShopReward reward, DynamicOps<JsonElement> ops) {
        JsonObject json = new JsonObject();
        json.addProperty("type", reward.typeId());
        reward.save(ops).entrySet().forEach(e -> json.add(e.getKey(), e.getValue()));
        return json;
    }

    public static java.util.Set<String> ids() {
        return LOADERS.keySet();
    }

    private ShopRewardTypes() {}
}
