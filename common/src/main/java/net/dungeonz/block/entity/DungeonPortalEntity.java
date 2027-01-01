package net.dungeonz.block.entity;

import net.dungeonz.block.screen.DungeonPortalScreenHandler;
import net.dungeonz.dungeon.Dungeon;
import net.dungeonz.dungeon.DungeonPlacementHandler;
import net.dungeonz.init.*;
import net.dungeonz.network.DungeonServerPacket;
import net.dungeonz.network.packet.DungeonPortalPacket;
import net.dungeonz.util.DungeonHelper;
import net.dungeonz.util.InventoryHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.TheEndPortalBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.Map.Entry;

public class DungeonPortalEntity extends TheEndPortalBlockEntity implements MenuProvider {

    private static final int MAX_WAITING_DISTANCE = 32;

    private final Component title = Component.translatable("container.dungeon_portal");
    private String dungeonType = "";
    private String difficulty = "";
    private boolean dungeonStructureGenerated = false;
    private List<UUID> dungeonPlayerUuids = new ArrayList<UUID>();
    private List<UUID> deadDungeonPlayerUuids = new ArrayList<UUID>();
    private int maxGroupSize = 0;
    private int minGroupSize = 0;
    private final List<UUID> waitingUuids = new ArrayList<UUID>();
    private int cooldownTime = 0;
    private int autoKickTime = 0;
    private boolean privateGroup = false;
    private HashMap<Integer, ArrayList<BlockPos>> blockBlockPosMap = new HashMap<Integer, ArrayList<BlockPos>>();
    private List<BlockPos> chestPosList = new ArrayList<BlockPos>();
    private List<BlockPos> exitPosList = new ArrayList<BlockPos>();
    private List<BlockPos> gatePosList = new ArrayList<BlockPos>();
    private Map<BlockPos, Integer> movingBlockMap = new HashMap<>();
    private Map<BlockPos, Powered> poweredBlockMap = new HashMap<>();
    private BlockPos bossBlockPos = new BlockPos(0, 0, 0);
    private BlockPos bossLootBlockPos = new BlockPos(0, 0, 0);
    private HashMap<BlockPos, Integer> spawnerPosEntityIdMap = new HashMap<BlockPos, Integer>();
    private HashMap<BlockPos, Integer> replacePosBlockIdMap = new HashMap<BlockPos, Integer>();
    private List<Integer> dungeonEdgeList = new ArrayList<Integer>();
    private int dungeonTeleportCountdown = 0;

    public DungeonPortalEntity(BlockPos pos, BlockState state) {
        super(BlockInit.DUNGEON_PORTAL_ENTITY, pos, state);
    }

    @Override
    protected void loadAdditional(ValueInput nbt) {
        super.loadAdditional(nbt);
        this.dungeonType = nbt.getStringOr("DungeonType", "");
        this.difficulty = nbt.getStringOr("Difficulty", "");
        this.dungeonStructureGenerated = nbt.getBooleanOr("DungeonStructureGenerated", false);
        this.dungeonPlayerUuids.clear();
        for (int i = 0; i < nbt.getIntOr("DungeonPlayerCount", 0); i++) {
            nbt.read("PlayerUUID" + i, UUIDUtil.CODEC).ifPresent(this.dungeonPlayerUuids::add);
        }
        this.deadDungeonPlayerUuids.clear();
        for (int i = 0; i < nbt.getIntOr("DeadDungeonPlayerCount", 0); i++) {
            nbt.read("DeadPlayerUUID" + i, UUIDUtil.CODEC).ifPresent(this.deadDungeonPlayerUuids::add);
        }
        this.maxGroupSize = nbt.getIntOr("MaxGroupSize", 0);
        this.minGroupSize = nbt.getIntOr("MinGroupSize", 0);
        this.cooldownTime = nbt.getIntOr("CooldownTime", 0);
        this.autoKickTime = nbt.getIntOr("AutoKickTime", 0);
        this.privateGroup = nbt.getBooleanOr("PrivateGroup", false);
        this.blockBlockPosMap.clear();
        if (nbt.getIntOr("BlockMapSize", 0) > 0) {
            for (int i = 0; i < nbt.getIntOr("BlockMapSize", 0); i++) {
                ArrayList<BlockPos> posList = new ArrayList<>();
                for (int u = 0; u < nbt.getIntOr("BlockListSize" + i, 0); u++) {
                    int[] blockPos = nbt.getIntArray("BlockPos" + i + "" + u).orElse(new int[0]);
                    posList.add(new BlockPos(blockPos[0], blockPos[1], blockPos[2]));
                }
                this.blockBlockPosMap.put(nbt.getIntOr("BlockId" + i, 0), posList);
            }
        }

        int[] bossPos = nbt.getIntArray("BossPos").orElse(new int[0]);
        if (bossPos.length > 0) {
            this.bossBlockPos = new BlockPos(bossPos[0], bossPos[1], bossPos[2]);
        }
        int[] bossLootPos = nbt.getIntArray("BossLootPos").orElse(new int[0]);
        if (bossLootPos.length > 0) {
            this.bossLootBlockPos = new BlockPos(bossLootPos[0], bossLootPos[1], bossLootPos[2]);
        }

        if (nbt.getIntOr("ChestListSize", 0) > 0) {
            this.chestPosList.clear();
            for (int i = 0; i < nbt.getIntOr("ChestListSize", 0); i++) {
                int[] chestPos = nbt.getIntArray("ChestPos" + i).orElse(new int[0]);
                this.chestPosList.add(new BlockPos(chestPos[0], chestPos[1], chestPos[2]));
            }
        }

        if (nbt.getIntOr("ExitListSize", 0) > 0) {
            this.exitPosList.clear();
            for (int i = 0; i < nbt.getIntOr("ExitListSize", 0); i++) {
                int[] exitPos = nbt.getIntArray("ExitPos" + i).orElse(new int[0]);
                this.exitPosList.add(new BlockPos(exitPos[0], exitPos[1], exitPos[2]));
            }
        }

        if (nbt.getIntOr("SpawnerMapSize", 0) > 0) {
            this.spawnerPosEntityIdMap.clear();
            for (int i = 0; i < nbt.getIntOr("SpawnerMapSize", 0); i++) {
                int[] spawnerPos = nbt.getIntArray("SpawnerPos" + i).orElse(new int[0]);
                this.spawnerPosEntityIdMap.put(new BlockPos(spawnerPos[0], spawnerPos[1], spawnerPos[2]), spawnerPos[3]);
            }
        }

        if (nbt.getIntOr("ReplacePosSize", 0) > 0) {
            this.replacePosBlockIdMap.clear();
            for (int i = 0; i < nbt.getIntOr("ReplacePosSize", 0); i++) {
                int[] replacePos = nbt.getIntArray("ReplacePos" + i).orElse(new int[0]);
                this.replacePosBlockIdMap.put(new BlockPos(replacePos[0], replacePos[1], replacePos[2]), replacePos[3]);
            }
        }

        if (nbt.getIntOr("MovingPosSize", 0) > 0) {
            this.movingBlockMap.clear();
            for (int i = 0; i < nbt.getIntOr("MovingPosSize", 0); i++) {
                int[] movingPos = nbt.getIntArray("MovingPos" + i).orElse(new int[0]);
                this.movingBlockMap.put(new BlockPos(movingPos[0], movingPos[1], movingPos[2]), movingPos[3]);
            }
        }

        if (nbt.getIntOr("PoweredPosSize", 0) > 0) {
            this.poweredBlockMap.clear();
            for (int i = 0; i < nbt.getIntOr("PoweredPosSize", 0); i++) {
                int[] poweredPos = nbt.getIntArray("PoweredPos" + i).orElse(new int[0]);
                boolean isPowered = poweredPos[4] == 1;
                this.poweredBlockMap.put(new BlockPos(poweredPos[0], poweredPos[1], poweredPos[2]), new Powered(poweredPos[3], isPowered, poweredPos[5], poweredPos[6], poweredPos.length > 7 ? poweredPos[7] : -1));
            }
        }

        if (nbt.getIntOr("DungeonEdgeSize", 0) > 0) {
            this.dungeonEdgeList.clear();
            for (int i = 0; i < nbt.getIntOr("DungeonEdgeSize", 0) / 3; i++) {
                int[] dungeonEdgePos = nbt.getIntArray("DungeonEdge" + i).orElse(new int[0]);
                this.dungeonEdgeList.add(dungeonEdgePos[0]);
                this.dungeonEdgeList.add(dungeonEdgePos[1]);
                this.dungeonEdgeList.add(dungeonEdgePos[2]);
            }
        }

        if (nbt.getIntOr("GateListSize", 0) > 0) {
            this.gatePosList.clear();
            for (int i = 0; i < nbt.getIntOr("GateListSize", 0); i++) {
                int[] gatePos = nbt.getIntArray("GatePos" + i).orElse(new int[0]);
                this.gatePosList.add(new BlockPos(gatePos[0], gatePos[1], gatePos[2]));
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput nbt) {
        super.saveAdditional(nbt);
        nbt.putString("DungeonType", this.dungeonType);
        nbt.putString("Difficulty", this.difficulty);
        nbt.putBoolean("DungeonStructureGenerated", this.dungeonStructureGenerated);
        nbt.putInt("DungeonPlayerCount", this.dungeonPlayerUuids.size());
        for (int i = 0; i < this.dungeonPlayerUuids.size(); i++) {
            nbt.store("PlayerUUID" + i, UUIDUtil.CODEC, this.dungeonPlayerUuids.get(i));
        }
        nbt.putInt("DeadDungeonPlayerCount", this.deadDungeonPlayerUuids.size());
        for (int i = 0; i < this.deadDungeonPlayerUuids.size(); i++) {
            nbt.store("DeadPlayerUUID" + i, UUIDUtil.CODEC, this.deadDungeonPlayerUuids.get(i));
        }
        nbt.putInt("MaxGroupSize", this.maxGroupSize);
        nbt.putInt("MinGroupSize", this.minGroupSize);
        nbt.putInt("CooldownTime", this.cooldownTime);
        nbt.putInt("AutoKickTime", this.autoKickTime);
        nbt.putBoolean("PrivateGroup", this.privateGroup);

        nbt.putInt("BlockMapSize", this.blockBlockPosMap.size());
        if (!this.blockBlockPosMap.isEmpty()) {
            int blockCount = 0;
            for (Entry<Integer, ArrayList<BlockPos>> entry : this.blockBlockPosMap.entrySet()) {
                nbt.putInt("BlockId" + blockCount, entry.getKey());
                nbt.putInt("BlockListSize" + blockCount, entry.getValue().size());
                for (int i = 0; i < entry.getValue().size(); i++) {
                    nbt.putIntArray("BlockPos" + blockCount + "" + i, new int[] { entry.getValue().get(i).getX(), entry.getValue().get(i).getY(), entry.getValue().get(i).getZ() });
                }
                blockCount++;
            }
        }
        nbt.putIntArray("BossPos", new int[] { this.bossBlockPos.getX(), this.bossBlockPos.getY(), this.bossBlockPos.getZ() });
        nbt.putIntArray("BossLootPos", new int[] { this.bossLootBlockPos.getX(), this.bossLootBlockPos.getY(), this.bossLootBlockPos.getZ() });

        nbt.putInt("ChestListSize", this.chestPosList.size());
        if (!this.chestPosList.isEmpty()) {
            for (int i = 0; i < this.chestPosList.size(); i++) {
                nbt.putIntArray("ChestPos" + i, new int[] { this.chestPosList.get(i).getX(), this.chestPosList.get(i).getY(), this.chestPosList.get(i).getZ() });
            }
        }

        nbt.putInt("ExitListSize", this.exitPosList.size());
        if (!this.exitPosList.isEmpty()) {
            for (int i = 0; i < this.exitPosList.size(); i++) {
                nbt.putIntArray("ExitPos" + i, new int[] { this.exitPosList.get(i).getX(), this.exitPosList.get(i).getY(), this.exitPosList.get(i).getZ() });
            }
        }

        nbt.putInt("SpawnerMapSize", this.spawnerPosEntityIdMap.size());
        if (!this.spawnerPosEntityIdMap.isEmpty()) {
            Iterator<Entry<BlockPos, Integer>> iterator = this.spawnerPosEntityIdMap.entrySet().iterator();
            int count = 0;
            while (iterator.hasNext()) {
                Entry<BlockPos, Integer> entry = iterator.next();
                nbt.putIntArray("SpawnerPos" + count, new int[] { entry.getKey().getX(), entry.getKey().getY(), entry.getKey().getZ(), entry.getValue() });
                count++;
            }
        }

        nbt.putInt("ReplacePosSize", this.replacePosBlockIdMap.size());
        if (!this.replacePosBlockIdMap.isEmpty()) {
            Iterator<Entry<BlockPos, Integer>> iterator = this.replacePosBlockIdMap.entrySet().iterator();
            int count = 0;
            while (iterator.hasNext()) {
                Entry<BlockPos, Integer> entry = iterator.next();
                nbt.putIntArray("ReplacePos" + count, new int[] { entry.getKey().getX(), entry.getKey().getY(), entry.getKey().getZ(), entry.getValue() });
                count++;
            }
        }

        nbt.putInt("MovingPosSize", this.movingBlockMap.size());
        if (!this.movingBlockMap.isEmpty()) {
            Iterator<Entry<BlockPos, Integer>> iterator = this.movingBlockMap.entrySet().iterator();
            int count = 0;
            while (iterator.hasNext()) {
                Entry<BlockPos, Integer> entry = iterator.next();
                nbt.putIntArray("MovingPos" + count, new int[] { entry.getKey().getX(), entry.getKey().getY(), entry.getKey().getZ(), entry.getValue() });
                count++;
            }
        }

        nbt.putInt("PoweredPosSize", this.poweredBlockMap.size());
        if (!this.poweredBlockMap.isEmpty()) {
            Iterator<Entry<BlockPos, Powered>> iterator = this.poweredBlockMap.entrySet().iterator();
            int count = 0;
            while (iterator.hasNext()) {
                Entry<BlockPos, Powered> entry = iterator.next();
                int isPowered = entry.getValue().getPowered() ? 1 : 0;
                nbt.putIntArray("PoweredPos" + count, new int[] { entry.getKey().getX(), entry.getKey().getY(), entry.getKey().getZ(), entry.getValue().getBlockId(), isPowered, entry.getValue().getFacing(), entry.getValue().getBlockFacing(), entry.getValue().getOpen() });
                count++;
            }
        }

        nbt.putInt("DungeonEdgeSize", this.dungeonEdgeList.size());
        if (!this.dungeonEdgeList.isEmpty()) {
            for (int i = 0; i < this.dungeonEdgeList.size() / 3; i++) {
                nbt.putIntArray("DungeonEdge" + i, new int[] { this.dungeonEdgeList.get(3 * i), this.dungeonEdgeList.get(1 + 3 * i), this.dungeonEdgeList.get(2 + 3 * i) });
            }
        }

        nbt.putInt("GateListSize", this.gatePosList.size());
        if (!this.gatePosList.isEmpty()) {
            for (int i = 0; i < this.gatePosList.size(); i++) {
                nbt.putIntArray("GatePos" + i, new int[] { this.gatePosList.get(i).getX(), this.gatePosList.get(i).getY(), this.gatePosList.get(i).getZ() });
            }
        }
    }

    public static void clientTick(Level world, BlockPos pos, BlockState state, DungeonPortalEntity blockEntity) {
    }

    public static void serverTick(Level world, BlockPos pos, BlockState state, DungeonPortalEntity blockEntity) {
        if (blockEntity.getDungeonPlayerCount() > 0) {
            if (blockEntity.autoKickTime == 0) {
                blockEntity.autoKickTime = (int) world.getGameTime() + 432000;
            } else if (blockEntity.autoKickTime < (int) world.getGameTime()) {
                if (blockEntity.getDungeon() != null) {
                    blockEntity.setCooldownTime(blockEntity.getDungeon().getCooldown() + (int) blockEntity.getLevel().getGameTime());
                    for (UUID playerUuid : new ArrayList<>(blockEntity.getDungeonPlayerUuids())) {
                        ServerPlayer player = world.getServer().getPlayerList().getPlayer(playerUuid);
                        if (player != null && DungeonHelper.getCurrentDungeon(player) != null && DungeonHelper.getDungeonPortalEntity(player) == blockEntity) {
                            DungeonHelper.teleportOutOfDungeon(player);
                            player.sendSystemMessage(Component.translatable("text.dungeonz.dungeon_autokick"));
                        }
                    }
                }
                blockEntity.getDungeonPlayerUuids().clear();
                blockEntity.getDeadDungeonPlayerUUIDs().clear();
                blockEntity.autoKickTime = 0;
            }
        } else if (blockEntity.autoKickTime != 0) {
            blockEntity.autoKickTime = 0;
        }
        if (world.getGameTime() % 20 == 0 && !blockEntity.getWaitingUuids().isEmpty()) {
            blockEntity.updateWaitingUuids((ServerLevel) world);
        }
        if (blockEntity.dungeonTeleportCountdown >= 1) {
            if (blockEntity.dungeonTeleportCountdown % 20 == 0) {
                for (int i = 0; i < blockEntity.getWaitingUuids().size(); i++) {
                    if (((ServerLevel) blockEntity.getLevel()).getEntity(blockEntity.getWaitingUuids().get(i)) != null
                            && ((ServerLevel) blockEntity.getLevel()).getEntity(blockEntity.getWaitingUuids().get(i)) instanceof ServerPlayer serverPlayerEntity) {
                        DungeonServerPacket.writeS2CDungeonTeleportCountdown(serverPlayerEntity, blockEntity.dungeonTeleportCountdown);
                    }
                }

            }
            blockEntity.dungeonTeleportCountdown--;

            if (blockEntity.getDungeon() == null) {
                blockEntity.dungeonTeleportCountdown = 0;
                blockEntity.getWaitingUuids().clear();
                return;
            }

            if (blockEntity.dungeonTeleportCountdown == (Math.max(1, ConfigInit.CONFIG.defaultDungeonTeleportCountdown) / 2)) {
//                CompletableFuture.runAsync(() -> DungeonPlacementHandler.refreshDungeon(((ServerWorld) blockEntity.getWorld()).getServer(), blockEntity.getWorld().getServer().getWorld(DimensionInit.DUNGEON_WORLD), blockEntity,
//                        blockEntity.getDungeon(), blockEntity.getDifficulty(), blockEntity.getDisableEffects()));
                DungeonPlacementHandler.refreshDungeon(((ServerLevel) blockEntity.getLevel()).getServer(), blockEntity.getLevel().getServer().getLevel(DimensionInit.DUNGEON_WORLD), blockEntity,
                        blockEntity.getDungeon(), blockEntity.getDifficulty());
            }

            if (blockEntity.dungeonTeleportCountdown == 0) {
                for (int i = 0; i < blockEntity.getWaitingUuids().size(); i++) {
                    if (((ServerLevel) blockEntity.getLevel()).getEntity(blockEntity.getWaitingUuids().get(i)) != null
                            && ((ServerLevel) blockEntity.getLevel()).getEntity(blockEntity.getWaitingUuids().get(i)) instanceof ServerPlayer serverPlayerEntity) {
                        DungeonHelper.payAndTeleportPlayer(serverPlayerEntity, blockEntity.getLevel().getServer().getLevel(DimensionInit.DUNGEON_WORLD), blockEntity, blockEntity.getBlockPos());
                    }
                }
                blockEntity.getWaitingUuids().clear();
            }
        }
    }

    @Override
    public Component getDisplayName() {
        if (this.getDungeon() != null) {
            return Component.translatable("dungeon." + this.getDungeonType());
        }
        return title;
    }

    @Override
    public CompoundTag getUpdateTag(Provider registryLookup) {
        return this.saveWithoutMetadata(registryLookup);
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player playerEntity) {
        return new DungeonPortalScreenHandler(syncId, playerInventory, this, ContainerLevelAccess.create(level, worldPosition));
    }

    @Override
    public boolean shouldRenderFace(Direction direction) {
        return true;
    }

    public DungeonPortalPacket getScreenOpeningData(ServerPlayer player) {
        List<String> difficulties = new ArrayList<String>();
        Map<String, List<ItemStack>> possibleLoot = new HashMap<>();
        Map<String, List<ItemStack>> requiredItemStacks = new HashMap<>();
        Optional<Identifier> backgroundId = Optional.empty();

        int requiredLevel = 0;
        boolean allowRespawn = false;
        boolean keepInventory = false;
        boolean allowPositiveEffects = false;
        boolean allowEnderPearl = false;
        boolean allowElytra = false;
        if (this.getDungeon() instanceof Dungeon dungeon) {
            difficulties = dungeon.getDifficultyList();
            possibleLoot = DungeonHelper.getPossibleLootItemStackMap(dungeon, player.level().getServer());
            requiredItemStacks = DungeonHelper.getRequiredItemStackList(dungeon);
            backgroundId = Optional.ofNullable(dungeon.getBackgroundId());
            requiredLevel = dungeon.getRequiredLevel();
            allowEnderPearl = dungeon.isEnderPearlAllowed();
            allowPositiveEffects = dungeon.isPositiveEffectsAllowed();
            allowRespawn = dungeon.isRespawnAllowed();
            keepInventory = dungeon.isKeepInventory();
            allowElytra = dungeon.isElytraAllowed();
        }

        return new DungeonPortalPacket(this.getDungeonType(), this.worldPosition, this.getDungeonPlayerUuids(), this.getDeadDungeonPlayerUUIDs(), difficulties, possibleLoot, requiredItemStacks, this.getMaxGroupSize(),
                this.getMinGroupSize(), this.getWaitingUuids().size(), requiredLevel, this.getCooldownTime(), this.getDifficulty(), allowEnderPearl, allowPositiveEffects, allowElytra, allowRespawn, keepInventory, this.getPrivateGroup(), backgroundId);
    }

    public void finishDungeon(ServerLevel world, BlockPos pos) {
        List<Player> players = world.getNearbyPlayers(TargetingConditions.forNonCombat().range(64.0), null, new AABB(pos).inflate(64.0, 64.0, 64.0));
        for (Player player : players) {
            CriteriaInit.DUNGEON_COMPLETION.trigger((ServerPlayer) player, this.getDungeonType(), this.getDifficulty());
        }
        world.playSound(null, pos, SoundInit.DUNGEON_COMPLETION_EVENT, SoundSource.BLOCKS, 1.0f, 0.9f + world.getRandom().nextFloat() * 0.2f);

        for (int i = 0; i < this.getExitPosList().size(); i++) {
            world.setBlock(this.getExitPosList().get(i), BlockInit.DUNGEON_PORTAL.defaultBlockState(), 3);
        }

        Dungeon dungeon = this.getDungeon();
        if (dungeon == null) {
            setChanged();
            return;
        }
        if (dungeon.getBossLootBlockId() != -1) {
            world.setBlock(this.getBossLootBlockPos(), Blocks.CHEST.defaultBlockState(), 3);
            InventoryHelper.fillInventoryWithLoot(world.getServer(), world, this.getBossLootBlockPos(), dungeon.getDifficultyBossLootTableMap().get(this.getDifficulty()));
        }

        this.setCooldownTime(dungeon.getCooldown() + (int) this.getLevel().getGameTime());
        setChanged();
    }

    @Nullable
    public Dungeon getDungeon() {
        return Dungeon.getDungeon(this.dungeonType);
    }

    public void setDungeonType(String dungeonType) {
        this.dungeonType = dungeonType;
    }

    public String getDungeonType() {
        return this.dungeonType;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    public String getDifficulty() {
        return this.difficulty;
    }

    public void setDungeonStructureGenerated() {
        this.dungeonStructureGenerated = true;
    }

    public boolean isDungeonStructureGenerated() {
        return this.dungeonStructureGenerated;
    }

    public void joinDungeon(UUID playerUuid) {
        if (!this.dungeonPlayerUuids.contains(playerUuid)) {
            this.dungeonPlayerUuids.add(playerUuid);
        }
    }

    public void leaveDungeon(UUID playerUuid) {
        this.dungeonPlayerUuids.remove(playerUuid);
    }

    public int getDungeonPlayerCount() {
        return this.dungeonPlayerUuids.size();
    }

    public void setDungeonPlayerUuids(List<UUID> dungeonPlayerUuids) {
        this.dungeonPlayerUuids = dungeonPlayerUuids;
    }

    public List<UUID> getDungeonPlayerUuids() {
        return this.dungeonPlayerUuids;
    }

    public void addDeadDungeonPlayerUuids(UUID deadDungeonPlayerUuids) {
        this.deadDungeonPlayerUuids.add(deadDungeonPlayerUuids);
    }

    public void setDeadDungeonPlayerUuids(List<UUID> deadDungeonPlayerUuids) {
        this.deadDungeonPlayerUuids = deadDungeonPlayerUuids;
    }

    public List<UUID> getDeadDungeonPlayerUUIDs() {
        return this.deadDungeonPlayerUuids;
    }

    // Might lead to issues if using "="
    public void setBlockMap(HashMap<Integer, ArrayList<BlockPos>> map) {
        this.blockBlockPosMap = map;
    }

    public HashMap<Integer, ArrayList<BlockPos>> getBlockMap() {
        return this.blockBlockPosMap;
    }

    public void setCooldownTime(int cooldownTime) {
        this.cooldownTime = cooldownTime;
    }

    public int getCooldownTime() {
        return this.cooldownTime;
    }

    public boolean isOnCooldown(int currentTime) {
        if (this.cooldownTime <= currentTime) {
            return false;
        }
        return true;
    }

    public void setMaxGroupSize(int maxGroupSize) {
        this.maxGroupSize = maxGroupSize;
    }

    public void setMinGroupSize(int minGroupSize) {
        this.minGroupSize = minGroupSize;
    }

    public List<UUID> getWaitingUuids() {
        return this.waitingUuids;
    }

    private void updateWaitingUuids(ServerLevel world) {
        Iterator<UUID> iterator = this.waitingUuids.iterator();
        while (iterator.hasNext()) {
            ServerPlayer player = world.getServer().getPlayerList().getPlayer(iterator.next());
            if (player == null) {
                iterator.remove();
            } else if (player.level() != world || player.isDeadOrDying() || !player.blockPosition().closerThan(this.getBlockPos(), MAX_WAITING_DISTANCE)) {
                iterator.remove();
                player.sendSystemMessage(Component.translatable("text.dungeonz.dungeon_queue_left"), false);
            }
        }
        if (this.waitingUuids.isEmpty()) {
            this.dungeonTeleportCountdown = 0;
        }
    }

    public void addWaitingUuid(UUID uuid) {
        if (!this.waitingUuids.contains(uuid)) {
            this.waitingUuids.add(uuid);
        }
    }

    public int getMaxGroupSize() {
        return this.maxGroupSize;
    }

    public int getMinGroupSize() {
        return this.minGroupSize;
    }

    public void setPrivateGroup(boolean privateGroup) {
        this.privateGroup = privateGroup;
    }

    public boolean getPrivateGroup() {
        return this.privateGroup;
    }

    public void setBossBlockPos(BlockPos pos) {
        this.bossBlockPos = pos;
    }

    public BlockPos getBossBlockPos() {
        return this.bossBlockPos;
    }

    public void setBossLootBlockPos(BlockPos pos) {
        this.bossLootBlockPos = pos;
    }

    public BlockPos getBossLootBlockPos() {
        return this.bossLootBlockPos;
    }

    public void setChestPosList(List<BlockPos> chestPosList) {
        this.chestPosList = chestPosList;
    }

    public List<BlockPos> getChestPosList() {
        return this.chestPosList;
    }

    public void setGatePosList(List<BlockPos> gatePosList) {
        this.gatePosList = gatePosList;
    }

    public List<BlockPos> getGatePosList() {
        return this.gatePosList;
    }

    public void setMovingBlockMap(Map<BlockPos, Integer> movingBlockMap) {
        this.movingBlockMap = movingBlockMap;
    }

    public Map<BlockPos, Integer> getMovingBlockMap() {
        return this.movingBlockMap;
    }

    public void setPoweredBlockMap(Map<BlockPos, Powered> poweredBlockMap) {
        this.poweredBlockMap = poweredBlockMap;
    }

    public Map<BlockPos, Powered> getPoweredBlockMap() {
        return this.poweredBlockMap;
    }

    public void setExitPosList(List<BlockPos> exitPosList) {
        this.exitPosList = exitPosList;
    }

    public List<BlockPos> getExitPosList() {
        return this.exitPosList;
    }

    public void addDungeonEdge(int edgeX, int edgeY, int edgeZ) {
        this.dungeonEdgeList.add(edgeX);
        this.dungeonEdgeList.add(edgeY);
        this.dungeonEdgeList.add(edgeZ);
    }

    public List<Integer> getDungeonEdgeList() {
        return this.dungeonEdgeList;
    }

    public void setSpawnerPosEntityIdMap(HashMap<BlockPos, Integer> spawnerPosEntityIdMap) {
        this.spawnerPosEntityIdMap = spawnerPosEntityIdMap;
    }

    public HashMap<BlockPos, Integer> getSpawnerPosEntityIdMap() {
        return this.spawnerPosEntityIdMap;
    }

    public void setReplaceBlockIdMap(HashMap<BlockPos, Integer> replacePosBlockIdMap) {
        this.replacePosBlockIdMap = replacePosBlockIdMap;
    }

    public void addReplaceBlockId(BlockPos pos, Block block) {
        this.replacePosBlockIdMap.put(pos, BuiltInRegistries.BLOCK.getId(block));
    }

    public HashMap<BlockPos, Integer> getReplaceBlockIdMap() {
        return this.replacePosBlockIdMap;
    }

    public boolean startDungeonTeleportCountdown(ServerLevel dungeonWorld) {
        if (!this.isDungeonStructureGenerated()) {
            if (!DungeonPlacementHandler.generateDungeonStructure(dungeonWorld, new BlockPos(0, 0, 0).offset(this.getBlockPos().getX() * 16, 100, this.getBlockPos().getZ() * 16), this)) {
                this.dungeonTeleportCountdown = 0;
                this.getWaitingUuids().clear();
                return false;
            }
            this.setDungeonStructureGenerated();
        } else {
            DungeonPlacementHandler.prepareDungeon(dungeonWorld, this);
        }
        this.dungeonTeleportCountdown = Math.max(1, ConfigInit.CONFIG.defaultDungeonTeleportCountdown);
        this.setChanged();
        return true;
    }

    public int getdungeonTeleportCountdown() {
        return this.dungeonTeleportCountdown;
    }

    public static class Powered {
        private final int blockId;
        private final boolean powered;
        private final int facing;
        private final int blockFacing;
        private final int open;

        public Powered(int blockId, boolean powered, int facing, int blockFacing, int open) {
            this.blockId = blockId;
            this.powered = powered;
            this.facing = facing;
            this.blockFacing = blockFacing;
            this.open = open;
        }

        public int getBlockId() {
            return blockId;
        }

        public boolean getPowered() {
            return powered;
        }

        // Horizontal facing
        public int getFacing() {
            return facing;
        }

        // Block facing for example: cealing
        // 0 = none, 1 = ("floor"), 2 = WALL("wall"), 3 = CEILING("ceiling");
        public int getBlockFacing() {
            return blockFacing;
        }

        public int getOpen() {
            return open;
        }
    }

}
