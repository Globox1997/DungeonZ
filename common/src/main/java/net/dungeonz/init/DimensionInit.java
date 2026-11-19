package net.dungeonz.init;

import java.util.function.BiConsumer;

import com.mojang.serialization.MapCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.chunk.ChunkGenerator;

import net.dungeonz.DungeonzMain;
import net.dungeonz.dungeon.DungeonChunkGenerator;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;

public class DimensionInit {

    public static final ResourceKey<Level> DUNGEON_WORLD = ResourceKey.create(Registries.DIMENSION, DungeonzMain.identifierOf("dungeon"));
    public static final ResourceKey<DimensionType> DUNGEON_DIMENSION_TYPE_KEY = ResourceKey.create(Registries.DIMENSION_TYPE, DungeonzMain.identifierOf("dungeon"));

    public static void registerChunkGenerators(BiConsumer<Identifier, MapCodec<? extends ChunkGenerator>> registrar) {
        registrar.accept(DungeonzMain.identifierOf("dungeon"), DungeonChunkGenerator.CODEC);
    }

}