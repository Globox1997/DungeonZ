package net.dungeonz.init;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

import net.dungeonz.DungeonzMain;
import net.dungeonz.item.DungeonCompassItem;
import net.dungeonz.item.component.DungeonCompassComponent;
import net.dungeonz.platform.Services;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ItemInit {

    // Item Group
    public static final ResourceKey<CreativeModeTab> DUNGEONZ_ITEM_GROUP = ResourceKey.create(Registries.CREATIVE_MODE_TAB, DungeonzMain.identifierOf("item_group"));

    // Component
    public static DataComponentType<DungeonCompassComponent> DUNGEON_COMPASS_DATA;

    public static final ResourceKey<Item> DUNGEON_COMPASS_KEY = ResourceKey.create(Registries.ITEM, DungeonzMain.identifierOf("dungeon_compass"));
    public static Item DUNGEON_COMPASS;

    public static List<ItemStack> getRequiredDungeonCompassCalibrationItems() {
        return List.of(new ItemStack(Items.AMETHYST_SHARD, 3));
    }

    public static void registerDataComponents(BiConsumer<Identifier, DataComponentType<?>> registrar) {
        DUNGEON_COMPASS_DATA = DataComponentType.<DungeonCompassComponent>builder().persistent(DungeonCompassComponent.CODEC).networkSynchronized(DungeonCompassComponent.PACKET_CODEC)
                .build();
        registrar.accept(DungeonzMain.identifierOf("dungeon_data"), DUNGEON_COMPASS_DATA);
    }

    public static void registerItems(BiConsumer<Identifier, Item> registrar) {
        DUNGEON_COMPASS = new DungeonCompassItem(new Item.Properties().stacksTo(1).setId(DUNGEON_COMPASS_KEY));
        registrar.accept(DUNGEON_COMPASS_KEY.identifier(), DUNGEON_COMPASS);
    }

    public static void registerCreativeModeTabs(BiConsumer<Identifier, CreativeModeTab> registrar) {
        registrar.accept(DUNGEONZ_ITEM_GROUP.identifier(), Services.PLATFORM.createCreativeModeTab(Component.translatable("item.dungeonz.item_group"), () -> new ItemStack(DUNGEON_COMPASS), () -> {
            List<Item> items = new ArrayList<>(BlockInit.BLOCK_ITEMS);
            items.add(DUNGEON_COMPASS);
            return items;
        }));
    }

}
