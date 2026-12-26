package com.projectzero.gods;

import com.projectzero.den.mob.DenBossEntity;
import com.projectzero.fx.GroundRipple;
import com.projectzero.npc.dialogue.DialogueService;
import com.projectzero.npc.dialogue.DialogueSpeaker;
import com.projectzero.npc.dialogue.DialogueView;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * A god of the Nordic islands (DESIGN-DOCUMENT §36q). Asleep it is its own idol: weathered stone that nothing can
 * hurt, standing on its seat, and it can be spoken to. Challenged, or with an oathbreaker before it, it breaks out of
 * the stone and fights. When nobody is left to fight, it goes back to its seat and turns to stone again.
 */
public abstract class GodEntity extends DenBossEntity implements DialogueSpeaker {
    private static final EntityDataAccessor<Boolean> ASLEEP = SynchedEntityData.defineId(GodEntity.class, EntityDataSerializers.BOOLEAN);

    private final God god;
    private @Nullable BlockPos seat;
    private float seatYaw;
    private int waking, alone;
    /** Everybody who has struck it in this fight. */
    private final Set<UUID> fought = new HashSet<>();

    protected GodEntity(EntityType<? extends Monster> type, Level level, God god, BossEvent.BossBarColor color) {
        super(type, level, god.key(), GodRules.XP, color);
        this.god = god;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttributes(GodRules.HEALTH, GodRules.ATTACK, GodRules.SPEED, GodRules.ARMOR);
    }

    public God god() { return god; }
    public boolean asleep() { return entityData.get(ASLEEP); }
    public @Nullable BlockPos seat() { return seat; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ASLEEP, true);
    }

    @Override protected void registerGoals() { standardGoals(1.0, 4.0, true); }

    // ---------------------------------------------------------------- stone

    /** Stands on top of its seat, looking the way the seat faces. */
    void sitOn(BlockPos at, float yaw) {
        seat = at.immutable();
        seatYaw = yaw;
        moveTo(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, yaw, 0);
        yBodyRot = yHeadRot = yaw;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data) {
        seatYaw = getYRot();
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    @Override protected boolean resting() { return asleep(); }
    @Override protected boolean leavesBody() { return false; }
    @Override public boolean waveVariant() { return asleep(); }
    @Override public boolean waveStone() { return asleep(); }
    @Override protected boolean isImmobile() { return super.isImmobile() || asleep() || waking > 0; }
    @Override public boolean canBeCollidedWith() { return asleep() && isAlive(); }
    @Override public boolean isPushable() { return !asleep() && super.isPushable(); }
    @Override protected boolean canFightNow() { return !asleep() && waking <= 0 && super.canFightNow(); }
    @Override protected boolean shouldDespawnInPeaceful() { return false; }
    @Override public int waveForm() { return asleep() ? 1 : super.waveForm(); }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || (asleep() || waking > 0) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (asleep() && source.getEntity() instanceof Player && level() instanceof ServerLevel sl && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            sl.playSound(null, blockPosition(), SoundEvents.STONE_HIT, SoundSource.HOSTILE, 1.0F, 0.6F);
            return false;
        }
        boolean hit = super.hurt(source, amount);
        if (hit && source.getEntity() instanceof ServerPlayer p) fought.add(p.getUUID());
        return hit;
    }

    /** Nobody but its guests: every other creature leaves an idol alone. */
    @Override public boolean canBeSeenAsEnemy() { return !asleep() && super.canBeSeenAsEnemy(); }

    @Override
    protected void restTick(ServerLevel level) {
        setYRot(seatYaw);
        yBodyRot = yHeadRot = seatYaw;
        setXRot(0);
        if (tickCount % 20 != 0) return;
        if (seat != null && level.isLoaded(seat) && level.getBlockEntity(seat) instanceof OathSeatBlockEntity s && !s.owns(getUUID())) {
            discard();                                                  // a second idol on one seat
            return;
        }
        for (ServerPlayer p : level.players()) {
            if (p.isCreative() || p.isSpectator() || !p.isAlive() || p.distanceToSqr(this) > GodRules.GRUDGE_RANGE * GodRules.GRUDGE_RANGE) continue;
            if (Oath.of(p).hatedBy(god) && hasLineOfSight(p)) {
                wake(p);
                return;
            }
        }
    }

    /** Breaks out of the stone and turns on {@code foe}. */
    public void wake(@Nullable LivingEntity foe) {
        if (!asleep() || !(level() instanceof ServerLevel sl)) return;
        entityData.set(ASLEEP, false);
        waking = GodRules.WAKE_TICKS;
        alone = 0;
        fought.clear();
        playAction(ACT_ALERT, GodRules.WAKE_TICKS);
        sl.playSound(null, getX(), getY() + 3, getZ(), roar(), SoundSource.HOSTILE, 3.0F, 0.5F);
        shatter(sl, 160);
        GroundRipple.send(sl, position(), 12);
        if (foe != null) {
            setTarget(foe);
            Component line = Component.translatable("message.projectzero." + god.key() + ".wake");
            for (ServerPlayer p : fighters(sl)) {
                DialogueService.close(p, true);
                SystemNotices.system(p, NoticeType.WARNING, god.title(), line, line);
            }
        }
    }

    private void shatter(ServerLevel level, int count) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
                getX(), getY() + getBbHeight() * 0.5, getZ(), count, 0.9, getBbHeight() * 0.3, 0.9, 0.2);
        level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1, getZ(), count / 6, 1.2, 1.0, 1.2, 0.04);
        level.playSound(null, blockPosition(), SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 2.0F, 0.5F);
    }

    /** Back to the seat, whole again, and to stone. */
    void settle() {
        if (!(level() instanceof ServerLevel sl)) return;
        shatter(sl, 40);
        resetFight();
        if (seat != null) sitOn(seat, seatYaw);
        waking = 0;
        fought.clear();
        entityData.set(ASLEEP, true);
        shatter(sl, 60);
    }

    @Override
    protected final void fightTick(ServerLevel level) {
        if (waking > 0) {
            waking--;
            if (waking % 8 == 0) shatter(level, 30);
            if (getTarget() != null) getLookControl().setLookAt(getTarget(), 20, 20);
            if (waking > 0) return;
        }
        Vec3 home = arenaMiddle();
        boolean anyone = !level.getPlayers(p -> p.isAlive() && !p.isSpectator() && !p.isCreative()
                && p.distanceToSqr(home) < GodRules.FIGHT_RANGE * GodRules.FIGHT_RANGE).isEmpty();
        alone = anyone && distanceToSqr(home) < GodRules.FIGHT_RANGE * GodRules.FIGHT_RANGE * 1.4 ? 0 : alone + 1;
        if (alone > GodRules.SETTLE_TICKS) settle();
        else godTick(level);
    }

    /** What this god does all the time while it fights. */
    protected void godTick(ServerLevel level) {}

    @Override
    public void die(DamageSource source) {
        boolean first = !dead && level() instanceof ServerLevel;
        super.die(source);
        if (!first || !dead) return;
        ServerLevel level = (ServerLevel) level();
        dismissHelpers(level);
        if (seat != null && level.isLoaded(seat) && level.getBlockEntity(seat) instanceof OathSeatBlockEntity s) s.beaten(level);
        for (UUID id : fought) {
            if (level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer p) OathService.beaten(p, god);
        }
    }

    // ---------------------------------------------------------------- talk

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!asleep() || hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer sp) DialogueService.open(this, sp);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override public @Nullable DialogueView open(ServerPlayer player) { return asleep() ? GodTalk.open(this, player) : null; }
    @Override public @Nullable DialogueView choose(ServerPlayer player, String option) { return asleep() ? GodTalk.choose(this, player, option) : null; }
    @Override public double talkReach() { return GodRules.TALK_REACH; }
    @Override public boolean turnsToSpeaker() { return false; }

    // ---------------------------------------------------------------- save

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Asleep", asleep());
        tag.putFloat("SeatYaw", seatYaw);
        if (seat != null) tag.put("Seat", NbtUtils.writeBlockPos(seat));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(ASLEEP, !tag.contains("Asleep") || tag.getBoolean("Asleep"));
        seatYaw = tag.getFloat("SeatYaw");
        seat = NbtUtils.readBlockPos(tag, "Seat").orElse(null);
    }

    /** Throws {@code e} straight up. */
    protected static void lift(LivingEntity e, double up) {
        e.setDeltaMovement(e.getDeltaMovement().x, up, e.getDeltaMovement().z);
        e.hurtMarked = true;
    }

    /** Draws {@code e} toward this god. */
    protected void draw(Entity e, double strength) {
        Vec3 d = position().subtract(e.position());
        double far = Math.hypot(d.x, d.z);
        if (far < 2.5) return;
        e.setDeltaMovement(d.x / far * strength, 0.28, d.z / far * strength);
        e.hurtMarked = true;
    }

}
