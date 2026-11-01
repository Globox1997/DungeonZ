package net.dungeonz.util;

import net.dungeonz.DungeonzMain;
import net.dungeonz.access.ServerPlayerAccess;
import net.dungeonz.block.entity.DungeonPortalEntity;
import net.dungeonz.dungeon.Dungeon;
import net.dungeonz.dungeon.DungeonPlacementHandler;
import net.dungeonz.init.DimensionInit;
import net.dungeonz.network.DungeonServerPacket;
import net.levelz.access.LevelManagerAccess;
import net.levelz.level.LevelManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.partyaddon.access.GroupManagerAccess;
import net.partyaddon.group.GroupManager;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.Map.Entry;

public class DungeonHelper {

    @Nullable
    public static Dungeon getCurrentDungeon(ServerPlayer playerEntity) {
        if (playerEntity != null && playerEntity.level().dimension() == DimensionInit.DUNGEON_WORLD && ((ServerPlayerAccess) playerEntity).getOldServerWorld() != null) {
            BlockEntity blockEntity = ((ServerPlayerAccess) playerEntity).getOldServerWorld().getBlockEntity(((ServerPlayerAccess) playerEntity).getDungeonPortalBlockPos());
            if (blockEntity == null) {
                return null;
            }
            if (blockEntity instanceof DungeonPortalEntity dungeonPortalEntity) {
                return dungeonPortalEntity.getDungeon();
            }
        }
        return null;
    }

    @Nullable
    public static DungeonPortalEntity getDungeonPortalEntity(ServerPlayer playerEntity) {
        if (((ServerPlayerAccess) playerEntity).getOldServerWorld() != null) {
            BlockEntity blockEntity = ((ServerPlayerAccess) playerEntity).getOldServerWorld().getBlockEntity(((ServerPlayerAccess) playerEntity).getDungeonPortalBlockPos());
            if (blockEntity == null) {
                return null;
            }
            if (blockEntity instanceof DungeonPortalEntity dungeonPortalEntity) {
                return dungeonPortalEntity;
            }
        }
        return null;
    }

    public static Map<String, List<ItemStack>> getRequiredItemStackList(Dungeon dungeon) {
        Map<String, List<ItemStack>> requiredItemStackList = new HashMap<>();
        for (Entry<String, HashMap<Integer, Integer>> entry : dungeon.getDifficultyRequiredItemCountMap().entrySet()) {
            List<ItemStack> stacks = new ArrayList<>();
            for (Entry<Integer, Integer> itemIdEntry : entry.getValue().entrySet()) {
                stacks.add(new ItemStack(BuiltInRegistries.ITEM.byId(itemIdEntry.getKey()), itemIdEntry.getValue()));
            }
            requiredItemStackList.put(entry.getKey(), stacks);
        }
        return requiredItemStackList;
    }

    public static Map<String, List<ItemStack>> getPossibleLootItemStackMap(Dungeon dungeon, MinecraftServer server) {
        HashMap<String, List<ItemStack>> possibleLootItemStackMap = new HashMap<String, List<ItemStack>>();
        for (Entry<String, String> entry : dungeon.getDifficultyBossLootTableMap().entrySet()) {
            LootTable lootTable = server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(entry.getValue())));
            LootParams.Builder builder = new LootParams.Builder(server.overworld()).withParameter(LootContextParams.ORIGIN,
                    server.getPlayerList().getPlayers().get(server.overworld().getRandom().nextInt(server.getPlayerList().getPlayers().size())).position());

            Container inventory = new SimpleContainer(27);
            lootTable.fill(inventory, builder.create(LootContextParamSets.CHEST), server.overworld().getRandom().nextLong());

            List<ItemStack> itemStacks = new ArrayList<ItemStack>();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                if (!inventory.getItem(i).isEmpty()) {
                    if (inventory.getItem(i).isDamaged()) {
                        inventory.getItem(i).setDamageValue(0);
                    }
                    boolean contains = false;
                    for (ItemStack itemStack : itemStacks) {
                        if (ItemStack.isSameItem(itemStack, inventory.getItem(i))) {
                            itemStack.grow(inventory.getItem(i).getCount());
                            contains = true;
                            break;
                        }
                    }
                    if (!contains) {
                        itemStacks.add(inventory.getItem(i));
                    }
                }
            }
            possibleLootItemStackMap.put(entry.getKey(), itemStacks);
        }

        return possibleLootItemStackMap;
    }

    public static void teleportDungeon(ServerPlayer player, BlockPos dungeonPortalPos) {
        if (player.level().getBlockEntity(dungeonPortalPos) != null && player.level().getBlockEntity(dungeonPortalPos) instanceof DungeonPortalEntity dungeonPortalEntity) {

            if (player.level().dimension() == DimensionInit.DUNGEON_WORLD) {
                teleportOutOfDungeon(player);
            } else {
                ServerLevel dungeonWorld = player.level().getServer().getLevel(DimensionInit.DUNGEON_WORLD);
                if (dungeonWorld == null) {
                    player.displayClientMessage(Component.literal("Failed to find world, was it registered?"), false);
                    return;
                }
                if (dungeonPortalEntity.getDungeon() != null) {
                    if ((dungeonPortalEntity.getDungeonPlayerCount() + dungeonPortalEntity.getDeadDungeonPlayerUUIDs().size() + dungeonPortalEntity.getWaitingUuids().size()) < dungeonPortalEntity
                            .getMaxGroupSize() || dungeonPortalEntity.getWaitingUuids().contains(player.getUUID())) {

                        if (dungeonPortalEntity.isOnCooldown((int) dungeonWorld.getGameTime())) {
                            player.displayClientMessage(Component.translatable("text.dungeonz.dungeon_cooldown"), false);
                            return;
                        }
                        if (dungeonPortalEntity.getDungeonPlayerCount() > 0 && dungeonPortalEntity.getPrivateGroup()) {
                            if (DungeonzMain.isPartyAddonLoaded) {
                                GroupManager groupManager = ((GroupManagerAccess) player).getGroupManager();
                                if (groupManager.getGroupPlayerIdList().isEmpty() || !groupManager.getGroupPlayerIdList().contains(dungeonPortalEntity.getDungeonPlayerUuids().get(0))) {
                                    player.displayClientMessage(Component.translatable("text.dungeonz.dungeon_private"), false);
                                    return;
                                }
                            } else {
                                player.displayClientMessage(Component.translatable("text.dungeonz.dungeon_private"), false);
                                return;
                            }
                        }
                        if (!dungeonPortalEntity.getWaitingUuids().isEmpty() && dungeonPortalEntity.getWaitingUuids().contains(player.getUUID())) {
                            player.closeContainer();
                            return;
                        }
                        if (DungeonzMain.isLevelZLoaded) {
                            LevelManager levelManager = ((LevelManagerAccess) player).getLevelManager();
                            if (levelManager.getOverallLevel() < dungeonPortalEntity.getDungeon().getRequiredLevel()) {
                                player.displayClientMessage(Component.translatable("text.dungeonz.required_level", dungeonPortalEntity.getDungeon().getRequiredLevel()), false);
                                return;
                            }
                        }
                        boolean joinRunningDungeon = dungeonPortalEntity.getDungeonPlayerCount() > 0 && dungeonPortalEntity.getdungeonTeleportCountdown() <= 0;
                        if (joinRunningDungeon && dungeonPortalEntity.getDeadDungeonPlayerUUIDs().contains(player.getUUID()) && !dungeonPortalEntity.getDungeon().isRespawnAllowed()) {
                            player.displayClientMessage(Component.translatable("text.dungeonz.dead_player"), false);
                            player.closeContainer();
                            return;
                        }
                        if (!hasRequiredItemStacks(player, dungeonPortalEntity)) {
                            player.displayClientMessage(Component.translatable("text.dungeonz.missing"), false);
                            return;
                        }

                        UUID playerUuid = player.getUUID();
                        if (dungeonPortalEntity.getDungeonPlayerCount() <= 0 && dungeonPortalEntity.getMinGroupSize() > 1) {
                            dungeonPortalEntity.addWaitingUuid(playerUuid);
                            if (dungeonPortalEntity.getMinGroupSize() > dungeonPortalEntity.getWaitingUuids().size()) {
                                player.displayClientMessage(Component.translatable("text.dungeonz.dungeon_min_group_size", (dungeonPortalEntity.getMinGroupSize() - dungeonPortalEntity.getWaitingUuids().size())),
                                        false);
                                return;
                            } else if (dungeonPortalEntity.getdungeonTeleportCountdown() <= 0) {
                                startDungeonTeleportCountdown(player, dungeonWorld, dungeonPortalEntity);
                            }
                        } else if (dungeonPortalEntity.getDungeonPlayerCount() <= 0 && dungeonPortalEntity.getdungeonTeleportCountdown() <= 0) {
                            dungeonPortalEntity.addWaitingUuid(playerUuid);
                            startDungeonTeleportCountdown(player, dungeonWorld, dungeonPortalEntity);
                        } else if (dungeonPortalEntity.getdungeonTeleportCountdown() > 0) {
                            dungeonPortalEntity.addWaitingUuid(playerUuid);
                            player.closeContainer();
                        } else {
                            payAndTeleportPlayer(player, dungeonWorld, dungeonPortalEntity, dungeonPortalPos);
                        }
                    } else {
                        player.displayClientMessage(Component.translatable("text.dungeonz.dungeon_full"), false);
                    }
                } else {
                    player.displayClientMessage(Component.translatable("text.dungeonz.dungeon_missing"), false);
                }
            }
        }
    }

    private static void startDungeonTeleportCountdown(ServerPlayer player, ServerLevel dungeonWorld, DungeonPortalEntity dungeonPortalEntity) {
        player.closeContainer();
        if (!dungeonPortalEntity.startDungeonTeleportCountdown(dungeonWorld)) {
            player.displayClientMessage(Component.translatable("text.dungeonz.dungeon_missing"), false);
        }
    }

    private static List<ItemStack> getRequiredItemStacks(DungeonPortalEntity dungeonPortalEntity) {
        return getRequiredItemStackList(dungeonPortalEntity.getDungeon()).getOrDefault(dungeonPortalEntity.getDifficulty(), List.of());
    }

    private static boolean hasRequiredItemStacks(ServerPlayer player, DungeonPortalEntity dungeonPortalEntity) {
        return player.isCreative() || InventoryHelper.hasRequiredItemStacks(player.getInventory(), getRequiredItemStacks(dungeonPortalEntity));
    }

    public static void payAndTeleportPlayer(ServerPlayer player, ServerLevel dungeonWorld, DungeonPortalEntity dungeonPortalEntity, BlockPos dungeonPortalPos) {
        if (dungeonPortalEntity.getDungeon() == null) {
            return;
        }
        if (!hasRequiredItemStacks(player, dungeonPortalEntity)) {
            player.displayClientMessage(Component.translatable("text.dungeonz.missing"), false);
            return;
        }
        if (!player.isCreative()) {
            InventoryHelper.decrementRequiredItemStacks(player.getInventory(), getRequiredItemStacks(dungeonPortalEntity));
        }
        teleportPlayer(player, dungeonWorld, dungeonPortalEntity, dungeonPortalPos);
    }

    public static void teleportPlayer(ServerPlayer serverPlayerEntity, ServerLevel dungeonWorld, DungeonPortalEntity dungeonPortalEntity, BlockPos dungeonPortalPos) {
        if (dungeonPortalEntity.getDungeon() == null) {
            return;
        }
        ServerPlayer playerEntity = (ServerPlayer) serverPlayerEntity.changeDimension(DungeonPlacementHandler.enter(serverPlayerEntity, dungeonWorld, serverPlayerEntity.serverLevel(),
                dungeonPortalEntity, dungeonPortalPos, dungeonPortalEntity.getDifficulty(), dungeonPortalEntity.getDungeon().isPositiveEffectsAllowed()));

        DungeonServerPacket.writeS2CDungeonInfoPacket(playerEntity, dungeonPortalEntity.getDungeon().getBreakableBlockIdList(), dungeonPortalEntity.getDungeon().getplaceableBlockIdList(),
                dungeonPortalEntity.getDungeon().isElytraAllowed());
    }

    public static void teleportOutOfDungeon(ServerPlayer player) {
        ServerLevel oldWorld = ((ServerPlayerAccess) player).getOldServerWorld();
        if (oldWorld != null) {
            player.changeDimension(DungeonPlacementHandler.leave(player, oldWorld));
        } else {
            player.changeDimension(player.findRespawnPositionAndUseSpawnBlock(true, DimensionTransition.DO_NOTHING));
        }
    }

}
