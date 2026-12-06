package com.projectzero.mobs.magus;

import com.projectzero.combat.enemy.EnemyApproachGoal;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackController;
import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.fx.Fx;
import com.projectzero.magic.MagicElement;
import com.projectzero.magic.MagicLessons;
import com.projectzero.magic.MagicRules;
import com.projectzero.magic.armor.MageArmor;
import com.projectzero.magic.armor.MageSet;
import com.projectzero.registry.ModEntities;
import com.projectzero.registry.ModItems;
import com.projectzero.skills.Skill;
import com.projectzero.skills.SkillbookItem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Rift Magus (B dungeon boss, MAGIC-COMBAT-PLAN §8a). Floats a little off the ground inside a ring of
 * orbiting element orbs and swaps its element every 15 s (Sun, Frost, Storm), each with its own spell;
 * Orb Nova punishes standing close. Under half health it veils its mana and splits into Mirror
 * Doubles that swap places; only the real one's mana flickers (a Mana Sense pulse makes it glow).
 * A double pops at one hit. All its spells show circles and can be Countersealed.
 */
public class RiftMagusEntity extends Monster implements EnemyAttackMob {
    private static final EntityDataAccessor<String> DATA_ATTACK_ID = SynchedEntityData.defineId(RiftMagusEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_PHASE = SynchedEntityData.defineId(RiftMagusEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE_TICK = SynchedEntityData.defineId(RiftMagusEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ELEMENT = SynchedEntityData.defineId(RiftMagusEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_VEILED = SynchedEntityData.defineId(RiftMagusEntity.class, EntityDataSerializers.BOOLEAN);

    private static final MagicElement[] CYCLE = {MagicElement.SUN, MagicElement.FROST, MagicElement.STORM};

    private final EnemyAttackController attackController = new EnemyAttackController(this, this);
    private final ServerBossEvent bossEvent = new ServerBossEvent(Component.translatable("entity.projectzero.rift_magus"),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);
    /** For a Mirror Double: the real Magus. */
    private @Nullable UUID master;
    private final List<RiftMagusEntity> doubles = new ArrayList<>();
    private int elementTimer;
    private int phase = 1;
    private int doublesTimer;

    public RiftMagusEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setNoGravity(true);
        xpReward = 120;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, MagicRules.MAGUS_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, MagicRules.MAGUS_ATTACK)
                .add(Attributes.MOVEMENT_SPEED, MagicRules.MAGUS_SPEED)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_ID, "");
        builder.define(DATA_ATTACK_PHASE, EnemyAttackPhase.IDLE.ordinal());
        builder.define(DATA_PHASE_TICK, 0);
        builder.define(DATA_ELEMENT, MagicElement.SUN.ordinal());
        builder.define(DATA_VEILED, false);
    }

    /** Paths along the ground under it while it floats (ground navigation would refuse off the ground). */
    @Override
    protected net.minecraft.world.entity.ai.navigation.PathNavigation createNavigation(Level level) {
        return new net.minecraft.world.entity.ai.navigation.GroundPathNavigation(this, level) {
            @Override
            protected boolean canUpdatePath() {
                return true;
            }
        };
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new EnemyApproachGoal(this, attackController, 0.9, 7.5, 0.4F));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** Dresses the Magus (and its doubles) in Ascendant Hex robes with a staff. */
    public void dress() {
        Item[] core = MageArmor.coreItems();
        for (int i = 0; i < core.length; i++) {
            ItemStack piece = MageArmor.create(core[i], MageSet.HEX);
            piece.set(com.projectzero.registry.ModDataComponents.MAGE_ASCENDANT.get(), true);
            setItemSlot(MageArmor.CORE[i], piece);
            setDropChance(MageArmor.CORE[i], 0F);
        }
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.APPRENTICE_STAFF.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0F);
    }

    public MagicElement element() {
        MagicElement[] v = MagicElement.values();
        int i = entityData.get(DATA_ELEMENT);
        return i >= 0 && i < v.length ? v[i] : MagicElement.SUN;
    }

    public boolean isDouble() {
        return master != null;
    }

    /** Veiled: phase 2, no orbs on anyone, so the real one only shows itself by its flicker. */
    public boolean veiled() {
        return entityData.get(DATA_VEILED);
    }

    // ---- tick ----

    @Override
    public void tick() {
        super.tick();
        hover();
        if (!(level() instanceof ServerLevel sl)) return;
        attackController.tick();
        if (isDouble()) {
            tickDouble(sl);
            return;
        }
        bossEvent.setProgress(getHealth() / getMaxHealth());
        if (++elementTimer >= MagicRules.MAGUS_ELEMENT_TICKS) {
            elementTimer = 0;
            MagicElement next = CYCLE[(java.util.Arrays.asList(CYCLE).indexOf(element()) + 1) % CYCLE.length];
            setElement(next);
            for (RiftMagusEntity d : doubles) d.setElement(next);
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1.0F, 0.8F);
        }
        if (!veiled()) orbs(sl);
        if (phase == 1 && getHealth() < getMaxHealth() * MagicRules.MAGUS_PHASE2) {
            phase = 2;
            entityData.set(DATA_VEILED, true);
            bossEvent.setColor(BossEvent.BossBarColor.WHITE);
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.ILLUSIONER_PREPARE_MIRROR, SoundSource.HOSTILE, 1.5F, 0.8F);
            splitDoubles(sl);
        }
        if (phase == 2) {
            doubles.removeIf(d -> !d.isAlive());
            if (tickCount % MagicRules.MAGUS_FLICKER_TICKS == 0) {
                sl.sendParticles(Fx.mote(element().edge, 0.7F), getX(), getY(0.65), getZ(), 2, 0.18, 0.25, 0.18, 0.005);
            }
            if (!doubles.isEmpty() && tickCount % MagicRules.MAGUS_SHUFFLE_TICKS == 0) shuffle(sl);
            if (doubles.isEmpty() && ++doublesTimer >= MagicRules.MAGUS_DOUBLES_RESPAWN) {
                doublesTimer = 0;
                splitDoubles(sl);
            }
        }
    }

    private void setElement(MagicElement el) {
        entityData.set(DATA_ELEMENT, el.ordinal());
    }

    /** Keep a steady float above the ground under it. */
    private void hover() {
        int ground = level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, blockPosition().getX(), blockPosition().getZ());
        double want = Math.min(ground, getY() + 0.5) + MagicRules.MAGUS_HOVER;
        if (level().getBlockState(blockPosition().below()).isAir() && getY() - ground > 6) want = ground + MagicRules.MAGUS_HOVER;
        Vec3 v = getDeltaMovement();
        double dy = Math.max(-0.08, Math.min(0.08, (want - getY()) * 0.1)) + Math.sin(tickCount * 0.08) * 0.004;
        setDeltaMovement(v.x, dy, v.z);
    }

    /** Six orbs ring the Magus: three of its element, three of Arcane. */
    private void orbs(ServerLevel sl) {
        if (tickCount % 2 != 0) return;
        double a0 = tickCount * 0.09;
        for (int i = 0; i < 6; i++) {
            double a = a0 + i * Math.PI / 3;
            double x = getX() + Math.cos(a) * 1.5, z = getZ() + Math.sin(a) * 1.5;
            double y = getY(0.55) + Math.sin(a0 * 2 + i) * 0.25;
            int rgb = (i & 1) == 0 ? element().edge : MagicElement.ARCANE.edge;
            sl.sendParticles(Fx.glow(rgb, 1.1F), x, y, z, 1, 0, 0, 0, 0);
        }
    }

    private void splitDoubles(ServerLevel sl) {
        for (int i = 0; i < MagicRules.MAGUS_DOUBLES; i++) {
            RiftMagusEntity d = ModEntities.RIFT_MAGUS.get().create(sl);
            if (d == null) continue;
            d.master = getUUID();
            d.dress();
            d.setElement(element());
            d.entityData.set(DATA_VEILED, true);
            d.setTarget(getTarget());
            d.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.25);
            d.moveTo(getX(), getY(), getZ(), getYRot(), 0F);
            sl.addFreshEntity(d);
            doubles.add(d);
        }
        shuffle(sl);
    }

    /** Everyone trades places in a puff of rift-light. */
    private void shuffle(ServerLevel sl) {
        List<RiftMagusEntity> all = new ArrayList<>(doubles);
        all.add(this);
        List<Vec3> spots = new ArrayList<>();
        for (RiftMagusEntity m : all) spots.add(m.position());
        Collections.shuffle(spots, new java.util.Random(random.nextLong()));
        for (int i = 0; i < all.size(); i++) {
            RiftMagusEntity m = all.get(i);
            sl.sendParticles(ParticleTypes.REVERSE_PORTAL, m.getX(), m.getY(0.5), m.getZ(), 20, 0.3, 0.6, 0.3, 0.05);
            Vec3 to = spots.get(i);
            m.teleportTo(to.x, to.y, to.z);
        }
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.HOSTILE, 1.2F, 0.9F);
    }

    private void tickDouble(ServerLevel sl) {
        Entity m = sl.getEntity(master);
        if (!(m instanceof RiftMagusEntity real) || !real.isAlive()) {
            discard();
            return;
        }
        if (getTarget() == null) setTarget(real.getTarget());
    }

    /** A Mana Sense pulse near a veiled Magus makes the real one glow for a moment. */
    public static void sensed(ServerPlayer p, double range) {
        AABB box = p.getBoundingBox().inflate(range);
        for (RiftMagusEntity m : p.serverLevel().getEntitiesOfClass(RiftMagusEntity.class, box, e -> !e.isDouble() && e.veiled())) {
            m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false));
            p.serverLevel().sendParticles(Fx.mote(m.element().edge, 1.0F), m.getX(), m.getY(0.65), m.getZ(), 16, 0.3, 0.4, 0.3, 0.01);
        }
    }

    // ---- damage ----

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isDouble() && !level().isClientSide() && source.getEntity() != null && !(source.getEntity() instanceof RiftMagusEntity)) {
            if (level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY(0.5), getZ(), 30, 0.3, 0.6, 0.3, 0.08);
                sl.playSound(null, getX(), getY(), getZ(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.HOSTILE, 1.0F, 0.6F);
            }
            discard();
            return false;
        }
        if (source.getEntity() instanceof RiftMagusEntity) return false;
        return super.hurt(source, amount);
    }

    @Override
    public boolean causeFallDamage(float distance, float mult, DamageSource source) {
        return false;
    }

    @Override
    public void die(DamageSource source) {
        for (RiftMagusEntity d : doubles) d.discard();
        doubles.clear();
        super.die(source);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (isDouble()) return;
        spawnAtLocation(new ItemStack(ModItems.MANA_CRYSTAL_SHARD.get(), 6 + random.nextInt(5)));
        spawnAtLocation(MageArmor.randomSchoolPiece(random));
        if (random.nextFloat() < 0.35F) spawnAtLocation(new ItemStack(ModItems.AWAKENING_SHARD.get()));
        Skill s = MagicLessons.randomSpell(random, 4);
        if (s != null) spawnAtLocation(SkillbookItem.createFor(s.id()));
    }

    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
        if (!isDouble()) super.dropAllDeathLoot(level, source);
    }

    // ---- boss bar ----

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (!isDouble()) bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossEvent.removePlayer(player);
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        if (name != null) bossEvent.setName(name);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    // ---- save ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("MagusPhase", phase);
        tag.putInt("MagusElement", element().ordinal());
        tag.putBoolean("MirrorDouble", isDouble());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        phase = Math.max(1, tag.getInt("MagusPhase"));
        entityData.set(DATA_ELEMENT, tag.getInt("MagusElement"));
        entityData.set(DATA_VEILED, phase == 2);
        // Doubles never survive a reload; the real one splits again in phase 2.
        if (tag.getBoolean("MirrorDouble")) master = UUID.randomUUID();
    }

    // ---- EnemyAttackMob ----

    @Override
    public String enemyMobKey() {
        return "rift_magus";
    }

    @Override
    public EnemyAttackController attackController() {
        return attackController;
    }

    /** Element spells only while that element is up; Orb Nova any time; doubles only cast the element spell. */
    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        String id = attack.id();
        if (id.equals("orb_nova")) return !isDouble();
        return id.startsWith(element().id() + "_");
    }

    @Override
    public void onAttackHit(EnemyAttack attack, LivingEntity target) {
        switch (element()) {
            case SUN -> target.igniteForSeconds(3F);
            case FROST -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
            case STORM -> target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0));
            default -> {}
        }
    }

    @Override
    public int bossPhase() {
        return phase;
    }

    @Override
    public int windupAdjustment(EnemyAttack attack) {
        return phase == 2 ? -4 : 0;
    }

    @Override
    public String syncedAttackId() {
        return entityData.get(DATA_ATTACK_ID);
    }

    @Override
    public void setSyncedAttackId(String attackId) {
        entityData.set(DATA_ATTACK_ID, attackId);
    }

    @Override
    public EnemyAttackPhase syncedAttackPhase() {
        return EnemyAttackPhase.byOrdinal(entityData.get(DATA_ATTACK_PHASE));
    }

    @Override
    public void setSyncedAttackPhase(EnemyAttackPhase phase) {
        entityData.set(DATA_ATTACK_PHASE, phase.ordinal());
    }

    @Override
    public int syncedPhaseTick() {
        return entityData.get(DATA_PHASE_TICK);
    }

    @Override
    public void setSyncedPhaseTick(int tick) {
        entityData.set(DATA_PHASE_TICK, tick);
    }

    @Override
    public String debugLabel() {
        return isDouble() ? "RiftMagusDouble" : "RiftMagus";
    }
}
