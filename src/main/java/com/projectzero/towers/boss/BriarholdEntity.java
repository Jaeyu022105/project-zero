package com.projectzero.towers.boss;

import com.projectzero.ProjectZero;
import com.projectzero.affinity.AilmentService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.equipment.AccessoryData;
import com.projectzero.gates.GateRank;
import com.projectzero.jobs.JobRarity;
import com.projectzero.leveling.Stat;
import com.projectzero.registry.ModDataComponents;
import com.projectzero.registry.ModItems;
import com.projectzero.registry.ModMaterials;
import com.projectzero.registry.ModNature;
import com.projectzero.towers.TowerRules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Briarhold, the Tower's Heart ({@code projectzero:briarhold}, B rank, Plant; DESIGN-DOCUMENT.md §21c).
 *
 * <p>The living heart of Thornkeep's colossal vine: a hunched figure woven from thorned vine around
 * a cracked green-gold seed-core in its chest, rooted to the floor by its legs on bars 1–2 and tearing
 * free to walk on bar 3.
 *
 * <p>Moveset:
 * <ul>
 *   <li><b>thorn_lash</b>: wide vine sweep, jumpable ({@code ground_only: true}).</li>
 *   <li><b>root_spears</b>: line of bursting floor roots telegraphed by cracking dust (unparryable).</li>
 *   <li><b>bramble_wall</b> (bar 2+): temporary vine walls splitting the arena; severable with slash damage.</li>
 *   <li><b>seed_bloom</b> (bar 2+): opens its chest so the glowing seed-core takes ×2 damage for 4 s, then erupts in a spore burst.</li>
 * </ul>
 *
 * <p>TODO(claude-art): build dedicated 3D hunched thorned-vine + glowing seed-core model and textures.
 */
public class BriarholdEntity extends Monster implements EnemyAttackMob, FloorBossBehavior {
    public static final String MOB_KEY = "briarhold";

    private static final EntityDataAccessor<String> DATA_ATTACK_ID =
            SynchedEntityData.defineId(BriarholdEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE =
            SynchedEntityData.defineId(BriarholdEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK =
            SynchedEntityData.defineId(BriarholdEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BAR =
            SynchedEntityData.defineId(BriarholdEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SEED_OPEN =
            SynchedEntityData.defineId(BriarholdEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_UNROOTED =
            SynchedEntityData.defineId(BriarholdEntity.class, EntityDataSerializers.BOOLEAN);

    private record PendingSpearLine(Vec3 origin, Vec3 dir, int ticksLeft) {}
    private record ActiveBrambleBlock(BlockPos pos, long expiresAt) {}

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    /** Standalone 3-bar boss bar used only when Briarhold is spawned outside a tower FloorBossController. */
    private final ServerBossEvent standaloneBar = new ServerBossEvent(
            Component.translatable("entity.projectzero.briarhold"),
            BossEvent.BossBarColor.GREEN,
            BossEvent.BossBarOverlay.NOTCHED_10);

    private boolean managedByTowerController = false;
    private int seedBloomTicks = 0;
    private int standaloneTransitionTicks = 0;
    private final List<PendingSpearLine> spearLines = new ArrayList<>();
    private final List<ActiveBrambleBlock> brambleBlocks = new ArrayList<>();

    public BriarholdEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 220;
        this.getPersistentData().putString("pz_boss_kind", "plant");
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, TowerRules.BRIARHOLD_BAR_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, TowerRules.BRIARHOLD_ATTACK)
                .add(Attributes.ARMOR, TowerRules.BRIARHOLD_ARMOR)
                .add(Attributes.KNOCKBACK_RESISTANCE, TowerRules.BRIARHOLD_KB_RESIST_ROOTED)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.STEP_HEIGHT, TowerRules.BRIARHOLD_STEP_HEIGHT)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
        builder.define(DATA_BAR, 1);
        builder.define(DATA_SEED_OPEN, false);
        builder.define(DATA_UNROOTED, false);
    }

    public int currentBar() {
        return this.entityData.get(DATA_BAR);
    }

    public boolean isSeedCoreExposed() {
        return this.entityData.get(DATA_SEED_OPEN);
    }

    public boolean isUnrooted() {
        return this.entityData.get(DATA_UNROOTED);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 1.0,
                TowerRules.BRIARHOLD_PREFERRED_RANGE, 36.0F));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 24.0F));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public int getHeadRotSpeed() {
        return TowerRules.BRIARHOLD_TURN_SPEED;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(3.0, 2.0, 3.0);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        ServerLevel sLevel = (ServerLevel) this.level();

        // While rooted (bars 1–2), keep Briarhold anchored firmly in place.
        if (!isUnrooted()) {
            this.setDeltaMovement(0.0, Math.min(0.0, this.getDeltaMovement().y), 0.0);
            this.getNavigation().stop();
        }

        if (standaloneTransitionTicks > 0) {
            standaloneTransitionTicks--;
        }

        if (!managedByTowerController) {
            standaloneBar.setProgress(Math.max(0.0F, this.getHealth() / this.getMaxHealth()));
            standaloneBar.setName(Component.translatable("entity.projectzero.briarhold").copy()
                    .append(Component.literal(" — Bar " + currentBar() + "/" + TowerRules.BRIARHOLD_BARS)
                            .withStyle(ChatFormatting.GOLD)));
        }

        attackController.tick();
        tickRootSpears(sLevel);
        tickSeedBloom(sLevel);
        tickBrambleWalls(sLevel);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide) return super.hurt(source, amount);
        ServerLevel sLevel = (ServerLevel) this.level();

        if (!managedByTowerController && standaloneTransitionTicks > 0) {
            return false;
        }

        float adjusted = amount;
        // Fire damage triggers Plant fire weakness even outside Weapon Oil / Sun skills.
        if (source.is(DamageTypeTags.IS_FIRE)) {
            adjusted *= 1.45F;
        }
        // Seed Bloom weak point: open green-gold chest core takes x2 damage!
        if (isSeedCoreExposed() && adjusted > 0.0F) {
            adjusted *= TowerRules.SEED_BLOOM_WEAK_MULTIPLIER;
            sLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    this.getX(), this.getY() + this.getBbHeight() * 0.55, this.getZ(),
                    10, 0.7, 0.6, 0.7, 0.08);
            sLevel.playSound(null, this.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.HOSTILE, 1.1F, 1.35F);
        }

        // Standalone 3-bar handling when spawned via /summon outside a tower FloorBossController.
        if (!managedByTowerController && currentBar() < TowerRules.BRIARHOLD_BARS
                && this.getHealth() - adjusted <= 1.0F && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            int nextBar = currentBar() + 1;
            standaloneTransitionTicks = TowerRules.BAR_BREAK_TRANSITION_TICKS;
            this.setHealth(this.getMaxHealth());
            attackController.startTransition(TowerRules.BAR_BREAK_TRANSITION_TICKS);
            onFloorBossBarBroken(nextBar, TowerRules.BRIARHOLD_BARS);
            standaloneBar.setColor(nextBar == 2 ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.RED);
            return false;
        }

        return super.hurt(source, adjusted);
    }

    @Override
    public void onFloorBossBarBroken(int newBar, int totalBars) {
        this.entityData.set(DATA_BAR, newBar);
        if (!(this.level() instanceof ServerLevel sLevel)) return;

        if (newBar == 2) {
            // Bar 2: Thorn walls & Seed Bloom unlock; immediately raise a bramble wall after transition.
            attackController.forceNextAttack("bramble_wall");
            sLevel.playSound(null, this.blockPosition(), SoundEvents.WOOD_BREAK,
                    SoundSource.HOSTILE, 1.5F, 0.55F);
        } else if (newBar >= 3) {
            // Bar 3: tears its legs free and walks!
            this.entityData.set(DATA_UNROOTED, true);
            AttributeInstance spd = this.getAttribute(Attributes.MOVEMENT_SPEED);
            if (spd != null) spd.setBaseValue(TowerRules.BRIARHOLD_WALK_SPEED);
            AttributeInstance kb = this.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
            if (kb != null) kb.setBaseValue(TowerRules.BRIARHOLD_KB_RESIST_WALKING);

            sLevel.playSound(null, this.blockPosition(), SoundEvents.RAVAGER_ROAR,
                    SoundSource.HOSTILE, 1.6F, 0.65F);
            sLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState()),
                    this.getX(), this.getY() + 0.6, this.getZ(), 60, 1.8, 0.6, 1.8, 0.2);
        }
    }

    @Override
    public void onFloorBossReset() {
        if (this.level() instanceof ServerLevel sLevel) {
            clearAllBrambles(sLevel);
        }
        spearLines.clear();
        seedBloomTicks = 0;
        this.entityData.set(DATA_SEED_OPEN, false);
    }

    @Override
    public void setManagedByTowerController(boolean managed) {
        this.managedByTowerController = managed;
        if (managed) {
            standaloneBar.removeAllPlayers();
        }
    }

    // ---- Moveset hooks ----

    @Override
    public int bossPhase() {
        return currentBar();
    }

    @Override
    public int windupAdjustment(EnemyAttack attack) {
        return currentBar() >= 3 ? -3 : (currentBar() == 2 ? -1 : 0);
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        if ("seed_bloom".equals(attack.id()) && isSeedCoreExposed()) return false;
        if ("bramble_wall".equals(attack.id()) && brambleBlocks.size() >= TowerRules.BRAMBLE_WALL_MAX_ACTIVE) return false;
        return true;
    }

    @Override
    public void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {
        if (!(this.level() instanceof ServerLevel sLevel)) return;

        if ("root_spears".equals(attack.id()) && phase == EnemyAttackPhase.STRIKE) {
            LivingEntity target = this.getTarget();
            Vec3 dir;
            if (target != null && target.isAlive()) {
                Vec3 diff = target.position().subtract(this.position()).multiply(1.0, 0.0, 1.0);
                dir = diff.lengthSqr() > 1.0E-4 ? diff.normalize() : Vec3.directionFromRotation(0.0F, this.getYRot());
            } else {
                dir = Vec3.directionFromRotation(0.0F, this.getYRot());
            }
            spearLines.add(new PendingSpearLine(this.position(), dir, TowerRules.ROOT_SPEARS_TELEGRAPH_TICKS));
            sLevel.playSound(null, this.blockPosition(), SoundEvents.ROOTED_DIRT_BREAK,
                    SoundSource.HOSTILE, 1.4F, 0.6F);
        } else if ("bramble_wall".equals(attack.id()) && phase == EnemyAttackPhase.STRIKE) {
            spawnBrambleWall(sLevel);
        } else if ("seed_bloom".equals(attack.id()) && phase == EnemyAttackPhase.STRIKE) {
            seedBloomTicks = TowerRules.SEED_BLOOM_OPEN_TICKS;
            this.entityData.set(DATA_SEED_OPEN, true);
            sLevel.playSound(null, this.blockPosition(), SoundEvents.BEACON_ACTIVATE,
                    SoundSource.HOSTILE, 1.2F, 0.85F);
        }
    }

    private void tickRootSpears(ServerLevel level) {
        if (spearLines.isEmpty()) return;
        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState());
        List<PendingSpearLine> next = new ArrayList<>();
        for (PendingSpearLine line : spearLines) {
            int left = line.ticksLeft - 1;
            if (left > 0) {
                // Telegraph: cracking ground dust along the exact line toward the player.
                for (int d = 2; d <= TowerRules.ROOT_SPEARS_LENGTH; d += 2) {
                    double px = line.origin.x + line.dir.x * d;
                    double pz = line.origin.z + line.dir.z * d;
                    level.sendParticles(dust, px, this.getY() + 0.25, pz, 5, 0.45, 0.15, 0.45, 0.04);
                }
                next.add(new PendingSpearLine(line.origin, line.dir, left));
            } else {
                // Erupt root spears along the line (not parryable).
                float dmg = (float) (this.getAttributeValue(Attributes.ATTACK_DAMAGE) * TowerRules.ROOT_SPEARS_DAMAGE_MULT);
                level.playSound(null, this.blockPosition(), SoundEvents.WOOD_BREAK,
                        SoundSource.HOSTILE, 1.5F, 0.5F);
                for (int d = 2; d <= TowerRules.ROOT_SPEARS_LENGTH; d++) {
                    double px = line.origin.x + line.dir.x * d;
                    double pz = line.origin.z + line.dir.z * d;
                    level.sendParticles(dust, px, this.getY() + 1.0, pz, 12, 0.35, 1.1, 0.35, 0.14);
                    level.sendParticles(ParticleTypes.COMPOSTER, px, this.getY() + 1.4, pz, 3, 0.3, 0.6, 0.3, 0.04);
                    AABB hitBox = new AABB(
                            px - TowerRules.ROOT_SPEARS_HALF_WIDTH, this.getY() - 0.5, pz - TowerRules.ROOT_SPEARS_HALF_WIDTH,
                            px + TowerRules.ROOT_SPEARS_HALF_WIDTH, this.getY() + 3.0, pz + TowerRules.ROOT_SPEARS_HALF_WIDTH);
                    for (Player victim : level.getEntitiesOfClass(Player.class, hitBox,
                            p -> p.isAlive() && !p.isCreative() && !p.isSpectator())) {
                        victim.hurt(level.damageSources().mobAttack(this), dmg);
                        victim.setDeltaMovement(victim.getDeltaMovement().x, 0.48, victim.getDeltaMovement().z);
                        victim.hurtMarked = true;
                    }
                }
            }
        }
        spearLines.clear();
        spearLines.addAll(next);
    }

    private void spawnBrambleWall(ServerLevel level) {
        LivingEntity target = this.getTarget();
        Vec3 forward;
        if (target != null && target.isAlive()) {
            Vec3 diff = target.position().subtract(this.position()).multiply(1.0, 0.0, 1.0);
            forward = diff.lengthSqr() > 1.0E-4 ? diff.normalize() : Vec3.directionFromRotation(0.0F, this.getYRot());
        } else {
            forward = Vec3.directionFromRotation(0.0F, this.getYRot());
        }
        // Build a vine wall halfway between Briarhold and the player, perpendicular to forward.
        Vec3 perp = new Vec3(-forward.z, 0.0, forward.x);
        double dist = target != null ? Mth.clamp(this.distanceTo(target) * 0.55, 4.0, 10.0) : 6.0;
        Vec3 center = this.position().add(forward.scale(dist));
        long expires = level.getGameTime() + TowerRules.BRAMBLE_WALL_LIFETIME_TICKS;

        int placed = 0;
        for (int s = -TowerRules.BRAMBLE_WALL_HALF_LENGTH; s <= TowerRules.BRAMBLE_WALL_HALF_LENGTH; s++) {
            int bx = Mth.floor(center.x + perp.x * s);
            int bz = Mth.floor(center.z + perp.z * s);
            for (int dy = 0; dy < TowerRules.BRAMBLE_WALL_HEIGHT; dy++) {
                BlockPos pos = new BlockPos(bx, Mth.floor(this.getY()) + dy, bz);
                if (level.getBlockState(pos).isAir()) {
                    level.setBlock(pos, ModNature.THORNWOOD_THORNS.get().defaultBlockState(), 3);
                    brambleBlocks.add(new ActiveBrambleBlock(pos.immutable(), expires));
                    placed++;
                }
            }
        }
        if (placed > 0) {
            level.playSound(null, BlockPos.containing(center), SoundEvents.VINE_PLACE,
                    SoundSource.HOSTILE, 1.4F, 0.7F);
        }
    }

    private void tickBrambleWalls(ServerLevel level) {
        if (brambleBlocks.isEmpty()) return;
        long now = level.getGameTime();
        Iterator<ActiveBrambleBlock> it = brambleBlocks.iterator();
        while (it.hasNext()) {
            ActiveBrambleBlock b = it.next();
            if (now >= b.expiresAt) {
                if (level.isLoaded(b.pos) && level.getBlockState(b.pos).is(ModNature.THORNWOOD_THORNS.get())) {
                    level.setBlock(b.pos, Blocks.AIR.defaultBlockState(), 3);
                    level.sendParticles(ParticleTypes.COMPOSTER,
                            b.pos.getX() + 0.5, b.pos.getY() + 0.5, b.pos.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.02);
                }
                it.remove();
            } else if (level.isLoaded(b.pos) && !level.getBlockState(b.pos).is(ModNature.THORNWOOD_THORNS.get())) {
                it.remove();
            }
        }
    }

    /** Clears all active temporary Bramble Wall blocks placed by this Briarhold. */
    public void clearAllBrambles(ServerLevel level) {
        for (ActiveBrambleBlock b : brambleBlocks) {
            if (level.isLoaded(b.pos) && level.getBlockState(b.pos).is(ModNature.THORNWOOD_THORNS.get())) {
                level.setBlock(b.pos, Blocks.AIR.defaultBlockState(), 3);
            }
        }
        brambleBlocks.clear();
    }

    /** Checks if {@code pos} belongs to an active Briarhold Bramble Wall so slash attacks can sever it cleanly. */
    public boolean isBrambleWallBlock(BlockPos pos) {
        for (ActiveBrambleBlock b : brambleBlocks) {
            if (b.pos.equals(pos)) return true;
        }
        return false;
    }

    private void tickSeedBloom(ServerLevel level) {
        if (seedBloomTicks <= 0) return;
        seedBloomTicks--;

        // Glowing green-gold seed-core particles on the chest while open.
        if (seedBloomTicks % 2 == 0) {
            double cx = this.getX();
            double cy = this.getY() + this.getBbHeight() * 0.55;
            double cz = this.getZ();
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, cx, cy, cz, 4, 0.65, 0.55, 0.65, 0.04);
            level.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 2, 0.45, 0.4, 0.45, 0.02);
        }

        if (seedBloomTicks == 0) {
            this.entityData.set(DATA_SEED_OPEN, false);
            // Spore burst at the end of Seed Bloom!
            double r = TowerRules.SEED_BLOOM_BURST_RADIUS;
            float dmg = (float) (this.getAttributeValue(Attributes.ATTACK_DAMAGE) * TowerRules.SEED_BLOOM_BURST_DAMAGE_MULT);
            level.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(),
                    SoundSource.HOSTILE, 1.3F, 0.85F);
            level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR,
                    this.getX(), this.getY() + this.getBbHeight() * 0.5, this.getZ(), 70, r * 0.45, 1.6, r * 0.45, 0.06);
            level.sendParticles(ParticleTypes.SNEEZE,
                    this.getX(), this.getY() + 1.5, this.getZ(), 40, r * 0.35, 1.0, r * 0.35, 0.08);

            AABB box = this.getBoundingBox().inflate(r, 4.0, r);
            for (Player victim : level.getEntitiesOfClass(Player.class, box,
                    p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && p.distanceTo(this) <= r)) {
                victim.hurt(level.damageSources().mobAttack(this), dmg);
                AilmentService.applyElementalAilment(DamageTag.BLIGHT, victim, this);
            }
        }
    }

    // ---- Drops & death cleanup (§21c) ----

    @Override
    public void die(DamageSource source) {
        if (this.level() instanceof ServerLevel sLevel) {
            clearAllBrambles(sLevel);
            spearLines.clear();
            this.entityData.set(DATA_SEED_OPEN, false);
            standaloneBar.removeAllPlayers();

            // Guaranteed drops: Stillwater Draught, Awakening Shard, B-rank accessory, Briar Heartwood.
            this.spawnAtLocation(new ItemStack(ModItems.STILLWATER_DRAUGHT.get(), 1));
            this.spawnAtLocation(new ItemStack(ModItems.AWAKENING_SHARD.get(), 1));
            this.spawnAtLocation(new ItemStack(ModMaterials.BRIAR_HEARTWOOD.get(), 1 + this.random.nextInt(2)));
            this.spawnAtLocation(createBRankAccessoryDrop());
        }
        super.die(source);
    }

    private ItemStack createBRankAccessoryDrop() {
        ItemStack acc = new ItemStack(ModItems.HUNTER_CHARM.get());
        Map<Stat, Integer> stats = new EnumMap<>(Stat.class);
        stats.put(Stat.VITALITY, 4 + this.random.nextInt(3));
        stats.put(Stat.STRENGTH, 3 + this.random.nextInt(3));
        stats.put(Stat.SENSE, 2 + this.random.nextInt(2));
        acc.set(ModDataComponents.ACCESSORY_DATA.get(),
                new AccessoryData(JobRarity.RARE, GateRank.B, stats,
                        Optional.of(new AccessoryData.SpecialLine(AccessoryData.AffixType.CRIT_CHANCE, 0.04))));
        return acc;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (this.level() instanceof ServerLevel sLevel) {
            clearAllBrambles(sLevel);
        }
        standaloneBar.removeAllPlayers();
        super.remove(reason);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (!managedByTowerController) {
            standaloneBar.addPlayer(player);
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        standaloneBar.removePlayer(player);
    }

    // ---- EnemyAttackMob ----

    @Override
    public String enemyMobKey() {
        return MOB_KEY;
    }

    @Override
    public EnemyAttackController attackController() {
        return attackController;
    }

    @Override
    public String syncedAttackId() {
        return this.entityData.get(DATA_ATTACK_ID);
    }

    @Override
    public void setSyncedAttackId(String attackId) {
        this.entityData.set(DATA_ATTACK_ID, attackId);
    }

    @Override
    public EnemyAttackPhase syncedAttackPhase() {
        int ord = this.entityData.get(DATA_ATTACK_PHASE);
        EnemyAttackPhase[] vals = EnemyAttackPhase.values();
        return (ord >= 0 && ord < vals.length) ? vals[ord] : EnemyAttackPhase.IDLE;
    }

    @Override
    public void setSyncedAttackPhase(EnemyAttackPhase phase) {
        this.entityData.set(DATA_ATTACK_PHASE, phase.ordinal());
    }

    @Override
    public int syncedPhaseTick() {
        return this.entityData.get(DATA_PHASE_TICK);
    }

    @Override
    public void setSyncedPhaseTick(int tick) {
        this.entityData.set(DATA_PHASE_TICK, tick);
    }

    @Override
    public int attackTokenCost(EnemyAttack attack) {
        return 2;
    }

    @Override
    public boolean applyLungeDuringAttack(EnemyAttack attack) {
        return isUnrooted();
    }
}
