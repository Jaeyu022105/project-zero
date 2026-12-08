package com.projectzero.magic;

import com.projectzero.config.ServerConfig;
import com.projectzero.network.CastStatePacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The animated sequence every ultimate plays (owner, 2026-12-07: "the sheer scale and destruction and
 * animated sequences" of God Wand, on our own spells). Started by {@link Ultimates#sky} with the camera:
 * <ol>
 *   <li>Wind-up: the caster is held still, arms raised (server option ultimatePoseLock), while sky circles
 *       assemble one ring at a time over the target and a drone climbs.</li>
 *   <li>The ground stirs: chunks of the real surface tear loose and rise to hover round the target.</li>
 *   <li>Release: when the ultimate's crater lands (or the wind-up runs out), the lifted chunks are flung out
 *       as tumbling debris with a shockwave ring, and the caster is let go.</li>
 * </ol>
 * The lifted chunks are client visuals (no blocks move until the crater carves them); their count follows
 * the server's maxDebris.
 */
public final class UltimateSequence {
    private UltimateSequence() {}

    private static final ResourceLocation LOCK_ID = ResourceLocation.fromNamespaceAndPath("projectzero", "ultimate_pose_lock");

    private record Lift(Vec3 at, int state, float size) {}

    private record Pending(ServerLevel level, Vec3 center, double radius, MagicElement el, List<Lift> lifts, long until) {}

    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    /** Starts the sequence over {@code center}; {@code ticks} is how long the sky circle stays. */
    public static void start(ServerPlayer p, Vec3 center, double radius, MagicElement el, int ticks) {
        ServerLevel level = p.serverLevel();
        int windup = Math.max(20, Math.min(MagicRules.ULT_SEQUENCE_MAX_WINDUP, ticks));
        release(p, false); // a new ultimate ends any old one
        // 1. Sky circles assemble: inner ring first, out to the full span, stacked higher each time.
        int rings = MagicRules.ULT_SEQUENCE_RINGS;
        for (int i = 1; i <= rings; i++) {
            float k = i / (float) rings;
            int at = (int) ((i - 1) * windup / (float) rings * 0.7F);
            double y = center.y + MagicRules.ULT_SKY_HEIGHT + i * MagicRules.ULT_SEQUENCE_RING_STEP;
            MagicScheduler.later(at, () -> {
                if (p.serverLevel() != level) return;
                ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_SKY, center.x, y, center.z, 0, 0, 0,
                        (float) (radius * (0.3 + 0.7 * k)), el.edge, Math.max(10, ticks - at), el.ordinal()));
                DreadSounds.play(level, center, DreadSounds.element(el), (float) Math.max(3.0, radius / 10.0), 0.6F + 0.3F * k);
            });
        }
        // The drone climbs through the wind-up.
        for (int t = 0; t < windup; t += 10) {
            float k = t / (float) windup;
            MagicScheduler.later(t, () -> {
                if (p.serverLevel() == level) DreadSounds.charge(level, center, k);
            });
        }
        // 2. Pose lock.
        if (ServerConfig.get(ServerConfig.ULT_POSE_LOCK, true)) lock(p, windup);
        // 3. The ground stirs.
        List<Lift> lifts = lifts(p, level, center, radius, windup);
        PENDING.put(p.getUUID(), new Pending(level, center, radius, el, lifts, level.getGameTime() + windup + MagicRules.ULT_SEQUENCE_HOLD));
        MagicScheduler.later(windup + MagicRules.ULT_SEQUENCE_HOLD, () -> {
            Pending pe = PENDING.get(p.getUUID());
            if (pe != null && pe.lifts() == lifts) release(p, true);
        });
    }

    private static List<Lift> lifts(ServerPlayer p, ServerLevel level, Vec3 center, double radius, int windup) {
        List<Lift> out = new ArrayList<>();
        int count = (int) Math.min(ServerConfig.maxDebris() / 6.0, radius * MagicRules.ULT_SEQUENCE_LIFTS_PER_RADIUS);
        RandomSource rnd = level.getRandom();
        for (int i = 0; i < count; i++) {
            double a = rnd.nextDouble() * Math.PI * 2, d = radius * Math.sqrt(rnd.nextDouble()) * 0.9;
            int x = (int) Math.floor(center.x + Math.cos(a) * d), z = (int) Math.floor(center.z + Math.sin(a) * d);
            if (!level.hasChunkAt(new BlockPos(x, (int) center.y, z))) continue;
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
            BlockPos pos = new BlockPos(x, top, z);
            BlockState st = level.getBlockState(pos);
            if (st.isAir() || !st.getFluidState().isEmpty()) continue;
            float size = 0.7F + rnd.nextFloat() * (float) Math.min(2.5, 0.6 + radius / 60.0);
            Vec3 from = Vec3.atCenterOf(pos);
            Vec3 to = from.add((rnd.nextDouble() - 0.5) * 3, 4 + rnd.nextDouble() * Math.min(30, 6 + radius * 0.15), (rnd.nextDouble() - 0.5) * 3);
            int rise = 20 + rnd.nextInt(Math.max(1, windup));
            int delay = rnd.nextInt(Math.max(1, windup / 2));
            int state = Block.getId(st);
            MagicScheduler.later(delay, () -> {
                if (p.serverLevel() != level) return;
                ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_LIFT, from.x, from.y, from.z, to.x, to.y, to.z,
                        size, rise, windup + MagicRules.ULT_SEQUENCE_HOLD + 20, state));
            });
            out.add(new Lift(to, state, size));
        }
        return out;
    }

    /** The ultimate landed at {@code at}: if it is this caster's pending sequence, fling the lifted ground. */
    public static void landed(ServerPlayer p, Vec3 at) {
        Pending pe = PENDING.get(p.getUUID());
        if (pe != null && pe.center().distanceToSqr(at) < pe.radius() * pe.radius() * 4) release(p, true);
    }

    /** Ends the sequence: lets the caster go and (if {@code fling}) throws the lifted ground outwards. */
    public static void release(ServerPlayer p, boolean fling) {
        unlock(p);
        Pending pe = PENDING.remove(p.getUUID());
        if (pe == null || !fling || p.serverLevel() != pe.level()) return;
        Vec3 c = pe.center();
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_LIFT, c.x, c.y, c.z, 0, 0, 0,
                (float) (pe.radius() * 1.5), 0, 0, -1));
        RandomSource rnd = pe.level().getRandom();
        for (Lift l : pe.lifts()) {
            Vec3 out = l.at().subtract(c);
            Vec3 flat = new Vec3(out.x, 0, out.z);
            flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(rnd.nextDouble() - 0.5, 0, rnd.nextDouble() - 0.5) : flat.normalize();
            double speed = 0.6 + rnd.nextDouble() * 1.4;
            Vec3 v = flat.scale(speed).add(0, 0.4 + rnd.nextDouble() * 0.9, 0);
            ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_DEBRIS, l.at().x, l.at().y, l.at().z,
                    v.x, v.y, v.z, l.size(), 0, 50 + rnd.nextInt(30), l.state()));
        }
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_RING, c.x, c.y + 0.5, c.z, 0, 1, 0,
                (float) (pe.radius() * 1.8), pe.el().edge, 36, 200));
    }

    private static void lock(ServerPlayer p, int windup) {
        AttributeInstance speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && speed.getModifier(LOCK_ID) == null) {
            speed.addTransientModifier(new AttributeModifier(LOCK_ID, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        AttributeInstance jump = p.getAttribute(Attributes.JUMP_STRENGTH);
        if (jump != null && jump.getModifier(LOCK_ID) == null) {
            jump.addTransientModifier(new AttributeModifier(LOCK_ID, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        // Arms raised to the sky through the wind-up (the pose is re-sent so the cast's own release doesn't end it).
        int flags = CastStatePacket.FLAG_STAFF | (com.projectzero.anim.PlayerAnim.CAST_UP.ordinal() << 8);
        for (int t = 2; t < windup; t += 10) {
            MagicScheduler.later(t, () -> {
                if (PENDING.containsKey(p.getUUID())) {
                    ModNetwork.sendToTrackingAndSelf(p, new CastStatePacket(p.getId(), CastStatePacket.PHASE_CHANNEL,
                            MagicElement.ARCANE.ordinal(), CastType.CHANNEL.ordinal(), 0, 0, 0, 0F, CircleRank.of(p), flags));
                }
            });
        }
    }

    /**
     * Holds the caster still with arms raised for {@code ticks} outside an ultimate sequence (Erasure's charge),
     * if the server option allows; lets go at the end unless an ultimate sequence took over meanwhile.
     */
    public static void hold(ServerPlayer p, int ticks) {
        if (!ServerConfig.get(ServerConfig.ULT_POSE_LOCK, true)) return;
        AttributeInstance speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && speed.getModifier(LOCK_ID) == null) {
            speed.addTransientModifier(new AttributeModifier(LOCK_ID, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        AttributeInstance jump = p.getAttribute(Attributes.JUMP_STRENGTH);
        if (jump != null && jump.getModifier(LOCK_ID) == null) {
            jump.addTransientModifier(new AttributeModifier(LOCK_ID, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        int flags = CastStatePacket.FLAG_STAFF | (com.projectzero.anim.PlayerAnim.CAST_UP.ordinal() << 8);
        for (int t = 0; t < ticks; t += 10) {
            MagicScheduler.later(t, () -> ModNetwork.sendToTrackingAndSelf(p, new CastStatePacket(p.getId(), CastStatePacket.PHASE_CHANNEL,
                    MagicElement.ARCANE.ordinal(), CastType.CHANNEL.ordinal(), 0, 0, 0, 0F, CircleRank.of(p), flags)));
        }
        MagicScheduler.later(ticks, () -> {
            if (PENDING.containsKey(p.getUUID())) return;
            AttributeInstance s = p.getAttribute(Attributes.MOVEMENT_SPEED);
            if (s != null) s.removeModifier(LOCK_ID);
            AttributeInstance j = p.getAttribute(Attributes.JUMP_STRENGTH);
            if (j != null) j.removeModifier(LOCK_ID);
            ModNetwork.sendToTrackingAndSelf(p, new CastStatePacket(p.getId(), CastStatePacket.PHASE_IDLE,
                    MagicElement.ARCANE.ordinal(), 0, 0, 0, 0, 0F, CircleRank.of(p), 0));
        });
    }

    private static void unlock(ServerPlayer p) {
        AttributeInstance speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(LOCK_ID);
        AttributeInstance jump = p.getAttribute(Attributes.JUMP_STRENGTH);
        if (jump != null) jump.removeModifier(LOCK_ID);
        if (PENDING.containsKey(p.getUUID())) {
            ModNetwork.sendToTrackingAndSelf(p, new CastStatePacket(p.getId(), CastStatePacket.PHASE_IDLE,
                    MagicElement.ARCANE.ordinal(), 0, 0, 0, 0, 0F, CircleRank.of(p), 0));
        }
    }

    /** Server stopping or player leaving: nothing stays locked. */
    public static void clear(ServerPlayer p) {
        unlock(p);
        PENDING.remove(p.getUUID());
    }
}
