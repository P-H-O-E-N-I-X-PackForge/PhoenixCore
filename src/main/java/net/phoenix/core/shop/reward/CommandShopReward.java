package net.phoenix.core.shop.reward;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.phoenix.core.shop.RewardSpec;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.DynamicOps;

public class CommandShopReward implements ShopReward {

    public static final String TYPE = "command";

    private final String command;

    public CommandShopReward(String command) {
        this.command = command;
    }

    @Override
    public void grant(ServerPlayer player) {
        String resolved = command.replace("%player%", player.getGameProfile().getName());
        player.getServer().getCommands().performPrefixedCommand(
                player.getServer().createCommandSourceStack().withPermission(4).withSuppressedOutput(),
                resolved);
    }

    @Override
    public Component describe() {
        return Component.literal("Runs: " + command);
    }

    @Override
    public String typeId() {
        return TYPE;
    }

    @Override
    public JsonObject save(DynamicOps<JsonElement> ops) {
        JsonObject json = new JsonObject();
        json.addProperty("command", command);
        return json;
    }

    public static CommandShopReward load(JsonObject json, DynamicOps<JsonElement> ops) {
        return new CommandShopReward(GsonHelper.getAsString(json, "command"));
    }

    @Override
    public RewardSpec toSpec() {
        return new RewardSpec(TYPE, command);
    }
}
