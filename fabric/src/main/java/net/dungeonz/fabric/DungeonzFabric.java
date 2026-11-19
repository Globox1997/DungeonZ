package net.dungeonz.fabric;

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
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;

public class DungeonzFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        DungeonzMain.init();

        BlockInit.registerBlocks(registrar(BuiltInRegistries.BLOCK));
        ItemInit.registerDataComponents(registrar(BuiltInRegistries.DATA_COMPONENT_TYPE));
        BlockInit.registerItems(registrar(BuiltInRegistries.ITEM));
        ItemInit.registerItems(registrar(BuiltInRegistries.ITEM));
        BlockInit.registerBlockEntityTypes(registrar(BuiltInRegistries.BLOCK_ENTITY_TYPE));
        BlockInit.registerMenuTypes(registrar(BuiltInRegistries.MENU));
        ItemInit.registerCreativeModeTabs(registrar(BuiltInRegistries.CREATIVE_MODE_TAB));
        SoundInit.register(registrar(BuiltInRegistries.SOUND_EVENT));
        CriteriaInit.register(registrar(BuiltInRegistries.TRIGGER_TYPES));
        DimensionInit.registerChunkGenerators(registrar(BuiltInRegistries.CHUNK_GENERATOR));
        WorldInit.registerStructureTypes(registrar(BuiltInRegistries.STRUCTURE_TYPE));

        DungeonNetworking.registerPayloads(new DungeonNetworking.PayloadRegistrar() {
            @Override
            public <T extends CustomPacketPayload> void clientbound(CustomPacketPayload.Type<T> type, StreamCodec<RegistryFriendlyByteBuf, T> codec) {
                PayloadTypeRegistry.clientboundPlay().register(type, codec);
            }

            @Override
            public <T extends CustomPacketPayload> void serverbound(CustomPacketPayload.Type<T> type, StreamCodec<RegistryFriendlyByteBuf, T> codec, BiConsumer<ServerPlayer, T> handler) {
                PayloadTypeRegistry.serverboundPlay().register(type, codec);
                ServerPlayNetworking.registerGlobalReceiver(type, (payload, context) -> context.server().execute(() -> handler.accept(context.player(), payload)));
            }
        });

        ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(DungeonLoader.ID, new DungeonLoader());
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> CommandInit.register(dispatcher));
    }

    private static <T> BiConsumer<Identifier, T> registrar(Registry<T> registry) {
        return (id, value) -> Registry.register(registry, id, value);
    }
}
