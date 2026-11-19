package net.dungeonz.neoforge;

import java.util.function.BiConsumer;

import net.dungeonz.DungeonzMain;
import net.dungeonz.data.DungeonLoader;
import net.dungeonz.init.BlockInit;
import net.dungeonz.init.CommandInit;
import net.dungeonz.init.CriteriaInit;
import net.dungeonz.init.DimensionInit;
import net.dungeonz.init.ItemInit;
import net.dungeonz.init.SoundInit;
import net.dungeonz.init.WorldInit;
import net.dungeonz.network.DungeonNetworking;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.BonemealEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(DungeonzMain.MOD_ID)
public class DungeonzNeoForge {

    public DungeonzNeoForge(IEventBus modBus) {
        DungeonzMain.init();

        modBus.addListener(RegisterEvent.class, event -> {
            event.register(Registries.BLOCK, helper -> BlockInit.registerBlocks(helper::register));
            event.register(Registries.DATA_COMPONENT_TYPE, helper -> ItemInit.registerDataComponents(helper::register));
            event.register(Registries.ITEM, helper -> {
                BlockInit.registerItems(helper::register);
                ItemInit.registerItems(helper::register);
            });
            event.register(Registries.BLOCK_ENTITY_TYPE, helper -> BlockInit.registerBlockEntityTypes(helper::register));
            event.register(Registries.MENU, helper -> BlockInit.registerMenuTypes(helper::register));
            event.register(Registries.CREATIVE_MODE_TAB, helper -> ItemInit.registerCreativeModeTabs(helper::register));
            event.register(Registries.SOUND_EVENT, helper -> SoundInit.register(helper::register));
            event.register(Registries.TRIGGER_TYPE, helper -> CriteriaInit.register(helper::register));
            event.register(Registries.CHUNK_GENERATOR, helper -> DimensionInit.registerChunkGenerators(helper::register));
            event.register(Registries.STRUCTURE_TYPE, helper -> WorldInit.registerStructureTypes(helper::register));
        });
        modBus.addListener(RegisterPayloadHandlersEvent.class, DungeonzNeoForge::registerPayloads);

        NeoForge.EVENT_BUS.addListener(AddServerReloadListenersEvent.class, event -> event.addListener(DungeonLoader.ID, new DungeonLoader()));
        NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class, event -> CommandInit.register(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener(BonemealEvent.class, event -> {
            if (!event.getLevel().isClientSide() && event.getLevel().dimension() == DimensionInit.DUNGEON_WORLD) {
                event.setSuccessful(false);
                event.setCanceled(true);
            }
        });
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        DungeonNetworking.registerPayloads(new DungeonNetworking.PayloadRegistrar() {
            @Override
            public <T extends CustomPacketPayload> void clientbound(CustomPacketPayload.Type<T> type, StreamCodec<RegistryFriendlyByteBuf, T> codec) {
                registrar.playToClient(type, codec);
            }

            @Override
            public <T extends CustomPacketPayload> void serverbound(CustomPacketPayload.Type<T> type, StreamCodec<RegistryFriendlyByteBuf, T> codec, BiConsumer<ServerPlayer, T> handler) {
                registrar.playToServer(type, codec, (payload, context) -> handler.accept((ServerPlayer) context.player(), payload));
            }
        });
    }
}
