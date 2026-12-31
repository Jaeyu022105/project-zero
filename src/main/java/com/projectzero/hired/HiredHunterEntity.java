package com.projectzero.hired;

import com.projectzero.combat.enemy.glyph.EnemyGlyphs;
import com.projectzero.den.shade.Shades;
import com.projectzero.fx.Fx;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.MobScaling;
import com.projectzero.npc.anim.AnimatedNpc;
import com.projectzero.npc.anim.NpcAnimController;
import com.projectzero.npc.anim.NpcAnimId;
import com.projectzero.npc.anim.NpcWalkStyle;
import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueOption.OptionKind;
import com.projectzero.npc.dialogue.DialogueService;
import com.projectzero.npc.dialogue.DialogueSpeaker;
import com.projectzero.npc.dialogue.DialogueView;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * A hunter on contract (DESIGN-DOCUMENT.md §51d). A tank draws the monsters, a striker cuts from behind, a healer mends and a
 * mage throws from the back. Never saved: {@link HiredTeams} keeps the team and puts its members beside whoever pays them.
 */
public class HiredHunterEntity extends PathfinderMob implements DialogueSpeaker, AnimatedNpc {
    private static final EntityDataAccessor<Integer> ROLE = SynchedEntityData.defineId(HiredHunterEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SKIN = SynchedEntityData.defineId(HiredHunterEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ANIM = SynchedEntityData.defineId(HiredHunterEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ANIM_START = SynchedEntityData.defineId(HiredHunterEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> MOMENT = SynchedEntityData.defineId(HiredHunterEntity.class, EntityDataSerializers.STRING);

    private static final EnemyGlyphs.Look MAGE_LOOK = new EnemyGlyphs.Look("arcane", 0x8FD8FF, 0x3A78E0);

    private @Nullable UUID employer;
    private GateRank rank = GateRank.E;
    private @Nullable LivingEntity prey;
    /** Ticks until the next blow may begin, until the one begun lands, and until the next taunt or healing. */
    private int rest, landing, special = 60;
    private boolean working;
    private @Nullable BlockPos seam;

    public HiredHunterEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        if (getNavigation() instanceof GroundPathNavigation nav) nav.setCanOpenDoors(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.29).add(Attributes.ATTACK_DAMAGE, 3)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(ROLE, 0);
        b.define(SKIN, 0);
        b.define(ANIM, 0);
        b.define(ANIM_START, 0);
        b.define(MOMENT, "");
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    void hire(ServerPlayer by, HiredTeams.Member m, GateRank rank) {
        employer = by.getUUID();
        this.rank = rank;
        entityData.set(ROLE, m.role.ordinal());
        entityData.set(SKIN, m.skin);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(m.role.health * rank.multiplier());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(m.role.damage * rank.multiplier());
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(m.role.speed);
        setHealth(Math.max(1, getMaxHealth() * m.health));
        setCustomName(Component.literal("[" + rank.name() + "] ").withStyle(rank.chatColor()).append(Component.literal(m.name).withStyle(net.minecraft.ChatFormatting.WHITE)));
        setCustomNameVisible(true);
        arm();
    }

    private void arm() {
        setItemInHand(InteractionHand.MAIN_HAND, working ? new ItemStack(Items.IRON_PICKAXE) : role().weapon());
        setItemInHand(InteractionHand.OFF_HAND, working ? ItemStack.EMPTY : role().other());
    }

    public HiredRole role() { return HiredRole.byOrdinal(entityData.get(ROLE)); }
    public int skin() { return entityData.get(SKIN); }
    public @Nullable ServerPlayer employer() { return employer == null || getServer() == null ? null : getServer().getPlayerList().getPlayer(employer); }

    /** Honest teams dig once the boss is down. */
    void work(boolean on) {
        if (working == on) return;
        working = on;
        seam = null;
        landing = 0;
        arm();
    }

    // ---------------------------------------------------------------- thinking

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level)) return;
        NpcAnimController.serverTick(this);
        ServerPlayer boss = employer();
        if (boss == null || boss.level() != level) return;
        if (rest > 0) rest--;
        if (special > 0) special--;
        if (tickCount % 8 == getId() % 8) prey = working ? null : find(boss);
        if (prey != null && (!prey.isAlive() || prey.level() != level)) prey = null;
        if (landing > 0) {
            if (prey != null) face(prey);
            if (--landing == 0) land(level);
            return;
        }
        if (role() == HiredRole.HEALER && special == 0 && mend(level, boss)) return;
        if (prey == null) {
            if (working) dig(level, boss);
            else follow(boss);
            return;
        }
        fight(level, boss);
    }

    private void face(LivingEntity e) {
        getLookControl().setLookAt(e, 40, 40);
        lookAt(e, 40, 40);
    }

    private @Nullable LivingEntity find(ServerPlayer boss) {
        LivingEntity hit = boss.getLastHurtMob();
        if (hit != null && boss.tickCount - boss.getLastHurtMobTimestamp() < 120 && fair(hit, boss)) return hit;
        LivingEntity best = null;
        double least = Double.MAX_VALUE;
        for (Mob m : level().getEntitiesOfClass(Mob.class, boss.getBoundingBox().inflate(HireRules.SEEK, 6, HireRules.SEEK), m -> fair(m, boss))) {
            boolean angry = m.getTarget() == boss || m.getTarget() instanceof HiredHunterEntity;
            // sleeping monsters are left alone until the one who pays wakes them
            if (!angry && !(distanceToSqr(m) < 36) || !hasLineOfSight(m)) continue;
            double d = distanceToSqr(m) * (m.getTarget() == boss ? 0.5 : 1);
            if (d < least) { least = d; best = m; }
        }
        return best;
    }

    private static boolean fair(LivingEntity e, ServerPlayer boss) {
        return e.isAlive() && e.level() == boss.level() && e.distanceToSqr(boss) < 26 * 26 && !Shades.is(e) && e instanceof Enemy
                && !(e instanceof OwnableEntity o && o.getOwnerUUID() != null);
    }

    private void follow(ServerPlayer boss) {
        double d = distanceTo(boss);
        if (tickCount % 10 != 0) return;
        if (d <= HireRules.FOLLOW_START) { getNavigation().stop(); return; }
        // each has a place of their own: the tank ahead, the rest fanned out behind
        double yaw = Math.toRadians(boss.getYRot()), side = switch (role()) { case TANK -> 0; case STRIKER -> -2.2; case HEALER -> 0.6; case MAGE -> 2.4; }, back = role() == HiredRole.TANK ? -2.6 : 2.6;
        double x = boss.getX() + Math.cos(yaw) * side + Math.sin(yaw) * back, z = boss.getZ() + Math.sin(yaw) * side - Math.cos(yaw) * back;
        if (!getNavigation().moveTo(x, boss.getY(), z, d > 12 ? 1.45 : 1.15)) getNavigation().moveTo(boss, 1.3);
    }

    private void fight(ServerLevel level, ServerPlayer boss) {
        double d = distanceTo(prey), reach = 1.9 + (prey.getBbWidth() + getBbWidth()) / 2;
        face(prey);
        switch (role()) {
            case TANK -> {
                if (special == 0 && d < HireRules.TAUNT_RANGE) { taunt(level, boss); return; }
                if (d > reach) go(prey.position(), 1.25);
                else if (rest == 0) swing(NpcAnimId.COMBAT_ATTACK_SWORD, 7, 30);
                else getNavigation().stop();
            }
            case STRIKER -> {
                if (special == 0 && d > 3.5 && d < 9 && onGround()) {
                    special = 90;
                    Vec3 to = prey.position().subtract(position()).normalize();
                    setDeltaMovement(to.x * 1.05, 0.28, to.z * 1.05);
                    hasImpulse = true;
                    playTimedAnim(NpcAnimId.COMBAT_DODGE, 12);
                    playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F, 1.5F);
                    return;
                }
                // goes for the back of whatever looks at somebody else
                if (d > reach) go(prey instanceof Mob m && m.getTarget() != this ? prey.position().subtract(Vec3.directionFromRotation(0, prey.getYRot()).scale(reach * 0.7)) : prey.position(), 1.35);
                else if (rest == 0) swing(getRandom().nextInt(3) == 0 ? NpcAnimId.COMBAT_ATTACK_HEAVY : NpcAnimId.COMBAT_ATTACK_SWORD, 4, 17);
            }
            case HEALER, MAGE -> {
                double keep = role() == HiredRole.MAGE ? 9 : 7;
                if (d < keep * 0.55) go(position().add(position().subtract(prey.position()).multiply(1, 0, 1).normalize().scale(5)), 1.2);
                else if (d > keep * 1.7 || !hasLineOfSight(prey)) go(prey.position(), 1.15);
                else {
                    getNavigation().stop();
                    if (rest == 0) {
                        int wait = role() == HiredRole.MAGE ? 16 : 14;
                        Vec3 to = prey.getEyePosition().subtract(getEyePosition()).normalize();
                        EnemyGlyphs.portal(level, MAGE_LOOK, getEyePosition().add(to.scale(1.2)), to, role() == HiredRole.MAGE ? 0.8 : 0.45, wait);
                        playSound(SoundEvents.ILLUSIONER_CAST_SPELL, 0.5F, 1.5F);
                        swing(NpcAnimId.COMBAT_ATTACK_BOW, wait, role() == HiredRole.MAGE ? 52 : 60);
                    }
                }
            }
        }
    }

    private void go(Vec3 to, double speed) {
        if (tickCount % 5 == 0 || getNavigation().isDone()) getNavigation().moveTo(to.x, to.y, to.z, speed);
    }

    private void swing(NpcAnimId anim, int lands, int next) {
        landing = lands;
        rest = next;
        playTimedAnim(anim, lands + 9);
        if (anim != NpcAnimId.COMBAT_ATTACK_BOW) swing(InteractionHand.MAIN_HAND);
    }

    private void land(ServerLevel level) {
        if (prey == null || !prey.isAlive()) return;
        float hurt = (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * (prey.getPersistentData().getBoolean(MobScaling.GATE_BOSS_KEY) ? HireRules.BOSS_DAMAGE : 1));
        if (role() == HiredRole.MAGE || role() == HiredRole.HEALER) {
            if (!hasLineOfSight(prey)) return;
            Vec3 a = getEyePosition().add(getLookAngle().scale(1.2)), b = prey.position().add(0, prey.getBbHeight() * 0.6, 0), step = b.subtract(a);
            int n = Math.max(3, (int) (step.length() * 2.5));
            int rgb = role() == HiredRole.MAGE ? 0x5AB8FF : 0xBFF0A0;
            for (int i = 0; i <= n; i++) {
                Vec3 q = a.add(step.scale(i / (double) n));
                level.sendParticles(Fx.spark(rgb, 0.9F), q.x, q.y, q.z, 1, 0.03, 0.03, 0.03, 0);
            }
            level.sendParticles(Fx.shard(rgb, 1.1F), b.x, b.y, b.z, 10, 0.25, 0.25, 0.25, 0.12);
            level.playSound(null, prey.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, getSoundSource(), 0.9F, 1.3F);
            prey.hurt(damageSources().indirectMagic(this, this), hurt);
            return;
        }
        if (distanceTo(prey) > 2.9 + (prey.getBbWidth() + getBbWidth()) / 2) return;
        if (prey.hurt(damageSources().mobAttack(this), hurt)) {
            level.sendParticles(ParticleTypes.CRIT, prey.getX(), prey.getY(0.6), prey.getZ(), 5, 0.2, 0.2, 0.2, 0.15);
            playSound(SoundEvents.PLAYER_ATTACK_STRONG, 0.7F, role() == HiredRole.TANK ? 0.85F : 1.2F);
        }
    }

    /** The tank beats its shield and everything near turns on it. */
    private void taunt(ServerLevel level, ServerPlayer boss) {
        special = HireRules.TAUNT_EVERY;
        rest = 14;
        playTimedAnim(NpcAnimId.COMBAT_BLOCK, 24);
        playSound(SoundEvents.SHIELD_BLOCK, 1.1F, 0.7F);
        for (int i = 0; i < 24; i++) {
            double a = i / 24.0 * Math.PI * 2;
            level.sendParticles(Fx.mote(0xFFC64A, 1), getX() + Math.cos(a) * 1.2, getY() + 0.3, getZ() + Math.sin(a) * 1.2, 0, Math.cos(a), 0.05, Math.sin(a), 0.35);
        }
        for (Mob m : level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(HireRules.TAUNT_RANGE), m -> fair(m, boss) && hasLineOfSight(m))) m.setTarget(this);
    }

    private boolean mend(ServerLevel level, ServerPlayer boss) {
        LivingEntity worst = boss.getHealth() < boss.getMaxHealth() * HireRules.HEAL_BELOW && distanceTo(boss) < 14 ? boss : null;
        for (HiredHunterEntity h : level.getEntitiesOfClass(HiredHunterEntity.class, getBoundingBox().inflate(14), h -> h.isAlive() && employer != null && employer.equals(h.employer))) {
            if (worst != boss && h.getHealth() < h.getMaxHealth() * HireRules.HEAL_BELOW && (worst == null || h.getHealth() / h.getMaxHealth() < worst.getHealth() / worst.getMaxHealth())) worst = h;
        }
        if (worst == null) { special = 20; return false; }
        special = HireRules.HEAL_EVERY;
        if (worst != this) face(worst);
        playTimedAnim(NpcAnimId.WORK_PRIEST_PRAY, 26);
        rest = 26;
        getNavigation().stop();
        worst.heal(worst.getMaxHealth() * HireRules.HEAL_SHARE);
        level.playSound(null, worst.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, getSoundSource(), 1.1F, 1.4F);
        EnemyGlyphs.onFloor(level, new EnemyGlyphs.Look("hymn", 0xE8FFD0, 0x7AD86A), worst.position().add(0, 0.05, 0), 1.3, 18);
        for (int i = 0; i < 18; i++) {
            double a = i * 0.7;
            level.sendParticles(Fx.mote(0x9AF08A, 1), worst.getX() + Math.cos(a) * 0.7, worst.getY() + i * 0.11, worst.getZ() + Math.sin(a) * 0.7, 1, 0, 0, 0, 0.02);
        }
        return true;
    }

    /** Picks a piece of the cave's wall or floor and hacks at it. */
    private void dig(ServerLevel level, ServerPlayer boss) {
        if (distanceTo(boss) > 20) { seam = null; follow(boss); return; }
        if (seam == null || tickCount % 240 == 0) {
            BlockPos at = blockPosition().offset(getRandom().nextInt(13) - 6, 0, getRandom().nextInt(13) - 6);
            seam = null;
            for (int y = 2; y >= -2; y--) {
                BlockPos q = at.above(y);
                if (level.getBlockState(q).isAir() && !level.getBlockState(q.below()).getCollisionShape(level, q.below()).isEmpty()) { seam = q.below(); break; }
            }
            if (seam == null) return;
            getNavigation().moveTo(seam.getX() + 0.5, seam.getY() + 1, seam.getZ() + 0.5, 1);
        }
        if (seam.distToCenterSqr(position()) > 6 && !getNavigation().isDone()) return;
        getLookControl().setLookAt(seam.getX() + 0.5, seam.getY() + 0.8, seam.getZ() + 0.5);
        if (rest > 0) return;
        rest = 22;
        playTimedAnim(NpcAnimId.COMBAT_ATTACK_HEAVY, 18);
        swing(InteractionHand.MAIN_HAND);
        var stone = level.getBlockState(seam);
        level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, stone), seam.getX() + 0.5, seam.getY() + 1.05, seam.getZ() + 0.5, 9, 0.25, 0.1, 0.25, 0.1);
        level.playSound(null, seam, stone.getSoundType().getHitSound(), getSoundSource(), 0.8F, 0.8F);
    }

    // ---------------------------------------------------------------- being hurt

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            // nobody's own side: players, their pets and their hired hands do not hurt a hired hunter
            if (source.getEntity() instanceof Player || source.getEntity() instanceof HiredHunterEntity || source.getEntity() != null && Shades.is(source.getEntity())) return false;
            if (role() == HiredRole.TANK) amount *= syncedAnim() == NpcAnimId.COMBAT_BLOCK ? 0.25F : 0.6F;
        }
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide()) HiredTeams.fell(this);
    }

    /** They jump after whoever pays, wherever that leads. */
    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) { return false; }
    @Override
    public boolean shouldBeSaved() { return false; }
    @Override
    public boolean removeWhenFarAway(double distance) { return false; }
    @Override
    protected boolean shouldDropLoot() { return false; }
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean byPlayer) {}

    /** A cloud and gone: for leaving, and for stepping to the side of whoever pays. */
    void vanish() {
        if (level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.POOF, getX(), getY() + 1, getZ(), 10, 0.3, 0.6, 0.3, 0.02);
        discard();
    }

    // ---------------------------------------------------------------- talking

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer sp) DialogueService.open(this, sp);
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    private DialogueView say(Component line, DialogueOption... options) {
        return new DialogueView(getId(), getCustomName() == null ? getDisplayName() : getCustomName(), Component.translatable("hired.projectzero.role." + role().id), line, List.of(options));
    }

    @Override
    public @Nullable DialogueView open(ServerPlayer p) {
        var bye = new DialogueOption("leave", Component.translatable("hired.projectzero.opt.bye"), OptionKind.LEAVE);
        if (!p.getUUID().equals(employer)) return say(Component.translatable("hired.projectzero.line.taken"), bye);
        return say(Component.translatable("hired.projectzero.line.hello." + role().id), new DialogueOption("how", Component.translatable("hired.projectzero.opt.how"), OptionKind.TALK),
                new DialogueOption("end", Component.translatable("hired.projectzero.opt.end"), OptionKind.ACTION), bye);
    }

    @Override
    public @Nullable DialogueView choose(ServerPlayer p, String option) {
        if (!p.getUUID().equals(employer)) return null;
        var bye = new DialogueOption("leave", Component.translatable("hired.projectzero.opt.bye"), OptionKind.LEAVE);
        if (option.equals("how")) return say(HiredTeams.talk(p, this), bye);
        if (option.equals("end")) return say(Component.translatable("hired.projectzero.line.sure"), new DialogueOption("end_yes", Component.translatable("hired.projectzero.opt.sure"), OptionKind.ACTION), bye);
        if (option.equals("end_yes")) HiredTeams.dismiss(p, "dismissed");
        return null;
    }

    // ---------------------------------------------------------------- AnimatedNpc

    @Override
    public NpcAnimId syncedAnim() { return NpcAnimId.byOrdinal(entityData.get(ANIM)); }
    @Override
    public int syncedAnimStartTick() { return entityData.get(ANIM_START); }
    @Override
    public String syncedMomentId() { return entityData.get(MOMENT); }

    @Override
    public void setSyncedAnim(NpcAnimId anim) {
        int ord = anim != null ? anim.ordinal() : 0;
        if (entityData.get(ANIM) == ord) return;
        entityData.set(ANIM, ord);
        entityData.set(ANIM_START, tickCount);
    }

    @Override
    public void playTimedAnim(NpcAnimId anim, int ticks) {
        entityData.set(ANIM, anim != null ? anim.ordinal() : 0);
        entityData.set(ANIM_START, tickCount);
        NpcAnimController.trackerOf(getUUID()).timedRemaining = Math.max(1, ticks);
    }

    @Override
    public void setSyncedMoment(String moment, NpcAnimId phase, float yaw) {
        entityData.set(MOMENT, moment != null ? moment : "");
        entityData.set(ANIM, phase != null ? phase.ordinal() : 0);
        entityData.set(ANIM_START, tickCount);
    }

    @Override
    public NpcWalkStyle walkStyle() { return NpcWalkStyle.BRISK; }
    @Override
    public String npcRoleTag() { return "hunter"; }
    @Override
    public boolean canStartLifeMoment() { return false; }
    @Override
    public boolean isForcedAnim() { return NpcAnimController.trackerOf(getUUID()).forcedRemaining > 0; }

    @Override
    public void forceDebugAnim(NpcAnimId anim, int ticks) {
        NpcAnimController.trackerOf(getUUID()).forcedRemaining = Math.max(0, ticks);
        entityData.set(MOMENT, "");
        entityData.set(ANIM, anim != null ? anim.ordinal() : 0);
        entityData.set(ANIM_START, tickCount);
    }

    @Override
    public void queueForcedMoment(@Nullable String moment) { NpcAnimController.trackerOf(getUUID()).pendingForcedMoment = moment; }

    @Override
    public @Nullable String pollForcedMoment() {
        var tr = NpcAnimController.trackerOf(getUUID());
        String m = tr.pendingForcedMoment;
        tr.pendingForcedMoment = null;
        return m;
    }
}
