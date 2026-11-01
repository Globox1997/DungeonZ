package net.dungeonz.init;

import net.dungeonz.DungeonzMain;
import net.dungeonz.structure.DimensionStructure;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.structure.StructureType;

public class WorldInit {

    public static StructureType<DimensionStructure> DIMENSION_STRUCTURES;

    public static void init() {
        DIMENSION_STRUCTURES = Registry.register(BuiltInRegistries.STRUCTURE_TYPE, DungeonzMain.identifierOf("dimension_structures"), () -> DimensionStructure.CODEC);
    }

}
