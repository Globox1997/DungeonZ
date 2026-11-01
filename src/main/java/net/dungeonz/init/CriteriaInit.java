package net.dungeonz.init;

import net.dungeonz.DungeonzMain;
import net.dungeonz.criteria.DungeonBossCriterion;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

public class CriteriaInit {

    public static final DungeonBossCriterion DUNGEON_COMPLETION = Registry.register(BuiltInRegistries.TRIGGER_TYPES, DungeonzMain.identifierOf("dungeon_completion"), new DungeonBossCriterion());

    public static void init() {
    }
}
