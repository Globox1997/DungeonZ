package net.dungeonz.block.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.dungeonz.block.DungeonGateBlock;
import net.dungeonz.block.entity.DungeonGateEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

@Environment(EnvType.CLIENT)
public class DungeonGateRenderer implements BlockEntityRenderer<DungeonGateEntity, DungeonGateRenderer.GateRenderState> {

    public DungeonGateRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public GateRenderState createRenderState() {
        return new GateRenderState();
    }

    @Override
    public void extractRenderState(DungeonGateEntity gateBlockEntity, GateRenderState state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(gateBlockEntity, state, partialTicks, cameraPosition, breakProgress);
        state.block = null;
        // The gate shows its disguise block while it is closed
        if (gateBlockEntity.getLevel() instanceof ClientLevel level && gateBlockEntity.getBlockState().getValue(DungeonGateBlock.ENABLED)) {
            BlockState disguiseState = gateBlockEntity.getGateBlockState();
            if (!disguiseState.isAir()) {
                MovingBlockRenderState block = new MovingBlockRenderState();
                block.randomSeedPos = gateBlockEntity.getBlockPos();
                block.blockPos = gateBlockEntity.getBlockPos();
                block.blockState = disguiseState;
                block.biome = level.getBiome(gateBlockEntity.getBlockPos());
                block.cardinalLighting = level.cardinalLighting();
                block.lightEngine = level.getLightEngine();
                state.block = block;
            }
        }
    }

    @Override
    public void submit(GateRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        if (state.block != null) {
            submitNodeCollector.submitMovingBlock(poseStack, state.block, 0);
        }
    }

    @Environment(EnvType.CLIENT)
    public static class GateRenderState extends BlockEntityRenderState {
        @Nullable
        public MovingBlockRenderState block;
    }

}
