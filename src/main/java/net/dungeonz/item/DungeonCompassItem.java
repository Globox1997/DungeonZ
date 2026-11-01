package net.dungeonz.item;

import net.dungeonz.DungeonzMain;
import net.dungeonz.init.ItemInit;
import net.dungeonz.item.component.DungeonCompassComponent;
import net.dungeonz.network.DungeonServerPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public class DungeonCompassItem extends Item {

    public DungeonCompassItem(Item.Properties settings) {
        super(settings);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level world, Entity entity, int slot, boolean selected) {
        if (world.isClientSide()) {
            return;
        }
        if (hasDungeon(stack) && world.getGameTime() % 1200 == 0 && !hasDungeonStructure(stack)) {
            setCompassDungeonStructure((ServerLevel) world, entity.blockPosition(), stack, stack.get(ItemInit.DUNGEON_COMPASS_DATA).dungeonType());
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockPos blockPos = context.getClickedPos();
        Level world = context.getLevel();

        if (world.getBlockState(blockPos).is(Blocks.CARTOGRAPHY_TABLE)) {
            if (!world.isClientSide()) {
                DungeonServerPacket.writeS2COpenCompassScreenPacket((ServerPlayer) context.getPlayer(),
                        context.getItemInHand().get(ItemInit.DUNGEON_COMPASS_DATA) != null ? context.getItemInHand().get(ItemInit.DUNGEON_COMPASS_DATA).dungeonType() : "");
            }
            return InteractionResult.sidedSuccess(world.isClientSide());
        }
        return super.useOn(context);
    }

    public static boolean hasDungeon(ItemStack stack) {
        return stack.get(ItemInit.DUNGEON_COMPASS_DATA) != null;
    }

    public static boolean hasDungeonStructure(ItemStack itemStack) {
        if (itemStack.get(ItemInit.DUNGEON_COMPASS_DATA) != null && itemStack.get(ItemInit.DUNGEON_COMPASS_DATA).hasDungeon()) {
            return true;
        }
        return false;
    }

    @Nullable
    public static BlockPos getDungeonStructurePos(ItemStack itemStack) {
        if (itemStack.get(ItemInit.DUNGEON_COMPASS_DATA) != null && itemStack.get(ItemInit.DUNGEON_COMPASS_DATA).hasDungeon()) {
            return itemStack.get(ItemInit.DUNGEON_COMPASS_DATA).dungeonPos().get();
        }
        return null;
    }

    @Nullable
    public static GlobalPos createGlobalDungeonStructurePos(Level world, ItemStack itemStack) {
        BlockPos pos = getDungeonStructurePos(itemStack);
        return pos != null ? GlobalPos.of(world.dimension(), pos) : null;
    }

    public static void setCompassDungeonStructure(ServerLevel world, BlockPos playerPos, ItemStack itemStack, String dungeonType) {
        if (itemStack.is(ItemInit.DUNGEON_COMPASS)) {
            BlockPos structurePos = getDungeonStructurePos(world, dungeonType, playerPos);
            itemStack.set(ItemInit.DUNGEON_COMPASS_DATA, new DungeonCompassComponent(dungeonType, structurePos != null, Optional.ofNullable(structurePos)));
        }
    }

    @Nullable
    private static BlockPos getDungeonStructurePos(ServerLevel world, String dungeonType, BlockPos playerPos) {
        if (!ResourceLocation.isValidPath(dungeonType)) {
            return null;
        }
        return world.findNearestMapStructure(TagKey.create(Registries.STRUCTURE, DungeonzMain.identifierOf(dungeonType)), playerPos, 100, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag type) {
        super.appendHoverText(stack, context, tooltip, type);
        if (stack.get(ItemInit.DUNGEON_COMPASS_DATA) != null) {
            tooltip.add(Component.translatable("dungeon." + stack.get(ItemInit.DUNGEON_COMPASS_DATA).dungeonType()));
            if (Minecraft.getInstance().player != null && Minecraft.getInstance().player.canUseGameMasterBlocks() && stack.get(ItemInit.DUNGEON_COMPASS_DATA).dungeonPos().isPresent()) {
                tooltip.add(Component.nullToEmpty(stack.get(ItemInit.DUNGEON_COMPASS_DATA).dungeonPos().get().toShortString()));
            }
        } else {
            tooltip.add(Component.translatable("compass.compass_item.cartography"));
        }
    }

}
