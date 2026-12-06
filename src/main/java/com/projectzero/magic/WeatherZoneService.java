package com.projectzero.magic;

import com.projectzero.ProjectZero;
import com.projectzero.affinity.AilmentService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.WeatherZonePacket;
import com.projectzero.skills.HitJuice;
import com.projectzero.skills.Skill;
import com.projectzero.skills.SkillBehaviors;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Weather-shaping (MAGIC-COMBAT-PLAN §7b, M12b). Specialists conjure local weather zones instead of
 * changing the dimension's weather, so other players elsewhere keep their own sky (multiplayer-safe).
 * The server keeps the zones (centre, radius, element, owner, owner level, end tick) and syncs them
 * to every player in the dimension; clients draw rain, snow, heat or spores only inside the zone.
 * Rules that ask "is it raining here?" ({@link MagicRules#environmentMult}, {@link MagicRules#isWet})
 * ask this service first. Where zones overlap, the higher-level caster's zone wins.
 */
public final class WeatherZoneService {
    private WeatherZoneService() {}

    public static final ResourceLocation CONJURE_TEMPEST = ProjectZero.id("conjure_tempest");
    public static final ResourceLocation WHITEOUT = ProjectZero.id("whiteout");
    public static final ResourceLocation HEATWAVE = ProjectZero.id("heatwave");
    public static final ResourceLocation MIASMA = ProjectZero.id("miasma");
    // TODO(M12b): Eclipse (Hex) and Spirit Tide (Soul) sky changes.

    public record Zone(UUID owner, ResourceKey<Level> dim, double x, double y, double z, double radius,
                       MagicElement element, int ownerLevel, long start, long end) {
        boolean covers(double px, double pz) {
            double dx = px - x, dz = pz - z;
            return dx * dx + dz * dz <= radius * radius;
        }
    }

    private static final Map<UUID, Zone> ZONES = new HashMap<>();
    private static final Map<UUID, Long> NEXT_STRIKE = new HashMap<>();

    static void registerAll() {
        reg(CONJURE_TEMPEST);
        reg(WHITEOUT);
        reg(HEATWAVE);
        reg(MIASMA);
    }

    private static void reg(ResourceLocation id) {
        MagicSpells.register(id, WeatherZoneService::conjure);
        SkillBehaviors.register(id, (player, skill, params) -> false);
    }

    public static boolean isWeatherRitual(ResourceLocation id) {
        return id.equals(CONJURE_TEMPEST) || id.equals(WHITEOUT) || id.equals(HEATWAVE) || id.equals(MIASMA);
    }

    // ---- queries ----

    /** The zone that rules this spot (highest caster level wins an overlap), or null. */
    public static @Nullable Zone zoneAt(Level level, double x, double z) {
        if (level.isClientSide() || ZONES.isEmpty()) return null;
        Zone best = null;
        for (Zone zone : ZONES.values()) {
            if (zone.dim != level.dimension() || !zone.covers(x, z)) continue;
            if (best == null || zone.ownerLevel > best.ownerLevel) best = zone;
        }
        return best;
    }

    public static @Nullable MagicElement weatherAt(Level level, BlockPos pos) {
        Zone z = zoneAt(level, pos.getX() + 0.5, pos.getZ() + 0.5);
        return z == null ? null : z.element;
    }

    /** Everything in a Tempest is Wet (§7b); a Heatwave dries it. */
    public static @Nullable Boolean wetOverride(Entity e) {
        Zone z = zoneAt(e.level(), e.getX(), e.getZ());
        if (z == null) return null;
        if (z.element == MagicElement.STORM && e.level().canSeeSky(e.blockPosition())) return Boolean.TRUE;
        if (z.element == MagicElement.SUN) return e.isInWaterOrBubble() ? Boolean.TRUE : Boolean.FALSE;
        return null;
    }

    // ---- casting ----

    /** Why this weather ritual cannot be cast now, or null (§7b: specialty, open sky). */
    static @Nullable String refusal(ServerPlayer p, Skill skill, boolean testWand) {
        if (!isWeatherRitual(skill.id())) return null;
        if (!p.serverLevel().canSeeSky(p.blockPosition().above())) return "Needs open sky.";
        MagicElement el = skill.spell().element();
        if (!testWand && MageProgress.specialty(p) != el) {
            return "Needs the " + el.id() + " specialty (/pz magic specialty).";
        }
        return null;
    }

    private static boolean conjure(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        MagicElement el = c.skill().spell().element();
        double r = MagicRules.weatherRadius(c.level());
        long now = level.getGameTime();
        Zone zone = new Zone(p.getUUID(), level.dimension(), p.getX(), p.getY(), p.getZ(), r, el, c.level(),
                now, now + MagicRules.weatherTicks(c.level()));
        Zone old = ZONES.put(p.getUUID(), zone); // a new zone replaces the caster's old one
        NEXT_STRIKE.put(p.getUUID(), now + 40);
        Ultimates.sky(p, new Vec3(zone.x, zone.y + 6, zone.z), Math.min(r, 40), el, 60);
        // TODO(sound): our own weather swell per element.
        level.playSound(null, p.getX(), p.getY(), p.getZ(), el == MagicElement.STORM ? SoundEvents.LIGHTNING_BOLT_THUNDER
                : SoundEvents.ELYTRA_FLYING, SoundSource.WEATHER, 1.2F, 0.7F);
        p.displayClientMessage(Component.translatable("magic.projectzero.weather.on", c.skill().displayName(), (int) r)
                .withStyle(ChatFormatting.AQUA), true);
        if (old != null && old.dim != zone.dim) syncLevel(p.server, old.dim);
        syncLevel(p.server, zone.dim);
        return true;
    }

    /** The caster died, logged out or left: their zone ends (§7b). */
    public static void endFor(ServerPlayer p) {
        Zone z = ZONES.remove(p.getUUID());
        NEXT_STRIKE.remove(p.getUUID());
        if (z != null) syncLevel(p.server, z.dim);
    }

    public static void clearAll() {
        ZONES.clear();
        NEXT_STRIKE.clear();
    }

    // ---- tick ----

    public static void tick(MinecraftServer server) {
        if (ZONES.isEmpty()) return;
        List<ResourceKey<Level>> changed = new ArrayList<>();
        for (var it = ZONES.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            Zone z = entry.getValue();
            ServerLevel level = server.getLevel(z.dim);
            ServerPlayer owner = server.getPlayerList().getPlayer(entry.getKey());
            if (level == null || owner == null || !owner.isAlive() || level.getGameTime() >= z.end) {
                it.remove();
                NEXT_STRIKE.remove(entry.getKey());
                if (!changed.contains(z.dim)) changed.add(z.dim);
                if (owner != null) owner.displayClientMessage(Component.translatable("magic.projectzero.weather.off")
                        .withStyle(ChatFormatting.GRAY), true);
                continue;
            }
            tickZone(level, owner, z);
        }
        for (ResourceKey<Level> dim : changed) syncLevel(server, dim);
    }

    private static void tickZone(ServerLevel level, ServerPlayer owner, Zone z) {
        long now = level.getGameTime();
        if (z.element == MagicElement.STORM) {
            long next = NEXT_STRIKE.getOrDefault(owner.getUUID(), now);
            if (now >= next) {
                strike(level, owner, z);
                RandomSource rnd = level.random;
                int lo = MagicRules.TEMPEST_STRIKE_MIN_TICKS, hi = MagicRules.tempestStrikeMaxTicks(z.ownerLevel);
                NEXT_STRIKE.put(owner.getUUID(), now + lo + (hi > lo ? rnd.nextInt(hi - lo + 1) : 0));
            }
        }
        if ((now - z.start) % MagicRules.WEATHER_PULSE_TICKS != 0) return;
        AABB box = new AABB(z.x, z.y, z.z, z.x, z.y, z.z).inflate(z.radius, 48, z.radius);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && z.covers(e.getX(), e.getZ()))) {
            // Only the zone that rules this spot acts on it.
            if (zoneAt(level, e.getX(), e.getZ()) != z) continue;
            boolean hostile = e instanceof Enemy && MagicDamage.canHit(owner, e);
            switch (z.element) {
                case STORM -> {
                    if (e.isOnFire() && level.canSeeSky(e.blockPosition())) e.clearFire(); // fires go out
                }
                case FROST -> {
                    if (hostile) AilmentService.applyElementalAilment(DamageTag.FROST, e, owner); // Chill builds slowly
                }
                case SUN -> {
                    if (e.getType().is(EntityTypeTags.UNDEAD) && level.canSeeSky(e.blockPosition()) && hostile) {
                        e.igniteForTicks(MagicRules.HEATWAVE_UNDEAD_FIRE_TICKS); // undead in the open start smoking
                    }
                }
                case BLIGHT -> {
                    if (hostile) AilmentService.applyElementalAilment(DamageTag.BLIGHT, e, owner); // Poison stacks
                }
                default -> {}
            }
        }
        // TODO(M12b): ground effects (freezing water at the edges, wilting) blocked in towns and claims; Heatwave
        // Burn +50% duration; Miasma enemy potion healing -25%.
    }

    /** Tempest lightning: aimed only at hostiles (never the party), visual-only bolt so it never lights fires. */
    private static void strike(ServerLevel level, ServerPlayer owner, Zone z) {
        AABB box = new AABB(z.x, z.y, z.z, z.x, z.y, z.z).inflate(z.radius, 32, z.radius);
        List<LivingEntity> foes = level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e instanceof Enemy && e.isAlive() && z.covers(e.getX(), e.getZ())
                        && MagicDamage.canHit(owner, e) && level.canSeeSky(e.blockPosition()));
        if (foes.isEmpty()) return;
        LivingEntity target = foes.get(level.random.nextInt(foes.size()));
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(target.getX(), target.getY(), target.getZ());
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
        double dmg = MagicRules.tempestStrikeDamage(z.ownerLevel);
        MagicDamage.hit(owner, target, dmg, 6.0, MagicElement.STORM, null, HitJuice.Weight.HEAVY);
    }

    // ---- sync ----

    public static void sync(ServerPlayer p) {
        ModNetwork.sendToPlayer(p, packet(p.serverLevel()));
    }

    private static void syncLevel(MinecraftServer server, ResourceKey<Level> dim) {
        ServerLevel level = server.getLevel(dim);
        if (level == null) return;
        WeatherZonePacket pkt = packet(level);
        for (ServerPlayer p : level.players()) ModNetwork.sendToPlayer(p, pkt);
    }

    private static WeatherZonePacket packet(ServerLevel level) {
        List<WeatherZonePacket.View> views = new ArrayList<>();
        long now = level.getGameTime();
        for (Zone z : ZONES.values()) {
            if (z.dim != level.dimension()) continue;
            views.add(new WeatherZonePacket.View(z.x, z.y, z.z, (float) z.radius, z.element.ordinal(), z.ownerLevel,
                    (int) Math.max(0, z.end - now)));
        }
        return new WeatherZonePacket(views);
    }
}
