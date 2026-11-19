package net.dungeonz.network;

import java.util.function.BiConsumer;

import net.dungeonz.network.packet.DungeonCompassPacket;
import net.dungeonz.network.packet.DungeonCompassScreenPacket;
import net.dungeonz.network.packet.DungeonDifficultyPacket;
import net.dungeonz.network.packet.DungeonGatePacket;
import net.dungeonz.network.packet.DungeonGroupPacket;
import net.dungeonz.network.packet.DungeonInfoPacket;
import net.dungeonz.network.packet.DungeonOpScreenPacket;
import net.dungeonz.network.packet.DungeonSyncGatePacket;
import net.dungeonz.network.packet.DungeonSyncScreenPacket;
import net.dungeonz.network.packet.DungeonTeleportCountdownPacket;
import net.dungeonz.network.packet.DungeonTeleportPacket;
import net.dungeonz.network.packet.DungeonTypePacket;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public class DungeonNetworking {

    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.clientbound(DungeonInfoPacket.PACKET_ID, DungeonInfoPacket.PACKET_CODEC);
        registrar.clientbound(DungeonTeleportCountdownPacket.PACKET_ID, DungeonTeleportCountdownPacket.PACKET_CODEC);
        registrar.clientbound(DungeonSyncGatePacket.PACKET_ID, DungeonSyncGatePacket.PACKET_CODEC);
        registrar.clientbound(DungeonSyncScreenPacket.PACKET_ID, DungeonSyncScreenPacket.PACKET_CODEC);
        registrar.clientbound(DungeonOpScreenPacket.PACKET_ID, DungeonOpScreenPacket.PACKET_CODEC);
        registrar.clientbound(DungeonCompassScreenPacket.PACKET_ID, DungeonCompassScreenPacket.PACKET_CODEC);

        registrar.serverbound(DungeonDifficultyPacket.PACKET_ID, DungeonDifficultyPacket.PACKET_CODEC, DungeonServerPacket::handleDifficulty);
        registrar.serverbound(DungeonGroupPacket.PACKET_ID, DungeonGroupPacket.PACKET_CODEC, DungeonServerPacket::handleGroup);
        registrar.serverbound(DungeonTeleportPacket.PACKET_ID, DungeonTeleportPacket.PACKET_CODEC, DungeonServerPacket::handleTeleport);
        registrar.serverbound(DungeonTypePacket.PACKET_ID, DungeonTypePacket.PACKET_CODEC, DungeonServerPacket::handleType);
        registrar.serverbound(DungeonCompassPacket.PACKET_ID, DungeonCompassPacket.PACKET_CODEC, DungeonServerPacket::handleCompass);
        registrar.serverbound(DungeonGatePacket.PACKET_ID, DungeonGatePacket.PACKET_CODEC, DungeonServerPacket::handleGate);
    }

    public interface PayloadRegistrar {
        <T extends CustomPacketPayload> void clientbound(CustomPacketPayload.Type<T> type, StreamCodec<RegistryFriendlyByteBuf, T> codec);

        <T extends CustomPacketPayload> void serverbound(CustomPacketPayload.Type<T> type, StreamCodec<RegistryFriendlyByteBuf, T> codec, BiConsumer<ServerPlayer, T> handler);
    }
}
