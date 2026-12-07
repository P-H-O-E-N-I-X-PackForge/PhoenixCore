package net.phoenix.core.shop.reward;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.phoenix.conflux.common.research.ResearchTeamHelper;
import net.phoenix.conflux.common.research.WorldResearchData;
import net.phoenix.core.shop.RewardSpec;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.DynamicOps;

public class ResearchUnlockShopReward implements ShopReward {

    public static final String TYPE = "research_flag";

    private final String flag;

    public ResearchUnlockShopReward(String flag) {
        this.flag = flag;
    }

    @Override
    public void grant(ServerPlayer player) {
        WorldResearchData.get(player.serverLevel()).grantFlag(ResearchTeamHelper.getTeamId(player), flag);
    }

    @Override
    public Component describe() {
        return Component.literal("Unlocks research flag: " + flag).withStyle(ChatFormatting.AQUA);
    }

    @Override
    public String typeId() {
        return TYPE;
    }

    @Override
    public JsonObject save(DynamicOps<JsonElement> ops) {
        JsonObject json = new JsonObject();
        json.addProperty("flag", flag);
        return json;
    }

    public static ResearchUnlockShopReward load(JsonObject json, DynamicOps<JsonElement> ops) {
        return new ResearchUnlockShopReward(GsonHelper.getAsString(json, "flag"));
    }

    @Override
    public RewardSpec toSpec() {
        return new RewardSpec(TYPE, flag);
    }
}
