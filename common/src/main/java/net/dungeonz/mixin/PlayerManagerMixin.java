package net.dungeonz.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.At;

import net.dungeonz.block.entity.DungeonPortalEntity;
import net.dungeonz.dungeon.Dungeon;
import net.dungeonz.init.DimensionInit;
import net.dungeonz.network.DungeonServerPacket;
import net.dungeonz.util.DungeonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

@Mixin(PlayerList.class)
public class PlayerManagerMixin {

    @Inject(method = "placeNewPlayer", at = @At("TAIL"))
    private void onPlayerConnectMixin(Connection connection, ServerPlayer player, CommonListenerCookie clientData, CallbackInfo info) {
        if (player.level().dimension() == DimensionInit.DUNGEON_WORLD) {
            if (DungeonHelper.getCurrentDungeon(player) != null && DungeonHelper.getDungeonPortalEntity(player).getDungeonPlayerUuids().contains(player.getUUID())
                    && !DungeonHelper.getDungeonPortalEntity(player).isOnCooldown((int) player.level().getGameTime())) {
                Dungeon dungeon = DungeonHelper.getCurrentDungeon(player);
                DungeonServerPacket.writeS2CDungeonInfoPacket(player, dungeon.getBreakableBlockIdList(), dungeon.getplaceableBlockIdList(), dungeon.isElytraAllowed());
            } else {
                DungeonHelper.teleportOutOfDungeon(player);
            }
        }
    }

    @Inject(method = "respawn", at = @At("HEAD"))
    private void respawnPlayerMixin(ServerPlayer oldPlayer, boolean alive, Entity.RemovalReason removalReason, CallbackInfoReturnable<ServerPlayer> info) {
        if (!alive && DungeonHelper.getCurrentDungeon(oldPlayer) != null) {
            DungeonPortalEntity dungeonPortalEntity = DungeonHelper.getDungeonPortalEntity(oldPlayer);
            if (!dungeonPortalEntity.getDungeon().isRespawnAllowed()) {
                dungeonPortalEntity.getDungeonPlayerUuids().remove(oldPlayer.getUUID());
                dungeonPortalEntity.addDeadDungeonPlayerUuids(oldPlayer.getUUID());
                if (dungeonPortalEntity.getDungeonPlayerCount() == 0) {
                    dungeonPortalEntity.setCooldownTime(dungeonPortalEntity.getDungeon().getCooldown() + (int) oldPlayer.level().getGameTime());
                }
                dungeonPortalEntity.setChanged();
            }
        }
    }

    @Inject(method = "respawn", at = @At("RETURN"))
    private void afterRespawnMixin(ServerPlayer oldPlayer, boolean alive, Entity.RemovalReason removalReason, CallbackInfoReturnable<ServerPlayer> info) {
        ServerPlayer newPlayer = info.getReturnValue();
        Dungeon dungeon = DungeonHelper.getCurrentDungeon(newPlayer);
        if (dungeon != null) {
            DungeonServerPacket.writeS2CDungeonInfoPacket(newPlayer, dungeon.getBreakableBlockIdList(), dungeon.getplaceableBlockIdList(), dungeon.isElytraAllowed());
        }
    }

    @ModifyVariable(method = "respawn", at = @At(value = "INVOKE_ASSIGN", target = "Lnet/minecraft/server/level/ServerPlayer;findRespawnPositionAndUseSpawnBlock(ZLnet/minecraft/world/level/portal/TeleportTransition$PostTeleportTransition;)Lnet/minecraft/world/level/portal/TeleportTransition;", ordinal = 0), ordinal = 0)
    private TeleportTransition respawnPlayerMixin(TeleportTransition original, ServerPlayer oldPlayer, boolean alive, Entity.RemovalReason removalReason) {
        if (!alive && DungeonHelper.getCurrentDungeon(oldPlayer) != null && DungeonHelper.getCurrentDungeon(oldPlayer).isRespawnAllowed()) {
            BlockPos pos = DungeonHelper.getDungeonPortalEntity(oldPlayer).getBlockPos();
            return new TeleportTransition(oldPlayer.level(), new Vec3(pos.getX() * 16, 100, pos.getZ() * 16), Vec3.ZERO, oldPlayer.getYRot(), 0.0f, TeleportTransition.DO_NOTHING);
        }
        return original;
    }

}
