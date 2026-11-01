package net.dungeonz.init;

import net.dungeonz.DungeonzMain;
import net.dungeonz.block.DungeonGateBlock;
import net.dungeonz.block.DungeonPortalBlock;
import net.dungeonz.block.DungeonSpawnerBlock;
import net.dungeonz.block.entity.DungeonGateEntity;
import net.dungeonz.block.entity.DungeonPortalEntity;
import net.dungeonz.block.entity.DungeonSpawnerEntity;
import net.dungeonz.block.screen.DungeonPortalScreenHandler;
import net.dungeonz.network.packet.DungeonPortalPacket;
import java.util.function.Function;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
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

    public static final Block DUNGEON_PORTAL = register("dungeon_portal", DungeonPortalBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.END_PORTAL));
    public static final Block DUNGEON_SPAWNER = register("dungeon_spawner", DungeonSpawnerBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.SPAWNER));
    public static final Block DUNGEON_GATE = register("dungeon_gate", DungeonGateBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.BEDROCK).noOcclusion());

    public static BlockEntityType<DungeonPortalEntity> DUNGEON_PORTAL_ENTITY;
    public static BlockEntityType<DungeonSpawnerEntity> DUNGEON_SPAWNER_ENTITY;
    public static BlockEntityType<DungeonGateEntity> DUNGEON_GATE_ENTITY;

    //  public static final ScreenHandlerType<DungeonPortalScreenHandler> PORTAL = new ExtendedScreenHandlerType<>(DungeonPortalScreenHandler::new);

    public static final MenuType<DungeonPortalScreenHandler> PORTAL = new ExtendedMenuType<DungeonPortalScreenHandler, DungeonPortalPacket>(
            (syncId, playerInventory, buf) -> new DungeonPortalScreenHandler(syncId, playerInventory, buf), DungeonPortalPacket.PACKET_CODEC);

    private static Block register(String id, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
        Identifier identifier = DungeonzMain.identifierOf(id);
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, identifier);
        Block block = Registry.register(BuiltInRegistries.BLOCK, blockKey, factory.apply(properties.setId(blockKey)));

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, identifier);
        Item item = Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, new Item.Properties().rarity(Rarity.EPIC).setId(itemKey).useBlockDescriptionPrefix()));
        CreativeModeTabEvents.modifyOutputEvent(ItemInit.DUNGEONZ_ITEM_GROUP).register(output -> output.accept(item));
        return block;
    }

    public static void init() {
        DUNGEON_PORTAL_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, DungeonzMain.identifierOf("dungeon_portal_entity"),
                FabricBlockEntityTypeBuilder.create(DungeonPortalEntity::new, DUNGEON_PORTAL).build());
        // Only operators may place a dungeon spawner with custom block entity data
        DUNGEON_SPAWNER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, DungeonzMain.identifierOf("dungeon_spawner_entity"),
                FabricBlockEntityTypeBuilder.create(DungeonSpawnerEntity::new, DUNGEON_SPAWNER).canPotentiallyExecuteCommands(true).build());
        DUNGEON_GATE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, DungeonzMain.identifierOf("dungeon_gate_entity"),
                FabricBlockEntityTypeBuilder.create(DungeonGateEntity::new, DUNGEON_GATE).build());

        Registry.register(BuiltInRegistries.MENU, DungeonzMain.identifierOf("portal"), PORTAL);
    }
}
