package net.dungeonz.block.logic;

import com.mojang.logging.LogUtils;
import java.util.Optional;

import net.dungeonz.dungeon.Dungeon;
import net.dungeonz.dungeon.DungeonPlacementHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.EntityGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

public abstract class DungeonSpawnerLogic {
    private static final Logger LOGGER = LogUtils.getLogger();
    private int spawnDelay = 20;
    private WeightedList<SpawnData> spawnPotentials = WeightedList.of();
    private SpawnData spawnEntry = new SpawnData();
    private double randomParticleValueOne;
    private double randomParticleValueTwo;
    private int minSpawnDelay = 200;
    private int maxSpawnDelay = 800;
    private int spawnCount = 4;
    @Nullable
    private Entity renderedEntity;
    private int maxNearbyEntities = 6;
    private int requiredPlayerRange = 16;
    private int spawnRange = 4;
    private int maxSpawnCount = 0;
    private int totalSpawnCount = 0;
    private String difficulty = "";
    private Dungeon dungeon = null;
    private int entityTypeId = 0;

    private boolean isPlayerInRange(Level world, BlockPos pos) {
        return isPlayerInRange(world, (double) pos.getX() + 0.5, (double) pos.getY() + 0.5, (double) pos.getZ() + 0.5, this.requiredPlayerRange);
    }

    private boolean isPlayerInRange(EntityGetter world, double x, double y, double z, double range) {
        for (Player playerEntity : world.players()) {
            if (!EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(playerEntity) || !EntitySelector.LIVING_ENTITY_STILL_ALIVE.test(playerEntity))
                continue;
            double d = playerEntity.distanceToSqr(x, y, z);
            if (!(range < 0.0) && !(d < range * range))
                continue;
            return true;
        }
        return false;
    }

    public void clientTick(Level world, BlockPos pos) {
        if (!this.isPlayerInRange(world, pos)) {
            this.randomParticleValueTwo = this.randomParticleValueOne;
        } else {
            RandomSource random = world.getRandom();
            double d = (double) pos.getX() + random.nextDouble();
            double e = (double) pos.getY() + random.nextDouble();
            double f = (double) pos.getZ() + random.nextDouble();
            world.addParticle(ParticleTypes.SMOKE, d, e, f, 0.0, 0.0, 0.0);
            world.addParticle(ParticleTypes.FLAME, d, e, f, 0.0, 0.0, 0.0);
            if (this.spawnDelay > 0) {
                --this.spawnDelay;
            }
            this.randomParticleValueTwo = this.randomParticleValueOne;
            this.randomParticleValueOne = (this.randomParticleValueOne + (double) (1000.0f / ((float) this.spawnDelay + 200.0f))) % 360.0;
        }
    }

    public void serverTick(ServerLevel world, BlockPos pos) {
        if (!this.isPlayerInRange(world, pos)) {
            return;
        }
        if (this.spawnDelay == -1) {
            this.updateSpawns(world, pos);
        }
        if (this.spawnDelay > 0) {
            --this.spawnDelay;
            return;
        }

        boolean bl = false;
        RandomSource random = world.getRandom();
        for (int i = 0; i < this.spawnCount; ++i) {
            try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(this::toString, LOGGER)) {
                ValueInput input = TagValueInput.create(reporter, world.registryAccess(), this.spawnEntry.getEntityToSpawn());
                Optional<EntityType<?>> optional = EntityType.by(input);
                if (optional.isEmpty()) {
                    this.updateSpawns(world, pos);
                    return;
                }
                Vec3 spawnPos = input.read("Pos", Vec3.CODEC).orElseGet(() -> new Vec3(pos.getX() + (random.nextDouble() - random.nextDouble()) * this.spawnRange + 0.5,
                        pos.getY() + random.nextInt(3) - 1, pos.getZ() + (random.nextDouble() - random.nextDouble()) * this.spawnRange + 0.5));
                if (!world.noCollision(optional.get().getSpawnAABB(spawnPos.x, spawnPos.y, spawnPos.z))) {
                    continue;
                }
                BlockPos blockPos = BlockPos.containing(spawnPos);
                if (!SpawnPlacements.checkSpawnRules(optional.get(), world, EntitySpawnReason.SPAWNER, blockPos, world.getRandom())) {
                    continue;
                }
                Entity entity2 = EntityType.loadEntityRecursive(input, world, EntitySpawnReason.SPAWNER, entity -> {
                    entity.snapTo(spawnPos.x, spawnPos.y, spawnPos.z, entity.getYRot(), entity.getXRot());
                    return entity;
                });
                if (entity2 == null) {
                    this.updateSpawns(world, pos);
                    return;
                }
                int k = world.getEntitiesOfClass(entity2.getClass(), new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1).inflate(this.spawnRange)).size();
                if (k >= this.maxNearbyEntities) {
                    this.updateSpawns(world, pos);
                    return;
                }
                entity2.snapTo(entity2.getX(), entity2.getY(), entity2.getZ(), random.nextFloat() * 360.0f, 0.0f);
                if (entity2 instanceof Mob mobEntity) {
                    if (this.spawnEntry.getCustomSpawnRules().isEmpty() && !mobEntity.checkSpawnRules(world, EntitySpawnReason.SPAWNER) || !mobEntity.checkSpawnObstruction(world))
                        continue;
                    if (this.spawnEntry.getEntityToSpawn().size() == 1 && this.spawnEntry.getEntityToSpawn().getString("id").isPresent()) {
                        mobEntity.finalizeSpawn(world, world.getCurrentDifficultyAt(entity2.blockPosition()), EntitySpawnReason.SPAWNER, null);
                    }
                    if (dungeon != null) {
                        DungeonPlacementHandler.strengthenMob(mobEntity, dungeon, difficulty, false);
                    }
                }
                if (!world.tryAddFreshEntityWithPassengers(entity2)) {
                    this.updateSpawns(world, pos);
                    return;
                }
                this.totalSpawnCount++;
                world.levelEvent(LevelEvent.PARTICLES_MOBBLOCK_SPAWN, pos, 0);
                world.gameEvent(entity2, GameEvent.ENTITY_PLACE, blockPos);
                if (entity2 instanceof Mob mob) {
                    mob.spawnAnim();
                }
                bl = true;
                if (this.maxSpawnCount != 0 && this.maxSpawnCount <= this.totalSpawnCount) {
                    break;
                }
            }
        }
        if (bl) {
            this.updateSpawns(world, pos);
        }
        if (this.maxSpawnCount != 0 && this.maxSpawnCount <= this.totalSpawnCount) {
            world.destroyBlock(pos, false);
        }
    }

    private void updateSpawns(Level world, BlockPos pos) {
        RandomSource random = world.getRandom();
        this.spawnDelay = this.maxSpawnDelay <= this.minSpawnDelay ? this.minSpawnDelay : this.minSpawnDelay + random.nextInt(this.maxSpawnDelay - this.minSpawnDelay);
        this.spawnPotentials.getRandom(random).ifPresent(spawnPotential -> this.setSpawnEntry(world, pos, spawnPotential));
        this.sendStatus(world, pos, 1);
    }

    public void readNbt(@Nullable Level world, BlockPos pos, ValueInput nbt) {
        this.spawnDelay = nbt.getShortOr("Delay", (short) 20);
        nbt.read("SpawnData", SpawnData.CODEC).ifPresent(spawnData -> this.setSpawnEntry(world, pos, spawnData));
        this.spawnPotentials = nbt.read("SpawnPotentials", SpawnData.LIST_CODEC).orElseGet(() -> WeightedList.of(this.spawnEntry));
        this.minSpawnDelay = nbt.getIntOr("MinSpawnDelay", 200);
        this.maxSpawnDelay = nbt.getIntOr("MaxSpawnDelay", 800);
        this.spawnCount = nbt.getIntOr("SpawnCount", 4);
        this.maxNearbyEntities = nbt.getIntOr("MaxNearbyEntities", 6);
        this.requiredPlayerRange = nbt.getIntOr("RequiredPlayerRange", 16);
        this.spawnRange = nbt.getIntOr("SpawnRange", 4);
        this.renderedEntity = null;
        this.maxSpawnCount = nbt.getIntOr("MaxSpawnCount", 0);
        this.totalSpawnCount = nbt.getIntOr("TotalSpawnCount", 0);
        this.difficulty = nbt.getStringOr("Difficulty", "");
        nbt.getString("Dungeon").ifPresent(dungeonType -> this.dungeon = Dungeon.getDungeon(dungeonType));
        this.entityTypeId = nbt.getIntOr("EntityTypeId", 0);
    }

    public void writeNbt(ValueOutput nbt) {
        nbt.putShort("Delay", (short) this.spawnDelay);
        nbt.putShort("MinSpawnDelay", (short) this.minSpawnDelay);
        nbt.putShort("MaxSpawnDelay", (short) this.maxSpawnDelay);
        nbt.putShort("SpawnCount", (short) this.spawnCount);
        nbt.putShort("MaxNearbyEntities", (short) this.maxNearbyEntities);
        nbt.putShort("RequiredPlayerRange", (short) this.requiredPlayerRange);
        nbt.putShort("SpawnRange", (short) this.spawnRange);
        nbt.store("SpawnData", SpawnData.CODEC, this.spawnEntry);
        nbt.store("SpawnPotentials", SpawnData.LIST_CODEC, this.spawnPotentials);
        nbt.putInt("MaxSpawnCount", this.maxSpawnCount);
        nbt.putInt("TotalSpawnCount", this.totalSpawnCount);
        nbt.putString("Difficulty", this.difficulty);
        if (this.dungeon != null) {
            nbt.putString("Dungeon", this.dungeon.getDungeonTypeId());
        }
        nbt.putInt("EntityTypeId", this.entityTypeId);
    }

    @Nullable
    public Entity getRenderedEntity(Level world) {
        if (this.renderedEntity == null) {
            CompoundTag entityToSpawn = this.spawnEntry.getEntityToSpawn();
            if (entityToSpawn.getString("id").isEmpty()) {
                return null;
            }
            this.renderedEntity = EntityType.loadEntityRecursive(entityToSpawn, world, new EntitySpawnRequest(EntitySpawnReason.SPAWNER, true), BaseSpawner.SET_DISPLAY_ENTITY_ID);
        }
        return this.renderedEntity;
    }

    public boolean handleStatus(Level world, int status) {
        if (status == 1) {
            if (world.isClientSide()) {
                this.spawnDelay = this.minSpawnDelay;
            }
            return true;
        }
        return false;
    }

    public void setSpawnEntry(@Nullable Level world, BlockPos pos, SpawnData spawnEntry) {
        this.spawnEntry = spawnEntry;
    }

    public void setDungeonInfo(Dungeon dungeon, String difficulty, int maxSpawnCount, EntityType<?> type) {
        this.dungeon = dungeon;
        this.difficulty = difficulty;
        this.maxSpawnCount = maxSpawnCount;
        this.setEntityId(type);
    }

    public void setEntityId(EntityType<?> type) {
        this.spawnEntry.getEntityToSpawn().putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
        this.entityTypeId = BuiltInRegistries.ENTITY_TYPE.getId(type);
        this.renderedEntity = null;
    }

    public int getEntityId() {
        return this.entityTypeId;
    }

    public abstract void sendStatus(Level var1, BlockPos var2, int var3);

    public double randomParticleValueOne() {
        return this.randomParticleValueOne;
    }

    public double randomParticleValueTwo() {
        return this.randomParticleValueTwo;
    }
}
