package net.dungeonz.block.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.dungeonz.block.entity.DungeonSpawnerEntity;
import net.dungeonz.block.logic.DungeonSpawnerLogic;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.SpawnerRenderer;
import net.minecraft.client.renderer.blockentity.TrialSpawnerRenderer;
import net.minecraft.client.renderer.blockentity.state.SpawnerRenderState;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

@Environment(EnvType.CLIENT)
public class DungeonSpawnerRenderer implements BlockEntityRenderer<DungeonSpawnerEntity, SpawnerRenderState> {
    private final EntityRenderDispatcher entityRenderDispatcher;

    public DungeonSpawnerRenderer(BlockEntityRendererProvider.Context ctx) {
        this.entityRenderDispatcher = ctx.entityRenderer();
    }

    @Override
    public SpawnerRenderState createRenderState() {
        return new SpawnerRenderState();
    }

    @Override
    public void extractRenderState(DungeonSpawnerEntity dungeonSpawnerEntity, SpawnerRenderState state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(dungeonSpawnerEntity, state, partialTicks, cameraPosition, breakProgress);
        state.displayEntity = null;
        if (dungeonSpawnerEntity.getLevel() != null) {
            DungeonSpawnerLogic dungeonSpawnerLogic = dungeonSpawnerEntity.getLogic();
            TrialSpawnerRenderer.extractSpawnerData(state, partialTicks, dungeonSpawnerLogic.getRenderedEntity(dungeonSpawnerEntity.getLevel()), this.entityRenderDispatcher,
                    dungeonSpawnerLogic.randomParticleValueTwo(), dungeonSpawnerLogic.randomParticleValueOne());
        }
    }

    @Override
    public void submit(SpawnerRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        if (state.displayEntity != null) {
            SpawnerRenderer.submitEntityInSpawner(poseStack, submitNodeCollector, state.displayEntity, this.entityRenderDispatcher, state.spin, state.scale, camera);
        }
    }
}
