package net.dungeonz.block.logic;

import com.mojang.logging.LogUtils;
import java.util.Optional;
import java.util.function.Function;

import net.dungeonz.dungeon.Dungeon;
import net.dungeonz.dungeon.DungeonPlacementHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.SimpleWeightedRandomList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.EntityGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

public abstract class DungeonSpawnerLogic {
    private static final Logger LOGGER = LogUtils.getLogger();
    private int spawnDelay = 20;
    private SimpleWeightedRandomList<SpawnData> spawnPotentials = SimpleWeightedRandomList.<SpawnData>empty();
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
        for (int i = 0; i < this.spawnCount; ++i) {
            // MobSpawnerEntry.CustomSpawnRules customSpawnRules;
            double f;
            CompoundTag nbtCompound = this.spawnEntry.getEntityToSpawn();
            Optional<EntityType<?>> optional = EntityType.by(nbtCompound);
            if (optional.isEmpty()) {
                this.updateSpawns(world, pos);
                return;
            }
            ListTag nbtList = nbtCompound.getList("Pos", Tag.TAG_DOUBLE);
            int j = nbtList.size();
            RandomSource random = world.getRandom();
            double d = j >= 1 ? nbtList.getDouble(0) : (double) pos.getX() + (random.nextDouble() - random.nextDouble()) * (double) this.spawnRange + 0.5;
            double e = j >= 2 ? nbtList.getDouble(1) : (double) (pos.getY() + random.nextInt(3) - 1);
            f = j >= 3 ? nbtList.getDouble(2) : (double) pos.getZ() + (random.nextDouble() - random.nextDouble()) * (double) this.spawnRange + 0.5;
            if (!world.noCollision(optional.get().getSpawnAABB(d, e, f))) {
                continue;
            }
            BlockPos blockPos = BlockPos.containing(d, e, f);
            // if (!this.spawnEntry.getCustomSpawnRules().isPresent() ? !SpawnRestriction.canSpawn(optional.get(), world, SpawnReason.SPAWNER, blockPos, world.getRandom())
            // : !optional.get().getSpawnGroup().isPeaceful() && world.getDifficulty() == Difficulty.PEACEFUL
            // || !(customSpawnRules = this.spawnEntry.getCustomSpawnRules().get()).blockLightLimit().contains(world.getLightLevel(LightType.BLOCK, blockPos))
            // || !customSpawnRules.skyLightLimit().contains(world.getLightLevel(LightType.SKY, blockPos)))
            if (!SpawnPlacements.checkSpawnRules(optional.get(), world, MobSpawnType.SPAWNER, blockPos, world.getRandom()))
                continue;
            Entity entity2 = EntityType.loadEntityRecursive(nbtCompound, world, entity -> {
                entity.moveTo(d, e, f, entity.getYRot(), entity.getXRot());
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
            entity2.moveTo(entity2.getX(), entity2.getY(), entity2.getZ(), random.nextFloat() * 360.0f, 0.0f);
            if (entity2 instanceof Mob) {
                Mob mobEntity = (Mob) entity2;
                if (this.spawnEntry.getCustomSpawnRules().isEmpty() && !mobEntity.checkSpawnRules(world, MobSpawnType.SPAWNER) || !mobEntity.checkSpawnObstruction(world))
                    continue;
                if (this.spawnEntry.getEntityToSpawn().size() == 1 && this.spawnEntry.getEntityToSpawn().contains("id", Tag.TAG_STRING)) {
                    ((Mob) entity2).finalizeSpawn(world, world.getCurrentDifficultyAt(entity2.blockPosition()), MobSpawnType.SPAWNER, null);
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
            if (entity2 instanceof Mob) {
                ((Mob) entity2).spawnAnim();
            }
            bl = true;
            if (this.maxSpawnCount != 0 && this.maxSpawnCount <= this.totalSpawnCount) {
                break;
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
        RandomSource random = world.random;
        this.spawnDelay = this.maxSpawnDelay <= this.minSpawnDelay ? this.minSpawnDelay : this.minSpawnDelay + random.nextInt(this.maxSpawnDelay - this.minSpawnDelay);
        this.spawnPotentials.getRandom(random).ifPresent(spawnPotential -> this.setSpawnEntry(world, pos, (SpawnData) spawnPotential.data()));
        this.sendStatus(world, pos, 1);
    }

    public void readNbt(@Nullable Level world, BlockPos pos, CompoundTag nbt) {
        this.spawnDelay = nbt.getShort("Delay");
        boolean bl = nbt.contains("SpawnPotentials", Tag.TAG_LIST);
        boolean bl2 = nbt.contains("SpawnData", Tag.TAG_COMPOUND);
        if (!bl) {
            SpawnData mobSpawnerEntry = bl2
                    ? SpawnData.CODEC.parse(NbtOps.INSTANCE, nbt.getCompound("SpawnData")).resultOrPartial(error -> LOGGER.warn("Invalid SpawnData: {}", error)).orElseGet(SpawnData::new)
                    : new SpawnData();
            this.spawnPotentials = SimpleWeightedRandomList.single(mobSpawnerEntry);
            this.setSpawnEntry(world, pos, mobSpawnerEntry);
        } else {
            ListTag nbtList = nbt.getList("SpawnPotentials", Tag.TAG_COMPOUND);
            this.spawnPotentials = SpawnData.LIST_CODEC.parse(NbtOps.INSTANCE, nbtList).resultOrPartial(error -> LOGGER.warn("Invalid SpawnPotentials list: {}", error))
                    .orElseGet(() -> SimpleWeightedRandomList.<SpawnData>empty());
            if (bl2) {
                SpawnData mobSpawnerEntry2 = SpawnData.CODEC.parse(NbtOps.INSTANCE, nbt.getCompound("SpawnData")).resultOrPartial(error -> LOGGER.warn("Invalid SpawnData: {}", error))
                        .orElseGet(SpawnData::new);
                this.setSpawnEntry(world, pos, mobSpawnerEntry2);
            } else {
                this.spawnPotentials.getRandom(world.getRandom()).ifPresent(spawnPotential -> this.setSpawnEntry(world, pos, (SpawnData) spawnPotential.data()));
            }
        }
        if (nbt.contains("MinSpawnDelay", Tag.TAG_ANY_NUMERIC)) {
            this.minSpawnDelay = nbt.getShort("MinSpawnDelay");
            this.maxSpawnDelay = nbt.getShort("MaxSpawnDelay");
            this.spawnCount = nbt.getShort("SpawnCount");
        }
        if (nbt.contains("MaxNearbyEntities", Tag.TAG_ANY_NUMERIC)) {
            this.maxNearbyEntities = nbt.getShort("MaxNearbyEntities");
            this.requiredPlayerRange = nbt.getShort("RequiredPlayerRange");
        }
        if (nbt.contains("SpawnRange", Tag.TAG_ANY_NUMERIC)) {
            this.spawnRange = nbt.getShort("SpawnRange");
        }
        this.renderedEntity = null;
        this.maxSpawnCount = nbt.getInt("MaxSpawnCount");
        this.totalSpawnCount = nbt.getInt("TotalSpawnCount");
        this.difficulty = nbt.getString("Difficulty");
        if (nbt.contains("Dungeon")) {
            this.dungeon = Dungeon.getDungeon(nbt.getString("Dungeon"));
        }
        this.entityTypeId = nbt.getInt("EntityTypeId");
    }

    public CompoundTag writeNbt(CompoundTag nbt) {
        nbt.putShort("Delay", (short) this.spawnDelay);
        nbt.putShort("MinSpawnDelay", (short) this.minSpawnDelay);
        nbt.putShort("MaxSpawnDelay", (short) this.maxSpawnDelay);
        nbt.putShort("SpawnCount", (short) this.spawnCount);
        nbt.putShort("MaxNearbyEntities", (short) this.maxNearbyEntities);
        nbt.putShort("RequiredPlayerRange", (short) this.requiredPlayerRange);
        nbt.putShort("SpawnRange", (short) this.spawnRange);
        nbt.put("SpawnData", SpawnData.CODEC.encodeStart(NbtOps.INSTANCE, this.spawnEntry).result().orElseThrow(() -> new IllegalStateException("Invalid SpawnData")));
        nbt.put("SpawnPotentials", SpawnData.LIST_CODEC.encodeStart(NbtOps.INSTANCE, this.spawnPotentials).result().orElseThrow());
        nbt.putInt("MaxSpawnCount", this.maxSpawnCount);
        nbt.putInt("TotalSpawnCount", this.totalSpawnCount);
        nbt.putString("Difficulty", this.difficulty);
        if (this.dungeon != null) {
            nbt.putString("Dungeon", this.dungeon.getDungeonTypeId());
        }
        nbt.putInt("EntityTypeId", this.entityTypeId);
        return nbt;
    }

    @Nullable
    public Entity getRenderedEntity(Level world) {
        if (this.renderedEntity == null) {
            this.renderedEntity = EntityType.loadEntityRecursive(this.spawnEntry.getEntityToSpawn(), world, Function.identity());
            if (this.spawnEntry.getEntityToSpawn().size() != 1 || !this.spawnEntry.getEntityToSpawn().contains("id", Tag.TAG_STRING) || this.renderedEntity instanceof Mob) {
                // empty if block
            }
        }
        return this.renderedEntity;
    }

    public boolean handleStatus(Level world, int status) {
        if (status == 1) {
            if (world.isClientSide) {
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
