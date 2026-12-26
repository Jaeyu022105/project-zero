package com.projectzero.client.life;

import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.wave.WaveAnimated;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The small signs of life every creature shares (DESIGN-DOCUMENT §17g), laid over whatever its own model animates:
 * <ul>
 *   <li>Eyes: blinks at uneven times, shut asleep and in death, squeezed shut when hurt, narrowed on prey.</li>
 *   <li>Breath: slow in big bodies and fast in small ones, heavy after a run or a fight, held in a wind-up and let
 *       out with the blow. Models read {@link #breath} so chest, shoulders and jaw share one rhythm.</li>
 *   <li>Head: eases into a turn and settles past it; birds snap round and hold still.</li>
 *   <li>Weight: rocks back on a start, dips on a stop, leans into a turn, sinks on a landing, stands along a slope.</li>
 *   <li>Before a blow: muscles tremble and big feet dig in.</li>
 * </ul>
 * Client only, and only looks: nothing here changes when or where an attack lands.
 */
public final class CreatureLife {
    private CreatureLife() {}

    private static final float FEET = 24F;                      // model height of the ground, in pixels
    private static final Map<LivingEntity, State> STATES = new WeakHashMap<>();
    private static final Map<ModelPart, CreatureRig> RIGS = new WeakHashMap<>();

    private static final class State {
        final RandomSource random;
        float age = Float.NaN;
        float effort, phase, level, brace, spent = 99F;
        float blinkIn, blinkAt = 99F, squint;
        boolean again;
        float lookAge, lookYaw, lookYawV, lookPitch, lookPitchV, heldYaw, heldPitch;
        boolean looked;
        float speed, bodyYaw, rock, rockV, roll, rollV, sink, sinkV, slope, slopeTo;
        double fall;
        float slopeIn;
        EnemyAttackPhase was = EnemyAttackPhase.IDLE;
        int act;
        float actAge, carryFor = 7F;
        float[] pose, from;

        State(LivingEntity e) {
            random = RandomSource.create(e.getId() * 7919L);
            blinkIn = 10F + random.nextFloat() * 90F;
            phase = random.nextFloat();
        }
    }

    // ---------------------------------------------------------------- what models call

    /** The creature's breath, from -1 (let out) to 1 (full); goes a little past both around a blow. */
    public static float breath(LivingEntity e, float age) {
        return state(e, age).level * 2F - 1F;
    }

    /** Everything, for a model whose parts hang from {@code root}. Call last in {@code setupAnim}. */
    public static void animate(ModelPart root, LivingEntity e, float age, float yaw, float pitch) {
        CreatureRig rig = RIGS.computeIfAbsent(root, CreatureRig::new);
        State s = state(e, age);
        lids(rig, e, s, age, 0);
        if (e.deathTime > 0) return;
        ribs(rig, e, s, age);
        look(rig, e, s, age, yaw, pitch);
        weight(root, rig, e, s, age);
    }

    /**
     * Carries a body from one action's pose into the next instead of snapping: a sleeper gets up, a grazing head comes
     * up. Blows still land at full speed. Call once per frame when the pose is done, with the same parts every time.
     */
    public static void carry(LivingEntity e, float age, int act, List<ModelPart> parts) {
        State s = state(e, age);
        int n = parts.size() * 6;
        if (s.pose == null || s.pose.length != n) {
            s.pose = new float[n];
            s.act = act;
            s.from = null;
        } else if (act != s.act) {
            boolean snaps = act == WaveAnimated.ACT_STRIKE || act == WaveAnimated.ACT_SPAWN || s.act == WaveAnimated.ACT_VANISH
                    || act == WaveAnimated.ACT_RECOVER && s.act == WaveAnimated.ACT_STRIKE;
            boolean rises = s.act == WaveAnimated.ACT_SLEEP || s.act == WaveAnimated.ACT_LIE;
            s.from = snaps ? null : s.pose.clone();
            s.act = act;
            s.actAge = age;
            s.carryFor = rises ? 13F : act == WaveAnimated.ACT_COIL ? 4F : 7F;
        }
        float k = s.from == null ? 1F : (age - s.actAge) / s.carryFor;
        if (k >= 1F || k < 0F) s.from = null;
        for (int i = 0, j = 0; i < parts.size(); i++) {
            ModelPart p = parts.get(i);
            if (s.from != null) {
                float to = ease(k);
                p.x = Mth.lerp(to, s.from[j], p.x);
                p.y = Mth.lerp(to, s.from[j + 1], p.y);
                p.z = Mth.lerp(to, s.from[j + 2], p.z);
                p.xRot = Mth.lerp(to, s.from[j + 3], p.xRot);
                p.yRot = Mth.lerp(to, s.from[j + 4], p.yRot);
                p.zRot = Mth.lerp(to, s.from[j + 5], p.zRot);
            }
            s.pose[j++] = p.x; s.pose[j++] = p.y; s.pose[j++] = p.z;
            s.pose[j++] = p.xRot; s.pose[j++] = p.yRot; s.pose[j++] = p.zRot;
        }
    }

    /** Eyes alone, for bosses drawn piece by piece; {@code salt} keeps several heads from blinking together. */
    public static void eyes(ModelPart root, LivingEntity e, float age, int salt) {
        lids(RIGS.computeIfAbsent(root, CreatureRig::new), e, state(e, age), age, salt);
    }

    /** Closes the eyes under {@code root} by hand: 0 open, 1 shut. */
    public static void shut(ModelPart root, float how) {
        for (ModelPart lid : RIGS.computeIfAbsent(root, CreatureRig::new).lids) set(lid, how);
    }

    // ---------------------------------------------------------------- the clock

    private static State state(LivingEntity e, float age) {
        State s = STATES.computeIfAbsent(e, State::new);
        float dt = age - s.age;
        if (Float.isNaN(s.age) || dt < 0F || dt > 40F) {
            s.age = age;
            s.bodyYaw = e.yBodyRot;
            s.speed = 0F;
            s.fall = 0;
            s.looked = false;
            s.level = 0.3F;
            return s;
        }
        if (dt == 0F) return s;
        s.age = age;
        EnemyAttackPhase now = e instanceof EnemyAttackMob m ? m.syncedAttackPhase() : EnemyAttackPhase.IDLE;
        boolean asleep = asleep(e);

        // ---- breath
        float run = Math.max(0F, e.walkAnimation.speed() - 0.55F) * 2.2F;
        float want = Mth.clamp(run + (now.isActiveAttack() ? 0.55F : 0F) + (e.hurtTime > 0 ? 0.6F : 0F)
                + (e.getHealth() < e.getMaxHealth() * 0.35F ? 0.45F : 0F), 0F, 1F);
        s.effort = toward(s.effort, want, want > s.effort ? 0.985F : 0.994F, dt);
        float rate = Mth.clamp(0.016F / (float) Math.pow(Math.max(0.05F, e.getBbWidth() * e.getBbHeight()), 0.30), 0.007F, 0.034F);
        rate *= asleep ? 0.6F : 1F + 2.1F * s.effort;
        boolean held = now == EnemyAttackPhase.WINDUP || now == EnemyAttackPhase.SIGNAL;
        s.brace = toward(s.brace, held ? 1F : 0F, held ? 0.86F : 0.55F, dt);
        s.spent = now == EnemyAttackPhase.STRIKE && s.was != EnemyAttackPhase.STRIKE ? 0F : s.spent + dt;
        if (!held && s.spent > 10F) {
            float before = s.phase;
            s.phase = (s.phase + rate * dt) % 1F;
            if (before < 0.42F && s.phase >= 0.42F) mist(e, s);
        } else s.phase = 0.86F;                                  // the next breath starts after the blow
        float full = s.phase < 0.4F ? ease(s.phase / 0.4F) : s.phase < 0.86F ? 1F - ease((s.phase - 0.4F) / 0.46F) : 0F;
        s.level = toward(s.level, held ? 1.35F : s.spent < 10F ? -0.35F : full, held ? 0.84F : 0.6F, dt);
        if (now != s.was) {
            if (now == EnemyAttackPhase.WINDUP) digIn(e);
            s.was = now;
        }

        // ---- eyes
        s.blinkAt += dt;
        s.blinkIn -= dt;
        if (s.blinkIn <= 0F) {
            s.blinkAt = 0F;
            s.again = !s.again && s.random.nextInt(6) == 0;
            s.blinkIn = s.again ? 7F : 35F + s.random.nextFloat() * 95F;
        }
        boolean prey = hunting(e);
        s.squint = toward(s.squint, held ? 0.5F : now == EnemyAttackPhase.STRIKE ? 0F : prey ? 0.22F : 0F, 0.8F, dt);

        // ---- weight
        double dx = e.getX() - e.xo, dz = e.getZ() - e.zo, dy = e.getY() - e.yo;
        float by = e.yBodyRot * Mth.DEG_TO_RAD;
        float speed = Mth.clamp((float) (-Mth.sin(by) * dx + Mth.cos(by) * dz), -0.6F, 0.6F);
        float turn = Mth.wrapDegrees(e.yBodyRot - s.bodyYaw) * Mth.DEG_TO_RAD;
        s.bodyYaw = e.yBodyRot;
        if (Math.abs(turn) > 1.2F) turn = 0F;
        s.rockV += (speed - s.speed) * 0.22F;
        s.speed = speed;
        s.rollV += turn * Math.min(0.35F, Math.abs(speed)) * 0.55F;
        if (e.onGround() && s.fall < -0.25) s.sinkV += (float) Math.min(1.0, -s.fall) * 0.55F;
        s.fall = e.onGround() ? 0 : Math.min(s.fall, dy);
        for (float left = dt; left > 0F; left -= 1F) {
            float h = Math.min(1F, left), damp = (float) Math.pow(0.80, h);
            s.rockV = (s.rockV - s.rock * 0.11F * h) * damp;
            s.rock = Mth.clamp(s.rock + s.rockV * h, -0.14F, 0.14F);
            s.rollV = (s.rollV - s.roll * 0.10F * h) * damp;
            s.roll = Mth.clamp(s.roll + s.rollV * h, -0.12F, 0.12F);
            s.sinkV = (s.sinkV - s.sink * 0.20F * h) * (float) Math.pow(0.72, h);
            s.sink = Mth.clamp(s.sink + s.sinkV * h, -0.3F, 1F);
        }
        s.slopeIn -= dt;
        if (s.slopeIn <= 0F) {
            s.slopeIn = 3F;
            s.slopeTo = slope(e);
        }
        s.slope = toward(s.slope, s.slopeTo, 0.86F, dt);
        return s;
    }

    // ---------------------------------------------------------------- the body

    private static void lids(CreatureRig rig, LivingEntity e, State s, float age, int salt) {
        if (rig.lids.isEmpty()) return;
        float shut;
        int act = e instanceof WaveAnimated w ? w.waveAction() : WaveAnimated.ACT_NONE;
        if (e.isDeadOrDying()) shut = Math.max(0.35F, ease(e.deathTime / 14F));
        else if (asleep(e)) shut = 1F;
        else {
            float t = salt == 0 ? s.blinkAt : (age + salt * 37F) % (71F + salt * 13F);
            // down in a tick and a half, up again in twice that
            float blink = t < 1.5F ? t / 1.5F : t < 2.2F ? 1F : Math.max(0F, 1F - (t - 2.2F) / 3F);
            if (s.brace > 0.3F || act == WaveAnimated.ACT_ALERT) blink = 0F;                      // it doesn't take its eyes off you now
            if (act == WaveAnimated.ACT_LIE || act == WaveAnimated.ACT_STRETCH) blink = Math.max(blink, 0.45F);   // drowsy
            float hurt = e.hurtTime > 0 ? Math.min(1F, e.hurtTime / 6F) : 0F;
            shut = Math.max(Math.max(blink, hurt), s.squint);
        }
        for (ModelPart lid : rig.lids) set(lid, shut);
    }

    private static void set(ModelPart lid, float shut) {
        lid.visible = shut > 0.04F;
        lid.yScale = Math.max(0.04F, Math.min(1F, shut));
    }

    private static void ribs(CreatureRig rig, LivingEntity e, State s, float age) {
        if (rig.chest == null || rig.lids.isEmpty() && rig.jaw == null || e.getType().is(EntityTypeTags.UNDEAD)) return;
        float deep = 0.026F + 0.022F * s.effort + (asleep(e) ? 0.014F : 0F), k = (s.level - 0.4F) * deep;
        float across = 1F + k, up = 1F + k * 0.7F;
        rig.chest.xScale *= across;
        rig.chest.yScale *= up;
        for (ModelPart p : rig.onChest) {
            p.xScale /= across;
            p.yScale /= up;
        }
        if (rig.jaw != null && s.brace < 0.3F) rig.jaw.xRot += Math.max(0F, s.effort - 0.25F) * (0.16F + 0.12F * s.level);
        if (rig.neck != null) rig.neck.xRot -= k * 0.8F;
        float shake = s.brace * s.brace;
        if (shake > 0.05F && rig.core != null) {
            rig.core.zRot += Mth.sin(age * 2.7F) * 0.011F * shake;
            rig.core.xRot += Mth.sin(age * 3.4F + 1F) * 0.007F * shake;
        }
    }

    private static void look(CreatureRig rig, LivingEntity e, State s, float age, float yaw, float pitch) {
        ModelPart lead = rig.head != null ? rig.head : rig.neck;
        if (lead == null || asleep(e)) return;
        float dt = s.looked ? age - s.lookAge : 0F;
        if (!s.looked) {
            s.lookYaw = s.heldYaw = yaw;
            s.lookPitch = s.heldPitch = pitch;
            s.lookYawV = s.lookPitchV = 0F;
            s.looked = true;
        }
        s.lookAge = age;
        boolean hunting = hunting(e);
        if (rig.bird && !hunting) {
            // a bird fixes on one thing, then snaps to the next
            if (Math.abs(yaw - s.heldYaw) > 16F) s.heldYaw = yaw;
            if (Math.abs(pitch - s.heldPitch) > 11F) s.heldPitch = pitch;
        } else {
            s.heldYaw = yaw;
            s.heldPitch = pitch;
        }
        float stiff = rig.bird ? 0.34F : hunting ? 0.30F : 0.13F, keep = rig.bird ? 0.42F : hunting ? 0.55F : 0.62F;
        for (float left = Math.min(dt, 10F); left > 0F; left -= 1F) {
            float h = Math.min(1F, left), damp = (float) Math.pow(keep, h);
            s.lookYawV = (s.lookYawV + (s.heldYaw - s.lookYaw) * stiff * h) * damp;
            s.lookYaw += s.lookYawV * h;
            s.lookPitchV = (s.lookPitchV + (s.heldPitch - s.lookPitch) * stiff * h) * damp;
            s.lookPitch += s.lookPitchV * h;
        }
        float off = Mth.clamp(s.lookYaw - yaw, -45F, 45F) * Mth.DEG_TO_RAD, tip = Mth.clamp(s.lookPitch - pitch, -30F, 30F) * Mth.DEG_TO_RAD;
        if (rig.neck != null && rig.neck != lead) {
            rig.neck.yRot += off * 0.4F;
            lead.yRot += off * 0.45F;
        } else lead.yRot += off * 0.85F;
        lead.xRot += tip * 0.65F;
        lead.zRot += Mth.clamp(s.lookYawV * 0.012F, -0.12F, 0.12F);
        if (hunting && s.was == EnemyAttackPhase.IDLE) {         // the head weaves while the feet stay put
            float weave = Mth.sin(age * 0.085F + e.getId()) * 0.07F;
            ModelPart base = rig.neck != null ? rig.neck : lead;
            base.yRot += weave;
            if (base != lead) lead.yRot -= weave * 0.8F;
            lead.xRot += Mth.sin(age * 0.061F + e.getId()) * 0.03F;
        }
    }

    /** Turns and sinks the whole body about the ground under it, so the feet stay where they are. */
    private static void weight(ModelPart root, CreatureRig rig, LivingEntity e, State s, float age) {
        boolean grounded = e.onGround() && !e.isPassenger();
        if (rig.core != null && grounded) {
            rig.core.xRot -= s.rock * 0.8F;
            rig.core.zRot += s.roll;
            if (hunting(e) && s.was == EnemyAttackPhase.IDLE && Math.abs(s.speed) < 0.03F)
                rig.core.zRot += Mth.sin(age * 0.07F + e.getId()) * 0.022F;   // from one foot to the other
        }
        float tilt = rig.fourLegged && grounded && !e.isVehicle() && !e.isInWater() ? s.slope : 0F, squash = e.isVehicle() ? 1F : 1F - 0.13F * s.sink;
        if (Math.abs(tilt) < 0.002F && Math.abs(squash - 1F) < 0.002F) return;
        float down = (FEET - root.y) * squash, back = -root.z * (2F - squash), c = Mth.cos(tilt), n = Mth.sin(tilt);
        root.xRot += tilt;
        root.yScale *= squash;
        root.xScale *= 2F - squash;
        root.zScale *= 2F - squash;
        root.y = FEET - (down * c - back * n);
        root.z = -(down * n + back * c);
    }

    // ---------------------------------------------------------------- the ground

    /** How far a four-legged body should tip to stand along the ground: negative with its front higher. */
    private static float slope(LivingEntity e) {
        if (!e.onGround() || e.getBbWidth() < 0.6F) return 0F;
        float yaw = e.yBodyRot * Mth.DEG_TO_RAD, reach = Math.max(0.55F, e.getBbWidth() * 0.6F);
        double fx = -Mth.sin(yaw) * reach, fz = Mth.cos(yaw) * reach;
        double up = Math.max(1.0, e.getBbWidth() * 0.6);
        double front = ground(e, e.getX() + fx, e.getZ() + fz, up), back = ground(e, e.getX() - fx, e.getZ() - fz, up);
        if (Double.isNaN(front) || Double.isNaN(back)) return 0F;
        return Mth.clamp((float) -Math.atan2(front - back, reach * 2F), -0.38F, 0.38F) * 0.75F;
    }

    private static double ground(LivingEntity e, double x, double z, double up) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = Mth.floor(e.getY() + up), low = Mth.floor(e.getY() - up - 0.5); y >= low; y--) {
            VoxelShape shape = e.level().getBlockState(at.set(Mth.floor(x), y, Mth.floor(z))).getCollisionShape(e.level(), at);
            if (shape.isEmpty()) continue;
            double top = y + shape.max(Direction.Axis.Y);
            return top > e.getY() + up + 0.01 ? Double.NaN : top;    // a wall, not a slope
        }
        return Double.NaN;
    }

    /** A heavy body sets its feet as it winds up. */
    private static void digIn(LivingEntity e) {
        if (!e.onGround() || e.getBbWidth() < 1.0F || e.isInvisible()) return;
        BlockState under = e.level().getBlockState(e.getBlockPosBelowThatAffectsMyMovement());
        if (under.getRenderShape() == RenderShape.INVISIBLE) return;
        float yaw = e.yBodyRot * Mth.DEG_TO_RAD, w = e.getBbWidth() * 0.42F;
        int each = Mth.clamp((int) (e.getBbWidth() * 3F), 3, 10);
        RandomSource r = e.getRandom();
        for (int side = -1; side <= 1; side += 2) for (int i = 0; i < each; i++) {
            double x = e.getX() + Mth.cos(yaw) * w * side + Mth.sin(yaw) * w * 0.8 + (r.nextFloat() - 0.5) * w * 0.6;
            double z = e.getZ() + Mth.sin(yaw) * w * side - Mth.cos(yaw) * w * 0.8 + (r.nextFloat() - 0.5) * w * 0.6;
            e.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, under), x, e.getY() + 0.06, z,
                    Mth.sin(yaw) * 0.10, 0.06 + r.nextFloat() * 0.06, -Mth.cos(yaw) * 0.10);
        }
    }

    /** In the cold a breath shows. */
    private static void mist(LivingEntity e, State s) {
        if (e.isInvisible() || e.isInWater() || e.getType().is(EntityTypeTags.UNDEAD) || e.getBbHeight() < 0.5F) return;
        BlockPos at = BlockPos.containing(e.getX(), e.getEyeY(), e.getZ());
        if (!e.level().getBiome(at).value().coldEnoughToSnow(at)) return;
        Vec3 ahead = Vec3.directionFromRotation(e.getXRot() * 0.6F, e.getYHeadRot());
        double out = e.getBbWidth() * 0.5 + 0.35, slow = 0.02 + 0.02 * s.effort;
        for (int i = 0; i < 1 + (int) Math.min(3F, e.getBbWidth()); i++)
            e.level().addParticle(ParticleTypes.WHITE_SMOKE, e.getX() + ahead.x * out, e.getEyeY() - 0.12 * e.getBbHeight() + ahead.y * out,
                    e.getZ() + ahead.z * out, ahead.x * slow, ahead.y * slow - 0.005, ahead.z * slow);
    }

    // ---------------------------------------------------------------- helpers

    private static boolean hunting(LivingEntity e) {
        return e instanceof Mob m && m.isAggressive();
    }

    private static boolean asleep(LivingEntity e) {
        return e.isSleeping() || e instanceof WaveAnimated w && w.waveAction() == WaveAnimated.ACT_SLEEP;
    }

    /** Eases {@code from} to {@code to}, keeping {@code keep} of the distance each tick. */
    private static float toward(float from, float to, float keep, float dt) {
        return to + (from - to) * (float) Math.pow(keep, dt);
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0F, 1F);
        return t * t * (3F - 2F * t);
    }
}
