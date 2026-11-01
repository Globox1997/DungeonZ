package net.dungeonz.mixin.misc;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.dungeonz.init.DimensionInit;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Explosion.BlockInteraction;
import net.minecraft.world.level.Level;

@Mixin(Explosion.class)
public class ExplosionMixin {

    @Shadow
    @Mutable
    @Final
    private Level level;

    @Shadow
    @Mutable
    @Final
    private BlockInteraction blockInteraction;

    @Inject(method = "finalizeExplosion", at = @At("HEAD"))
    private void affectWorldMixin(boolean particles, CallbackInfo info) {
        if (level.dimension() == DimensionInit.DUNGEON_WORLD) {
            blockInteraction = BlockInteraction.KEEP;
        }
    }

}
