package net.dungeonz.block.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.dungeonz.block.DungeonGateBlock;
import net.dungeonz.block.entity.DungeonGateEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

@Environment(EnvType.CLIENT)
public class DungeonGateRenderer<T extends DungeonGateEntity> implements BlockEntityRenderer<T> {
    private final BlockRenderDispatcher manager;

    public DungeonGateRenderer(BlockEntityRendererProvider.Context ctx) {
        this.manager = ctx.getBlockRenderDispatcher();
    }

    @Override
    public void render(T gateBlockEntity, float f, PoseStack matrixStack, MultiBufferSource vertexConsumerProvider, int i, int j) {
        Level world = gateBlockEntity.getLevel();
        if (world == null) {
            return;
        }
        if (gateBlockEntity.getBlockState().getValue(DungeonGateBlock.ENABLED)) {
            BlockState state = gateBlockEntity.getBlockState();
            RenderType renderLayer = ItemBlockRenderTypes.getChunkRenderType(state);
            VertexConsumer vertexConsumer = vertexConsumerProvider.getBuffer(renderLayer);

            this.manager.getModelRenderer().tesselateBlock(world, this.manager.getBlockModel(state), state, gateBlockEntity.getBlockPos(), matrixStack, vertexConsumer, false, RandomSource.create(),
                    state.getSeed(gateBlockEntity.getBlockPos()), OverlayTexture.NO_OVERLAY);
        }
    }

}
