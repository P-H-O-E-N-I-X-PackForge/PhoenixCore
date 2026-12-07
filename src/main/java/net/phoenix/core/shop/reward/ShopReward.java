package net.phoenix.core.shop.reward;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.phoenix.core.shop.RewardSpec;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.DynamicOps;

public interface ShopReward {

    void grant(ServerPlayer player);

    Component describe();

    String typeId();

    JsonObject save(DynamicOps<JsonElement> ops);

    RewardSpec toSpec();
}
