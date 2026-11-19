package net.dungeonz.network;

import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.dungeonz.network.packet.*;
import org.jetbrains.annotations.Nullable;

import net.dungeonz.access.ClientPlayerAccess;
import net.dungeonz.access.InGameHudAccess;
import net.dungeonz.block.entity.DungeonGateEntity;
import net.dungeonz.block.entity.DungeonPortalEntity;
import net.dungeonz.block.screen.DungeonGateOpScreen;
import net.dungeonz.block.screen.DungeonPortalOpScreen;
import net.dungeonz.block.screen.DungeonPortalScreen;
import net.dungeonz.block.screen.DungeonPortalScreenHandler;
import net.dungeonz.init.SoundInit;
import net.dungeonz.item.screen.DungeonCompassScreen;
import net.dungeonz.platform.Services;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class DungeonClientPacket {

    public static void registerHandlers(ClientHandlerRegistrar registrar) {
        registrar.register(DungeonInfoPacket.PACKET_ID, DungeonClientPacket::handleInfo);
        registrar.register(DungeonSyncScreenPacket.PACKET_ID, DungeonClientPacket::handleSyncScreen);
        registrar.register(DungeonOpScreenPacket.PACKET_ID, DungeonClientPacket::handleOpScreen);
        registrar.register(DungeonCompassScreenPacket.PACKET_ID, DungeonClientPacket::handleCompassScreen);
        registrar.register(DungeonSyncGatePacket.PACKET_ID, DungeonClientPacket::handleSyncGate);
        registrar.register(DungeonTeleportCountdownPacket.PACKET_ID, DungeonClientPacket::handleTeleportCountdown);
    }

    public interface ClientHandlerRegistrar {
        <T extends CustomPacketPayload> void register(CustomPacketPayload.Type<T> type, Consumer<T> handler);
    }

    public static void handleInfo(DungeonInfoPacket payload) {
        Minecraft client = Minecraft.getInstance();
        List<Integer> breakableBlockIdList = payload.breakableBlockIdList();
        List<Integer> placeableBlockIdList = payload.placeableBlockIdList();
        boolean allowElytra = payload.allowElytra();
        ((ClientPlayerAccess) client.player).setClientDungeonInfo(breakableBlockIdList, placeableBlockIdList, allowElytra);
    }

    public static void handleSyncScreen(DungeonSyncScreenPacket payload) {
        Minecraft client = Minecraft.getInstance();
        BlockPos dungeonPortalPos = payload.blockPos();
        String difficulty = payload.difficulty();
        if (client.level.getBlockEntity(dungeonPortalPos) != null && client.level.getBlockEntity(dungeonPortalPos) instanceof DungeonPortalEntity dungeonPortalEntity) {
            dungeonPortalEntity.setDifficulty(difficulty);

            if (client.gui.screen() instanceof DungeonPortalScreen dungeonPortalScreen) {
                dungeonPortalScreen.difficultyButton.setText(Component.translatable("dungeonz.difficulty." + difficulty));
            }
            if (client.player.containerMenu instanceof DungeonPortalScreenHandler dungeonPortalScreenHandler) {
                dungeonPortalScreenHandler.getDungeonPortalEntity().setDifficulty(difficulty);
            }
        }
    }

    public static void handleOpScreen(DungeonOpScreenPacket payload) {
        Minecraft client = Minecraft.getInstance();
        BlockPos portalOrGatePos = payload.blockPos();
        String dungeonTypeOrBlockId = payload.blockIdOrDungeonType();
        String difficultyOrParticleId = payload.particleEffectOrDifficulty();
        String unlockItemId = payload.unlockItem();
        if (client.level.getBlockEntity(portalOrGatePos) != null) {
            if (client.level.getBlockEntity(portalOrGatePos) instanceof DungeonPortalEntity dungeonPortalEntity) {
                dungeonPortalEntity.setDungeonType(dungeonTypeOrBlockId);
                dungeonPortalEntity.setDifficulty(difficultyOrParticleId);
                client.gui.setScreen(new DungeonPortalOpScreen(portalOrGatePos));
            } else if (client.level.getBlockEntity(portalOrGatePos) instanceof DungeonGateEntity dungeonGateEntity) {
                dungeonGateEntity.setBlockId(Identifier.parse(dungeonTypeOrBlockId));
                dungeonGateEntity.setParticleEffectId(difficultyOrParticleId);
                dungeonGateEntity.setUnlockItemId(unlockItemId);
                client.gui.setScreen(new DungeonGateOpScreen(portalOrGatePos));
            }
        }
    }

    public static void handleCompassScreen(DungeonCompassScreenPacket payload) {
        Minecraft client = Minecraft.getInstance();
        String dungeonType = payload.dungeonType();
        List<String> dungeonIds = payload.dungeonIdList();
        client.gui.setScreen(new DungeonCompassScreen(dungeonType, dungeonIds));
    }

    public static void handleSyncGate(DungeonSyncGatePacket payload) {
        Minecraft client = Minecraft.getInstance();
        Set<BlockPos> dungeonGatesPosList = payload.dungeonGatesPosList();

        String blockId = payload.blockId();
        String particleId = payload.particleEffect();
        String unlockItemId = payload.unlockItem();
        Iterator<BlockPos> iterator = dungeonGatesPosList.iterator();
        while (iterator.hasNext()) {
            BlockPos pos = iterator.next();
            if (client.level.getBlockEntity(pos) != null && client.level.getBlockEntity(pos) instanceof DungeonGateEntity dungeonGateEntity) {
                dungeonGateEntity.setBlockId(Identifier.parse(blockId));
                dungeonGateEntity.setParticleEffectId(particleId);
                dungeonGateEntity.setUnlockItemId(unlockItemId);
            }
        }
    }

    public static void handleTeleportCountdown(DungeonTeleportCountdownPacket payload) {
        Minecraft client = Minecraft.getInstance();
        int dungeonTeleportCountdown = payload.countdownTicks();
        ((InGameHudAccess) client.gui).setDungeonCountdownTicks(dungeonTeleportCountdown);
        client.player.playSound(SoundInit.DUNGEON_COUNTDOWN_EVENT, 1.0f, 1.0f);
    }

    public static void writeC2SChangeDifficultyPacket(Minecraft client, BlockPos portalBlockPos) {
        Services.network().sendToServer(new DungeonDifficultyPacket(portalBlockPos));
    }

    public static void writeC2SChangePrivateGroupPacket(Minecraft client, BlockPos portalBlockPos, boolean privateGroup) {
        Services.network().sendToServer(new DungeonGroupPacket(portalBlockPos, privateGroup));
    }

    public static void writeC2SDungeonTeleportPacket(Minecraft client, BlockPos portalBlockPos, @Nullable UUID requiredMinGroupUuid) {
        Services.network().sendToServer(new DungeonTeleportPacket(portalBlockPos, requiredMinGroupUuid != null, requiredMinGroupUuid));
    }

    public static void writeC2SSetDungeonTypePacket(Minecraft client, String dungeonType, String defaultDifficulty, BlockPos portalBlockPos) {
        Services.network().sendToServer(new DungeonTypePacket(portalBlockPos, dungeonType, defaultDifficulty));
    }

    public static void writeC2SSetGateBlockPacket(Minecraft client, String blockId, String particleId, String unlockItemId, BlockPos portalBlockPos) {
        Services.network().sendToServer(new DungeonGatePacket(portalBlockPos, blockId, particleId, unlockItemId));
    }

    public static void writeC2SSetDungeonCompassPacket(Minecraft client, String dungeonType) {
        Services.network().sendToServer(new DungeonCompassPacket(dungeonType));
    }
}
