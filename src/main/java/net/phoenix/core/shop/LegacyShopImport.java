package net.phoenix.core.shop;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.phoenix.core.PhoenixCore;
import net.phoenix.core.shop.reward.CommandShopReward;
import net.phoenix.core.shop.reward.ItemShopReward;
import net.phoenix.core.shop.reward.ResearchUnlockShopReward;
import net.phoenix.core.shop.reward.ShopReward;
import net.phoenix.core.shop.reward.ThreadShopReward;
import net.phoenix.core.util.StackNbt;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Reads the old per world {@code data/phoenixcore_shop.dat} once, while no shop.json exists. The file is kept. */
final class LegacyShopImport {

    static List<ShopEntry> read(MinecraftServer server) {
        List<ShopEntry> entries = new ArrayList<>();
        Path old = server.getWorldPath(LevelResource.ROOT).resolve("data").resolve("phoenixcore_shop.dat");
        if (!Files.exists(old)) return entries;
        try {
            ListTag list = NbtIo.readCompressed(old, NbtAccounter.unlimitedHeap())
                    .getCompound("data").getList("entries", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag tag = list.getCompound(i);
                List<ShopReward> rewards = new ArrayList<>();
                ListTag rewardList = tag.getList("rewards", Tag.TAG_COMPOUND);
                for (int j = 0; j < rewardList.size(); j++) {
                    ShopReward reward = reward(rewardList.getCompound(j));
                    if (reward != null) rewards.add(reward);
                }
                entries.add(new ShopEntry(tag.getUUID("id"), tag.getString("name"),
                        StackNbt.loadStack(tag.getCompound("icon")), tag.getInt("cost"), rewards,
                        tag.getString("category"), tag.getString("requires")));
            }
        } catch (IOException | RuntimeException e) {
            PhoenixCore.LOGGER.error("Could not import the old shop data from {}", old, e);
        }
        return entries;
    }

    private static ShopReward reward(CompoundTag tag) {
        CompoundTag data = tag.getCompound("data");
        return switch (tag.getString("type")) {
            case ItemShopReward.TYPE -> new ItemShopReward(StackNbt.loadStack(data.getCompound("stack")));
            case CommandShopReward.TYPE -> new CommandShopReward(data.getString("command"));
            case ResearchUnlockShopReward.TYPE -> new ResearchUnlockShopReward(data.getString("flag"));
            case ThreadShopReward.TYPE -> new ThreadShopReward(data.getInt("amount"));
            default -> null;
        };
    }

    private LegacyShopImport() {}
}
