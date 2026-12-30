package com.projectzero.lairs;

import com.projectzero.ProjectZero;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.MobScaling;
import com.projectzero.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Manages one overworld biome-lord or mythical-beast lair:
 * spawns the lord on player approach (32 blocks), seals {@link LairSealMarkerBlock} positions
 * on aggro, lifts seals and resets the lord if the arena empties, and respawns after 3 in-game days.
 */
public class LairHeartBlockEntity extends BlockEntity {
    public static final String LAIR_HEART_X = ProjectZero.MOD_ID + ":lair_heart_x";
    public static final String LAIR_HEART_Y = ProjectZero.MOD_ID + ":lair_heart_y";
    public static final String LAIR_HEART_Z = ProjectZero.MOD_ID + ":lair_heart_z";
    public static final String LAIR_LORD_ID = ProjectZero.MOD_ID + ":lair_lord_id";

    private ResourceLocation lordId = ProjectZero.id("riftbound_sentinel");
    private GateRank rank = GateRank.B;
    private double arenaRadius = LairRules.DEFAULT_ARENA_RADIUS;
    private double triggerRadius = LairRules.SPAWN_TRIGGER_RADIUS;
    private final List<BlockPos> sealPositions = new ArrayList<>();
    private @Nullable UUID activeLordUuid;
    private boolean sealed = false;
    private boolean openMode = false;
    private int openEmptyChecks = 0;
    private long respawnAtTick = 0L;
    private int tickCounter = 0;

    public LairHeartBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LAIR_HEART.get(), pos, state);
    }

    public void configure(ResourceLocation lordId, GateRank rank, double arenaRadius, List<BlockPos> seals) {
        this.lordId = lordId;
        this.rank = rank != null ? rank : GateRank.B;
        this.arenaRadius = Math.max(8.0, arenaRadius);
        this.sealPositions.clear();
        for (BlockPos p : seals) {
            this.sealPositions.add(p.immutable());
        }
        this.respawnAtTick = 0L;
        setChanged();
    }

    /** How near a player must come (a box, blocks) before the lord shows itself. */
    public void setTriggerRadius(double radius) {
        this.triggerRadius = radius;
        setChanged();
    }

    public ResourceLocation lordId() {
        return lordId;
    }

    public double arenaRadius() {
        return arenaRadius;
    }

    public boolean isOpenMode() {
        return openMode;
    }

    public List<BlockPos> sealPositions() {
        return sealPositions;
    }

    /** Switches this lair heart between SEALED (mist wall) and OPEN (§23a radius + leash + reset) mode. */
    public void setOpenMode(ServerLevel level, boolean open, double newRadius) {
        this.openMode = open;
        this.openEmptyChecks = 0;
        if (newRadius >= 8.0) {
            this.arenaRadius = newRadius;
        }
        if (open) {
            setSealed(level, false);
        }
        setChanged();
    }

    /** Externally seals or unseals this lair's mist wall (e.g., when Houzhan's intro starts or he smashes out). */
    public void forceSealState(ServerLevel level, boolean seal) {
        setSealed(level, seal);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, LairHeartBlockEntity be) {
        if (!(level instanceof ServerLevel sLevel)) return;
        if (++be.tickCounter < LairRules.HEART_TICK_INTERVAL) return;
        be.tickCounter = 0;

        long now = sLevel.getGameTime();
        if (be.activeLordUuid == null) {
            if (now < be.respawnAtTick) return;
            AABB trigger = new AABB(pos).inflate(be.triggerRadius);
            List<ServerPlayer> nearby = sLevel.getEntitiesOfClass(ServerPlayer.class, trigger,
                    p -> p.isAlive() && !p.isSpectator());
            if (!nearby.isEmpty()) {
                be.spawnLord(sLevel, pos);
            }
            return;
        }

        Entity raw = sLevel.getEntity(be.activeLordUuid);
        if (!(raw instanceof Mob lord) || !lord.isAlive()) {
            be.setSealed(sLevel, false);
            be.activeLordUuid = null;
            be.respawnAtTick = now + LairRules.RESPAWN_DELAY_TICKS;
            be.setChanged();
            return;
        }

        if (!be.openMode) {
            if (!be.sealed && lord.getTarget() instanceof Player) {
                be.setSealed(sLevel, true);
                sLevel.playSound(null, pos, SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 0.9F, 0.7F);
            } else if (be.sealed) {
                AABB arenaBox = new AABB(pos).inflate(be.arenaRadius + 4.0);
                List<ServerPlayer> inside = sLevel.getEntitiesOfClass(ServerPlayer.class, arenaBox,
                        p -> p.isAlive() && !p.isSpectator() && !p.isCreative());
                if (inside.isEmpty()) {
                    be.resetFight(sLevel, pos, lord);
                }
            }
        } else if (lord.getTarget() instanceof Player || lord.getHealth() < lord.getMaxHealth()) {
            // OPEN mode (§23a, §26e): 10 s grace when all players leave the expanded horizontal radius before resetting.
            double rSq = be.arenaRadius * be.arenaRadius;
            boolean anyInside = false;
            for (ServerPlayer sp : sLevel.players()) {
                if (!sp.isAlive() || sp.isSpectator() || sp.isCreative()) continue;
                double dx = sp.getX() - (pos.getX() + 0.5);
                double dz = sp.getZ() - (pos.getZ() + 0.5);
                if (dx * dx + dz * dz <= rSq) {
                    anyInside = true;
                    break;
                }
            }
            if (!anyInside) {
                be.openEmptyChecks++;
                if (be.openEmptyChecks * LairRules.HEART_TICK_INTERVAL >= ArenaRules.OPEN_ARENA_RESET_GRACE_TICKS) {
                    be.openEmptyChecks = 0;
                    be.openMode = false;
                    be.resetFight(sLevel, pos, lord);
                }
            } else {
                be.openEmptyChecks = 0;
            }
        }
    }

    private void spawnLord(ServerLevel level, BlockPos pos) {
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(lordId);
        if (type == null) return;
        Entity created = type.create(level);
        if (!(created instanceof Mob lord)) return;

        lord.moveTo(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 0.0F, 0.0F);
        lord.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
        lord.setPersistenceRequired();
        MobScaling.apply(lord, rank, rank.maxLevel());

        CompoundTag data = lord.getPersistentData();
        data.putInt(LAIR_HEART_X, pos.getX());
        data.putInt(LAIR_HEART_Y, pos.getY());
        data.putInt(LAIR_HEART_Z, pos.getZ());
        data.putString(LAIR_LORD_ID, lordId.toString());

        level.addFreshEntity(lord);
        this.activeLordUuid = lord.getUUID();
        this.setChanged();
    }

    private void resetFight(ServerLevel level, BlockPos pos, Mob lord) {
        setSealed(level, false);
        lord.setTarget(null);
        lord.setHealth(lord.getMaxHealth());
        lord.moveTo(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 0.0F, 0.0F);
        if (lord instanceof EnemyAttackMob eam) {
            eam.attackController().reset();
        }
        if (lord instanceof LairLord ll) {
            ll.resetLairFight(pos);
        }
    }

    public void onLordKilled(ServerLevel level, Mob lord) {
        setSealed(level, false);
        this.activeLordUuid = null;
        this.respawnAtTick = level.getGameTime() + LairRules.RESPAWN_DELAY_TICKS;
        setChanged();

        AABB box = new AABB(this.worldPosition).inflate(arenaRadius + 12.0);
        List<ServerPlayer> participants = level.getEntitiesOfClass(ServerPlayer.class, box,
                p -> p.isAlive() && !p.isSpectator());
        LairSavedData saved = LairSavedData.get(level);
        for (ServerPlayer player : participants) {
            if (saved.markFirstKill(lordId.toString(), player.getUUID())) {
                if (lord instanceof LairLord ll) {
                    ll.grantFirstKillTrophy(player);
                }
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("[System] ")
                        .withStyle(net.minecraft.ChatFormatting.AQUA)
                        .append(net.minecraft.network.chat.Component.translatable("message.projectzero.lair.first_kill",
                                lord.getType().getDescription()).withStyle(net.minecraft.ChatFormatting.GOLD)));
            }
        }
    }

    private void setSealed(ServerLevel level, boolean seal) {
        if (this.sealed == seal) return;
        this.sealed = seal;
        for (BlockPos sp : sealPositions) {
            BlockState st = level.getBlockState(sp);
            if (st.getBlock() instanceof LairSealMarkerBlock) {
                level.setBlock(sp, st.setValue(LairSealMarkerBlock.SEALED, seal), 3);
            }
        }
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("LordId", lordId.toString());
        tag.putString("Rank", rank.name());
        tag.putDouble("ArenaRadius", arenaRadius);
        tag.putDouble("TriggerRadius", triggerRadius);
        tag.putBoolean("Sealed", sealed);
        tag.putBoolean("OpenMode", openMode);
        tag.putLong("RespawnAt", respawnAtTick);
        if (activeLordUuid != null) tag.putUUID("ActiveLord", activeLordUuid);
        ListTag list = new ListTag();
        for (BlockPos p : sealPositions) {
            CompoundTag pt = new CompoundTag();
            pt.putInt("x", p.getX());
            pt.putInt("y", p.getY());
            pt.putInt("z", p.getZ());
            list.add(pt);
        }
        tag.put("Seals", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("LordId")) {
            ResourceLocation parsed = ResourceLocation.tryParse(tag.getString("LordId"));
            if (parsed != null) lordId = parsed;
        }
        if (tag.contains("Rank")) {
            GateRank r = GateRank.byName(tag.getString("Rank"));
            if (r != null) rank = r;
        }
        if (tag.contains("TriggerRadius")) triggerRadius = tag.getDouble("TriggerRadius");
        if (tag.contains("ArenaRadius")) arenaRadius = tag.getDouble("ArenaRadius");
        sealed = tag.getBoolean("Sealed");
        openMode = tag.getBoolean("OpenMode");
        respawnAtTick = tag.getLong("RespawnAt");
        activeLordUuid = tag.hasUUID("ActiveLord") ? tag.getUUID("ActiveLord") : null;
        sealPositions.clear();
        ListTag list = tag.getList("Seals", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag pt = list.getCompound(i);
            sealPositions.add(new BlockPos(pt.getInt("x"), pt.getInt("y"), pt.getInt("z")));
        }
    }
}
