package com.projectzero.giants;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.fx.GroundRipple;
import com.projectzero.mobs.boss.BossHitPart;
import com.projectzero.sea.ship.ShipEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Polyphemus (DESIGN-DOCUMENT §36t). By day he stands on his shore and throws rocks at every sail; by night he sleeps in
 * front of his cave. His one eye is the soft spot. Once it is out, by many hits or by one glowing stake while he sleeps, he
 * hunts by ear: who stands still or creeps is not there for him.
 */
public class CyclopsEntity extends GiantEntity {
    private static final EntityDataAccessor<Boolean> ASLEEP = SynchedEntityData.defineId(CyclopsEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> BLIND = SynchedEntityData.defineId(CyclopsEntity.class, EntityDataSerializers.BOOLEAN);

    private float eyeHurt;
    private int unheard;
    private @Nullable BlockPos den;
    private final Map<UUID, Vec3> wereAt = new HashMap<>();
    private final Map<UUID, Long> heardAt = new HashMap<>();

    public CyclopsEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, "polyphemus", GiantRules.CYCLOPS_XP, BossEvent.BossBarColor.YELLOW);
        addPart("eye", 1.9F, 1.6F, GiantRules.EYE_DAMAGE, 2.0, 8.0);
        addPart("back", 3.4F, 2.4F, 1.0F, -0.4, 7.4);
        setPathfindingMalus(PathType.WATER, -1F);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttributes(GiantRules.CYCLOPS_HEALTH, GiantRules.CYCLOPS_ATTACK, GiantRules.CYCLOPS_SPEED, GiantRules.CYCLOPS_ARMOR)
                .add(Attributes.FOLLOW_RANGE, GiantRules.WATCH);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ASLEEP, false);
        builder.define(BLIND, false);
    }

    public boolean asleep() { return entityData.get(ASLEEP); }
    public boolean blind() { return entityData.get(BLIND); }

    @Override protected void registerGoals() { standardGoals(1.0, 5.0, true); }
    @Override protected SoundEvent roar() { return SoundEvents.RAVAGER_ROAR; }
    @Override public int waveForm() { return blind() ? 2 : 1; }
    @Override public int waveAction() { return asleep() ? ACT_SLEEP : super.waveAction(); }
    @Override protected boolean isImmobile() { return super.isImmobile() || asleep(); }
    @Override protected boolean canFightNow() { return !asleep() && super.canFightNow(); }
    @Override protected boolean canWanderNow() { return !asleep() && super.canWanderNow(); }
    @Override protected boolean resting() { return asleep() || super.resting(); }
    @Override protected SoundEvent getAmbientSound() { return asleep() ? SoundEvents.CAMEL_SIT : super.getAmbientSound(); }
    @Override protected boolean shouldDespawnInPeaceful() { return false; }

    /** Whom he goes for: anybody he sees, or once blind anybody he hears. */
    @Override
    protected boolean wantsToHunt(LivingEntity target) {
        if (asleep()) return false;
        return blind() ? hears(target) : den == null || flat(target.position(), Vec3.atCenterOf(den)) < GiantRules.WATCH;
    }

    private static double flat(Vec3 a, Vec3 b) { return Math.hypot(a.x - b.x, a.z - b.z); }

    private boolean hears(LivingEntity e) {
        double far = distanceTo(e) - getBbWidth() * 0.5;
        if (far < GiantRules.HEARS_CLOSE) return true;
        Long at = heardAt.get(e.getUUID());
        return at != null && level().getGameTime() - at < 12 && far < GiantRules.HEARS;
    }

    /** Footsteps, blows and splashes; creeping makes no sound. */
    private void listen(ServerLevel level) {
        if (tickCount % 4 != 0) return;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || p.distanceToSqr(this) > 60 * 60) {
                wereAt.remove(p.getUUID());
                continue;
            }
            Vec3 now = p.position(), was = wereAt.put(p.getUUID(), now);
            boolean moved = was != null && was.distanceTo(now) / 4 > GiantRules.HEARD_SPEED;
            if (moved && !p.isShiftKeyDown() || p.swinging || p.hurtTime > 0) heardAt.put(p.getUUID(), level.getGameTime());
        }
    }

    // ---------------------------------------------------------------- day and night

    @Override
    protected void restTick(ServerLevel level) {
        super.restTick(level);
        if (den == null) den = blockPosition();
        if (blind()) listen(level);
        if (asleep()) {
            sleepTick(level);
            return;
        }
        watch(level);
        boolean night = level.getDayTime() % 24000 > 13000 && level.getDayTime() % 24000 < 23200;
        if (tickCount % 40 != 0 || getTarget() != null) return;
        boolean home = flat(position(), Vec3.atBottomCenterOf(den)) < 3;
        if (home && night && !blind() && onGround()) {
            getNavigation().stop();
            entityData.set(ASLEEP, true);
        } else if (night || flat(position(), Vec3.atBottomCenterOf(den)) > GiantRules.HOME_RANGE) {
            getNavigation().moveTo(den.getX() + 0.5, den.getY(), den.getZ() + 0.5, 0.9);
        }
        if (!night && blind() && getHealth() >= getMaxHealth()) {          // left alone long enough, it heals
            entityData.set(BLIND, false);
            eyeHurt = 0;
        }
    }

    private void sleepTick(ServerLevel level) {
        if (tickCount % 50 == 0) {
            level.playSound(null, getX(), getY() + 1, getZ(), SoundEvents.CAMEL_AMBIENT, SoundSource.HOSTILE, 2.2F, 0.35F);
            level.sendParticles(ParticleTypes.CLOUD, getX() + facing().x * 3, getY() + 2.4, getZ() + facing().z * 3, 3, 0.2, 0.2, 0.2, 0.01);
        }
        if (level.getDayTime() % 24000 < 13000) {
            entityData.set(ASLEEP, false);
            return;
        }
        if (tickCount % 5 != 0) return;
        for (ServerPlayer p : level.players()) {
            if (p.isCreative() || p.isSpectator() || !p.isAlive()) continue;
            double near = p.distanceTo(this) - getBbWidth() * 0.5;
            Vec3 now = p.position(), was = wereAt.put(p.getUUID(), now);
            boolean loud = was != null && was.distanceTo(now) / 5 > GiantRules.HEARD_SPEED && !p.isShiftKeyDown();
            if (loud && near < GiantRules.WAKE) {
                wake(p);
                return;
            }
        }
    }

    public void wake(@Nullable LivingEntity by) {
        if (!asleep()) return;
        entityData.set(ASLEEP, false);
        playAction(ACT_ALERT, 24);
        level().playSound(null, getX(), getY() + 4, getZ(), roar(), SoundSource.HOSTILE, 3F, 0.5F);
        if (by != null && !(by instanceof Player p && p.isCreative())) setTarget(by);
    }

    /** A sail in sight is enough: he looks for whoever steers her. */
    private void watch(ServerLevel level) {
        if (tickCount % 20 != 0 || blind() || getTarget() != null) return;
        for (ShipEntity ship : level.getEntitiesOfClass(ShipEntity.class, getBoundingBox().inflate(GiantRules.WATCH))) {
            if (ship.getFirstPassenger() instanceof ServerPlayer p && !p.isCreative() && !p.isSpectator() && hasLineOfSight(p)) {
                setTarget(p);
                playAction(ACT_ALERT, 20);
                return;
            }
        }
    }

    @Override
    protected void fightTick(ServerLevel level) {
        super.fightTick(level);
        LivingEntity t = getTarget();
        if (den != null && t != null && flat(position(), Vec3.atCenterOf(den)) > GiantRules.HOME_RANGE * 1.6) {
            getNavigation().moveTo(den.getX() + 0.5, den.getY(), den.getZ() + 0.5, 1.0);
        }
        if (!blind()) {
            if (t != null && distanceTo(t) > GiantRules.WATCH * 1.15) setTarget(null);
            return;
        }
        listen(level);
        if (tickCount % 6 == 0) level.sendParticles(ParticleTypes.SMOKE, getX() + facing().x * 2.2, getY() + 8.6, getZ() + facing().z * 2.2, 1, 0.2, 0.1, 0.2, 0.01);
        if (t == null) return;
        unheard = hears(t) ? 0 : unheard + 1;
        if (unheard <= GiantRules.FORGETS) return;
        unheard = 0;
        setTarget(null);                                                  // where is he? he feels about him
        playAction(ACT_SNIFF, 50);
    }

    // ---------------------------------------------------------------- the eye

    @Override
    public boolean hurtFromPart(BossHitPart<?> part, DamageSource source, float amount) {
        boolean eye = part.partName.equals("eye");
        if (eye && stake(source)) return true;
        if (!eye || blind()) return hurt(source, amount);
        float before = getHealth();
        boolean hit = super.hurtFromPart(part, source, amount);
        eyeHurt += Math.max(0, before - getHealth());
        if (hit && eyeHurt > getMaxHealth() * GiantRules.EYE_SHARE && isAlive()) goBlind(source.getEntity() instanceof LivingEntity l ? l : null);
        return hit;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (asleep() && stake(source)) return true;
        boolean hit = super.hurt(source, amount);
        if (hit && asleep()) wake(source.getEntity() instanceof LivingEntity l ? l : null);
        if (hit && source.getEntity() instanceof LivingEntity l) heardAt.put(l.getUUID(), level().getGameTime());
        return hit;
    }

    private boolean stake(DamageSource source) {
        return source.getEntity() instanceof Player p && source.getDirectEntity() == p && !blind() && useStake(p, p.getMainHandItem());
    }

    private boolean useStake(Player p, ItemStack in) {
        if (!in.is(GiantContent.GLOWING_STAKE.get()) || blind() || level().isClientSide) return false;
        in.consume(1, p);
        boolean slept = asleep();
        entityData.set(ASLEEP, false);
        super.hurt(damageSources().playerAttack(p), getMaxHealth() * GiantRules.STAKE_SHARE * (slept ? 1F : 0.4F));
        if (isAlive()) goBlind(p);
        return true;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack in = player.getItemInHand(hand);
        if (!asleep() || !in.is(GiantContent.GLOWING_STAKE.get())) return super.mobInteract(player, hand);
        if (!level().isClientSide) useStake(player, in);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private void goBlind(@Nullable LivingEntity by) {
        if (blind() || !(level() instanceof ServerLevel level)) return;
        entityData.set(BLIND, true);
        attackController.startTransition(50);
        playAction(ACT_SPECIAL, 50);
        level.playSound(null, getX(), getY() + 6, getZ(), roar(), SoundSource.HOSTILE, 4F, 0.4F);
        level.sendParticles(ParticleTypes.LAVA, getX() + facing().x * 2.4, getY() + 8.6, getZ() + facing().z * 2.4, 14, 0.3, 0.3, 0.3, 0.1);
        GroundRipple.send(level, position(), 10);
        Component line = Component.translatable("message.projectzero.polyphemus.blind");
        for (ServerPlayer p : fighters(level)) p.displayClientMessage(line, false);
        if (by != null) setTarget(by);
    }

    // ---------------------------------------------------------------- fighting

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "trunk_sweep" -> "claw";
            case "stamp" -> "quake";
            case "boulder" -> "shoot";
            case "blind_rage" -> "sweep";
            default -> "slam";
        };
    }

    @Override
    public boolean canPickAttack(com.projectzero.combat.enemy.EnemyAttack attack, LivingEntity target) {
        if (attack.id().equals("blind_rage") && !blind()) return false;
        return super.canPickAttack(attack, target);
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (id.equals("boulder")) {
            throwAt(phase, GiantBoulderEntity.Kind.STONE, 1.15);
            return;
        }
        if (phase != EnemyAttackPhase.STRIKE || !(level() instanceof ServerLevel sl)) return;
        if (id.equals("stamp")) {
            GroundRipple.send(sl, position(), 9);
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4;
                mark(position().add(Math.cos(a) * 5.5, 0, Math.sin(a) * 5.5), 2.0, 12, 0.6, DUST, e -> e.push(0, 0.5, 0), null);
            }
        } else if (id.equals("blind_rage")) {
            for (int i = 0; i < 9; i++) {
                double a = random.nextDouble() * Math.PI * 2, r = 3 + random.nextDouble() * 9;
                mark(position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 2.2, 8 + i * 5, 0.8, DUST, null, p -> GroundRipple.send(sl, p, 3));
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Asleep", asleep());
        tag.putBoolean("Blind", blind());
        tag.putFloat("EyeHurt", eyeHurt);
        if (den != null) tag.put("Den", NbtUtils.writeBlockPos(den));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(ASLEEP, tag.getBoolean("Asleep"));
        entityData.set(BLIND, tag.getBoolean("Blind"));
        eyeHurt = tag.getFloat("EyeHurt");
        den = NbtUtils.readBlockPos(tag, "Den").orElse(null);
    }
}
