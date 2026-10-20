package net.dungeonz.mixin;

import net.dungeonz.dungeon.Dungeon;
import net.dungeonz.init.DimensionInit;
import net.dungeonz.util.DungeonHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.GameMode;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin extends LivingEntity {

    @Shadow
    public abstract boolean isCreative();

    public PlayerEntityMixin(EntityType<? extends LivingEntity> entityType, World world) {
        super(entityType, world);
    }

    @Inject(method = "dropInventory", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/GameRules;getBoolean(Lnet/minecraft/world/GameRules$Key;)Z"), cancellable = true)
    protected void dropInventoryMixin(CallbackInfo info) {
        if (!this.getWorld().isClient() && !this.isCreative() && this.getWorld().getRegistryKey() == DimensionInit.DUNGEON_WORLD) {
            Dungeon dungeon = DungeonHelper.getCurrentDungeon((ServerPlayerEntity) (Object) this);
            if (dungeon != null && dungeon.isKeepInventory()) {
                info.cancel();
            }
        }
    }

    @Inject(method = "isBlockBreakingRestricted", at = @At(value = "HEAD"), cancellable = true)
    private void isBlockBreakingRestrictedMixin(World world, BlockPos pos, GameMode gameMode, CallbackInfoReturnable<Boolean> info) {
        if (!world.isClient() && !this.isCreative() && this.getWorld().getRegistryKey() == DimensionInit.DUNGEON_WORLD) {
            Dungeon dungeon = DungeonHelper.getCurrentDungeon((ServerPlayerEntity) (Object) this);
            if (dungeon == null || !dungeon.getBreakableBlockIdList().contains(Registries.BLOCK.getRawId(world.getBlockState(pos).getBlock()))) {
                info.setReturnValue(true);
            }
        }
    }

    @Inject(method = "canPlaceOn", at = @At(value = "HEAD"), cancellable = true)
    public void canPlaceOnMixin(BlockPos pos, Direction facing, ItemStack stack, CallbackInfoReturnable<Boolean> info) {
        PlayerEntity playerEntity = (PlayerEntity) (Object) this;
        if (playerEntity != null && !playerEntity.isCreative() && this.getWorld().getRegistryKey() == DimensionInit.DUNGEON_WORLD) {
            info.setReturnValue(false);
        }
    }

    @Override
    public boolean teleport(double x, double y, double z, boolean particleEffects) {
        if (this.getWorld().getRegistryKey() == DimensionInit.DUNGEON_WORLD) {
            return false;
        }
        return super.teleport(x, y, z, particleEffects);
    }

    @Override
    public boolean addStatusEffect(StatusEffectInstance effect, Entity source) {
        if (!this.getWorld().isClient() && effect.getEffectType().value().isBeneficial() && this.getWorld().getRegistryKey() == DimensionInit.DUNGEON_WORLD) {
            if (DungeonHelper.getCurrentDungeon((ServerPlayerEntity) (Object) this) != null && !DungeonHelper.getCurrentDungeon((ServerPlayerEntity) (Object) this).isPositiveEffectsAllowed()) {
                return false;
            }
        }
        return super.addStatusEffect(effect, source);
    }

}
