package com.projectzero.magic;

import com.projectzero.ProjectZero;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Click bolts conjured around the caster (owner, 2026-12-06): each left-click tap draws a small element
 * circle in the air beside or above the caster, the bolt forms in its core, then flies at whatever the
 * crosshair is on. The hold charge still comes from the catalyst. Positions cycle with the chain step
 * (right shoulder, left shoulder, three above for the split shot) with a little jitter.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ConjuredBolts {
    private ConjuredBolts() {}

    private record Pending(ServerPlayer caster, Vec3 origin, int fireAt, double speed, float size,
                           double damage, float poise, int life, MagicElement element, double crater) {}

    private static final List<Pending> PENDING = new ArrayList<>();

    /**
     * Conjures one circle per spot for this chain step and queues its bolt. {@code damage} is per bolt.
     */
    public static void conjure(CastContext c, double speed, float size, double damage, float poise, int life) {
        ServerPlayer p = c.player();
        MagicElement el = c.spec().element();
        List<Vec3> spots = spots(p, c.chainStep(), p.getRandom());
        float radius = (float) (MagicRules.CONJURE_CIRCLE_RADIUS * c.scale());
        Vec3 aim = aimPoint(p, speed * life);
        int now = p.getServer().getTickCount();
        for (int i = 0; i < spots.size(); i++) {
            Vec3 o = open(p, spots.get(i));
            int delay = MagicRules.CONJURE_DRAW_TICKS + i * MagicRules.CONJURE_STAGGER_TICKS;
            Vec3 dir = aim.subtract(o);
            dir = dir.lengthSqr() < 1.0E-4 ? p.getLookAngle() : dir.normalize();
            int extra = el.ordinal() | (delay << 4) | (p.getId() << 8);
            ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_CONJURE, o.x, o.y, o.z,
                    dir.x, dir.y, dir.z, radius, el.edge, delay + MagicRules.CONJURE_LINGER_TICKS, extra));
            // Every click bolt leaves a small crater of its element (radius 2-4 at the level cap on a staff).
            double crater = ElementBlast.radius(c, ElementBlast.Tier.BOLT) * (spots.size() > 1 ? 0.75 : 1.0);
            PENDING.add(new Pending(p, o, now + delay, speed, size, damage, poise, life, el, crater));
        }
    }

    /** Circle spots for a chain step, in the caster's horizontal frame, jittered a little. */
    static List<Vec3> spots(ServerPlayer p, int step, RandomSource r) {
        double yaw = Math.toRadians(p.getYRot());
        Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3 right = new Vec3(-fwd.z, 0, fwd.x);
        if (p.getMainArm() == HumanoidArm.LEFT) right = right.scale(-1);
        Vec3 eye = p.getEyePosition();
        double out = MagicRules.CONJURE_SIDE_DISTANCE;
        List<Vec3> list = new ArrayList<>();
        switch (step % MagicRules.BOLT_CHAIN_LENGTH) {
            case 0 -> list.add(at(eye, fwd, right, -0.25, out, 0.15));
            case 1 -> list.add(at(eye, fwd, right, -0.25, -out, 0.15));
            default -> {
                list.add(at(eye, fwd, right, -0.45, 0, 1.0));
                list.add(at(eye, fwd, right, -0.35, out * 0.75, 0.6));
                list.add(at(eye, fwd, right, -0.35, -out * 0.75, 0.6));
            }
        }
        double j = MagicRules.CONJURE_JITTER;
        list.replaceAll(v -> v.add((r.nextDouble() - 0.5) * 2 * j, (r.nextDouble() - 0.5) * 2 * j, (r.nextDouble() - 0.5) * 2 * j));
        return list;
    }

    private static Vec3 at(Vec3 eye, Vec3 fwd, Vec3 right, double f, double s, double up) {
        return eye.add(fwd.scale(f)).add(right.scale(s)).add(0, up, 0);
    }

    /** The spot, or the nearest open point between the eyes and it if a block is in the way. */
    static Vec3 open(ServerPlayer p, Vec3 spot) {
        Vec3 eye = p.getEyePosition();
        BlockHitResult hit = p.level().clip(new ClipContext(eye, spot, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (hit.getType() == HitResult.Type.MISS) return spot;
        Vec3 back = hit.getLocation().subtract(eye);
        double len = back.length();
        return len < 0.4 ? eye : eye.add(back.scale((len - 0.35) / len));
    }

    /** What the crosshair is on (soft aim assist included), up to {@code reach} blocks. */
    static Vec3 aimPoint(ServerPlayer p, double reach) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = MagicSpells.aimAssist(p, eye, p.getLookAngle());
        Vec3 end = eye.add(look.scale(reach));
        BlockHitResult block = p.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (block.getType() != HitResult.Type.MISS) end = block.getLocation();
        EntityHitResult ent = ProjectileUtil.getEntityHitResult(p, eye, end,
                p.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0),
                e -> e != p && e.isPickable() && e.isAlive(), eye.distanceToSqr(end));
        return ent != null ? ent.getEntity().getBoundingBox().getCenter() : end;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) return;
        int now = event.getServer().getTickCount();
        for (Iterator<Pending> it = PENDING.iterator(); it.hasNext(); ) {
            Pending b = it.next();
            if (b.caster.isRemoved() || !b.caster.isAlive()) {
                it.remove();
                continue;
            }
            if (now < b.fireAt) continue;
            it.remove();
            fire(b);
        }
    }

    /** Launches at the crosshair as it is now; with no line of sight from the circle, from the catalyst. */
    private static void fire(Pending b) {
        ServerPlayer p = b.caster;
        ServerLevel level = p.serverLevel();
        if (level != null && p.level() != level) return;
        Vec3 aim = aimPoint(p, b.speed * b.life);
        Vec3 origin = b.origin;
        if (origin.distanceToSqr(p.getEyePosition()) > MagicRules.CONJURE_MAX_DRIFT * MagicRules.CONJURE_MAX_DRIFT
                || !clear(p, origin, aim)) {
            origin = castOrigin(p);
        }
        Vec3 dir = aim.subtract(origin);
        dir = dir.lengthSqr() < 1.0 ? p.getLookAngle() : dir.normalize();
        MagicSpells.shoot(level, p, origin, dir, b.speed, b.size, b.damage, b.poise, b.life, b.element)
                .terrain("clickBolts", b.crater);
    }

    private static boolean clear(ServerPlayer p, Vec3 from, Vec3 to) {
        BlockHitResult hit = p.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceToSqr(to) < 0.6 * 0.6;
    }

    private static Vec3 castOrigin(ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() < 1.0E-4 ? Vec3.ZERO : right.normalize();
        double side = p.getMainArm() == HumanoidArm.RIGHT ? 0.32 : -0.32;
        return p.getEyePosition().add(look.scale(0.6)).add(right.scale(side)).add(0, -0.22, 0);
    }

    /** Drops queued bolts of a player who left. */
    public static void forget(ServerPlayer p) {
        PENDING.removeIf(b -> b.caster == p);
    }
}
