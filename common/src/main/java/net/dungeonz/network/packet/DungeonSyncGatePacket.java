package net.dungeonz.network.packet;

import net.dungeonz.DungeonzMain;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import java.util.HashSet;
import java.util.Set;

public record DungeonSyncGatePacket(Set<BlockPos> dungeonGatesPosList, String blockId, String particleEffect, String unlockItem) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<DungeonSyncGatePacket> PACKET_ID = new CustomPacketPayload.Type<>(DungeonzMain.identifierOf("dungeon_sync_gate_packet"));

    private static final StreamCodec<ByteBuf, Set<BlockPos>> POS_SET_CODEC = BlockPos.STREAM_CODEC.apply(ByteBufCodecs.collection(HashSet::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, DungeonSyncGatePacket> PACKET_CODEC = StreamCodec.ofMember((value, buf) -> {
        POS_SET_CODEC.encode(buf, value.dungeonGatesPosList);
        buf.writeUtf(value.blockId);
        buf.writeUtf(value.particleEffect);
        buf.writeUtf(value.unlockItem);
    }, buf -> new DungeonSyncGatePacket(POS_SET_CODEC.decode(buf), buf.readUtf(), buf.readUtf(), buf.readUtf()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return PACKET_ID;
    }

}
