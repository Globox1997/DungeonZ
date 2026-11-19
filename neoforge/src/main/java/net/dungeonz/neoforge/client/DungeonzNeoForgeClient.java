package net.dungeonz.neoforge.client;

import java.util.function.Consumer;

import me.shedaniel.autoconfig.AutoConfigClient;
import net.dungeonz.DungeonzMain;
import net.dungeonz.block.render.DungeonGateRenderer;
import net.dungeonz.block.render.DungeonPortalRenderer;
import net.dungeonz.block.render.DungeonSpawnerRenderer;
import net.dungeonz.block.screen.DungeonPortalScreen;
import net.dungeonz.config.DungeonzConfig;
import net.dungeonz.init.BlockInit;
import net.dungeonz.item.render.DungeonCompassAngle;
import net.dungeonz.network.DungeonClientPacket;
import net.dungeonz.util.RenderHelper;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

@Mod(value = DungeonzMain.MOD_ID, dist = Dist.CLIENT)
public class DungeonzNeoForgeClient {

    public DungeonzNeoForgeClient(IEventBus modBus, ModContainer container) {
        modBus.addListener(RegisterClientPayloadHandlersEvent.class, event -> DungeonClientPacket.registerHandlers(new DungeonClientPacket.ClientHandlerRegistrar() {
            @Override
            public <T extends CustomPacketPayload> void register(CustomPacketPayload.Type<T> type, Consumer<T> handler) {
                event.register(type, (payload, context) -> handler.accept(payload));
            }
        }));

        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, event -> {
            event.registerBlockEntityRenderer(BlockInit.DUNGEON_PORTAL_ENTITY, DungeonPortalRenderer::new);
            event.registerBlockEntityRenderer(BlockInit.DUNGEON_SPAWNER_ENTITY, DungeonSpawnerRenderer::new);
            event.registerBlockEntityRenderer(BlockInit.DUNGEON_GATE_ENTITY, DungeonGateRenderer::new);
        });
        modBus.addListener(RegisterMenuScreensEvent.class, event -> event.register(BlockInit.PORTAL, DungeonPortalScreen::new));
        modBus.addListener(RegisterRangeSelectItemModelPropertyEvent.class, event -> event.register(DungeonCompassAngle.ID, DungeonCompassAngle.MAP_CODEC));
        modBus.addListener(RegisterGuiLayersEvent.class, event -> event.registerAboveAll(RenderHelper.COUNTDOWN_HUD_ID, RenderHelper::renderDungeonCountdown));

        container.registerExtensionPoint(IConfigScreenFactory.class, (modContainer, parent) -> AutoConfigClient.getConfigScreen(DungeonzConfig.class, parent).get());
    }
}
