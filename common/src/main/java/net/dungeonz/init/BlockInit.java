package net.dungeonz.init;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;

import net.dungeonz.DungeonzMain;
import net.dungeonz.block.DungeonGateBlock;
import net.dungeonz.block.DungeonPortalBlock;
import net.dungeonz.block.DungeonSpawnerBlock;
import net.dungeonz.block.entity.DungeonGateEntity;
import net.dungeonz.block.entity.DungeonPortalEntity;
import net.dungeonz.block.entity.DungeonSpawnerEntity;
import net.dungeonz.block.screen.DungeonPortalScreenHandler;
import net.dungeonz.network.packet.DungeonPortalPacket;
import net.dungeonz.platform.Services;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class BlockInit {

    public static Block DUNGEON_PORTAL;
    public static Block DUNGEON_SPAWNER;
    public static Block DUNGEON_GATE;

    public static BlockEntityType<DungeonPortalEntity> DUNGEON_PORTAL_ENTITY;
    public static BlockEntityType<DungeonSpawnerEntity> DUNGEON_SPAWNER_ENTITY;
    public static BlockEntityType<DungeonGateEntity> DUNGEON_GATE_ENTITY;

    public static MenuType<DungeonPortalScreenHandler> PORTAL;

    public static final List<Item> BLOCK_ITEMS = new ArrayList<>();

    public static void registerBlocks(BiConsumer<Identifier, Block> registrar) {
        DUNGEON_PORTAL = registerBlock(registrar, "dungeon_portal", DungeonPortalBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.END_PORTAL));
        DUNGEON_SPAWNER = registerBlock(registrar, "dungeon_spawner", DungeonSpawnerBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.SPAWNER));
        DUNGEON_GATE = registerBlock(registrar, "dungeon_gate", DungeonGateBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.BEDROCK).noOcclusion());
    }

    public static void registerItems(BiConsumer<Identifier, Item> registrar) {
        BLOCK_ITEMS.clear();
        for (Map.Entry<String, Block> entry : List.of(Map.entry("dungeon_portal", DUNGEON_PORTAL), Map.entry("dungeon_spawner", DUNGEON_SPAWNER), Map.entry("dungeon_gate", DUNGEON_GATE))) {
            Identifier identifier = DungeonzMain.identifierOf(entry.getKey());
            Block block = entry.getValue();
            ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, identifier);
            Item item = new BlockItem(block, new Item.Properties().rarity(Rarity.EPIC).setId(itemKey).useBlockDescriptionPrefix());
            registrar.accept(identifier, item);
            BLOCK_ITEMS.add(item);
        }
    }

    public static void registerBlockEntityTypes(BiConsumer<Identifier, BlockEntityType<?>> registrar) {
        DUNGEON_PORTAL_ENTITY = new BlockEntityType<>(DungeonPortalEntity::new, Set.of(DUNGEON_PORTAL));
        DUNGEON_SPAWNER_ENTITY = new BlockEntityType<>(DungeonSpawnerEntity::new, Set.of(DUNGEON_SPAWNER)) {
            @Override
            public boolean onlyOpCanSetNbt() {
                return true;
            }
        };
        DUNGEON_GATE_ENTITY = new BlockEntityType<>(DungeonGateEntity::new, Set.of(DUNGEON_GATE));

        registrar.accept(DungeonzMain.identifierOf("dungeon_portal_entity"), DUNGEON_PORTAL_ENTITY);
        registrar.accept(DungeonzMain.identifierOf("dungeon_spawner_entity"), DUNGEON_SPAWNER_ENTITY);
        registrar.accept(DungeonzMain.identifierOf("dungeon_gate_entity"), DUNGEON_GATE_ENTITY);
    }

    public static void registerMenuTypes(BiConsumer<Identifier, MenuType<?>> registrar) {
        PORTAL = Services.PLATFORM.createMenuType(DungeonPortalScreenHandler::new, DungeonPortalPacket.PACKET_CODEC);
        registrar.accept(DungeonzMain.identifierOf("portal"), PORTAL);
    }

    private static Block registerBlock(BiConsumer<Identifier, Block> registrar, String id, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
        Identifier identifier = DungeonzMain.identifierOf(id);
        Block block = factory.apply(properties.setId(ResourceKey.create(Registries.BLOCK, identifier)));
        registrar.accept(identifier, block);
        return block;
    }
}
