package net.dungeonz.block.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.dungeonz.block.entity.DungeonSpawnerEntity;
import net.dungeonz.block.logic.DungeonSpawnerLogic;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

@Environment(EnvType.CLIENT)
public class DungeonSpawnerRenderer implements BlockEntityRenderer<DungeonSpawnerEntity> {
    private final EntityRenderDispatcher entityRenderDispatcher;

    public DungeonSpawnerRenderer(BlockEntityRendererProvider.Context ctx) {
        this.entityRenderDispatcher = ctx.getEntityRenderer();
    }

    @Override
    public void render(DungeonSpawnerEntity dungeonSpawnerEntity, float f, PoseStack matrixStack, MultiBufferSource vertexConsumerProvider, int i, int j) {
        matrixStack.pushPose();
        matrixStack.translate(0.5, 0.0, 0.5);
        DungeonSpawnerLogic dungeonSpawnerLogic = dungeonSpawnerEntity.getLogic();
        Entity entity = dungeonSpawnerLogic.getRenderedEntity(dungeonSpawnerEntity.getLevel());
        if (entity != null) {
            float g = 0.53125f;
            float h = Math.max(entity.getBbWidth(), entity.getBbHeight());
            if ((double) h > 1.0) {
                g /= h;
            }
            matrixStack.translate(0.0, 0.4f, 0.0);
            matrixStack.mulPose(
                    Axis.YP.rotationDegrees((float) Mth.lerp((double) f, dungeonSpawnerLogic.randomParticleValueTwo(), dungeonSpawnerLogic.randomParticleValueOne()) * 10.0f));
            matrixStack.translate(0.0, -0.2f, 0.0);
            matrixStack.mulPose(Axis.XP.rotationDegrees(-30.0f));
            matrixStack.scale(g, g, g);
            this.entityRenderDispatcher.render(entity, 0.0, 0.0, 0.0, 0.0f, f, matrixStack, vertexConsumerProvider, i);
        }
        matrixStack.popPose();
    }
}
