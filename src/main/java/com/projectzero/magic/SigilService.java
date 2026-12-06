package com.projectzero.magic;

import com.projectzero.fx.Fx;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Sigils (MAGIC-COMBAT-PLAN §3c): runes placed on a surface that arm after a short delay, then
 * trigger on the first hostile that steps on them. Only the caster sees their own rune (so it is
 * never a warning marker for anyone else). Arcane Detonation sets them all off at once.
 */
public final class SigilService {
    private SigilService() {}

    public static final class Sigil {
        final UUID owner;
        final ServerLevel level;
        final Vec3 pos;
        final MagicElement element;
        final double radius;
        final long armAt, until;
        final BiConsumer<ServerPlayer, Sigil> trigger;
        final CastContext ctx;

        Sigil(UUID owner, ServerLevel level, Vec3 pos, MagicElement element, double radius, long armAt, long until,
              CastContext ctx, BiConsumer<ServerPlayer, Sigil> trigger) {
            this.owner = owner;
            this.level = level;
            this.pos = pos;
            this.element = element;
            this.radius = radius;
            this.armAt = armAt;
            this.until = until;
            this.ctx = ctx;
            this.trigger = trigger;
        }

        public Vec3 pos() { return pos; }
        public double radius() { return radius; }
        public CastContext ctx() { return ctx; }
    }

    private static final List<Sigil> SIGILS = new ArrayList<>();

    /** Places a sigil for the caster (the oldest goes when over the cap) and shows it to the caster only. */
    public static void place(CastContext c, Vec3 pos, double radius, int armTicks, int lifeTicks,
                             BiConsumer<ServerPlayer, Sigil> trigger) {
        ServerPlayer p = c.player();
        long now = p.serverLevel().getGameTime();
        List<Sigil> mine = new ArrayList<>();
        for (Sigil s : SIGILS) if (s.owner.equals(p.getUUID())) mine.add(s);
        while (mine.size() >= MagicRules.SIGIL_MAX_PER_CASTER) {
            Sigil old = mine.remove(0);
            SIGILS.remove(old);
            hide(p, old);
        }
        Sigil s = new Sigil(p.getUUID(), p.serverLevel(), pos, c.spec().element(), radius, now + armTicks, now + lifeTicks, c, trigger);
        SIGILS.add(s);
        ModNetwork.sendToPlayer(p, new SpellFxPacket(SpellFxPacket.KIND_SIGIL, pos.x, pos.y, pos.z, 0, 0, 0,
                (float) radius, c.spec().element().edge, lifeTicks, armTicks));
    }

    private static void hide(ServerPlayer p, Sigil s) {
        ModNetwork.sendToPlayer(p, new SpellFxPacket(SpellFxPacket.KIND_SIGIL, s.pos.x, s.pos.y, s.pos.z, 0, 0, 0,
                (float) s.radius, s.element.edge, 0, 0));
    }

    public static void tick(MinecraftServer server) {
        if (SIGILS.isEmpty()) return;
        List<Sigil> fire = new ArrayList<>();
        for (Iterator<Sigil> it = SIGILS.iterator(); it.hasNext(); ) {
            Sigil s = it.next();
            long now = s.level.getGameTime();
            ServerPlayer owner = server.getPlayerList().getPlayer(s.owner);
            if (owner == null || owner.serverLevel() != s.level || now >= s.until) {
                it.remove();
                continue;
            }
            if (now < s.armAt || now % 2 != 0) continue;
            AABB box = new AABB(s.pos, s.pos).inflate(s.radius, 1.0, s.radius);
            List<LivingEntity> on = s.level.getEntitiesOfClass(LivingEntity.class, box, e -> MagicDamage.canHit(owner, e));
            if (!on.isEmpty()) {
                it.remove();
                fire.add(s);
            }
        }
        for (Sigil s : fire) trigger(server, s);
    }

    private static void trigger(MinecraftServer server, Sigil s) {
        ServerPlayer owner = server.getPlayerList().getPlayer(s.owner);
        if (owner == null) return;
        hide(owner, s);
        s.level.sendParticles(Fx.rune(s.element.edge, 1.2F), s.pos.x, s.pos.y + 0.1, s.pos.z, 10, s.radius * 0.4, 0.05, s.radius * 0.4, 0.05);
        s.trigger.accept(owner, s);
    }

    /** Arcane Detonation: every sigil of this caster goes off now, armed or not. Returns how many. */
    public static int detonateAll(ServerPlayer p) {
        List<Sigil> mine = new ArrayList<>();
        for (Iterator<Sigil> it = SIGILS.iterator(); it.hasNext(); ) {
            Sigil s = it.next();
            if (s.owner.equals(p.getUUID())) {
                it.remove();
                mine.add(s);
            }
        }
        for (Sigil s : mine) trigger(p.server, s);
        return mine.size();
    }

    public static void clearAll() {
        SIGILS.clear();
    }
}
