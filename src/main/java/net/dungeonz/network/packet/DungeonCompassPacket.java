package net.dungeonz.network.packet;

import net.dungeonz.DungeonzMain;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record DungeonCompassPacket(String dungeonType) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<DungeonCompassPacket> PACKET_ID = new CustomPacketPayload.Type<>(DungeonzMain.identifierOf("dungeon_compass_packet"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DungeonCompassPacket> PACKET_CODEC = StreamCodec.ofMember((value, buf) -> {
        buf.writeUtf(value.dungeonType);
    }, buf -> new DungeonCompassPacket(buf.readUtf()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return PACKET_ID;
    }

}
