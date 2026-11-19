package net.dungeonz.mixin;

import com.mojang.authlib.GameProfile;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.dungeonz.access.ServerPlayerAccess;
import net.dungeonz.init.DimensionInit;
import net.dungeonz.util.DungeonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerEntityMixin extends Player implements ServerPlayerAccess {

    @Shadow
    @Mutable
    @Final
    public MinecraftServer server;

    @Unique
    private BlockPos dungeonPortalBlockPos = new BlockPos(0, 0, 0);
    @Unique
    private BlockPos dungeonSpawnBlockPos = new BlockPos(0, 0, 0);
    @Nullable
    @Unique
    private ServerLevel oldWorld = null;

    public ServerPlayerEntityMixin(Level world, GameProfile gameProfile) {
        super(world, gameProfile);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void readCustomDataFromNbtMixin(ValueInput nbt, CallbackInfo info) {
        this.dungeonPortalBlockPos = new BlockPos(nbt.getIntOr("DungeonPortalBlockPosX", 0), nbt.getIntOr("DungeonPortalBlockPosY", 0), nbt.getIntOr("DungeonPortalBlockPosZ", 0));
        this.dungeonSpawnBlockPos = new BlockPos(nbt.getIntOr("DungeonSpawnBlockPosX", 0), nbt.getIntOr("DungeonSpawnBlockPosY", 0), nbt.getIntOr("DungeonSpawnBlockPosZ", 0));
        nbt.getString("DungeonRegistryKey").ifPresent(key -> this.oldWorld = this.server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(key))));
    }

    @Inject(method = "restoreFrom", at = @At("TAIL"))
    private void restoreFromMixin(ServerPlayer oldPlayer, boolean restoreAll, CallbackInfo info) {
        if (((ServerPlayerAccess) oldPlayer).getOldServerWorld() != null) {
            this.setDungeonInfo(((ServerPlayerAccess) oldPlayer).getOldServerWorld(), ((ServerPlayerAccess) oldPlayer).getDungeonPortalBlockPos(),
                    ((ServerPlayerAccess) oldPlayer).getDungeonSpawnBlockPos());
        }
        if (oldPlayer.level().dimension() == DimensionInit.DUNGEON_WORLD && DungeonHelper.getCurrentDungeon(oldPlayer) != null
                && DungeonHelper.getCurrentDungeon(oldPlayer).isKeepInventory()) {
            this.getInventory().replaceWith(oldPlayer.getInventory());
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void writeCustomDataToNbtMixin(ValueOutput nbt, CallbackInfo info) {
        nbt.putInt("DungeonPortalBlockPosX", this.dungeonPortalBlockPos.getX());
        nbt.putInt("DungeonPortalBlockPosY", this.dungeonPortalBlockPos.getY());
        nbt.putInt("DungeonPortalBlockPosZ", this.dungeonPortalBlockPos.getZ());

        nbt.putInt("DungeonSpawnBlockPosX", this.dungeonSpawnBlockPos.getX());
        nbt.putInt("DungeonSpawnBlockPosY", this.dungeonSpawnBlockPos.getY());
        nbt.putInt("DungeonSpawnBlockPosZ", this.dungeonSpawnBlockPos.getZ());

        if (this.oldWorld != null) {
            nbt.putString("DungeonRegistryKey", this.oldWorld.dimension().identifier().toString());
        }
    }

    @Override
    public void setDungeonInfo(ServerLevel world, BlockPos portalPos, BlockPos playerPos) {
        this.dungeonPortalBlockPos = portalPos.immutable();
        this.dungeonSpawnBlockPos = playerPos.immutable();
        this.oldWorld = world;
    }

    @Nullable
    @Override
    public ServerLevel getOldServerWorld() {
        return this.oldWorld;
    }

    @Override
    public BlockPos getDungeonPortalBlockPos() {
        return this.dungeonPortalBlockPos;
    }

    @Override
    public BlockPos getDungeonSpawnBlockPos() {
        return this.dungeonSpawnBlockPos;
    }

}
