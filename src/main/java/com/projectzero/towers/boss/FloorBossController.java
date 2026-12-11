package com.projectzero.towers.boss;

import com.projectzero.ProjectZero;
import com.projectzero.combat.PoiseService;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.gates.MobScaling;
import com.projectzero.mobs.rootwalker.RootwalkerEntity;
import com.projectzero.towers.TowerBuilder;
import com.projectzero.towers.TowerDefinition;
import com.projectzero.towers.TowerFloorDefinition;
import com.projectzero.towers.TowerRules;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Wraps any existing boss or large mob as a floor tower boss (DESIGN-DOCUMENT.md §21c):
 * <ul>
 *   <li>Displays health across multiple sequential bars (one empties, the next fills in).</li>
 *   <li>Triggers a style change (tempo/ferocity boost, phase transition, or boss-specific behavior)
 *       whenever a bar breaks.</li>
 *   <li>Spawns lesser guardians in waves until the boss falls.</li>
 * </ul>
 */
public final class FloorBossController {
    private final String instanceId;
    private final @Nullable TowerDefinition tower;
    private final @Nullable TowerFloorDefinition floor;
    private final BlockPos towerOrigin;
    private final @Nullable BlockPos arenaCenterOverride;
    private final double arenaLeashRadius;

    private final UUID bossId;
    private final int totalBars;
    private int currentBar = 1;
    private int transitionTicks = 0;

    private final ServerBossEvent bossBar;
    private final Set<UUID> activeGuardians = new HashSet<>();
    private final Set<UUID> participants = new HashSet<>();
    private int wavesSpawned = 0;
    private int nextWaveTicks = 40;
    private boolean bossDefeated = false;

    public FloorBossController(ServerLevel level, String instanceId, TowerDefinition tower,
                               TowerFloorDefinition floor, BlockPos towerOrigin, Mob boss) {
        this.instanceId = instanceId;
        this.tower = tower;
        this.floor = floor;
        this.towerOrigin = towerOrigin.immutable();
        this.arenaCenterOverride = null;
        this.arenaLeashRadius = TowerRules.INTERIOR_RADIUS - 2.0;
        this.bossId = boss.getUUID();
        this.totalBars = Math.max(1, floor.bossBars());

        Component title = bossBarTitle(boss, 1, totalBars);
        this.bossBar = new ServerBossEvent(title, barColorFor(1, totalBars), BossEvent.BossBarOverlay.NOTCHED_10);
        this.bossBar.setProgress(1.0F);

        if (boss instanceof FloorBossBehavior behavior) {
            behavior.setManagedByTowerController(true);
        }
    }

    /** Creates a multi-bar FloorBossController for a non-tower arena boss (e.g. Red Gate bosses, §9). */
    public static FloorBossController forArenaBoss(ServerLevel level, String arenaKey, BlockPos arenaCenter,
                                                   double leashRadius, int totalBars, Mob boss) {
        return new FloorBossController(arenaKey, arenaCenter, leashRadius, totalBars, boss);
    }

    private FloorBossController(String arenaKey, BlockPos arenaCenter, double leashRadius, int totalBars, Mob boss) {
        this.instanceId = arenaKey;
        this.tower = null;
        this.floor = null;
        this.towerOrigin = arenaCenter.immutable();
        this.arenaCenterOverride = arenaCenter.immutable();
        this.arenaLeashRadius = leashRadius;
        this.bossId = boss.getUUID();
        this.totalBars = Math.max(1, totalBars);

        Component title = bossBarTitle(boss, 1, this.totalBars);
        this.bossBar = new ServerBossEvent(title, barColorFor(1, this.totalBars), BossEvent.BossBarOverlay.NOTCHED_10);
        this.bossBar.setProgress(1.0F);

        if (boss instanceof FloorBossBehavior behavior) {
            behavior.setManagedByTowerController(true);
        }
    }

    private BlockPos resolvedArenaCenter() {
        if (arenaCenterOverride != null) return arenaCenterOverride;
        return TowerBuilder.floorArenaCenter(towerOrigin, tower, floor.floor());
    }

    public UUID bossId() {
        return bossId;
    }

    public int currentBar() {
        return currentBar;
    }

    public int totalBars() {
        return totalBars;
    }

    public boolean isTransitioning() {
        return transitionTicks > 0;
    }

    public boolean isBossDefeated() {
        return bossDefeated;
    }

    public Set<UUID> participants() {
        return Set.copyOf(participants);
    }

    public void recordParticipant(ServerPlayer player) {
        participants.add(player.getUUID());
    }

    /** Removes all players from the boss bar (used when a non-lethal multi-bar duel ends on yield). */
    public void clearBossBar() {
        bossBar.removeAllPlayers();
    }

    /**
     * Intercepts damage on the wrapped boss. Returns {@code true} if the damage should be cancelled
     * (either during a bar-break transition or because the killing blow broke a bar and refilled the next).
     */
    public boolean interceptDamage(ServerLevel level, Mob boss, float incomingAmount) {
        if (transitionTicks > 0) {
            return true;
        }
        if (currentBar < totalBars && boss.getHealth() - incomingAmount <= 1.0F) {
            breakCurrentBar(level, boss);
            return true;
        }
        return false;
    }

    private void breakCurrentBar(ServerLevel level, Mob boss) {
        currentBar++;
        transitionTicks = TowerRules.BAR_BREAK_TRANSITION_TICKS;
        boss.setHealth(boss.getMaxHealth());
        PoiseService.remove(boss);

        // Apply style-change tempo & ferocity boost.
        int breaks = currentBar - 1;
        AttributeInstance speed = boss.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && !(boss instanceof BriarholdEntity)) {
            speed.removeModifier(TowerRules.BAR_STYLE_SPEED_MOD);
            speed.addTransientModifier(new AttributeModifier(
                    TowerRules.BAR_STYLE_SPEED_MOD,
                    TowerRules.BAR_STYLE_SPEED_BONUS * breaks,
                    AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
        AttributeInstance atk = boss.getAttribute(Attributes.ATTACK_DAMAGE);
        if (atk != null) {
            atk.removeModifier(TowerRules.BAR_STYLE_DAMAGE_MOD);
            atk.addTransientModifier(new AttributeModifier(
                    TowerRules.BAR_STYLE_DAMAGE_MOD,
                    TowerRules.BAR_STYLE_DAMAGE_BONUS * breaks,
                    AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }

        if (boss instanceof EnemyAttackMob attackMob) {
            attackMob.attackController().startTransition(TowerRules.BAR_BREAK_TRANSITION_TICKS);
            // Style shift: force a signature move for wrapped lower-floor bosses once transition finishes.
            String styleMove = styleMoveFor(boss);
            if (styleMove != null) {
                attackMob.attackController().forceNextAttack(styleMove);
            }
        }
        if (boss instanceof RootwalkerEntity rw && !rw.isAwake()) {
            rw.wake(null);
        }
        if (boss instanceof FloorBossBehavior behavior) {
            behavior.onFloorBossBarBroken(currentBar, totalBars);
        }

        // Update multi-bar display & play bar-break surge FX.
        bossBar.setName(bossBarTitle(boss, currentBar, totalBars));
        bossBar.setColor(barColorFor(currentBar, totalBars));
        bossBar.setProgress(1.0F);

        level.playSound(null, boss.blockPosition(), SoundEvents.WITHER_BREAK_BLOCK,
                SoundSource.HOSTILE, 1.3F, 0.75F);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
                boss.getX(), boss.getY() + boss.getBbHeight() * 0.5, boss.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                boss.getX(), boss.getY() + boss.getBbHeight() * 0.5, boss.getZ(), 32, 1.4, 1.2, 1.4, 0.08);

        // Notify players on this floor and reinforce with a guardian wave.
        Component notice = Component.translatable("message.projectzero.tower.bar_break",
                boss.getDisplayName(), currentBar, totalBars);
        for (ServerPlayer sp : bossBar.getPlayers()) {
            SystemNotices.system(sp, NoticeType.GATE, notice);
        }
        spawnGuardianWave(level, boss);
    }

    private static @Nullable String styleMoveFor(Mob boss) {
        ResourceLocation key = EntityType.getKey(boss.getType());
        if (key == null) return null;
        return switch (key.getPath()) {
            case "rootwalker" -> "root_snare";
            case "spore_mother" -> "spore_cloud";
            case "orc_warboss" -> "war_cry";
            case "dusk_warden" -> "warden_sweep";
            default -> null;
        };
    }

    /** Ticks the boss bar, transition timer, guardian respawn waves, and boss-alive check. */
    public void tick(ServerLevel level, List<ServerPlayer> playersOnFloor) {
        // Sync boss bar viewers to players currently on this floor.
        Set<UUID> onFloorIds = new HashSet<>();
        for (ServerPlayer sp : playersOnFloor) {
            onFloorIds.add(sp.getUUID());
            participants.add(sp.getUUID());
            if (!bossBar.getPlayers().contains(sp)) {
                bossBar.addPlayer(sp);
            }
        }
        for (ServerPlayer viewer : new ArrayList<>(bossBar.getPlayers())) {
            if (!onFloorIds.contains(viewer.getUUID())) {
                bossBar.removePlayer(viewer);
            }
        }

        Entity ent = level.getEntity(bossId);
        if (!(ent instanceof Mob boss) || !boss.isAlive()) {
            bossDefeated = true;
            bossBar.removeAllPlayers();
            clearGuardians(level, true);
            return;
        }

        // Keep Rootwalker awake once players enter its floor arena.
        if (boss instanceof RootwalkerEntity rw && !rw.isAwake() && !playersOnFloor.isEmpty()) {
            rw.wake(playersOnFloor.get(0));
        }

        if (transitionTicks > 0) {
            transitionTicks--;
            boss.getNavigation().stop();
        }

        // Leash boss safely inside its arena so it never glitches out through walls.
        BlockPos center = resolvedArenaCenter();
        double dx = boss.getX() - (center.getX() + 0.5);
        double dz = boss.getZ() - (center.getZ() + 0.5);
        double maxR = arenaLeashRadius;
        if (dx * dx + dz * dz > maxR * maxR || Math.abs(boss.getY() - center.getY()) > TowerRules.FLOOR_CLEAR_HEIGHT) {
            boss.moveTo(center.getX() + 0.5, center.getY() + 1.0, center.getZ() + 0.5, boss.getYRot(), 0.0F);
        }

        bossBar.setProgress(Math.max(0.0F, Math.min(1.0F, boss.getHealth() / boss.getMaxHealth())));

        // Prune dead guardians and tick wave respawns while the boss lives.
        pruneGuardians(level);
        if (floor != null && !floor.guardianPool().isEmpty() && !playersOnFloor.isEmpty()) {
            nextWaveTicks--;
            if (nextWaveTicks <= 0) {
                nextWaveTicks = floor.waveIntervalTicks();
                if (activeGuardians.size() < TowerRules.MAX_ACTIVE_GUARDIANS
                        && (floor.waveCount() == 0 || wavesSpawned < floor.waveCount() || activeGuardians.isEmpty())) {
                    spawnGuardianWave(level, boss);
                }
            }
        }
    }

    private void spawnGuardianWave(ServerLevel level, Mob boss) {
        if (floor == null) return;
        List<ResourceLocation> pool = floor.guardianPool();
        if (pool.isEmpty()) return;
        BlockPos center = TowerBuilder.floorArenaCenter(towerOrigin, tower, floor.floor());
        int toSpawn = Math.min(floor.waveSize(), TowerRules.MAX_ACTIVE_GUARDIANS - activeGuardians.size());
        if (toSpawn <= 0) return;

        wavesSpawned++;
        for (int i = 0; i < toSpawn; i++) {
            ResourceLocation id = pool.get(level.random.nextInt(pool.size()));
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(id);
            Entity created = type.create(level);
            if (!(created instanceof Mob mob)) continue;

            double angle = (Math.PI * 2.0 * i / toSpawn) + level.random.nextDouble() * 1.2;
            double rad = 8.0 + level.random.nextDouble() * 5.0;
            double sx = center.getX() + 0.5 + Math.cos(angle) * rad;
            double sz = center.getZ() + 0.5 + Math.sin(angle) * rad;
            mob.moveTo(sx, center.getY() + 0.2, sz, level.random.nextFloat() * 360.0F, 0.0F);
            mob.setPersistenceRequired();
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null);
            int mobLevel = floor.rank().minLevel() + Math.max(0, (floor.rank().maxLevel() - floor.rank().minLevel()) / 2);
            MobScaling.apply(mob, floor.rank(), mobLevel);

            mob.getPersistentData().putBoolean(TowerRules.TAG_TOWER_GUARDIAN, true);
            mob.getPersistentData().putString(TowerRules.TAG_TOWER_INSTANCE, instanceId);
            mob.getPersistentData().putInt(TowerRules.TAG_TOWER_FLOOR, floor.floor());
            if (mob instanceof RootwalkerEntity rw) {
                rw.wake(boss.getTarget());
            } else if (boss.getTarget() != null) {
                mob.setTarget(boss.getTarget());
            }

            level.addFreshEntity(mob);
            activeGuardians.add(mob.getUUID());
            level.sendParticles(ParticleTypes.POOF, sx, center.getY() + 0.8, sz, 8, 0.4, 0.5, 0.4, 0.02);
        }
    }

    private void pruneGuardians(ServerLevel level) {
        Iterator<UUID> it = activeGuardians.iterator();
        while (it.hasNext()) {
            Entity e = level.getEntity(it.next());
            if (e == null || !e.isAlive()) {
                it.remove();
            }
        }
    }

    /** Removes the boss and all guardians for a floor reset (wipe or 2-minute empty timeout). */
    public void cleanupAll(ServerLevel level) {
        bossBar.removeAllPlayers();
        Entity boss = level.getEntity(bossId);
        if (boss != null) {
            if (boss instanceof FloorBossBehavior behavior) {
                behavior.onFloorBossReset();
            }
            boss.discard();
        }
        clearGuardians(level, false);
    }

    private void clearGuardians(ServerLevel level, boolean deathBurst) {
        for (UUID gid : activeGuardians) {
            Entity e = level.getEntity(gid);
            if (e != null && e.isAlive()) {
                if (deathBurst) {
                    level.sendParticles(ParticleTypes.POOF, e.getX(), e.getY() + 0.8, e.getZ(), 10, 0.4, 0.5, 0.4, 0.04);
                }
                e.discard();
            }
        }
        activeGuardians.clear();

        // Also sweep any tagged orphaned guardians inside this floor's bounding box.
        if (floor == null) return;
        BlockPos center = resolvedArenaCenter();
        AABB floorBox = new AABB(
                center.getX() - TowerRules.OUTER_RADIUS, center.getY() - 2, center.getZ() - TowerRules.OUTER_RADIUS,
                center.getX() + TowerRules.OUTER_RADIUS, center.getY() + TowerRules.FLOOR_HEIGHT, center.getZ() + TowerRules.OUTER_RADIUS);
        for (Mob orphan : level.getEntitiesOfClass(Mob.class, floorBox, m ->
                m.getPersistentData().getBoolean(TowerRules.TAG_TOWER_GUARDIAN)
                        && instanceId.equals(m.getPersistentData().getString(TowerRules.TAG_TOWER_INSTANCE))
                        && m.getPersistentData().getInt(TowerRules.TAG_TOWER_FLOOR) == floor.floor())) {
            orphan.discard();
        }
    }

    /** Spawns and configures the boss entity for {@code floor}. */
    public static @Nullable Mob spawnFloorBoss(ServerLevel level, String instanceId, TowerDefinition tower,
                                               TowerFloorDefinition floor, BlockPos towerOrigin) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(floor.bossEntity());
        Entity created = type.create(level);
        if (!(created instanceof Mob boss)) {
            ProjectZero.LOGGER.error("Floor boss {} is not a Mob!", floor.bossEntity());
            return null;
        }
        BlockPos center = TowerBuilder.floorArenaCenter(towerOrigin, tower, floor.floor());
        boss.moveTo(center.getX() + 0.5, center.getY(), center.getZ() + 0.5, 0.0F, 0.0F);
        boss.setPersistenceRequired();
        boss.finalizeSpawn(level, level.getCurrentDifficultyAt(center), MobSpawnType.EVENT, null);

        // Apply tower scale if wrapping an existing mob (Briarhold is already tuned for Thornkeep floor 5).
        if (!(boss instanceof BriarholdEntity)) {
            MobScaling.apply(boss, floor.rank(), floor.rank().maxLevel());
            if (Math.abs(floor.bossScale() - 1.0) > 0.01) {
                AttributeInstance hp = boss.getAttribute(Attributes.MAX_HEALTH);
                if (hp != null) {
                    hp.setBaseValue(hp.getBaseValue() * floor.bossScale());
                    boss.setHealth(boss.getMaxHealth());
                }
                AttributeInstance dmg = boss.getAttribute(Attributes.ATTACK_DAMAGE);
                if (dmg != null) {
                    dmg.setBaseValue(dmg.getBaseValue() * Math.sqrt(floor.bossScale()));
                }
            }
        }

        if (floor.bossNameKey() != null && !floor.bossNameKey().isEmpty()) {
            boss.setCustomName(Component.translatable(floor.bossNameKey()));
        }
        boss.getPersistentData().putBoolean(TowerRules.TAG_TOWER_BOSS, true);
        boss.getPersistentData().putString(TowerRules.TAG_TOWER_INSTANCE, instanceId);
        boss.getPersistentData().putInt(TowerRules.TAG_TOWER_FLOOR, floor.floor());

        level.addFreshEntity(boss);
        return boss;
    }

    private static Component bossBarTitle(Mob boss, int bar, int total) {
        if (total <= 1) return boss.getDisplayName();
        return boss.getDisplayName().copy()
                .append(Component.literal(" — Bar " + bar + "/" + total).withStyle(ChatFormatting.GOLD));
    }

    private static BossEvent.BossBarColor barColorFor(int bar, int total) {
        if (total <= 1 || bar >= total) return BossEvent.BossBarColor.RED;
        if (bar == 1) return BossEvent.BossBarColor.GREEN;
        return BossEvent.BossBarColor.YELLOW;
    }
}
