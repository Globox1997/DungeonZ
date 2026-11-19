package net.dungeonz.network.packet;

import net.dungeonz.DungeonzMain;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import java.util.List;

public record DungeonCompassScreenPacket(String dungeonType, List<String> dungeonIdList) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<DungeonCompassScreenPacket> PACKET_ID = new CustomPacketPayload.Type<>(DungeonzMain.identifierOf("dungeon_compass_screen_packet"));

    private static final StreamCodec<ByteBuf, List<String>> STRING_LIST_CODEC = ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list());

    public static final StreamCodec<RegistryFriendlyByteBuf, DungeonCompassScreenPacket> PACKET_CODEC = StreamCodec.ofMember((value, buf) -> {
        buf.writeUtf(value.dungeonType);
        STRING_LIST_CODEC.encode(buf, value.dungeonIdList);
    }, buf -> new DungeonCompassScreenPacket(buf.readUtf(), STRING_LIST_CODEC.decode(buf)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return PACKET_ID;
    }

}
