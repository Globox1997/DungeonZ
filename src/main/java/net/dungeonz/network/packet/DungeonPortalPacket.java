package net.dungeonz.network.packet;

import net.dungeonz.DungeonzMain;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public record DungeonPortalPacket(String dungeonType, BlockPos blockPos, List<UUID> playerUuids, List<UUID> deadPlayerUuids, List<String> difficulties, Map<String, List<ItemStack>> possibleLoot,
                                  Map<String, List<ItemStack>> requiredItemStacks, int maxGroupSize, int minGroupSize, int waitingPlayerCount, int requiredLevel, int cooldownTime, String difficulty,
                                  boolean allowEnderPearl, boolean allowPositiveEffects, boolean allowElytra, boolean allowRespawn, boolean keepInventory, boolean privateGroup, Optional<ResourceLocation> backgroundId)
        implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<DungeonPortalPacket> PACKET_ID = new CustomPacketPayload.Type<>(DungeonzMain.identifierOf("dungeon_portal_packet"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DungeonPortalPacket> PACKET_CODEC = StreamCodec.ofMember((value, buf) -> {
        buf.writeUtf(value.dungeonType);
        buf.writeBlockPos(value.blockPos);
        buf.writeCollection(value.playerUuids, (buffer, uuid) -> buffer.writeUUID(uuid));
        buf.writeCollection(value.deadPlayerUuids, (buffer, uuid) -> buffer.writeUUID(uuid));
        buf.writeCollection(value.difficulties, FriendlyByteBuf::writeUtf);
        buf.writeMap(value.possibleLoot, FriendlyByteBuf::writeUtf, (buffer, stacks) -> ItemStack.LIST_STREAM_CODEC.encode(buf, stacks));
        buf.writeMap(value.requiredItemStacks, FriendlyByteBuf::writeUtf, (buffer, stacks) -> ItemStack.LIST_STREAM_CODEC.encode(buf, stacks));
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
        buf.writeOptional(value.backgroundId, FriendlyByteBuf::writeResourceLocation);

    }, buf -> new DungeonPortalPacket(buf.readUtf(), buf.readBlockPos(), buf.readList((buffer) -> FriendlyByteBuf.readUUID(buffer)), buf.readList((buffer) -> FriendlyByteBuf.readUUID(buffer)),
            buf.readList(FriendlyByteBuf::readUtf), buf.readMap(FriendlyByteBuf::readUtf, (bufx) -> ItemStack.LIST_STREAM_CODEC.decode(buf)),
            buf.readMap(FriendlyByteBuf::readUtf, (bufx) -> ItemStack.LIST_STREAM_CODEC.decode(buf)), buf.readInt(),
            buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readUtf(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(),
            buf.readOptional(FriendlyByteBuf::readResourceLocation)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return PACKET_ID;
    }

}
