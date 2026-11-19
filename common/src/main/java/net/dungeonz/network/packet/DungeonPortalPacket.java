package net.dungeonz.network.packet;

import net.dungeonz.DungeonzMain;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import java.util.HashMap;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public record DungeonPortalPacket(String dungeonType, BlockPos blockPos, List<UUID> playerUuids, List<UUID> deadPlayerUuids, List<String> difficulties, Map<String, List<ItemStack>> possibleLoot,
                                  Map<String, List<ItemStack>> requiredItemStacks, int maxGroupSize, int minGroupSize, int waitingPlayerCount, int requiredLevel, int cooldownTime, String difficulty,
                                  boolean allowEnderPearl, boolean allowPositiveEffects, boolean allowElytra, boolean allowRespawn, boolean keepInventory, boolean privateGroup, Optional<Identifier> backgroundId)
        implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<DungeonPortalPacket> PACKET_ID = new CustomPacketPayload.Type<>(DungeonzMain.identifierOf("dungeon_portal_packet"));

    private static final StreamCodec<ByteBuf, List<UUID>> UUID_LIST_CODEC = UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list());
    private static final StreamCodec<ByteBuf, List<String>> STRING_LIST_CODEC = ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list());
    private static final StreamCodec<RegistryFriendlyByteBuf, Map<String, List<ItemStack>>> ITEM_MAP_CODEC = ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8,
            ItemStack.OPTIONAL_LIST_STREAM_CODEC);

    public static final StreamCodec<RegistryFriendlyByteBuf, DungeonPortalPacket> PACKET_CODEC = StreamCodec.ofMember((value, buf) -> {
        buf.writeUtf(value.dungeonType);
        buf.writeBlockPos(value.blockPos);
        UUID_LIST_CODEC.encode(buf, value.playerUuids);
        UUID_LIST_CODEC.encode(buf, value.deadPlayerUuids);
        STRING_LIST_CODEC.encode(buf, value.difficulties);
        ITEM_MAP_CODEC.encode(buf, value.possibleLoot);
        ITEM_MAP_CODEC.encode(buf, value.requiredItemStacks);
        buf.writeInt(value.maxGroupSize);
        buf.writeInt(value.minGroupSize);
        buf.writeInt(value.waitingPlayerCount);
        buf.writeInt(value.requiredLevel);
        buf.writeInt(value.cooldownTime);
        buf.writeUtf(value.difficulty);
        buf.writeBoolean(value.allowEnderPearl);
        buf.writeBoolean(value.allowPositiveEffects);
        buf.writeBoolean(value.allowElytra);
        buf.writeBoolean(value.allowRespawn);
        buf.writeBoolean(value.keepInventory);
        buf.writeBoolean(value.privateGroup);
        buf.writeOptional(value.backgroundId, FriendlyByteBuf::writeIdentifier);

    }, buf -> new DungeonPortalPacket(buf.readUtf(), buf.readBlockPos(), UUID_LIST_CODEC.decode(buf), UUID_LIST_CODEC.decode(buf),
            STRING_LIST_CODEC.decode(buf), ITEM_MAP_CODEC.decode(buf),
            ITEM_MAP_CODEC.decode(buf), buf.readInt(),
            buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readUtf(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(),
            buf.readOptional(FriendlyByteBuf::readIdentifier)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return PACKET_ID;
    }

}
