package net.phoenix.core.integration.gregpacks.common.inventory;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class PackTags {

    public static final TagKey<Item> CURIOS_BACK = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("curios", "back"));

    private PackTags() {}
}
