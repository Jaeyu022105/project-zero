package com.projectzero.nature.cloud;

import com.projectzero.ProjectZero;
import com.projectzero.magic.MagicElement;
import com.projectzero.magic.SpellProjectileEntity;
import com.projectzero.mobs.flight.BreathStream;
import com.projectzero.mobs.wyvern.WyvernBoltEntity;
import com.projectzero.network.CloudStirPacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import com.projectzero.transport.SkyCraftEntity;
import com.projectzero.transport.TrainConsist;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Watches what passes through the height of the clouds and tells the clients (DESIGN §44): fire, blasts, breath, spells,
 * lightning and anything big or fast that flies. The server has no clouds, only the heights they can be at; each client
 * holds the same cloud field and works out what the passage does to it. Everyone within {@link #SEEN_FROM} is told, far
 * beyond the reach of entity tracking, because a flash inside a cloud is seen from the next valley.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CloudStir {
    private CloudStir() {}

    /** The lowest cloud sea and the highest storm tower, with room to spare. */
    private static final double LOWEST = 125, HIGHEST = 720;
    private static final double SEEN_FROM = 1800;
    /** A stretch is sent once it is this long, or when whatever drew it is gone. */
    private static final double STRETCH = 8;
    /** Farther than this in one stretch is a teleport. */
    private static final double JUMP = 64;
    private static final double WAKE_SPEED = 0.3;
    private static final float WAKE_WIDTH = 1.2F;
    private static final int MOST_PER_TICK = 48;
    private static final int BEAM_EVERY = 4, BREATH_EVERY = 5;

    private static final class Trail {
        Vec3 from, last;
        long since;
    }

    private static final Map<ResourceKey<Level>, Map<Entity, Trail>> WATCHED = new HashMap<>();
    private static long sentAt;
    private static int sent;

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !Continent.isContinent(level)) return;
        Entity e = event.getEntity();
        if (e instanceof LightningBolt) {
            // wherever it lands, it came out of the clouds above
            Vec3 at = e.position();
            send(level, new CloudStirPacket(CloudStirPacket.SPARK, -1, at, at, 0F, 1));
        } else if (e instanceof Projectile || e instanceof Player || e instanceof SkyCraftEntity || e instanceof BreathStream.Breather
                || e instanceof LivingEntity && e.getBbWidth() >= WAKE_WIDTH) {
            WATCHED.computeIfAbsent(level.dimension(), k -> new IdentityHashMap<>()).put(e, new Trail());
        }
    }

    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) WATCHED.remove(level.dimension());
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (event.getLevel() instanceof ServerLevel level) {
            blast(level, event.getExplosion().center(), Mth.clamp(event.getExplosion().radius() * 5F, 8F, 60F));
        }
    }

    /** A round hole with a shock ring, for blows no explosion stands for. */
    public static void blast(ServerLevel level, Vec3 at, float radius) {
        if (Continent.isContinent(level) && inReach(at.y - radius, at.y + radius)) {
            send(level, new CloudStirPacket(CloudStirPacket.BLAST, -1, at, at, radius, 1));
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level instanceof ServerLevel level)) return;
        Map<Entity, Trail> here = WATCHED.get(level.dimension());
        if (here == null || here.isEmpty()) return;
        long now = level.getGameTime();
        for (Iterator<Map.Entry<Entity, Trail>> it = here.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Entity, Trail> entry = it.next();
            Entity e = entry.getKey();
            Trail t = entry.getValue();
            boolean gone = e.isRemoved() || e.level() != level;
            if (gone) {
                it.remove();
                if (t.from == null) continue;
            }
            Vec3 at = gone ? t.last : middle(e);
            if (!gone && !inReach(at.y, at.y)) {
                t.from = null;
                continue;
            }
            if (!gone && now % BREATH_EVERY == 0 && e instanceof BreathStream.Breather b && b.isBreathing()) breathe(level, e, b);
            if (t.from == null || at.distanceToSqr(t.last) > JUMP * JUMP) {
                t.from = at;
                t.last = at;
                t.since = now;
                continue;
            }
            t.last = at;
            double far = at.distanceTo(t.from);
            if (far < (gone ? 1 : STRETCH)) {
                if (now - t.since > 40) {          // hovering: nothing to draw a trail with
                    t.from = at;
                    t.since = now;
                }
                continue;
            }
            int ticks = (int) Math.max(1, now - t.since);
            byte kind = kind(e);
            if (kind >= 0 && !(kind == CloudStirPacket.WAKE && (e.onGround() || e.isPassenger() || far / ticks < WAKE_SPEED))) {
                send(level, new CloudStirPacket(kind, e.getId(), t.from, at, radius(e, kind), ticks));
            }
            t.from = at;
            t.since = now;
        }
    }

    private static Vec3 middle(Entity e) {
        return e.position().add(0, e.getBbHeight() * 0.5, 0);
    }

    private static boolean inReach(double low, double high) {
        return high >= LOWEST && low <= HIGHEST;
    }

    /** What an entity does to the cloud it flies through, or -1 for nothing. */
    private static byte kind(Entity e) {
        if (e instanceof SpellProjectileEntity spell) return kind(spell.element());
        if (e instanceof WyvernBoltEntity || e instanceof AbstractHurtingProjectile || e instanceof FireworkRocketEntity) return CloudStirPacket.FIRE;
        if (e instanceof Projectile) return e.isOnFire() ? CloudStirPacket.FIRE : -1;
        if (e instanceof Player p && (p.isSpectator() || p.isInvisible())) return -1;
        return CloudStirPacket.WAKE;
    }

    private static byte kind(MagicElement element) {
        return switch (element) {
            case SUN -> CloudStirPacket.FIRE;
            case FROST -> CloudStirPacket.FROST;
            case STORM -> CloudStirPacket.SPARK;
            default -> CloudStirPacket.FORCE;
        };
    }

    private static float radius(Entity e, byte kind) {
        if (e instanceof SpellProjectileEntity spell) return Mth.clamp(5F + spell.size() * 6F, 5F, 28F);
        if (kind == CloudStirPacket.FIRE) return e.getBbWidth() < 0.4F ? 5F : 11F;
        if (e instanceof SkyCraftEntity craft) {
            TrainConsist c = craft.consist();
            return c == null ? 8F : Mth.clamp(c.width * 0.9F, 6F, 18F);
        }
        return Mth.clamp(3F + e.getBbWidth() * 2.2F, 4F, 20F);
    }

    private static void breathe(ServerLevel level, Entity e, BreathStream.Breather b) {
        byte kind = switch (b.breathElement()) {
            case FIRE -> CloudStirPacket.FIRE;
            case FROST -> CloudStirPacket.FROST;
            case VENOM, DUST, BRINE -> CloudStirPacket.FORCE;
        };
        Vec3 mouth = b.breathMouth();
        // the heat carries well past the flames
        Vec3 end = mouth.add(b.breathAim().normalize().scale(BreathStream.reach(BreathStream.strength(b.breathReserve())) * 2.2));
        send(level, new CloudStirPacket(kind, -1, mouth, end, 9F, BREATH_EVERY));
    }

    /** Beams and meteors are only pictures sent to the clients, so they are caught on their way out. */
    public static void onSpellFx(Entity source, SpellFxPacket fx) {
        boolean beam = fx.kind() == SpellFxPacket.KIND_BEAM;
        if (!beam && fx.kind() != SpellFxPacket.KIND_METEOR) return;
        if (!(source.level() instanceof ServerLevel level) || !Continent.isContinent(level)) return;
        if (!inReach(Math.min(fx.y0(), fx.y1()), Math.max(fx.y0(), fx.y1()))) return;
        if (beam && fx.ticks() <= BEAM_EVERY && level.getGameTime() % BEAM_EVERY != 0) return;      // a held beam comes every tick
        byte kind = beam ? kind(element(fx.rgb())) : CloudStirPacket.FIRE;
        send(level, new CloudStirPacket(kind, -1, new Vec3(fx.x0(), fx.y0(), fx.z0()), new Vec3(fx.x1(), fx.y1(), fx.z1()),
                Mth.clamp(6F + fx.width() * 1.6F, 6F, 60F), 1));
    }

    /** The element whose edge colour is nearest: a beam carries its colour, not its element. */
    private static MagicElement element(int rgb) {
        MagicElement best = MagicElement.ARCANE;
        int least = Integer.MAX_VALUE;
        for (MagicElement el : MagicElement.values()) {
            int r = (rgb >> 16 & 255) - (el.edge >> 16 & 255), g = (rgb >> 8 & 255) - (el.edge >> 8 & 255), b = (rgb & 255) - (el.edge & 255);
            int d = r * r + g * g + b * b;
            if (d < least) {
                least = d;
                best = el;
            }
        }
        return best;
    }

    static void send(ServerLevel level, CloudStirPacket packet) {
        if (level.getGameTime() != sentAt) {
            sentAt = level.getGameTime();
            sent = 0;
        }
        if (++sent > MOST_PER_TICK) return;
        for (ServerPlayer p : level.players()) {
            double dx = p.getX() - packet.a().x, dz = p.getZ() - packet.a().z;
            if (dx * dx + dz * dz < SEEN_FROM * SEEN_FROM) ModNetwork.sendToPlayer(p, packet);
        }
    }
}
