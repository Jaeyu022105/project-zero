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
    /** Hex and Soul don't shape weather; they change the sky (§7b). */
    public static final ResourceLocation ECLIPSE = ProjectZero.id("eclipse");
    public static final ResourceLocation SPIRIT_TIDE = ProjectZero.id("spirit_tide");

    public record Zone(UUID owner, ResourceKey<Level> dim, double x, double y, double z, double radius,
                       MagicElement element, int ownerLevel, long start, long end) {
        boolean covers(double px, double pz) {
            double dx = px - x, dz = pz - z;
            return dx * dx + dz * dz <= radius * radius;
        }
    }

    private static final Map<UUID, Zone> ZONES = new HashMap<>();
    private static final Map<UUID, Long> NEXT_STRIKE = new HashMap<>();
    /** Calamity strikes each zone has made (world-scale pass, owner 2026-12-07). */
    private static final Map<UUID, Integer> CALAMITIES = new HashMap<>();
    /** Ground each zone has changed (frozen water, wilted or dried grass), healed when the zone ends. */
    private static final Map<UUID, List<BlockPos>> GROUND = new HashMap<>();

    static void registerAll() {
        reg(CONJURE_TEMPEST);
        reg(WHITEOUT);
        reg(HEATWAVE);
        reg(MIASMA);
        reg(ECLIPSE);
        reg(SPIRIT_TIDE);
    }

    private static void reg(ResourceLocation id) {
        MagicSpells.register(id, WeatherZoneService::conjure);
        SkillBehaviors.register(id, (player, skill, params) -> false);
    }

    public static boolean isWeatherRitual(ResourceLocation id) {
        return id.equals(CONJURE_TEMPEST) || id.equals(WHITEOUT) || id.equals(HEATWAVE) || id.equals(MIASMA)
                || id.equals(ECLIPSE) || id.equals(SPIRIT_TIDE);
    }

    /** The zone's caster, if they are online and could hurt {@code e} (so allies and pets are never touched). */
    private static @Nullable ServerPlayer hostileOwner(Zone z, LivingEntity e) {
        if (!(e instanceof Enemy) || e.level().getServer() == null) return null;
        ServerPlayer owner = e.level().getServer().getPlayerList().getPlayer(z.owner);
        return owner != null && MagicDamage.canHit(owner, e) ? owner : null;
    }

    /** Eclipse: enemies under the dimmed sky neither heal nor recover poise (§7b). */
    public static boolean stopsRecovery(LivingEntity e) {
        if (ZONES.isEmpty() || e.level().isClientSide()) return false;
        Zone z = zoneAt(e.level(), e.getX(), e.getZ());
        return z != null && z.element == MagicElement.HEX && hostileOwner(z, e) != null;
    }

    /** Miasma: hostiles in the fog heal this much less (§7b: potion healing -25%; all healing here). */
    public static double healMult(LivingEntity e) {
        if (ZONES.isEmpty() || e.level().isClientSide()) return 1.0;
        Zone z = zoneAt(e.level(), e.getX(), e.getZ());
        return z != null && z.element == MagicElement.BLIGHT && hostileOwner(z, e) != null ? MagicRules.MIASMA_HEAL_MULT : 1.0;
    }

    /** Spirit Tide: wisps rise from an enemy defeated in the zone and fly at the nearest foes for a while (§7b). */
    public static void onDeath(LivingEntity dead) {
        if (ZONES.isEmpty() || !(dead.level() instanceof ServerLevel level)) return;
        Zone z = zoneAt(level, dead.getX(), dead.getZ());
        if (z == null || z.element != MagicElement.SOUL) return;
        ServerPlayer owner = hostileOwner(z, dead);
        if (owner == null) return;
        List<LivingEntity> foes = level.getEntitiesOfClass(LivingEntity.class, dead.getBoundingBox().inflate(16),
                e -> e != dead && e.isAlive() && e instanceof Enemy && MagicDamage.canHit(owner, e));
        foes.sort((a, b) -> Double.compare(a.distanceToSqr(dead), b.distanceToSqr(dead)));
        double dmg = MagicRules.spiritWispDamage(z.ownerLevel) * MagicRules.zoneSpellMult(owner);
        for (int k = 0; k < MagicRules.SPIRIT_TIDE_WISPS; k++) {
            SpellProjectileEntity w = SpellProjectileEntity.create(level, owner, MagicElement.SOUL, 0.2F, (float) dmg, 2.0F, 0,
                    MagicRules.SPIRIT_TIDE_WISP_LIFE).kind(SpellProjectileEntity.KIND_MOTE).burst(1.2F);
            if (!foes.isEmpty()) w.homing(foes.get(k % foes.size()));
            w.setPos(dead.getX(), dead.getY(0.8), dead.getZ());
            double a = level.random.nextDouble() * Math.PI * 2;
            w.setDeltaMovement(Math.cos(a) * 0.15, 0.35, Math.sin(a) * 0.15);
            level.addFreshEntity(w);
        }
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.SOUL, dead.getX(), dead.getY(0.6), dead.getZ(), 8, 0.3, 0.4, 0.3, 0.04);
        // TODO(sound): our own wisp rise.
        level.playSound(null, dead.getX(), dead.getY(), dead.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0F, 1.3F);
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
        if (old != null) releaseGround(p.server.getLevel(old.dim), p.getUUID());
        NEXT_STRIKE.put(p.getUUID(), now + 40);
        CALAMITIES.remove(p.getUUID());
        Ultimates.sky(p, new Vec3(zone.x, zone.y + 6, zone.z), Math.min(r, 40), el, 60, false);
        // TODO(sound): our own weather swell per element.
        level.playSound(null, p.getX(), p.getY(), p.getZ(), el == MagicElement.STORM ? SoundEvents.LIGHTNING_BOLT_THUNDER
                : el == MagicElement.HEX ? SoundEvents.WITHER_AMBIENT : el == MagicElement.SOUL ? SoundEvents.SOUL_ESCAPE.value()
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
        if (z != null) {
            releaseGround(p.server.getLevel(z.dim), p.getUUID());
            syncLevel(p.server, z.dim);
        }
    }

    public static void clearAll() {
        ZONES.clear();
        NEXT_STRIKE.clear();
        CALAMITIES.clear();
        GROUND.clear(); // the server is stopping: TerrainScars puts every block back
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
                releaseGround(level, entry.getKey());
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
        if (now > z.start && (now - z.start) % MagicRules.WEATHER_STRIKE_TICKS == 0) calamity(level, owner, z);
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
        groundEffects(level, owner, z);
        // TODO(M12b): Heatwave Burn +50% duration.
    }

    /**
     * Ground effects (§7b): Whiteout freezes still water round its edge, Miasma wilts grass to mycelium and
     * podzol and kills small plants, Heatwave dries grass to coarse dirt. A handful of columns per pulse, up
     * to {@link MagicRules#WEATHER_GROUND_CAP}; every block goes back when the zone ends (TerrainScars).
     * Never in villages (towns), claimed land or spawn protection; Tempest and the sky rituals leave the
     * ground alone.
     */
    private static void groundEffects(ServerLevel level, ServerPlayer owner, Zone z) {
        if (z.element != MagicElement.FROST && z.element != MagicElement.BLIGHT && z.element != MagicElement.SUN) return;
        List<BlockPos> done = GROUND.computeIfAbsent(owner.getUUID(), k -> new ArrayList<>());
        if (done.size() >= MagicRules.WEATHER_GROUND_CAP) return;
        RandomSource rnd = level.random;
        List<BlockPos> picks = new ArrayList<>();
        for (int i = 0; i < MagicRules.WEATHER_GROUND_COLUMNS; i++) {
            double a = rnd.nextDouble() * Math.PI * 2;
            // Whiteout works inward from its edge; the others anywhere in the zone.
            double d = z.element == MagicElement.FROST
                    ? z.radius * (1.0 - rnd.nextDouble() * MagicRules.WHITEOUT_FREEZE_BAND)
                    : Math.sqrt(rnd.nextDouble()) * z.radius;
            int x = (int) Math.floor(z.x + Math.cos(a) * d), zz = (int) Math.floor(z.z + Math.sin(a) * d);
            BlockPos column = new BlockPos(x, (int) z.y, zz);
            if (!level.isLoaded(column)) continue;
            int groundY = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, zz) - 1;
            int surfaceY = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, zz) - 1;
            BlockPos ground = new BlockPos(x, groundY, zz);
            if (level.isVillage(ground)) continue; // towns keep their fields and wells
            if (surfaceY > groundY) picks.add(ground.above());
            picks.add(ground);
        }
        long restoreAt = z.end + 20 + rnd.nextInt(MagicRules.WEATHER_GROUND_HEAL_SPREAD);
        TerrainScars.scar(level, owner, picks, st -> groundChange(z.element, st, rnd),
                MagicRules.WEATHER_GROUND_CAP - done.size(), restoreAt, done);
    }

    private static @Nullable net.minecraft.world.level.block.state.BlockState groundChange(
            MagicElement el, net.minecraft.world.level.block.state.BlockState st, RandomSource rnd) {
        boolean plant = st.is(net.minecraft.world.level.block.Blocks.SHORT_GRASS) || st.is(net.minecraft.world.level.block.Blocks.FERN)
                || st.is(net.minecraft.tags.BlockTags.SMALL_FLOWERS);
        return switch (el) {
            case FROST -> st.is(net.minecraft.world.level.block.Blocks.WATER) && st.getFluidState().isSource()
                    ? net.minecraft.world.level.block.Blocks.ICE.defaultBlockState() : null;
            case BLIGHT -> plant ? net.minecraft.world.level.block.Blocks.DEAD_BUSH.defaultBlockState()
                    : st.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK)
                    ? (rnd.nextInt(3) == 0 ? net.minecraft.world.level.block.Blocks.MYCELIUM : net.minecraft.world.level.block.Blocks.PODZOL).defaultBlockState()
                    : null;
            case SUN -> plant ? net.minecraft.world.level.block.Blocks.DEAD_BUSH.defaultBlockState()
                    : st.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK) ? net.minecraft.world.level.block.Blocks.COARSE_DIRT.defaultBlockState()
                    : null;
            default -> null;
        };
    }

    /** The zone is over: its changed ground recedes over the next few seconds. */
    private static void releaseGround(@Nullable ServerLevel level, UUID owner) {
        List<BlockPos> done = GROUND.remove(owner);
        if (level == null || done == null || done.isEmpty()) return;
        TerrainScars.healSoon(level, done, MagicRules.WEATHER_GROUND_HEAL_SPREAD);
    }

    /** The gamerule name of each weather ritual's terrain. */
    private static String terrainRule(MagicElement el) {
        return switch (el) {
            case STORM -> "conjureTempest";
            case FROST -> "whiteout";
            case SUN -> "heatwave";
            case BLIGHT -> "miasma";
            case HEX -> "eclipse";
            default -> "spiritTide";
        };
    }

    /**
     * Calamity strike: every few seconds the weather itself hits the ground, at a foe in the zone or, with
     * none, a random spot well away from the caster. Each leaves a crater of the element (scorched glass,
     * ice, fulgurite, rot, dark erasure), up to a cap per zone.
     */
    private static void calamity(ServerLevel level, ServerPlayer owner, Zone z) {
        int done = CALAMITIES.getOrDefault(owner.getUUID(), 0);
        String rule = terrainRule(z.element);
        if (done >= MagicRules.WEATHER_STRIKE_CAP || !BlockBlast.enabled(level, rule)) return;
        RandomSource rnd = level.random;
        AABB box = new AABB(z.x, z.y, z.z, z.x, z.y, z.z).inflate(z.radius, 32, z.radius);
        List<LivingEntity> foes = level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e instanceof Enemy && e.isAlive() && z.covers(e.getX(), e.getZ()) && MagicDamage.canHit(owner, e));
        Vec3 at = null;
        if (!foes.isEmpty()) {
            at = foes.get(rnd.nextInt(foes.size())).position();
        } else {
            for (int tries = 0; tries < 6 && at == null; tries++) {
                Vec3 spot = Ultimates.inDisc(rnd, new Vec3(z.x, z.y, z.z), z.radius);
                if (spot.distanceToSqr(owner.getX(), spot.y, owner.getZ()) < MagicRules.WEATHER_STRIKE_CLEAR * MagicRules.WEATHER_STRIKE_CLEAR) continue;
                if (!level.hasChunkAt(BlockPos.containing(spot))) continue;
                at = Ultimates.surface(level, spot.x, spot.z, z.y);
            }
        }
        if (at == null || at.distanceToSqr(owner.position()) < 36) return;
        CALAMITIES.put(owner.getUUID(), done + 1);
        double r = ElementBlast.radius(z.ownerLevel, false, ElementBlast.Tier.MID) * 0.6;
        ModNetwork.sendToTrackingAndSelf(owner, new com.projectzero.network.SpellFxPacket(com.projectzero.network.SpellFxPacket.KIND_BEAM,
                at.x, at.y + 60, at.z, at.x, at.y, at.z, 1.2F, z.element.edge, 10, 3));
        level.playSound(null, at.x, at.y, at.z, net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE.value(), SoundSource.WEATHER, 4.0F, 0.5F);
        ElementBlast.crater(owner, rule, at, r, z.element);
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
        double dmg = MagicRules.tempestStrikeDamage(z.ownerLevel) * MagicRules.zoneSpellMult(owner);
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
