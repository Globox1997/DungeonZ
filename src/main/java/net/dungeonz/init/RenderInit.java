package net.dungeonz.init;

import net.dungeonz.DungeonzMain;
import net.dungeonz.block.render.DungeonGateRenderer;
import net.dungeonz.block.render.DungeonPortalRenderer;
import net.dungeonz.block.render.DungeonSpawnerRenderer;
import net.dungeonz.block.screen.DungeonPortalScreen;
import net.dungeonz.item.render.DungeonCompassAngle;
import net.dungeonz.util.RenderHelper;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties;

@Environment(EnvType.CLIENT)
public class RenderInit {

    public static void init() {
        // Block render layers are derived from the block textures since 26.x, so the spawner and gate need no explicit cutout registration anymore

        BlockEntityRenderers.register(BlockInit.DUNGEON_PORTAL_ENTITY, DungeonPortalRenderer::new);
        BlockEntityRenderers.register(BlockInit.DUNGEON_SPAWNER_ENTITY, DungeonSpawnerRenderer::new);
        BlockEntityRenderers.register(BlockInit.DUNGEON_GATE_ENTITY, DungeonGateRenderer::new);

        MenuScreens.register(BlockInit.PORTAL, DungeonPortalScreen::new);

        // Used by assets/dungeonz/items/dungeon_compass.json
        RangeSelectItemModelProperties.ID_MAPPER.put(DungeonzMain.identifierOf("dungeon_compass"), DungeonCompassAngle.MAP_CODEC);

        HudElementRegistry.addLast(DungeonzMain.identifierOf("dungeon_countdown"), RenderHelper::renderDungeonCountdown);
    }

}
