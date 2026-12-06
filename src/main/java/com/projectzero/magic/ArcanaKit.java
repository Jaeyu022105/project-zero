package com.projectzero.magic;

import com.google.gson.JsonObject;
import com.projectzero.ProjectZero;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import com.projectzero.skills.SkillBehaviors;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.projectile.ProjectileUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;

/**
 * Shared kit for the batch 3 spells (boundaries, projection, displacement, exchange, mystic arts, eyes
 * and secret arts): a timed-effect engine, temporary blocks, targeting and fx helpers. Our own
 * mechanics and names, at the scale of the owner's reference mods.
 */
public final class ArcanaKit {
    private ArcanaKit() {}

    /** A running effect: ticks once per server tick until it ends, then runs its end once. */
    static final class Timed {
        final ServerPlayer caster;
        final ServerLevel level;
        final int length;
        final IntConsumer tick;
        final Runnable end;
        int age;
        boolean done;

        Timed(ServerPlayer caster, int length, IntConsumer tick, Runnable end) {
            this.caster = caster;
            this.level = caster.serverLevel();
            this.length = length;
            this.tick = tick;
            this.end = end;
        }

        void stop() {
            if (done) return;
            done = true;
            if (end != null) end.run();
        }
    }

    private static final List<Timed> TIMED = new ArrayList<>();
    /** Temporary blocks (Earthen Keep): restored to air when they expire, on logout and on server stop. */
    private static final Map<BlockPos, TempBlock> TEMP = new HashMap<>();

    private record TempBlock(ServerLevel level, BlockState placed, long until) {}

    /** Thrown from a timed effect's tick to end it now (its end hook still runs). */
    static final class End extends RuntimeException {
        End() {
            super("end", null, false, false);
        }
    }

    static End end() {
        return new End();
    }

    static Timed every(ServerPlayer caster, int length, IntConsumer tick, Runnable end) {
        Timed t = new Timed(caster, length, tick, end);
        TIMED.add(t);
        return t;
    }

    static void tick(MinecraftServer server) {
        if (!TIMED.isEmpty()) {
            List<Timed> run = new ArrayList<>(TIMED);
            for (Timed t : run) {
                if (t.done) continue;
                if (!t.caster.isAlive() || t.caster.serverLevel() != t.level || t.age >= t.length) {
                    t.stop();
                    continue;
                }
                try {
                    t.tick.accept(t.age);
                } catch (End ex) {
                    t.stop();
                } catch (RuntimeException ex) {
                    ProjectZero.LOGGER.error("Arcana effect failed", ex);
                    t.stop();
                }
                t.age++;
            }
            TIMED.removeIf(t -> t.done);
        }
        if (!TEMP.isEmpty() && server.getTickCount() % 5 == 0) {
            Iterator<Map.Entry<BlockPos, TempBlock>> it = TEMP.entrySet().iterator();
            while (it.hasNext()) {
                var e = it.next();
                if (e.getValue().level.getGameTime() >= e.getValue().until) {
                    undo(e.getKey(), e.getValue());
                    it.remove();
                }
            }
        }
    }

    static void clear(ServerPlayer p) {
        for (Timed t : new ArrayList<>(TIMED)) if (t.caster == p) t.stop();
        TIMED.removeIf(t -> t.done);
        ArcanaEvents.clear(p);
    }

    static void clearAll() {
        for (Timed t : new ArrayList<>(TIMED)) t.stop();
        TIMED.clear();
        TEMP.forEach(ArcanaKit::undo);
        TEMP.clear();
        ArcanaEvents.clearAll();
    }

    /** Puts a block that goes away after {@code ticks}; only into air or plants, and only where terrain magic may act. */
    static boolean tempBlock(ServerPlayer caster, BlockPos pos, BlockState state, int ticks) {
        ServerLevel level = caster.serverLevel();
        BlockState there = level.getBlockState(pos);
        TempBlock mine = TEMP.get(pos);
        if (mine != null && there == state) { // still standing: keep it longer
            TEMP.put(pos.immutable(), new TempBlock(level, state, Math.max(mine.until, level.getGameTime() + ticks)));
            return false;
        }
        if (!there.canBeReplaced() || !there.getFluidState().isEmpty() || !level.mayInteract(caster, pos)) return false;
        if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(pos)).isEmpty()) return false;
        level.setBlock(pos, state, 3);
        TEMP.put(pos.immutable(), new TempBlock(level, state, level.getGameTime() + ticks));
        return true;
    }

    private static void undo(BlockPos pos, TempBlock b) {
        if (b.level.getBlockState(pos) == b.placed) b.level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
    }

    // ---- helpers ----

    static void reg(ResourceLocation id, MagicSpells.SpellBehavior b) {
        MagicSpells.register(id, b);
        SkillBehaviors.register(id, (player, skill, params) -> false);
    }

    static double d(CastContext c, String key, double fallback) {
        JsonObject params = c.skill().params();
        return GsonHelper.getAsDouble(params, key, fallback);
    }

    static int i(CastContext c, String key, int fallback) {
        return GsonHelper.getAsInt(c.skill().params(), key, fallback);
    }

    static void sound(ServerLevel level, Vec3 at, SoundEvent s, float vol, float pitch) {
        level.playSound(null, at.x, at.y, at.z, s, SoundSource.PLAYERS, vol, pitch);
    }

    static void fx(ServerPlayer p, int kind, Vec3 a, Vec3 b, double width, int rgb, int ticks, int extra) {
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(kind, a.x, a.y, a.z, b.x, b.y, b.z, (float) width, rgb, ticks, extra));
    }

    /** A shock ring growing from {@code from} to {@code to} blocks. */
    static void ring(ServerPlayer p, Vec3 at, double from, double to, MagicElement el, int ticks) {
        fx(p, SpellFxPacket.KIND_RING, at, Vec3.ZERO, to, el.edge, ticks, (int) (from * 100));
    }

    /** The element's nested circle lying on the ground for {@code ticks}: a zone's border. */
    static void groundCircle(ServerPlayer p, Vec3 at, double r, MagicElement el, int ticks) {
        fx(p, SpellFxPacket.KIND_SIGIL, at.add(0, 0.05, 0), Vec3.ZERO, r, el.edge, ticks, 0);
    }

    static void beam(ServerPlayer p, Vec3 a, Vec3 b, double width, MagicElement el, int ticks) {
        fx(p, SpellFxPacket.KIND_BEAM, a, b, width, el.edge, ticks, 3);
    }

    static List<LivingEntity> foes(ServerPlayer p, Vec3 c, double r) {
        return p.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r),
                e -> e != p && MagicDamage.canHit(p, e) && e.distanceToSqr(c) <= r * r);
    }

    /** Hostile projectiles (not the caster's own) within {@code r}. */
    static List<Projectile> shots(ServerPlayer p, Vec3 c, double r) {
        return p.serverLevel().getEntitiesOfClass(Projectile.class, new AABB(c, c).inflate(r),
                e -> e.getOwner() != p && e.distanceToSqr(c) <= r * r);
    }

    /** The living thing under the crosshair within {@code range} (generous aim), or null. */
    static LivingEntity lookTarget(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition();
        Vec3 end = eye.add(p.getLookAngle().scale(range));
        var block = p.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 stop = block.getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(p.level(), p, eye, stop,
                new AABB(eye, stop).inflate(1.5), e -> e instanceof LivingEntity && e != p && MagicDamage.canHit(p, e), 1.0F);
        if (hit != null) return (LivingEntity) hit.getEntity();
        // Aim assist: the foe closest to the line, in a narrow cone.
        LivingEntity best = null;
        double bestDot = 0.985;
        for (LivingEntity e : foes(p, eye, range)) {
            Vec3 to = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(eye);
            double dot = to.normalize().dot(p.getLookAngle());
            if (dot > bestDot && p.hasLineOfSight(e)) {
                bestDot = dot;
                best = e;
            }
        }
        return best;
    }

    /** Ground under {@code at} (up to 12 blocks down), else {@code at}. */
    static Vec3 ground(ServerLevel level, Vec3 at) {
        BlockPos.MutableBlockPos m = BlockPos.containing(at).mutable();
        for (int k = 0; k < 12; k++) {
            if (!level.getBlockState(m.below()).getCollisionShape(level, m.below()).isEmpty()) {
                return new Vec3(at.x, m.getY(), at.z);
            }
            m.move(0, -1, 0);
        }
        return at;
    }

    /** The first open block at or above the ground under {@code pos} (searches 6 down, 6 up). */
    static BlockPos groundPos(ServerLevel level, BlockPos pos) {
        BlockPos.MutableBlockPos m = pos.mutable();
        for (int k = 0; k < 6 && level.getBlockState(m.below()).canBeReplaced(); k++) m.move(0, -1, 0);
        for (int k = 0; k < 6 && !level.getBlockState(m).canBeReplaced(); k++) m.move(0, 1, 0);
        return m.immutable();
    }

    /** A safe spot to stand at or near {@code at} (two air blocks over something solid), or null. */
    static Vec3 standable(ServerLevel level, Vec3 at) {
        for (int dy : new int[] {0, 1, -1, 2, -2, 3}) {
            BlockPos feet = BlockPos.containing(at).offset(0, dy, 0);
            if (level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                    && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()
                    && level.getBlockState(feet).getFluidState().isEmpty()) {
                return new Vec3(at.x, feet.getY(), at.z);
            }
        }
        return null;
    }

    static void teleport(Entity e, Vec3 to) {
        if (e instanceof ServerPlayer sp) {
            sp.teleportTo(sp.serverLevel(), to.x, to.y, to.z, sp.getYRot(), sp.getXRot());
        } else {
            e.teleportTo(to.x, to.y, to.z);
        }
        e.resetFallDistance();
    }

    static void push(Entity e, Vec3 v) {
        e.setDeltaMovement(e.getDeltaMovement().add(v));
        e.hurtMarked = true;
    }

    static void freeze(Mob m, boolean on) {
        m.setNoAi(on);
    }
}
