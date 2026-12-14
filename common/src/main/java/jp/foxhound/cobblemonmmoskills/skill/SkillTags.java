package jp.foxhound.cobblemonmmoskills.skill;

import jp.foxhound.cobblemonmmoskills.Cobblemonmmoskills;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class SkillTags {
    public static final TagKey<Item> PLANT_FOODS = TagKey.create(
        Registries.ITEM,
        ResourceLocation.fromNamespaceAndPath(Cobblemonmmoskills.MOD_ID, "plant_foods")
    );

    private SkillTags() {
    }
}
