package net.dungeonz.init;

import java.util.function.BiConsumer;

import net.dungeonz.DungeonzMain;
import net.dungeonz.criteria.DungeonBossCriterion;
import net.minecraft.advancements.triggers.CriterionTrigger;
import net.minecraft.resources.Identifier;

public class CriteriaInit {

    public static final DungeonBossCriterion DUNGEON_COMPLETION = new DungeonBossCriterion();

    public static void register(BiConsumer<Identifier, CriterionTrigger<?>> registrar) {
        registrar.accept(DungeonzMain.identifierOf("dungeon_completion"), DUNGEON_COMPLETION);
    }
}
