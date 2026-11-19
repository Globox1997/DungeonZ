package net.dungeonz.fabric.client;

import java.util.function.Consumer;

import net.dungeonz.block.render.DungeonGateRenderer;
import net.dungeonz.block.render.DungeonPortalRenderer;
import net.dungeonz.block.render.DungeonSpawnerRenderer;
import net.dungeonz.block.screen.DungeonPortalScreen;
import net.dungeonz.init.BlockInit;
import net.dungeonz.item.render.DungeonCompassAngle;
import net.dungeonz.network.DungeonClientPacket;
import net.dungeonz.util.RenderHelper;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

@Environment(EnvType.CLIENT)
public class DungeonzFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        DungeonClientPacket.registerHandlers(new DungeonClientPacket.ClientHandlerRegistrar() {
            @Override
            public <T extends CustomPacketPayload> void register(CustomPacketPayload.Type<T> type, Consumer<T> handler) {
                ClientPlayNetworking.registerGlobalReceiver(type, (payload, context) -> context.client().execute(() -> handler.accept(payload)));
            }
        });

        BlockEntityRenderers.register(BlockInit.DUNGEON_PORTAL_ENTITY, DungeonPortalRenderer::new);
        BlockEntityRenderers.register(BlockInit.DUNGEON_SPAWNER_ENTITY, DungeonSpawnerRenderer::new);
        BlockEntityRenderers.register(BlockInit.DUNGEON_GATE_ENTITY, DungeonGateRenderer::new);

        MenuScreens.register(BlockInit.PORTAL, DungeonPortalScreen::new);

        RangeSelectItemModelProperties.ID_MAPPER.put(DungeonCompassAngle.ID, DungeonCompassAngle.MAP_CODEC);

        HudElementRegistry.addLast(RenderHelper.COUNTDOWN_HUD_ID, RenderHelper::renderDungeonCountdown);
    }

}
