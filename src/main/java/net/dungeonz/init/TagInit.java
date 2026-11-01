package net.dungeonz.init;

import net.dungeonz.DungeonzMain;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

public class TagInit {

    public static final TagKey<EntityType<?>> IMMUNE_TO_ZOMBIFICATION = TagKey.create(Registries.ENTITY_TYPE, DungeonzMain.identifierOf("immune_to_zombification"));

    public static void init() {
    }

}
