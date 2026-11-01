package net.dungeonz.init;

import net.dungeonz.criteria.DungeonBossCriterion;
import net.minecraft.advancements.CriteriaTriggers;

public class CriteriaInit {

    public static final DungeonBossCriterion DUNGEON_COMPLETION = CriteriaTriggers.register("dungeonz:dungeon_completion", new DungeonBossCriterion());

    public static void init() {
    }
}
