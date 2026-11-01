package net.dungeonz.init;

import net.dungeonz.block.render.DungeonGateRenderer;
import net.dungeonz.block.render.DungeonPortalRenderer;
import net.dungeonz.block.render.DungeonSpawnerRenderer;
import net.dungeonz.block.screen.DungeonPortalScreen;
import net.dungeonz.item.DungeonCompassItem;
import net.dungeonz.util.RenderHelper;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.item.CompassItemPropertyFunction;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;

@Environment(EnvType.CLIENT)
public class RenderInit {

    public static void init() {
        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.DUNGEON_SPAWNER, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.DUNGEON_GATE, RenderType.cutout());

        BlockEntityRenderers.register(BlockInit.DUNGEON_PORTAL_ENTITY, DungeonPortalRenderer::new);
        BlockEntityRenderers.register(BlockInit.DUNGEON_SPAWNER_ENTITY, DungeonSpawnerRenderer::new);
        BlockEntityRenderers.register(BlockInit.DUNGEON_GATE_ENTITY, DungeonGateRenderer::new);

        MenuScreens.register(BlockInit.PORTAL, DungeonPortalScreen::new);

        ItemProperties.register(ItemInit.DUNGEON_COMPASS, ResourceLocation.parse("angle"), new CompassItemPropertyFunction((world, stack, entity) -> {
            return DungeonCompassItem.createGlobalDungeonStructurePos(world, stack);
        }));
        HudRenderCallback.EVENT.register((drawContext, tickDelta) -> {
            RenderHelper.renderDungeonCountdown(drawContext, tickDelta);
        });
    }

}
