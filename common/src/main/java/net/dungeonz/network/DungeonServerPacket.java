package net.dungeonz.network;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import net.dungeonz.block.DungeonPortalBlock;
import net.dungeonz.block.screen.DungeonPortalScreenHandler;
import org.jetbrains.annotations.Nullable;

import net.dungeonz.DungeonzMain;
import net.dungeonz.block.entity.DungeonGateEntity;
import net.dungeonz.block.entity.DungeonPortalEntity;
import net.dungeonz.dungeon.Dungeon;
import net.dungeonz.init.ItemInit;
import net.dungeonz.item.DungeonCompassItem;
import net.dungeonz.network.packet.*;
import net.dungeonz.util.DungeonHelper;
import net.dungeonz.util.InventoryHelper;
import net.dungeonz.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public class DungeonServerPacket {

    public static void handleDifficulty(ServerPlayer player, DungeonDifficultyPacket payload) {
        BlockPos dungeonPortalPos = payload.portalBlockPos();
        if (getOpenedDungeonPortalEntity(player, dungeonPortalPos) instanceof DungeonPortalEntity dungeonPortalEntity && dungeonPortalEntity.getDungeon() != null) {

            if (dungeonPortalEntity.getDungeonPlayerCount() == 0 && dungeonPortalEntity.getdungeonTeleportCountdown() <= 0 && dungeonPortalEntity.getWaitingUuids().isEmpty()) {
                List<String> difficulties = dungeonPortalEntity.getDungeon().getDifficultyList();
                if (dungeonPortalEntity.getDifficulty().equals("")) {
                    dungeonPortalEntity.setDifficulty(difficulties.get(0));
                } else {
                    int index = difficulties.indexOf(dungeonPortalEntity.getDifficulty()) + 1;
                    if (index >= difficulties.size()) {
                        index = 0;
                    }
                    dungeonPortalEntity.setDifficulty(difficulties.get(index));
                }
                dungeonPortalEntity.setChanged();
                writeS2CSyncScreenPacket(player, dungeonPortalEntity);
            }
        }
    }

    public static void handleTeleport(ServerPlayer player, DungeonTeleportPacket payload) {
        BlockPos dungeonPortalPos = payload.dungeonPortalPos();
        if (getOpenedDungeonPortalEntity(player, dungeonPortalPos) != null) {
            DungeonHelper.teleportDungeon(player, dungeonPortalPos);
        }
    }

    public static void handleGroup(ServerPlayer player, DungeonGroupPacket payload) {
        BlockPos dungeonPortalPos = payload.portalBlockPos();
        boolean privateGroup = payload.privateGroup();
        if (getOpenedDungeonPortalEntity(player, dungeonPortalPos) instanceof DungeonPortalEntity dungeonPortalEntity) {

            if (dungeonPortalEntity.getDungeonPlayerCount() == 0) {
                dungeonPortalEntity.setPrivateGroup(privateGroup);
                dungeonPortalEntity.setChanged();
            }
        }
    }

    public static void handleType(ServerPlayer player, DungeonTypePacket payload) {
        BlockPos dungeonPortalPos = payload.portalBlockPos();
        String dungeonType = payload.dungeonType();
        String defaultDifficulty = payload.defaultDifficulty();
        if (player.canUseGameMasterBlocks()) {
            if (Dungeon.getDungeon(dungeonType) != null) {
                Dungeon dungeon = Dungeon.getDungeon(dungeonType);
                if (dungeon.getDifficultyList().contains(defaultDifficulty)) {
                    BlockPos pos = dungeonPortalPos;
                    if (DungeonPortalBlock.isOtherDungeonPortalBlockNearby(player.level(), dungeonPortalPos)) {
                        pos = DungeonPortalBlock.getMainDungeonPortalBlockPos(player.level(), pos);
                    }
                    if (player.level().getBlockEntity(pos) != null
                            && player.level().getBlockEntity(pos) instanceof DungeonPortalEntity dungeonPortalEntity) {
                        dungeonPortalEntity.setDungeonType(dungeonType);
                        dungeonPortalEntity.setDifficulty(defaultDifficulty);
                        dungeonPortalEntity.setMaxGroupSize(dungeon.getMaxGroupSize());
                        dungeonPortalEntity.setMinGroupSize(dungeon.getMinGroupSize());
                        dungeonPortalEntity.setChanged();
                        player.sendSystemMessage(Component.nullToEmpty("Set dungeon type successfully!"), false);
                        return;
                    }
                } else {
                    player.sendSystemMessage(Component.nullToEmpty("Failed to set dungeon type cause difficulty " + defaultDifficulty + " does not exist in type " + dungeonType + "!"), false);
                }
            } else {
                player.sendSystemMessage(Component.nullToEmpty("Failed to set dungeon type cause " + dungeonType + " does not exist!"), false);
            }
        }
    }

    public static void handleGate(ServerPlayer player, DungeonGatePacket payload) {
        BlockPos gatePos = payload.portalBlockPos();
        String blockId = payload.blockId();
        String particleId = payload.particleId();
        String unlockItemId = payload.unlockItemId();
        if (player.canUseGameMasterBlocks()) {
            if (player.level().getBlockEntity(gatePos) != null && player.level().getBlockEntity(gatePos) instanceof DungeonGateEntity) {
                List<BlockPos> otherDungeonGatesPosList = DungeonGateEntity.getConnectedDungeonGatePosList(player.level(), gatePos);
                for (BlockPos blockPos : otherDungeonGatesPosList) {
                    if (player.level().getBlockEntity(blockPos) != null
                            && player.level().getBlockEntity(blockPos) instanceof DungeonGateEntity otherDungeonGateEntity) {
                        otherDungeonGateEntity.setBlockId(Identifier.parse(blockId));
                        otherDungeonGateEntity.setParticleEffectId(particleId);
                        otherDungeonGateEntity.setUnlockItemId(unlockItemId);
                        otherDungeonGateEntity.setChanged();
                    }
                }
                writeS2CSyncGatePacket(player, (DungeonGateEntity) player.level().getBlockEntity(gatePos), otherDungeonGatesPosList);
            }
        }
    }

    public static void handleCompass(ServerPlayer player, DungeonCompassPacket payload) {
        String dungeonType = payload.dungeonType();
        if (Dungeon.getDungeon(dungeonType) != null && player.getMainHandItem().is(ItemInit.DUNGEON_COMPASS)
                && InventoryHelper.hasRequiredItemStacks(player.getInventory(), ItemInit.getRequiredDungeonCompassCalibrationItems())) {
            InventoryHelper.decrementRequiredItemStacks(player.getInventory(), ItemInit.getRequiredDungeonCompassCalibrationItems());
            DungeonCompassItem.setCompassDungeonStructure((ServerLevel) player.level(), player.blockPosition(), player.getMainHandItem(), dungeonType);
        }
    }

    @Nullable
    private static DungeonPortalEntity getOpenedDungeonPortalEntity(ServerPlayer player, BlockPos dungeonPortalPos) {
        if (player.containerMenu instanceof DungeonPortalScreenHandler dungeonPortalScreenHandler && dungeonPortalScreenHandler.getPos().equals(dungeonPortalPos)
                && player.level().getBlockEntity(dungeonPortalPos) instanceof DungeonPortalEntity dungeonPortalEntity) {
            return dungeonPortalEntity;
        }
        return null;
    }

    public static void writeS2CDungeonInfoPacket(ServerPlayer serverPlayerEntity, List<Integer> breakableBlockIdList, List<Integer> placeableBlockIdList, boolean allowElytra) {
        Services.network().sendToPlayer(serverPlayerEntity, new DungeonInfoPacket(breakableBlockIdList, placeableBlockIdList, allowElytra));
    }

    public static void writeS2CSyncScreenPacket(ServerPlayer serverPlayerEntity, DungeonPortalEntity dungeonPortalEntity) {
        Services.network().sendToPlayer(serverPlayerEntity, new DungeonSyncScreenPacket(dungeonPortalEntity.getBlockPos(), dungeonPortalEntity.getDifficulty()));
    }

    public static void writeS2COpenOpScreenPacket(ServerPlayer serverPlayerEntity, @Nullable DungeonPortalEntity dungeonPortalEntity, @Nullable DungeonGateEntity dungeonGateEntity) {
        BlockPos blockPos = null;
        String blockIdOrDungeonType = "";
        String particleEffectOrDifficulty = "";
        String unlockItem = "";
        if (dungeonPortalEntity != null) {
            blockPos = dungeonPortalEntity.getBlockPos();
            blockIdOrDungeonType = dungeonPortalEntity.getDungeonType();
            particleEffectOrDifficulty = dungeonPortalEntity.getDifficulty();
        }
        if (dungeonGateEntity != null) {
            blockPos = dungeonGateEntity.getBlockPos();
            blockIdOrDungeonType = BuiltInRegistries.BLOCK.getKey(dungeonGateEntity.getGateBlockState().getBlock()).toString();
            particleEffectOrDifficulty = dungeonGateEntity.getParticleEffect() != null ? BuiltInRegistries.PARTICLE_TYPE.getKey(dungeonGateEntity.getParticleEffect().getType()).toString() : "";
            unlockItem = dungeonGateEntity.getUnlockItem() != null ? BuiltInRegistries.ITEM.getKey(dungeonGateEntity.getUnlockItem()).toString() : "";
        }

        Services.network().sendToPlayer(serverPlayerEntity, new DungeonOpScreenPacket(blockPos, blockIdOrDungeonType, particleEffectOrDifficulty, unlockItem));
    }

    public static void writeS2COpenCompassScreenPacket(ServerPlayer serverPlayerEntity, String dungeonType) {
        List<String> dungeonIdList = new ArrayList<String>();
        for (int i = 0; i < DungeonzMain.DUNGEONS.size(); i++) {
            dungeonIdList.add(DungeonzMain.DUNGEONS.get(i).getDungeonTypeId());
        }
        Services.network().sendToPlayer(serverPlayerEntity, new DungeonCompassScreenPacket(dungeonType, dungeonIdList));
    }

    public static void writeS2CSyncGatePacket(ServerPlayer serverPlayerEntity, DungeonGateEntity dungeonGateEntity, List<BlockPos> dungeonGatesPosList) {
        Services.network().sendToPlayer(serverPlayerEntity,
                new DungeonSyncGatePacket(new HashSet<BlockPos>(dungeonGatesPosList), BuiltInRegistries.BLOCK.getKey(dungeonGateEntity.getGateBlockState().getBlock()).toString(),
                        dungeonGateEntity.getParticleEffect() != null ? BuiltInRegistries.PARTICLE_TYPE.getKey(dungeonGateEntity.getParticleEffect().getType()).toString() : "",
                        dungeonGateEntity.getUnlockItem() != null ? BuiltInRegistries.ITEM.getKey(dungeonGateEntity.getUnlockItem()).toString() : ""));
    }

    public static void writeS2CDungeonTeleportCountdown(ServerPlayer serverPlayerEntity, int countdownTicks) {
        Services.network().sendToPlayer(serverPlayerEntity, new DungeonTeleportCountdownPacket(countdownTicks));
    }

}
