package net.dungeonz.init;

import java.util.function.BiConsumer;

import net.minecraft.resources.Identifier;

import net.dungeonz.DungeonzMain;
import net.dungeonz.structure.DimensionStructure;
import net.minecraft.world.level.levelgen.structure.StructureType;

public class WorldInit {

    public static final StructureType<DimensionStructure> DIMENSION_STRUCTURES = () -> DimensionStructure.CODEC;

    public static void registerStructureTypes(BiConsumer<Identifier, StructureType<?>> registrar) {
        registrar.accept(DungeonzMain.identifierOf("dimension_structures"), DIMENSION_STRUCTURES);
    }

}
