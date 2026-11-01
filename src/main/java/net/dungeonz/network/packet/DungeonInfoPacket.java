package net.dungeonz.network.packet;

import net.dungeonz.DungeonzMain;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import java.util.List;

public record DungeonInfoPacket(List<Integer> breakableBlockIdList, List<Integer> placeableBlockIdList, boolean allowElytra) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<DungeonInfoPacket> PACKET_ID = new CustomPacketPayload.Type<>(DungeonzMain.identifierOf("dungeon_info_packet"));

    private static final StreamCodec<ByteBuf, List<Integer>> INT_LIST_CODEC = ByteBufCodecs.INT.apply(ByteBufCodecs.list());

    public static final StreamCodec<RegistryFriendlyByteBuf, DungeonInfoPacket> PACKET_CODEC = StreamCodec.ofMember((value, buf) -> {
        INT_LIST_CODEC.encode(buf, value.breakableBlockIdList);
        INT_LIST_CODEC.encode(buf, value.placeableBlockIdList);
        buf.writeBoolean(value.allowElytra);
    }, buf -> new DungeonInfoPacket(INT_LIST_CODEC.decode(buf), INT_LIST_CODEC.decode(buf), buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return PACKET_ID;
    }

}
