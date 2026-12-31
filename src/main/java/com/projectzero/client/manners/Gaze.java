package com.projectzero.client.manners;

import com.projectzero.npc.anim.NpcAnimId;
import com.projectzero.npc.anim.NpcTemperament;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

/**
 * Where somebody's eyes are (§48): little jumps from one thing to the next, resting on people more than on walls. Look
 * straight at someone and they notice, turn their head and look back, for as long as their nature allows: a shy one
 * looks away again, a grumpy one stares you down. Drawn only, on each client for itself.
 */
public final class Gaze {
    private static final Map<LivingEntity, Gaze> ALL = new WeakHashMap<>();
    private static final double SEES = 9.0;

    public static Gaze of(LivingEntity who) { return ALL.computeIfAbsent(who, Gaze::new); }

    private final Random random;
    private final int seed;
    /** The eyes against the head, -1..1: x to the person's own right, y down. */
    private float x, y;
    private float wantX, wantY;
    private @Nullable LivingEntity watched;
    private float nextJump, nextLook, lastAge = Float.NaN;
    /** How long the watched player has been looking back, and until when this one keeps looking away. */
    private float met, awayUntil = -1F;
    private boolean noticed;
    /** How far the head has turned to whoever looks at them. */
    private float turn;
    private float turnYaw, turnPitch;
    private float lids;

    private Gaze(LivingEntity who) {
        seed = who.getUUID().hashCode();
        random = new Random(seed);
    }

    public float x() { return x; }
    public float y() { return y; }
    /** 0 open .. 1 shut. */
    public float lids() { return lids; }

    private static int patience(NpcTemperament nature) {
        return switch (nature) {
            case SHY -> 24;
            case RESTLESS -> 55;
            case DREAMY -> 70;
            case CALM -> 130;
            case LIVELY -> 150;
            case GRUMPY -> 1200;
        };
    }

    /** One frame. {@code headYaw} and {@code headPitch} are where the head points now, in degrees of the world. */
    public void update(LivingEntity who, float age, NpcTemperament nature, @Nullable NpcAnimId doing, float headYaw, float headPitch) {
        float dt = Float.isNaN(lastAge) ? 1F : Mth.clamp(age - lastAge, 0F, 10F);
        if (lastAge > age + 5F) nextJump = nextLook = awayUntil = age;     // the clock started over
        lastAge = age;
        boolean official = doing == NpcAnimId.GESTURE_HALT || doing == NpcAnimId.GESTURE_ASK_PAPERS || doing == NpcAnimId.GESTURE_WHISTLE
                || doing == NpcAnimId.GESTURE_POINT;
        if (age >= nextLook) {
            nextLook = age + 4F;
            Player player = whoLooksAt(who);
            noticed = player != null && !(who instanceof Player);
            if (player != null) watched = player;
            else if (official) watched = who.level().getNearestPlayer(who, SEES);
            if (watched != null && (!watched.isAlive() || watched.distanceToSqr(who) > SEES * SEES)) watched = null;
        }
        met = noticed ? met + dt : Math.max(0F, met - dt * 0.5F);
        if (noticed && !official && met > patience(nature) && age > awayUntil) {
            awayUntil = age + 35F + random.nextInt(50);
            met = 0F;
            wantX = random.nextBoolean() ? 0.9F : -0.9F;
            wantY = 0.7F;
        }
        boolean away = age < awayUntil;
        if (!away && (noticed || official) && watched != null) {
            aim(who, watched, headYaw, headPitch);
        } else if (!away && age >= nextJump) {
            nextJump = age + 8F + random.nextInt(random.nextInt(3) == 0 ? 70 : 28);
            watched = random.nextInt(100) < 45 ? company(who, headYaw) : null;
            if (watched == null) {
                boolean ahead = random.nextInt(3) == 0;
                wantX = ahead ? 0F : random.nextFloat() * 2F - 1F;
                wantY = ahead ? 0F : random.nextFloat() * 0.9F - 0.35F;
            }
        }
        if (!away && !noticed && watched != null) aim(who, watched, headYaw, headPitch);
        // the head follows only when they mean it
        boolean meets = noticed && !away && watched != null && !(who instanceof Player);
        turn += ((meets ? 1F : 0F) - turn) * (1F - (float) Math.pow(0.86, dt));
        float quick = 1F - (float) Math.pow(0.45, dt);
        x += (wantX - x) * quick;
        y += (wantY - y) * quick;
        lids = Math.max(blink(age, doing), Mth.clamp(y, 0F, 1F) * 0.35F);
    }

    private void aim(LivingEntity who, LivingEntity at, float headYaw, float headPitch) {
        Vec3 to = at.getEyePosition().subtract(who.getEyePosition());
        turnYaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90F;
        turnPitch = (float) -(Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG);
        wantX = Mth.clamp(Mth.wrapDegrees(turnYaw - headYaw) / 32F, -1F, 1F);
        wantY = Mth.clamp((turnPitch - headPitch) / 28F, -1F, 1F);
        if (Math.abs(wantX) < 0.15F) wantX = 0F;
    }

    /** Turns the head towards the one it has noticed: how much, with the angles it would like. */
    public float headTurn(float bodyYaw) {
        return Math.abs(Mth.wrapDegrees(turnYaw - bodyYaw)) < 85F ? turn : 0F;
    }

    public float turnYaw() { return turnYaw; }
    public float turnPitch() { return turnPitch; }

    /** The nearest player with their crosshair on this person's upper half. */
    private static @Nullable Player whoLooksAt(LivingEntity who) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        Player best = null;
        double near = SEES * SEES;
        for (AbstractClientPlayer p : mc.level.players()) {
            if (p == who || p.isSpectator() || p.isInvisible()) continue;
            double d = p.distanceToSqr(who);
            if (d >= near) continue;
            Vec3 to = who.getEyePosition().add(0, -0.25, 0).subtract(p.getEyePosition());
            double len = to.length();
            // a body is about 0.45 wide to either side
            if (len < 0.3 || p.getViewVector(1F).dot(to.scale(1 / len)) < 1.0 / Math.sqrt(1 + 0.2025 / (len * len))) continue;
            near = d;
            best = p;
        }
        return best;
    }

    private @Nullable LivingEntity company(LivingEntity who, float headYaw) {
        List<LivingEntity> near = who.level().getEntitiesOfClass(LivingEntity.class, who.getBoundingBox().inflate(6, 2, 6),
                e -> e != who && e.isAlive() && !e.isInvisible() && !e.isSpectator());
        LivingEntity best = null;
        double nearest = 1.0E9;
        for (LivingEntity e : near) {
            double yaw = Mth.atan2(e.getZ() - who.getZ(), e.getX() - who.getX()) * Mth.RAD_TO_DEG - 90;
            if (Math.abs(Mth.wrapDegrees(yaw - headYaw)) > 65) continue;
            double d = e.distanceToSqr(who) * (e instanceof Player ? 0.5 : 1) * (0.6 + random.nextFloat());
            if (d < nearest) {
                nearest = d;
                best = e;
            }
        }
        return best;
    }

    /** Every three seconds or so, at no fixed beat, now and then twice in a row. */
    private float blink(float age, @Nullable NpcAnimId doing) {
        if (doing != null) switch (doing) {
            case SLEEP_BED, TRAIN_DOZE, SECT_MEDITATE, WORK_PRIEST_PRAY, REACT_FLINCH, GESTURE_FACEPALM -> { return 1F; }
            case LAUGH, GESTURE_LAUGH, GESTURE_BOW -> { return 0.75F; }
            default -> { }
        }
        final float slot = 66F;
        float at = age + Math.floorMod(seed, 997);
        int n = (int) Math.floor(at / slot);
        int h = (n * 0x9E3779B9 ^ seed) * 0x85EBCA6B;
        h ^= h >>> 15;
        float t = at - n * slot - Math.floorMod(h, 1000) / 1000F * (slot - 14F);
        float shut = lid(t);
        return Math.floorMod(h >>> 10, 6) == 0 ? Math.max(shut, lid(t - 6.5F)) : shut;
    }

    private static float lid(float t) {
        if (t <= 0F || t >= 4.6F) return 0F;
        return t < 1.3F ? t / 1.3F : t < 2.2F ? 1F : 1F - (t - 2.2F) / 2.4F;
    }
}
