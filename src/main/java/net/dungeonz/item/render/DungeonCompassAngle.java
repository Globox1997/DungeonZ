package net.dungeonz.item.render;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.dungeonz.item.DungeonCompassItem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.NeedleDirectionHelper;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Compass needle angle towards the dungeon structure stored on the dungeon compass, used by the "dungeonz:dungeon_compass" range dispatch property in
 * assets/dungeonz/items/dungeon_compass.json. Same behavior as the vanilla compass angle.
 */
@Environment(EnvType.CLIENT)
public class DungeonCompassAngle implements RangeSelectItemModelProperty {

    public static final MapCodec<DungeonCompassAngle> MAP_CODEC = RecordCodecBuilder
            .mapCodec(instance -> instance.group(Codec.BOOL.optionalFieldOf("wobble", true).forGetter(angle -> angle.state.wobble)).apply(instance, DungeonCompassAngle::new));

    private final State state;

    public DungeonCompassAngle(boolean wobble) {
        this.state = new State(wobble);
    }

    @Override
    public float get(ItemStack itemStack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        return this.state.get(itemStack, level, owner, seed);
    }

    @Override
    public MapCodec<DungeonCompassAngle> type() {
        return MAP_CODEC;
    }

    @Environment(EnvType.CLIENT)
    private static class State extends NeedleDirectionHelper {
        private final boolean wobble;
        private final NeedleDirectionHelper.Wobbler wobbler;
        private final NeedleDirectionHelper.Wobbler noTargetWobbler;
        private final RandomSource random = RandomSource.create();

        private State(boolean wobble) {
            super(wobble);
            this.wobble = wobble;
            this.wobbler = this.newWobbler(0.8F);
            this.noTargetWobbler = this.newWobbler(0.8F);
        }

        @Override
        protected float calculate(ItemStack itemStack, ClientLevel level, int seed, ItemOwner owner) {
            GlobalPos targetPos = DungeonCompassItem.createGlobalDungeonStructurePos(level, itemStack);
            long gameTime = level.getGameTime();
            return !isValidTargetPos(owner, targetPos) ? this.getRandomlySpinningRotation(seed, gameTime) : this.getRotationTowardsTarget(owner, gameTime, targetPos.pos());
        }

        private float getRandomlySpinningRotation(int seed, long gameTime) {
            if (this.noTargetWobbler.shouldUpdate(gameTime)) {
                this.noTargetWobbler.update(gameTime, this.random.nextFloat());
            }
            float targetRotation = this.noTargetWobbler.rotation() + seed * 1327217883 / 2.1474836E9F;
            return Mth.positiveModulo(targetRotation, 1.0F);
        }

        private float getRotationTowardsTarget(ItemOwner owner, long gameTime, BlockPos targetPos) {
            Vec3 target = Vec3.atCenterOf(targetPos);
            Vec3 ownerPosition = owner.position();
            float angleToTarget = (float) (Math.atan2(target.z() - ownerPosition.z(), target.x() - ownerPosition.x()) / (float) (Math.PI * 2));
            float ownerYRotation = Mth.positiveModulo(owner.getVisualRotationYInDegrees() / 360.0F, 1.0F);
            float targetRotation;
            if (owner.asLivingEntity() instanceof Player player && player.isLocalPlayer() && player.level().tickRateManager().runsNormally()) {
                if (this.wobbler.shouldUpdate(gameTime)) {
                    this.wobbler.update(gameTime, 0.5F - (ownerYRotation - 0.25F));
                }
                targetRotation = angleToTarget + this.wobbler.rotation();
            } else {
                targetRotation = 0.5F - (ownerYRotation - 0.25F - angleToTarget);
            }
            return Mth.positiveModulo(targetRotation, 1.0F);
        }

        private static boolean isValidTargetPos(ItemOwner owner, @Nullable GlobalPos targetPos) {
            return targetPos != null && targetPos.dimension() == owner.level().dimension() && !(targetPos.pos().distToCenterSqr(owner.position()) < 1.0E-5F);
        }
    }
}
