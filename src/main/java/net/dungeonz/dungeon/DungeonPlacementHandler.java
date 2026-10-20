package net.dungeonz.dungeon;

import net.dungeonz.DungeonzMain;
import net.dungeonz.access.BossEntityAccess;
import net.dungeonz.access.ServerPlayerAccess;
import net.dungeonz.block.DungeonGateBlock;
import net.dungeonz.block.entity.DungeonGateEntity;
import net.dungeonz.block.entity.DungeonPortalEntity;
import net.dungeonz.block.entity.DungeonSpawnerEntity;
import net.dungeonz.init.BlockInit;
import net.dungeonz.init.TagInit;
import net.dungeonz.util.InventoryHelper;
import net.dungeonz.util.PropertyUtil;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LandingBlock;
import net.minecraft.entity.*;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ChunkTicketType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructurePiecesCollector;
import net.minecraft.structure.StructureTemplateManager;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePoolBasedGenerator;
import net.minecraft.structure.pool.alias.StructurePoolAliasLookup;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.*;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.TeleportTarget;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.structure.JigsawStructure;
import net.minecraft.world.gen.structure.Structure;
import net.rpgdifficulty.api.MobStrengthener;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.Map.Entry;

public class DungeonPlacementHandler {

    public static TeleportTarget enter(ServerPlayerEntity serverPlayerEntity, ServerWorld dungeonWorld, ServerWorld oldWorld, DungeonPortalEntity portalEntity, BlockPos portalPos, String difficulty,
                                       boolean positiveEffects) {
        BlockPos playerBlockPos = serverPlayerEntity.getBlockPos().mutableCopy();

        if (oldWorld.getBlockState(playerBlockPos).isOf(BlockInit.DUNGEON_PORTAL) || oldWorld.getBlockState(playerBlockPos.down()).isOf(BlockInit.DUNGEON_PORTAL)) {
            if (oldWorld.getBlockState(playerBlockPos).isOf(BlockInit.DUNGEON_PORTAL)) {
                playerBlockPos = playerBlockPos.up();
            }
            for (int i = 0; i < 4; i++) {
                if (oldWorld.getBlockState(playerBlockPos.offset(Direction.fromHorizontal(i), 1).up(0)).isAir()
                        && oldWorld.getBlockState(playerBlockPos.offset(Direction.fromHorizontal(i), 1).up(1)).isAir()) {
                    playerBlockPos = playerBlockPos.offset(Direction.fromHorizontal(i), 1);
                    break;
                }
                if (i == 3) {
                    Vec3d vec3d = serverPlayerEntity.getRespawnTarget(true, TeleportTarget.NO_OP).pos();
                    playerBlockPos = BlockPos.ofFloored(vec3d.getX(), vec3d.getY(), vec3d.getZ());
                }
            }
        }
        ((ServerPlayerAccess) serverPlayerEntity).setDungeonInfo(oldWorld, portalPos, playerBlockPos);
        if (!positiveEffects) {
            serverPlayerEntity.clearStatusEffects();
        }

        portalEntity.joinDungeon(serverPlayerEntity.getUuid());

        return new TeleportTarget(dungeonWorld, Vec3d.of(new BlockPos(0, 0, 0).add(portalPos.getX() * 16, 100, portalPos.getZ() * 16)).add(0.5, 0, 0.5), Vec3d.ZERO, 0, 0, TeleportTarget.NO_OP);
    }

    public static TeleportTarget leave(ServerPlayerEntity serverPlayerEntity, ServerWorld serverWorld) {
        if (serverWorld.getBlockEntity(((ServerPlayerAccess) serverPlayerEntity).getDungeonPortalBlockPos()) != null) {
            ((DungeonPortalEntity) serverWorld.getBlockEntity(((ServerPlayerAccess) serverPlayerEntity).getDungeonPortalBlockPos())).leaveDungeon(serverPlayerEntity.getUuid());
        }
        return new TeleportTarget(serverWorld, Vec3d.of(((ServerPlayerAccess) serverPlayerEntity).getDungeonSpawnBlockPos()).add(0.5, 0, 0.5), Vec3d.ZERO, serverWorld.random.nextFloat() * 360F, 0,
                TeleportTarget.NO_OP);
    }

    public static boolean generateDungeonStructure(ServerWorld world, BlockPos pos, DungeonPortalEntity portalEntity) {
        Dungeon dungeon = portalEntity.getDungeon();
        if (dungeon == null) {
            return false;
        }
        Registry<StructurePool> registry = world.getRegistryManager().get(RegistryKeys.TEMPLATE_POOL);

        Optional<RegistryEntry.Reference<StructurePool>> registryEntry = registry.getEntry(RegistryKey.of(RegistryKeys.TEMPLATE_POOL, dungeon.getStructurePoolId()));
        if (registryEntry.isEmpty()) {
            DungeonzMain.LOGGER.error("Dungeon {} has an unknown structure pool {}", dungeon.getDungeonTypeId(), dungeon.getStructurePoolId());
            return false;
        }
        try {
            if (generate(world, portalEntity, dungeon, registryEntry.get(), DungeonzMain.identifierOf("spawn"), 64, pos, false)) {
                return true;
            }
        } catch (Exception exception) {
            DungeonzMain.LOGGER.error("Failed to generate dungeon {}", dungeon.getDungeonTypeId(), exception);
            return false;
        }
        DungeonzMain.LOGGER.error("Failed to generate dungeon {} from structure pool {}", dungeon.getDungeonTypeId(), dungeon.getStructurePoolId());
        return false;
    }

    private static boolean generate(ServerWorld world, DungeonPortalEntity portalEntity, Dungeon dungeon, RegistryEntry<StructurePool> structurePool, Identifier id, int size, BlockPos pos,
                                    boolean keepJigsaws) {
        ChunkGenerator chunkGenerator = world.getChunkManager().getChunkGenerator();
        StructureTemplateManager structureTemplateManager = world.getStructureTemplateManager();
        StructureAccessor structureAccessor = world.getStructureAccessor();
        Random random = world.getRandom();
        Structure.Context context = new Structure.Context(world.getRegistryManager(), chunkGenerator, chunkGenerator.getBiomeSource(), world.getChunkManager().getNoiseConfig(),
                structureTemplateManager, world.getSeed(), new ChunkPos(pos), world, registryEntry -> true);

        Optional<Structure.StructurePosition> optional = StructurePoolBasedGenerator.generate(context, structurePool, Optional.of(id), size, pos, false, Optional.empty(), 512,
                StructurePoolAliasLookup.EMPTY, JigsawStructure.DEFAULT_DIMENSION_PADDING, JigsawStructure.DEFAULT_LIQUID_SETTINGS);
        if (optional.isPresent()) {
            HashMap<Integer, ArrayList<BlockPos>> blockIdPosMap = new HashMap<Integer, ArrayList<BlockPos>>();
            ArrayList<BlockPos> chestPosList = new ArrayList<BlockPos>();
            ArrayList<BlockPos> exitPosList = new ArrayList<BlockPos>();
            ArrayList<BlockPos> gatePosList = new ArrayList<BlockPos>();
            Map<BlockPos, Integer> movingBlockMap = new HashMap<>();
            Map<BlockPos, DungeonPortalEntity.Powered> poweredBlockMap = new HashMap<>();
            HashMap<BlockPos, Integer> spawnerPosEntityIdMap = new HashMap<BlockPos, Integer>();
            Block exitBlock = Registries.BLOCK.get(dungeon.getExitBlockId());
            Block bossLootBlock = Registries.BLOCK.get(dungeon.getBossLootBlockId());

            StructurePiecesCollector structurePiecesCollector = optional.get().generate();
            for (StructurePiece structurePiece : structurePiecesCollector.toList().pieces()) {
                if (!(structurePiece instanceof PoolStructurePiece poolStructurePiece)) {
                    continue;
                }
                poolStructurePiece.generate(world, structureAccessor, chunkGenerator, random, BlockBox.infinite(), pos, keepJigsaws);

                portalEntity.addDungeonEdge(poolStructurePiece.getBoundingBox().getMinX(), poolStructurePiece.getBoundingBox().getMinY(), poolStructurePiece.getBoundingBox().getMinZ());
                portalEntity.addDungeonEdge(poolStructurePiece.getBoundingBox().getMaxX(), poolStructurePiece.getBoundingBox().getMaxY(), poolStructurePiece.getBoundingBox().getMaxZ());
                for (int i = poolStructurePiece.getBoundingBox().getMinX(); i <= poolStructurePiece.getBoundingBox().getMaxX(); i++) {
                    for (int u = poolStructurePiece.getBoundingBox().getMinY(); u <= poolStructurePiece.getBoundingBox().getMaxY(); u++) {
                        for (int o = poolStructurePiece.getBoundingBox().getMinZ(); o <= poolStructurePiece.getBoundingBox().getMaxZ(); o++) {
                            BlockPos checkPos = new BlockPos(i, u, o);
                            BlockState state = world.getBlockState(checkPos);
                            if (!state.isAir()) {
                                int blockId = Registries.BLOCK.getRawId(state.getBlock());
                                if (dungeon.containsBlockId(blockId)) {
                                    if (!blockIdPosMap.containsKey(blockId)) {
                                        ArrayList<BlockPos> newList = new ArrayList<BlockPos>();
                                        newList.add(checkPos);
                                        blockIdPosMap.put(blockId, newList);
                                    } else {
                                        blockIdPosMap.get(blockId).add(checkPos);
                                    }
                                } else if (dungeon.getBossBlockId() == blockId) {
                                    portalEntity.setBossBlockPos(checkPos);
                                } else if (state.isOf(Blocks.CHEST) || state.isOf(Blocks.BARREL) || state.isOf(Blocks.TRAPPED_CHEST)) {
                                    chestPosList.add(checkPos);
                                } else if (state.isOf(exitBlock)) {
                                    exitPosList.add(checkPos);
                                } else if (state.isOf(bossLootBlock)) {
                                    portalEntity.setBossLootBlockPos(checkPos);
                                } else if (state.isOf(BlockInit.DUNGEON_SPAWNER)) {
                                    spawnerPosEntityIdMap.put(checkPos, ((DungeonSpawnerEntity) world.getBlockEntity(checkPos)).getLogic().getEntityId());
                                } else if (state.isOf(BlockInit.DUNGEON_GATE)) {
                                    gatePosList.add(checkPos);
                                    if (world.getBlockEntity(checkPos) != null && ((DungeonGateEntity) world.getBlockEntity(checkPos)).getUnlockItem() == null) {
                                        DungeonGateEntity dungeonGateEntity = (DungeonGateEntity) world.getBlockEntity(checkPos);
                                        dungeonGateEntity.addDungeonEdge(poolStructurePiece.getBoundingBox().getMinX(), poolStructurePiece.getBoundingBox().getMinY(),
                                                poolStructurePiece.getBoundingBox().getMinZ());
                                        dungeonGateEntity.addDungeonEdge(poolStructurePiece.getBoundingBox().getMaxX(), poolStructurePiece.getBoundingBox().getMaxY(),
                                                poolStructurePiece.getBoundingBox().getMaxZ());
                                        dungeonGateEntity.markDirty();
                                    }
                                } else if (state.getBlock() instanceof LandingBlock) {
                                    movingBlockMap.put(checkPos, blockId);
                                } else if (state.contains(Properties.POWERED) && !state.isOf(Blocks.OBSERVER)) {
                                    poweredBlockMap.put(checkPos, new DungeonPortalEntity.Powered(blockId, state.get(Properties.POWERED), PropertyUtil.getHorizontalFacing(state), PropertyUtil.getBlockFacing(state)));
                                }
                            }
                        }
                    }
                }
            }
            portalEntity.setChestPosList(chestPosList);
            portalEntity.setExitPosList(exitPosList);
            portalEntity.setMovingBlockMap(movingBlockMap);
            portalEntity.setPoweredBlockMap(poweredBlockMap);
            portalEntity.setBlockMap(blockIdPosMap);
            portalEntity.setSpawnerPosEntityIdMap(spawnerPosEntityIdMap);
            portalEntity.setGatePosList(gatePosList);
            portalEntity.markDirty();
            return true;
        }
        return false;
    }

    public static void prepareDungeon(ServerWorld dungeonWorld, DungeonPortalEntity portalEntity) {
        List<ChunkPos> chunkPosList = new ArrayList<>();
        for (int i = 0; i < portalEntity.getDungeonEdgeList().size() / 6; i++) {
            int x1 = portalEntity.getDungeonEdgeList().get(6 * i);
            int z1 = portalEntity.getDungeonEdgeList().get(2 + 6 * i);

            int x2 = portalEntity.getDungeonEdgeList().get(3 + 6 * i);
            int z2 = portalEntity.getDungeonEdgeList().get(5 + 6 * i);

            int minChunkX = ChunkSectionPos.getSectionCoord(Math.min(x1, x2));
            int maxChunkX = ChunkSectionPos.getSectionCoord(Math.max(x1, x2));
            int minChunkZ = ChunkSectionPos.getSectionCoord(Math.min(z1, z2));
            int maxChunkZ = ChunkSectionPos.getSectionCoord(Math.max(z1, z2));
            for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
                for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                    ChunkPos chunkPos = new ChunkPos(chunkX, chunkZ);
                    if (!chunkPosList.contains(chunkPos)) {
                        chunkPosList.add(chunkPos);
                    }
                }
            }
        }
        for (ChunkPos chunkPos : chunkPosList) {
            dungeonWorld.getChunkManager().addTicket(ChunkTicketType.PORTAL, chunkPos, 1, chunkPos.getStartPos());
        }
    }

    public static void refreshDungeon(MinecraftServer server, ServerWorld world, DungeonPortalEntity portalEntity, Dungeon dungeon, String difficulty) {

        // Could be tested with create = true
        // world.getChunkManager().threadedAnvilChunkStorage.getChunk(holder, requiredStatus).thenApply(either -> {
        // // This block will be executed when the CompletableFuture completes
        // // either contains the result of the getChunk method
        // return either.map(chunk -> {
        // // Do something with the Chunk
        // System.out.println("Got chunk: " + chunk);
        // return chunk;
        // }, unloaded -> {
        // // Handle the Unloaded case
        // System.out.println("Chunk is unloaded");
        // return null;
        // });
        // }).thenAccept(result -> {
        // // This block will be executed after the thenApply block
        // System.out.println("Completed processing of chunk");
        // });

        // Refresh mobs
        for (int u = 0; u < portalEntity.getDungeonEdgeList().size() / 6; u++) {
            List<Entity> entities = world.getOtherEntities(null,
                    new Box(portalEntity.getDungeonEdgeList().get(6 * u), portalEntity.getDungeonEdgeList().get(1 + 6 * u), portalEntity.getDungeonEdgeList().get(2 + 6 * u),
                            portalEntity.getDungeonEdgeList().get(3 + 6 * u), portalEntity.getDungeonEdgeList().get(4 + 6 * u), portalEntity.getDungeonEdgeList().get(5 + 6 * u)));

            for (Entity entity : entities) {
                if (!(entity instanceof ServerPlayerEntity)
                        && (entity instanceof LivingEntity || entity instanceof ItemEntity || entity instanceof ProjectileEntity)) {
                    entity.discard();
                }
            }
        }
        portalEntity.setDifficulty(difficulty);

        for (Entry<Integer, ArrayList<BlockPos>> entry : portalEntity.getBlockMap().entrySet()) {
            int replacementBlockId = dungeon.getBlockIdBlockReplacementMap().getOrDefault(entry.getKey(), -1);
            List<EntityType<?>> entityTypes = dungeon.getBlockIdEntityMap().getOrDefault(entry.getKey(), List.of());
            HashMap<String, Float> spawnChanceMap = dungeon.getBlockIdEntitySpawnChanceMap().get(entry.getKey());
            float spawnChance = spawnChanceMap != null ? spawnChanceMap.getOrDefault(difficulty, 0.0f) : 0.0f;
            for (int i = 0; i < entry.getValue().size(); i++) {
                if (replacementBlockId != -1) {
                    if (replacementBlockId == 0) {
                        world.removeBlock(entry.getValue().get(i), false);
                    } else {
                        world.setBlockState(entry.getValue().get(i), Registries.BLOCK.get(replacementBlockId).getDefaultState(), 3);
                    }
                }
                if (!entityTypes.isEmpty() && world.getRandom().nextFloat() < spawnChance) {
                    MobEntity mobEntity = createMob(world, entityTypes.get(world.getRandom().nextInt(entityTypes.size())), null);
                    if (mobEntity == null) {
                        continue;
                    }
                    // hopefully initialize doesn't lead to problems
                    mobEntity.initialize(world, world.getLocalDifficulty(entry.getValue().get(i)), SpawnReason.STRUCTURE, null);
                    mobEntity.setPersistent();
                    strengthenMob(mobEntity, dungeon, difficulty, false);
                    mobEntity.refreshPositionAndAngles(entry.getValue().get(i), 360f * world.getRandom().nextFloat(), 0.0f);
                    world.spawnEntity(mobEntity);
                }
            }
        }

        // Refresh boss
        int bossReplacementBlockId = dungeon.getBlockIdBlockReplacementMap().getOrDefault(dungeon.getBossBlockId(), -1);
        if (bossReplacementBlockId != -1) {
            if (bossReplacementBlockId == 0) {
                world.removeBlock(portalEntity.getBossBlockPos(), false);
            } else {
                world.setBlockState(portalEntity.getBossBlockPos(), Registries.BLOCK.get(bossReplacementBlockId).getDefaultState(), 3);
            }
        }
        MobEntity bossEntity = createMob(world, dungeon.getBossEntityType(), dungeon.getBossNbtCompound());
        if (bossEntity != null) {
            bossEntity.initialize(world, world.getLocalDifficulty(portalEntity.getBossBlockPos()), SpawnReason.STRUCTURE, null);
            bossEntity.setPersistent();
            ((BossEntityAccess) bossEntity).setBoss(portalEntity.getPos(), portalEntity.getWorld().getRegistryKey().getValue().toString());
            strengthenMob(bossEntity, dungeon, difficulty, true);
            bossEntity.refreshPositionAndAngles(portalEntity.getBossBlockPos(), 360f * world.getRandom().nextFloat(), 0.0f);
            world.spawnEntity(bossEntity);
        } else {
            DungeonzMain.LOGGER.error("Failed to spawn the boss of dungeon {}", dungeon.getDungeonTypeId());
        }

        // Refresh chests
        List<String> lootTableIds = dungeon.getDifficultyLootTableIdMap().getOrDefault(difficulty, List.of());
        for (int i = 0; i < portalEntity.getChestPosList().size(); i++) {
            if (lootTableIds.isEmpty()) {
                break;
            }
            String lootTableString = lootTableIds.get(world.getRandom().nextInt(lootTableIds.size()));
            InventoryHelper.fillInventoryWithLoot(server, world, portalEntity.getChestPosList().get(i), lootTableString);
        }
        // Refresh exit
        for (int i = 0; i < portalEntity.getExitPosList().size(); i++) {
            world.setBlockState(portalEntity.getExitPosList().get(i),
                    dungeon.getBlockIdBlockReplacementMap().containsKey(dungeon.getExitBlockId()) && dungeon.getBlockIdBlockReplacementMap().get(dungeon.getExitBlockId()) != -1
                            ? Registries.BLOCK.get(dungeon.getBlockIdBlockReplacementMap().get(dungeon.getExitBlockId())).getDefaultState()
                            : Registries.BLOCK.get(dungeon.getExitBlockId()).getDefaultState(),
                    3);
        } // Refresh gates
        for (int i = 0; i < portalEntity.getGatePosList().size(); i++) {
            BlockState gateState = world.getBlockState(portalEntity.getGatePosList().get(i));
            if (gateState.isOf(BlockInit.DUNGEON_GATE)) {
                world.setBlockState(portalEntity.getGatePosList().get(i), gateState.with(DungeonGateBlock.ENABLED, true));
            }
        }
        // Refresh boss loot
        if (dungeon.getBossLootBlockId() != -1) {
            int bossLootReplacementBlockId = dungeon.getBlockIdBlockReplacementMap().getOrDefault(dungeon.getBossLootBlockId(), -1);
            world.setBlockState(portalEntity.getBossLootBlockPos(),
                    bossLootReplacementBlockId != -1 ? Registries.BLOCK.get(bossLootReplacementBlockId).getDefaultState() : Registries.BLOCK.get(dungeon.getBossLootBlockId()).getDefaultState(), 3);
        }
        // Refresh spawner
        for (Entry<BlockPos, Integer> entry : portalEntity.getSpawnerPosEntityIdMap().entrySet()) {
            world.setBlockState(entry.getKey(), BlockInit.DUNGEON_SPAWNER.getDefaultState(), 3);
            if (world.getBlockEntity(entry.getKey()) instanceof DungeonSpawnerEntity dungeonSpawnerEntity) {
                dungeonSpawnerEntity.getLogic().setDungeonInfo(dungeon, difficulty, dungeon.getSpawnerEntityIdMap().getOrDefault(entry.getValue(), 0), Registries.ENTITY_TYPE.get(entry.getValue()));
                dungeonSpawnerEntity.markDirty();
            }
        }
        // Refresh blocks
        for (Entry<BlockPos, Integer> entry : portalEntity.getReplaceBlockIdMap().entrySet()) {
            world.setBlockState(entry.getKey(), Registries.BLOCK.get(entry.getValue()).getDefaultState(), 3);
        }
        // Refresh powered blocks
        for (Entry<BlockPos, DungeonPortalEntity.Powered> entry : portalEntity.getPoweredBlockMap().entrySet()) {
            BlockState blockState = Registries.BLOCK.get(entry.getValue().getBlockId()).getDefaultState().with(Properties.POWERED, entry.getValue().getPowered());
            boolean hasFacing = blockState.contains(Properties.HORIZONTAL_FACING);
            if (hasFacing) {
                blockState = blockState.with(Properties.HORIZONTAL_FACING, Direction.fromHorizontal(entry.getValue().getFacing()));
            }
            if (blockState.contains(Properties.BLOCK_FACE)) {
                blockState = blockState.with(Properties.BLOCK_FACE, PropertyUtil.getBlockFacing(entry.getValue().getBlockFacing()));
            }
            world.setBlockState(entry.getKey(), blockState, 3);
            world.updateNeighborsAlways(entry.getKey(), world.getBlockState(entry.getKey()).getBlock());
            if (hasFacing) {
                world.updateNeighborsAlways(entry.getKey().offset(world.getBlockState(entry.getKey()).get(Properties.HORIZONTAL_FACING).getOpposite()), world.getBlockState(entry.getKey()).getBlock());
            }
        }
        // Refresh moving blocks
        List<BlockPos> freshPlacedBlockPoses = new ArrayList<>();
        for (Entry<BlockPos, Integer> entry : portalEntity.getMovingBlockMap().entrySet()) {
            Block block = Registries.BLOCK.get(entry.getValue());
            if (!world.getBlockState(entry.getKey()).isOf(block)) {
                for (int i = 1; i < 50; i++) {
                    BlockPos checkPos = entry.getKey().down(i);
                    if (freshPlacedBlockPoses.contains(checkPos)) {
                        continue;
                    }
                    if (world.getBlockState(checkPos).isOf(block)) {
                        world.removeBlock(checkPos, false);
                        break;
                    }
                }
                world.setBlockState(entry.getKey(), Registries.BLOCK.get(entry.getValue()).getDefaultState(), 3);
                freshPlacedBlockPoses.add(entry.getKey());
            }
        }
        portalEntity.getDungeonPlayerUuids().clear();
        portalEntity.getDeadDungeonPlayerUUIDs().clear();
        portalEntity.markDirty();
    }

    @Nullable
    private static MobEntity createMob(ServerWorld world, EntityType<?> type, @Nullable NbtCompound nbt) {
        MobEntity mobEntity;
        try {
            Object entity = type.create(world);
            if (!(entity instanceof MobEntity)) {
                throw new IllegalStateException("Trying to spawn a non-mob: " + Registries.ENTITY_TYPE.getId(type));
            }
            mobEntity = (MobEntity) entity;

        } catch (Exception exception) {
            DungeonzMain.LOGGER.warn("Failed to create mob", exception);
            return null;
        }
        if (nbt != null) {
            NbtCompound nbtCompound = mobEntity.writeNbt(new NbtCompound());
            nbtCompound.copyFrom(nbt);
            mobEntity.readNbt(nbtCompound);
        }
        if (mobEntity.getType().isIn(TagInit.IMMUNE_TO_ZOMBIFICATION)) {
            NbtCompound nbtCompound = mobEntity.writeNbt(new NbtCompound());
            nbtCompound.putBoolean("IsImmuneToZombification", true);
            mobEntity.readNbt(nbtCompound);
        }
        return mobEntity;
    }

    public static void strengthenMob(MobEntity mobEntity, Dungeon dungeon, String difficulty, boolean isBossEntity) {
        double mobHealth = mobEntity.getAttributeValue(EntityAttributes.GENERIC_MAX_HEALTH);
        double mobDamage = 0.0D;
        double mobProtection = 0.0D;
        double mobSpeed = 0.0D;

        boolean hasAttackDamageAttribute = mobEntity.getAttributes().hasAttribute(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        boolean hasArmorAttribute = mobEntity.getAttributes().hasAttribute(EntityAttributes.GENERIC_ARMOR);
        boolean hasSpeedAttribute = mobEntity.getAttributes().hasAttribute(EntityAttributes.GENERIC_MOVEMENT_SPEED);

        if (hasAttackDamageAttribute) {
            mobDamage = mobEntity.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        }
        if (hasArmorAttribute) {
            mobProtection = mobEntity.getAttributeValue(EntityAttributes.GENERIC_ARMOR);
        }
        if (hasSpeedAttribute) {
            mobSpeed = mobEntity.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        }

        float healthFactor = 0.0f;
        float damageFactor = 0.0f;
        float protectionFactor = 0.0f;
        float speedFactor = 0.0f;

        if (isBossEntity) {
            healthFactor = dungeon.getDifficultyBossHealthModificatorMap().getOrDefault(difficulty, 1.0f);
            damageFactor = dungeon.getDifficultyBossDamageModificatorMap().getOrDefault(difficulty, 1.0f);
            protectionFactor = dungeon.getDifficultyBossProtectionModificatorMap().getOrDefault(difficulty, 1.0f);
            speedFactor = dungeon.getDifficultyBossSpeedModificatorMap().getOrDefault(difficulty, 1.0f);
        } else {
            healthFactor = dungeon.getDifficultyMobHealthModificatorMap().getOrDefault(difficulty, 1.0f);
            damageFactor = dungeon.getDifficultyMobDamageModificatorMap().getOrDefault(difficulty, 1.0f);
            protectionFactor = dungeon.getDifficultyMobProtectionModificatorMap().getOrDefault(difficulty, 1.0f);
            speedFactor = dungeon.getDifficultyMobSpeedModificatorMap().getOrDefault(difficulty, 1.0f);
        }

        mobHealth *= healthFactor;
        mobDamage *= damageFactor;
        mobProtection *= protectionFactor;
        mobSpeed *= speedFactor;

        // round factor
        mobHealth = Math.round(mobHealth * 100.0D) / 100.0D;
        mobDamage = Math.round(mobDamage * 100.0D) / 100.0D;
        mobProtection = Math.round(mobProtection * 100.0D) / 100.0D;
        mobSpeed = Math.round(mobSpeed * 100.0D) / 100.0D;

        // Set Values
        mobEntity.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(mobHealth);
        mobEntity.heal(mobEntity.getMaxHealth());
        if (hasAttackDamageAttribute) {
            mobEntity.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE).setBaseValue(mobDamage);
        }
        if (hasArmorAttribute) {
            mobEntity.getAttributeInstance(EntityAttributes.GENERIC_ARMOR).setBaseValue(mobProtection);
        }
        if (hasSpeedAttribute) {
            mobEntity.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED).setBaseValue(mobSpeed);
        }
        if (DungeonzMain.isRpgDifficultyLoaded) {
            MobStrengthener.setMobHealthMultiplier(mobEntity, healthFactor);
        }

    }

}
