package net.dungeonz.mixin;

import java.util.Map;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.dungeonz.init.DimensionInit;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

@Mixin(MinecraftServer.class)
public class MinecraftServerMixin {

    @Shadow
    @Mutable
    @Final
    private Map<ResourceKey<Level>, ServerLevel> levels;

    @Inject(method = "updateMobSpawningFlags", at = @At("TAIL"))
    private void updateMobSpawnOptionsMixin(CallbackInfo info) {
        if (levels.get(DimensionInit.DUNGEON_WORLD) != null) {
            levels.get(DimensionInit.DUNGEON_WORLD).setSpawnSettings(false, false);
        }
    }
}
