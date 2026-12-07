package com.projectzero.magic;

import com.google.gson.JsonObject;
import com.projectzero.ProjectZero;
import com.projectzero.fx.Fx;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import com.projectzero.skills.HitJuice;
import com.projectzero.skills.SkillBehaviors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Grand spells (owner, 2026-12-06): big, destructive magic at the scale and feel of the owner's two
 * reference mods, with our own mechanics, names and art. All break blocks through {@link BlockBlast}
 * (gamerule {@code projectzero:magicTerrain.<spell>}).
 * <ul>
 *   <li>Condensed Mana (Arcane): a charged beam that pops small blasts along its length and blows a
 *       big crater at the end on a full charge.</li>
 *   <li>Spiral Drill (Geomancy): the ground rises into a spinning boulder drill; it bores on through
 *       the ground and slams a crater.</li>
 *   <li>Collapse Star (Spatial): a 7 s charge marks a spot up to 180 blocks off with a light column; a
 *       black hole forms there, sucks the ground in, then detonates.</li>
 *   <li>Terrakinesis (Geomancy): rips blocks out of the ground around you, orbits them, then hurls them
 *       at the crosshair.</li>
 *   <li>Pull and Push (Spatial): Pull throws a slow dark orb that becomes a vortex; Push is a blast shot.
 *       Push while your vortex is up fires Erasure: a beam from the vortex that deletes a line of
 *       terrain.</li>
 *   <li>Blade Rain, Thousand-Blade Gate (Conjuration): conjured weapons rain over an area, or fire from
 *       ripples behind you (more the longer you hold).</li>
 *   <li>Pyre Arrow (Sun): a flaming arrow that erupts into a dome of fire.</li>
 *   <li>Zero Point (Arcane ultimate): a cinematic detonation that leaves the biggest crater.</li>
 *   <li>Great Lattice (Warding): a huge flat ward wall (or floor, aimed down) that bounces mobs and
 *       you, and deletes hostile projectiles.</li>
 * </ul>
 */
public final class GrandSpells {
    private GrandSpells() {}

    public static final ResourceLocation CONDENSED_MANA = ProjectZero.id("condensed_mana");
    public static final ResourceLocation SPIRAL_DRILL = ProjectZero.id("spiral_drill");
    public static final ResourceLocation COLLAPSE_STAR = ProjectZero.id("collapse_star");
    public static final ResourceLocation TERRAKINESIS = ProjectZero.id("terrakinesis");
    public static final ResourceLocation PULL = ProjectZero.id("pull");
    public static final ResourceLocation PUSH = ProjectZero.id("push");
    public static final ResourceLocation BLADE_RAIN = ProjectZero.id("blade_rain");
    public static final ResourceLocation THOUSAND_BLADES = ProjectZero.id("thousand_blade_gate");
    public static final ResourceLocation PYRE_ARROW = ProjectZero.id("pyre_arrow");
    public static final ResourceLocation ZERO_POINT = ProjectZero.id("zero_point");
    public static final ResourceLocation GREAT_LATTICE = ProjectZero.id("great_lattice");

    static void registerAll() {
        reg(CONDENSED_MANA, GrandSpells::condensedMana);
        reg(SPIRAL_DRILL, GrandSpells::spiralDrill);
        reg(COLLAPSE_STAR, GrandSpells::collapseStar);
        reg(TERRAKINESIS, GrandSpells::terrakinesis);
        reg(PULL, GrandSpells::pull);
        reg(PUSH, GrandSpells::push);
        reg(BLADE_RAIN, GrandSpells::bladeRain);
        reg(THOUSAND_BLADES, GrandSpells::thousandBlades);
        reg(PYRE_ARROW, GrandSpells::pyreArrow);
        reg(ZERO_POINT, GrandSpells::zeroPoint);
        reg(GREAT_LATTICE, GrandSpells::greatLattice);
    }

    private static void reg(ResourceLocation id, MagicSpells.SpellBehavior b) {
        MagicSpells.register(id, b);
        SkillBehaviors.register(id, (player, skill, params) -> false);
    }

    private static double d(JsonObject params, String key, double fallback) {
        return GsonHelper.getAsDouble(params, key, fallback);
    }

    private static int i(JsonObject params, String key, int fallback) {
        return GsonHelper.getAsInt(params, key, fallback);
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent s, float vol, float pitch) {
        level.playSound(null, at.x, at.y, at.z, s, SoundSource.PLAYERS, vol, pitch);
    }

    /** What the crosshair is on, up to {@code range} blocks (blocks only). */
    /** Where the crosshair lands: virtually unlimited range (owner 2026-12-07), at least {@code range}. */
    static Vec3 aim(ServerPlayer p, double range) {
        return ElementBlast.farAim(p, Math.max(range, MagicRules.aimRange()));
    }

    private static List<LivingEntity> around(ServerPlayer p, Vec3 c, double r) {
        return p.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r),
                e -> MagicDamage.canHit(p, e) && e.distanceToSqr(c) <= r * r);
    }

    private static void blastHits(ServerPlayer p, Vec3 c, double r, double dmg, double poise, MagicElement el,
                                  HitJuice.Weight w, boolean frames) {
        for (LivingEntity e : around(p, c, r)) {
            double near = 1.0 - 0.5 * Math.min(1.0, e.distanceTo(p) > 0 ? e.position().distanceTo(c) / r : 0);
            boolean landed = MagicDamage.hit(p, e, dmg * near, poise, el, null, w);
            if (frames) ImpactFrames.onHit(p, e, landed);
            Vec3 push = e.position().subtract(c);
            push = push.lengthSqr() < 1.0E-3 ? new Vec3(0, 1, 0) : push.normalize();
            e.push(push.x * 0.8, 0.35, push.z * 0.8);
            e.hurtMarked = true;
        }
    }

    /** The visual and audio of a big blast at {@code c} (ring, flash, smoke, boom). */
    private static void boom(ServerPlayer p, Vec3 c, double r, MagicElement el, boolean huge) {
        ServerLevel level = p.serverLevel();
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_RING, c.x, c.y + 0.2, c.z, 0, 0, 0,
                (float) (r * 1.4), el.edge, huge ? 22 : 14, 30));
        level.sendParticles(huge ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.EXPLOSION, c.x, c.y + 0.5, c.z,
                huge ? 3 : 2, r * 0.25, 0.3, r * 0.25, 0);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y + 0.5, c.z, (int) Math.min(80, 12 + r * 6), r * 0.4, 0.6, r * 0.4, 0.05);
        level.sendParticles(Fx.glow(el.core, (float) (2.0 + r * 0.6)), c.x, c.y + 0.8, c.z, 2, 0.2, 0.2, 0.2, 0);
        level.sendParticles(Fx.spark(el.edge, 1.2F), c.x, c.y + 0.5, c.z, (int) Math.min(120, 20 + r * 8), r * 0.4, r * 0.3, r * 0.4, 0.35);
        sound(level, c, SoundEvents.GENERIC_EXPLODE.value(), huge ? 6.0F : 2.5F, huge ? 0.5F : 0.75F);
    }

    // ================= Condensed Mana =================

    private static boolean condensedMana(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        int idx = Math.max(0, c.tier() - 1);
        double range = d(params, "range", 64.0);
        double dmg = c.damage(MagicSpells.pick(params, "damage", idx, new double[]{8, 14, 24}));
        double width = (0.35 + 0.18 * c.tier()) * c.scale();
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        Vec3 end = aim(p, range);
        MagicElement el = c.spec().element();
        HitJuice.Weight w = c.fullCast() ? HitJuice.Weight.FINISHER : HitJuice.Weight.HEAVY;
        for (LivingEntity e : MagicSpells.beamTargets(p, eye, end, width * 1.5, 12)) {
            boolean landed = MagicDamage.hit(p, e, dmg, 10.0 * c.chargeMult(), el, null, w);
            if (c.fullCast()) ImpactFrames.onHit(p, e, landed);
        }
        Vec3 from = c.castOrigin();
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_BEAM, from.x, from.y, from.z, end.x, end.y, end.z,
                (float) (width * 2.2), el.edge, 14 + 4 * c.tier(), Math.max(3, c.tier() + 1)));
        // Small blasts pop along the beam, one every few blocks, then the big one at the end.
        double len = end.distanceTo(eye);
        double step = d(params, "pop_every", 5.0);
        int pops = 0;
        for (double s = step; s < len - 1 && pops < 12; s += step, pops++) {
            Vec3 at = eye.add(look.scale(s));
            int delay = 1 + (int) (s / 8);
            double pr = c.area(0.9 + 0.3 * c.tier());
            MagicScheduler.later(delay, () -> {
                if (p.serverLevel() != level) return;
                level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0, 0, 0, 0);
                blastHits(p, at, pr, dmg * 0.3, 3, el, HitJuice.Weight.LIGHT, false);
                if (!level.getBlockState(BlockPos.containing(at)).isAir() || !level.getBlockState(BlockPos.containing(at).below()).isAir()) {
                    ElementBlast.crater(p, "condensedStaff", at, ElementBlast.radius(c, ElementBlast.Tier.BOLT), el);
                }
            });
        }
        int endDelay = 2 + (int) (len / 8);
        double bigR = c.fullCast() ? c.area(d(params, "blast_radius", 4.5)) : c.area(1.6 + 0.6 * c.tier());
        MagicScheduler.later(endDelay, () -> {
            if (p.serverLevel() != level) return;
            boom(p, end, bigR, el, c.fullCast());
            blastHits(p, end, bigR + 1, dmg * 0.8, 12, el, HitJuice.Weight.HEAVY, c.fullCast());
            ElementBlast.crater(p, "condensedStaff", end, ElementBlast.charged(c), el);
            if (c.fullCast()) ImpactFrames.trigger(p, end);
        });
        if (!c.wand()) {
            p.push(-look.x * 0.4, 0.05, -look.z * 0.4);
            p.hurtMarked = true;
        }
        sound(level, eye, SoundEvents.BEACON_DEACTIVATE, 1.2F, 0.6F + 0.15F * c.tier());
        sound(level, eye, SoundEvents.WARDEN_SONIC_BOOM, c.fullCast() ? 1.0F : 0.4F, 1.4F);
        return true;
    }

    // ================= Spiral Drill =================

    private static boolean spiralDrill(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        BlockState ground = null;
        for (int dy = 1; dy <= 4 && ground == null; dy++) {
            BlockState st = level.getBlockState(p.blockPosition().below(dy));
            if (!st.isAir() && st.getFluidState().isEmpty()) ground = st;
        }
        if (ground == null) ground = net.minecraft.world.level.block.Blocks.STONE.defaultBlockState();
        int t = Math.max(1, c.tier());
        int idx = t - 1;
        double dmg = c.damage(MagicSpells.pick(params, "damage", idx, new double[]{10, 16, 24, 36}));
        float size = (float) ((1.3 + 0.35 * t) * c.scale());
        Vec3 origin = p.getEyePosition().add(0, 0.6 + size * 0.5, 0).add(p.getLookAngle().scale(1.2));
        Vec3 aimAt = aim(p, 96);
        Vec3 dir = aimAt.subtract(origin).normalize();
        MagicElement el = c.spec().element();
        double tunnel = ElementBlast.trenchLength(c, ElementBlast.charge(c));
        double tunnelR = ElementBlast.trenchRadius(c) * (0.6 + 0.1 * t);
        double crater = ElementBlast.charged(c);
        boolean full = c.fullCast();
        SpellProjectileEntity drill = SpellProjectileEntity.create(level, p, el, size, (float) dmg, (float) (10 + 5 * t), 6, 70)
                .kind(SpellProjectileEntity.KIND_ROCK).model(Block.getId(ground))
                .onImpact(e -> {
                    Vec3 at = e.position();
                    ElementBlast.trench(p, "spiralDrill", at.subtract(dir.scale(0.5)), dir, tunnel, tunnelR, el);
                    if (full) SwellBeam.linger(c, "spiralDrill", dmg * 0.15, MagicRules.SWELL_GROW_AFTER - 5);
                    Vec3 deep = at.add(dir.scale(tunnel * 0.9));
                    MagicScheduler.later(Math.max(4, (int) (tunnel * 1.5)), () -> {
                        if (p.serverLevel() != level) return;
                        boom(p, deep, crater, el, full);
                        blastHits(p, deep, crater + 1.5, dmg * 0.7, 14, el, HitJuice.Weight.HEAVY, full);
                        ElementBlast.crater(p, "spiralDrill", deep, crater, el);
                        if (full) ImpactFrames.trigger(p, deep);
                    });
                });
        drill.setPos(origin);
        drill.setDeltaMovement(dir.scale(0.9 + 0.2 * t));
        level.addFreshEntity(drill);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), p.getX(), p.getY() + 0.2, p.getZ(),
                30 + 10 * t, 1.2, 0.3, 1.2, 0.2);
        sound(level, p.position(), SoundEvents.GRINDSTONE_USE, 1.4F, 0.5F);
        sound(level, p.position(), SoundEvents.DRIPSTONE_BLOCK_BREAK, 1.4F, 0.5F);
        return true;
    }

    // ================= Collapse Star =================

    private static boolean collapseStar(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        double range = d(params, "range", 180.0);
        Vec3 hit = aim(p, range);
        Vec3 center = hit.add(0, 2.5, 0);
        MagicElement el = c.spec().element();
        int column = i(params, "column_ticks", 24);
        int pullTicks = i(params, "pull_ticks", 50);
        double r = c.area(d(params, "radius", 7.0));
        double dmg = c.damage(d(params, "damage", 34.0));
        // A light column marks the spot from far away.
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_BEAM, hit.x, hit.y + 90, hit.z, hit.x, hit.y, hit.z,
                2.4F, el.edge, column + pullTicks, 3));
        sound(level, hit, SoundEvents.BEACON_ACTIVATE, 6.0F, 0.5F);
        MagicScheduler.later(column, () -> {
            if (p.serverLevel() != level) return;
            SpellProjectileEntity star = SpellProjectileEntity.create(level, p, el, 1.2F, 0F, 0F, 0, pullTicks + 40)
                    .kind(SpellProjectileEntity.KIND_ORB).hold(true);
            star.setPos(center);
            level.addFreshEntity(star);
            // The ground is torn up and sucked in.
            BlockBlast.crater(p, "collapseStar", center.add(0, -2, 0), ElementBlast.radius(c, ElementBlast.Tier.FULL) * 0.6, el,
                    MagicRules.BLAST_HARDNESS, MagicRules.BLAST_MAX_RADIUS, MagicRules.BLAST_MAX_BLOCKS, true);
            VORTICES.add(new Vortex(p, star, center, r * 2.2, dmg * 0.04, level.getGameTime() + pullTicks, 1.4F, el, false));
            sound(level, center, SoundEvents.WARDEN_SONIC_CHARGE, 6.0F, 0.4F);
        });
        MagicScheduler.later(column + pullTicks, () -> {
            if (p.serverLevel() != level) return;
            boom(p, center, r * 1.6, el, true);
            blastHits(p, center, r * 1.8, dmg, 24, el, HitJuice.Weight.FINISHER, true);
            ElementBlast.crater(p, "collapseStar", center.add(0, -1.5, 0), ElementBlast.radius(c, ElementBlast.Tier.ULT), el);
            ImpactFrames.trigger(p, center);
            for (ServerPlayer near : level.players()) {
                if (near.distanceToSqr(center) < 64 * 64) ModNetwork.sendToPlayer(near, new SpellFxPacket(SpellFxPacket.KIND_FLASH,
                        center.x, center.y, center.z, 0, 0, 0, 0.9F, 0xFFFFFF, 8, 0));
            }
        });
        return true;
    }

    // ================= Terrakinesis =================

    private record Orbit(ServerPlayer caster, List<SpellProjectileEntity> rocks, long launchAt, double speed) {}

    private static final List<Orbit> ORBITS = new ArrayList<>();

    private static boolean terrakinesis(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        int t = Math.max(1, c.tier());
        int want = (int) Math.round((4 + 3 * t) * (c.wand() ? 0.65 : 1.0));
        double dmg = c.damage(MagicSpells.pick(params, "damage", t - 1, new double[]{6, 9, 13}));
        MagicElement el = c.spec().element();
        List<SpellProjectileEntity> rocks = new ArrayList<>();
        RandomSource rnd = level.getRandom();
        for (int tries = 0; tries < want * 6 && rocks.size() < want; tries++) {
            double a = rnd.nextDouble() * Math.PI * 2, dist = 2 + rnd.nextDouble() * 4;
            int x = Mth.floor(p.getX() + Math.cos(a) * dist), z = Mth.floor(p.getZ() + Math.sin(a) * dist);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
            if (Math.abs(y - p.getY()) > 4) continue;
            BlockPos pos = new BlockPos(x, y, z);
            BlockState st = BlockBlast.take(p, "terrakinesis", pos);
            if (st == null) continue;
            SpellProjectileEntity rock = SpellProjectileEntity.create(level, p, el, (float) (0.7 + 0.1 * t), (float) dmg, 6F, 0, 50)
                    .kind(SpellProjectileEntity.KIND_ROCK).model(Block.getId(st)).hold(true)
                    .onImpact(e -> {
                        if (rnd.nextInt(3) == 0) BlockBlast.crater(p, "terrakinesis", e.position(), 1.3, el, MagicRules.BLAST_HARDNESS);
                        blastHits(p, e.position(), 1.6, dmg * 0.4, 4, el, HitJuice.Weight.LIGHT, false);
                    });
            rock.setPos(Vec3.atCenterOf(pos));
            level.addFreshEntity(rock);
            rocks.add(rock);
        }
        if (rocks.isEmpty()) {
            p.displayClientMessage(net.minecraft.network.chat.Component.translatable("magic.projectzero.no_ground")
                    .withStyle(net.minecraft.ChatFormatting.GRAY), true);
            return false;
        }
        ORBITS.add(new Orbit(p, rocks, level.getGameTime() + i(params, "orbit_ticks", 18), 1.6 + 0.2 * t));
        sound(level, p.position(), SoundEvents.ROOTED_DIRT_BREAK, 1.6F, 0.6F);
        sound(level, p.position(), SoundEvents.ANVIL_LAND, 0.5F, 0.5F);
        return true;
    }

    private static void tickOrbits(MinecraftServer server) {
        for (Iterator<Orbit> it = ORBITS.iterator(); it.hasNext(); ) {
            Orbit o = it.next();
            ServerPlayer p = o.caster;
            if (p.isRemoved() || !p.isAlive()) {
                o.rocks.forEach(Entity::discard);
                it.remove();
                continue;
            }
            long now = p.serverLevel().getGameTime();
            int n = o.rocks.size();
            if (now < o.launchAt) {
                // Rise and orbit around the caster, a ring at shoulder height.
                for (int k = 0; k < n; k++) {
                    SpellProjectileEntity r = o.rocks.get(k);
                    double a = now * 0.22 + k * Math.PI * 2 / n;
                    double rad = 2.2 + 0.15 * n * 0.3;
                    Vec3 want = p.position().add(Math.cos(a) * rad, 1.6 + 0.35 * Math.sin(now * 0.3 + k), Math.sin(a) * rad);
                    Vec3 cur = r.position();
                    Vec3 next = cur.add(want.subtract(cur).scale(0.35));
                    r.setDeltaMovement(next.subtract(cur));
                    r.setPos(next);
                }
                continue;
            }
            // Hurl them one after another at the crosshair.
            long since = now - o.launchAt;
            Vec3 target = aim(p, 64);
            for (int k = 0; k < n; k++) {
                SpellProjectileEntity r = o.rocks.get(k);
                if (r.held() && since >= k / 2) {
                    Vec3 dir = target.subtract(r.position()).normalize();
                    r.launch(dir.scale(o.speed));
                    p.serverLevel().playSound(null, r.getX(), r.getY(), r.getZ(), SoundEvents.ARMOR_EQUIP_TURTLE.value(),
                            SoundSource.PLAYERS, 0.7F, 0.6F);
                }
            }
            if (o.rocks.stream().noneMatch(SpellProjectileEntity::held)) it.remove();
        }
    }

    // ================= Pull, Push, Erasure =================

    private static final class Vortex {
        final ServerPlayer caster;
        final SpellProjectileEntity orb;
        final Vec3 center;
        final double reach, tickDamage;
        final long until;
        final float maxSize;
        final MagicElement el;
        final boolean pull;

        Vortex(ServerPlayer caster, SpellProjectileEntity orb, Vec3 center, double reach, double tickDamage, long until,
               float maxSize, MagicElement el, boolean pull) {
            this.caster = caster;
            this.orb = orb;
            this.center = center;
            this.reach = reach;
            this.tickDamage = tickDamage;
            this.until = until;
            this.maxSize = maxSize;
            this.el = el;
            this.pull = pull;
        }
    }

    private static final List<Vortex> VORTICES = new ArrayList<>();
    /** Each caster's Pull orb in flight (before it opens a vortex). */
    private static final Map<UUID, SpellProjectileEntity> PULL_ORBS = new HashMap<>();

    private static boolean pull(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        MagicElement el = c.spec().element();
        double reach = c.area(d(params, "reach", 9.0));
        int hold = i(params, "vortex_ticks", 70);
        double dmg = c.damage(d(params, "tick_damage", 0.6));
        Vec3 origin = c.castOrigin();
        SpellProjectileEntity orb = SpellProjectileEntity.create(level, p, el, (float) (0.45 * c.scale()), 0F, 0F, 99,
                i(params, "flight_ticks", 26)).kind(SpellProjectileEntity.KIND_ORB);
        orb.onImpact(e -> {
            PULL_ORBS.remove(p.getUUID());
            SpellProjectileEntity vortex = SpellProjectileEntity.create(level, p, el, (float) (0.5 * c.scale()), 0F, 0F, 0, hold + 10)
                    .kind(SpellProjectileEntity.KIND_ORB).hold(true);
            vortex.setPos(e.position());
            level.addFreshEntity(vortex);
            VORTICES.add(new Vortex(p, vortex, e.position(), reach, dmg, level.getGameTime() + hold, (float) (1.1 * c.scale()), el, true));
            sound(level, e.position(), SoundEvents.PORTAL_TRIGGER, 0.6F, 1.6F);
        });
        orb.setPos(origin);
        orb.setDeltaMovement(p.getLookAngle().scale(d(params, "speed", 0.7)));
        level.addFreshEntity(orb);
        PULL_ORBS.put(p.getUUID(), orb);
        sound(level, origin, SoundEvents.ENDER_EYE_LAUNCH, 1.0F, 0.5F);
        return true;
    }

    /** The caster's live Pull (orb in flight or open vortex), or null. */
    private static Vec3 readyPull(ServerPlayer p) {
        SpellProjectileEntity orb = PULL_ORBS.get(p.getUUID());
        if (orb != null && orb.isAlive() && orb.level() == p.level()) return orb.position();
        for (Vortex v : VORTICES) {
            if (v.caster == p && v.pull && v.orb.isAlive() && v.orb.level() == p.level()) return v.center;
        }
        return null;
    }

    private static void consumePull(ServerPlayer p) {
        SpellProjectileEntity orb = PULL_ORBS.remove(p.getUUID());
        if (orb != null) orb.discard();
        for (Iterator<Vortex> it = VORTICES.iterator(); it.hasNext(); ) {
            Vortex v = it.next();
            if (v.caster == p && v.pull) {
                v.orb.discard();
                it.remove();
            }
        }
    }

    private static boolean push(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        MagicElement el = c.spec().element();
        Vec3 ready = readyPull(p);
        if (ready != null && ready.distanceTo(p.getEyePosition()) <= d(params, "erasure_link_range", 64.0)) {
            erasure(c, ready);
            return true;
        }
        double dmg = c.damage(d(params, "damage", 7.0));
        double r = c.area(d(params, "blast_radius", 2.2));
        Vec3 origin = c.castOrigin();
        SpellProjectileEntity shot = SpellProjectileEntity.create(level, p, el, (float) (0.3 * c.scale()), (float) dmg, 8F, 0, 30)
                .onImpact(e -> {
                    Vec3 at = e.position();
                    for (LivingEntity v : around(p, at, r + 1)) {
                        Vec3 dir = v.position().subtract(at).normalize();
                        v.push(dir.x * 2.2, 0.6, dir.z * 2.2);
                        v.hurtMarked = true;
                    }
                    boom(p, at, r, el, false);
                    ElementBlast.crater(p, "push", at, ElementBlast.radius(c, ElementBlast.Tier.MID), el);
                });
        shot.setPos(origin);
        shot.setDeltaMovement(MagicSpells.aimAssist(p, origin, p.getLookAngle()).scale(d(params, "speed", 2.4)));
        level.addFreshEntity(shot);
        sound(level, origin, SoundEvents.WIND_CHARGE_THROW, 1.2F, 0.7F);
        return true;
    }

    /** Push into a ready Pull: a beam from the vortex that deletes a line of terrain and everything in it. */
    private static void erasure(CastContext c, Vec3 from) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        MagicElement el = c.spec().element();
        consumePull(p);
        Vec3 eye = p.getEyePosition();
        Vec3 dir = from.subtract(eye);
        dir = dir.lengthSqr() < 1.0 ? p.getLookAngle() : dir.normalize();
        double len = ElementBlast.trenchLength(c, 1.0) * 1.1;
        double radius = Math.max(d(params, "erasure_radius", 2.6) * c.scale(), ElementBlast.trenchRadius(c) * 1.2);
        Vec3 end = from.add(dir.scale(len));
        double dmg = c.damage(d(params, "erasure_damage", 30.0));
        for (LivingEntity e : MagicSpells.beamTargets(p, from, end, radius, 24)) {
            ImpactFrames.onHit(p, e, MagicDamage.hit(p, e, dmg, 30, el, null, HitJuice.Weight.FINISHER));
        }
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_BEAM, eye.x, eye.y - 0.3, eye.z, from.x, from.y, from.z,
                0.5F, el.edge, 10, 2));
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_BEAM, from.x, from.y, from.z, end.x, end.y, end.z,
                (float) (radius * 2.0), 0xFFFFFF, 30, 3));
        BlockBlast.tunnel(p, "erasure", from, dir, len, radius, el, MagicRules.BLAST_HARDNESS_ULTIMATE);
        // The erasing light stays on your gaze and swells (up to radius 35 at level 200).
        SwellBeam.linger(c, "erasure", dmg * 0.2, MagicRules.SWELL_GROW_AFTER - 5);
        boom(p, from, 3.0, el, true);
        ImpactFrames.trigger(p, from);
        sound(level, from, SoundEvents.WARDEN_SONIC_BOOM, 4.0F, 0.6F);
        sound(level, from, SoundEvents.BEACON_DEACTIVATE, 4.0F, 0.5F);
    }

    private static void tickVortices(MinecraftServer server) {
        for (Iterator<Vortex> it = VORTICES.iterator(); it.hasNext(); ) {
            Vortex v = it.next();
            ServerLevel level = (ServerLevel) v.orb.level();
            long now = level.getGameTime();
            if (now >= v.until || !v.orb.isAlive() || v.caster.isRemoved()) {
                v.orb.discard();
                it.remove();
                continue;
            }
            float grow = Math.min(1F, (float) (v.until - now) / 10F);
            v.orb.setSizeVisual(v.maxSize * Math.min(1F, 0.4F + 0.06F * (now % 1000)) * grow);
            for (Entity e : level.getEntities(v.orb, new AABB(v.center, v.center).inflate(v.reach),
                    e -> e != v.caster && (e instanceof LivingEntity || e instanceof net.minecraft.world.entity.item.ItemEntity
                            || e instanceof net.minecraft.world.entity.item.FallingBlockEntity))) {
                if (e instanceof LivingEntity le && !MagicDamage.canHit(v.caster, le)) continue;
                Vec3 to = v.center.subtract(e.position().add(0, e.getBbHeight() * 0.5, 0));
                double dist = to.length();
                if (dist > v.reach || dist < 1.0E-3) continue;
                double k = 0.12 + 0.25 * (1 - dist / v.reach);
                e.setDeltaMovement(e.getDeltaMovement().scale(0.7).add(to.normalize().scale(k)));
                e.hurtMarked = true;
                if (e instanceof LivingEntity le && dist < 2.0 && now % 5 == 0) {
                    MagicDamage.hit(v.caster, le, v.tickDamage * 5, 1.0, v.el, null, HitJuice.Weight.LIGHT);
                }
            }
            if (now % 2 == 0) {
                level.sendParticles(Fx.mote(v.el.edge, 0.8F), v.center.x, v.center.y, v.center.z, 6, v.reach * 0.4, v.reach * 0.3, v.reach * 0.4, -0.15);
            }
            if (now % 20 == 0) level.playSound(null, v.center.x, v.center.y, v.center.z, SoundEvents.PORTAL_AMBIENT, SoundSource.PLAYERS, 0.8F, 0.6F);
        }
    }

    // ================= Blade Rain =================

    private static boolean bladeRain(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        MagicElement el = c.spec().element();
        Vec3 target = aim(p, d(params, "range", 48.0));
        double r = c.area(d(params, "radius", 6.0)) * (0.8 + 0.2 * Math.max(1, c.tier()));
        int ticks = i(params, "duration_ticks", 60);
        int basePerTick = Math.max(1, (int) Math.round(d(params, "blades_per_tick", 2.0) * (1 + 0.5 * Math.max(0, c.tier() - 1))));
        // God Wand scale: the blade count grows with level up to the barrage cap.
        int perTick = Math.max(1, MagicRules.barrage(basePerTick * ticks, c.level()) / Math.max(1, ticks));
        double dmg = c.damage(d(params, "damage", 5.0));
        RandomSource rnd = level.getRandom();
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_SKY, target.x, target.y + 18, target.z, 0, 0, 0,
                (float) (r * 1.1), el.edge, ticks + 20, el.ordinal()));
        for (int k = 0; k < ticks; k++) {
            MagicScheduler.later(8 + k, () -> {
                if (p.serverLevel() != level) return;
                for (int b = 0; b < perTick; b++) {
                    Vec3 at = Ultimates.inDisc(rnd, target, r);
                    Vec3 from = at.add((rnd.nextDouble() - 0.5) * 3, 16 + rnd.nextDouble() * 4, (rnd.nextDouble() - 0.5) * 3);
                    Vec3 dir = at.subtract(from).normalize();
                    SpellProjectileEntity blade = SpellProjectileEntity.create(level, p, el, 1.1F, (float) dmg, 3F, 1, 24)
                            .kind(SpellProjectileEntity.KIND_WEAPON).model(SpellProjectileEntity.GOLD_BLADE_MODEL + rnd.nextInt(3))
                            .onImpact(e -> {
                                if (rnd.nextInt(4) == 0) ElementBlast.crater(p, "bladeRain", e.position(), ElementBlast.radius(c, ElementBlast.Tier.BOLT) * 0.6, el);
                            });
                    blade.setPos(from);
                    blade.setDeltaMovement(dir.scale(1.9));
                    level.addFreshEntity(blade);
                }
                if (rnd.nextInt(3) == 0) level.playSound(null, target.x, target.y, target.z, SoundEvents.TRIDENT_RIPTIDE_1.value(),
                        SoundSource.PLAYERS, 0.6F, 1.6F);
            });
        }
        sound(level, p.position(), SoundEvents.ILLUSIONER_PREPARE_MIRROR, 1.2F, 0.8F);
        return true;
    }

    // ================= Thousand-Blade Gate =================

    private static boolean thousandBlades(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        MagicElement el = c.spec().element();
        int t = Math.max(1, c.tier());
        int[] counts = {3, 6, 10, 16};
        int n = Math.max(2, (int) Math.round(counts[Math.min(3, t - 1)] * (c.wand() ? 0.65 : 1.0)));
        double dmg = c.damage(MagicSpells.pick(params, "damage", t - 1, new double[]{5, 6, 7, 8}));
        RandomSource rnd = level.getRandom();
        double yaw = Math.toRadians(p.getYRot());
        Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3 right = new Vec3(-fwd.z, 0, fwd.x);
        float ringR = (float) (0.5 * c.scale());
        for (int k = 0; k < n; k++) {
            // Ripples on a wide arc behind and above, filling outward from the middle.
            double side = (k % 2 == 0 ? 1 : -1) * Math.ceil(k / 2.0) / Math.max(1, Math.ceil(n / 2.0));
            Vec3 spot = p.getEyePosition().add(fwd.scale(-0.8 - 0.4 * Math.abs(side)))
                    .add(right.scale(side * (2.2 + n * 0.08)))
                    .add(0, 0.6 + 1.6 * (1 - side * side) + (rnd.nextDouble() - 0.5) * 0.5, 0);
            Vec3 open = ConjuredBolts.open(p, spot);
            int delay = Math.min(15, MagicRules.CONJURE_DRAW_TICKS + k / 2 + 1);
            Vec3 aimNow = aim(p, 64);
            Vec3 d0 = aimNow.subtract(open).normalize();
            ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_CONJURE, open.x, open.y, open.z, d0.x, d0.y, d0.z,
                    ringR, el.edge, delay + MagicRules.CONJURE_LINGER_TICKS, el.ordinal() | (delay << 4) | (p.getId() << 8)));
            int model = rnd.nextInt(64);
            MagicScheduler.later(delay, () -> {
                if (p.serverLevel() != level || !p.isAlive()) return;
                Vec3 target = ConjuredBolts.aimPoint(p, 64);
                Vec3 dir = target.subtract(open).normalize();
                SpellProjectileEntity w = SpellProjectileEntity.create(level, p, el, 1.0F, (float) dmg, 4F, 1, 40)
                        .kind(SpellProjectileEntity.KIND_WEAPON).model(model);
                w.setPos(open);
                w.setDeltaMovement(dir.scale(2.2));
                level.addFreshEntity(w);
                level.playSound(null, open.x, open.y, open.z, SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 0.5F, 1.2F + rnd.nextFloat() * 0.3F);
            });
        }
        sound(level, p.position(), SoundEvents.ILLUSIONER_CAST_SPELL, 1.0F, 0.7F);
        return true;
    }

    // ================= Pyre Arrow =================

    private record Dome(ServerPlayer caster, Vec3 center, double radius, double dmg, long until, MagicElement el) {}

    private static final List<Dome> DOMES = new ArrayList<>();

    private static boolean pyreArrow(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        MagicElement el = c.spec().element();
        int t = Math.max(1, c.tier());
        double dmg = c.damage(MagicSpells.pick(params, "damage", t - 1, new double[]{8, 12, 18}));
        double domeR = c.area(MagicSpells.pick(params, "dome_radius", t - 1, new double[]{3.0, 4.2, 5.6}));
        int domeTicks = i(params, "dome_ticks", 80);
        Vec3 origin = c.castOrigin();
        SpellProjectileEntity arrow = SpellProjectileEntity.create(level, p, el, (float) (0.22 * c.scale()), (float) dmg, 6F, 0, 40)
                .kind(SpellProjectileEntity.KIND_LANCE)
                .onImpact(e -> {
                    Vec3 at = e.position();
                    Vec3 ground = SchoolSpells.groundAt(level, at);
                    Vec3 base = ground != null ? ground : at;
                    DOMES.add(new Dome(p, base, domeR, dmg * 0.25, level.getGameTime() + domeTicks, el));
                    ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_DOME, base.x, base.y, base.z, 0, 0, 0,
                            (float) domeR, el.edge, domeTicks, el.ordinal()));
                    boom(p, base, domeR * 0.5, el, c.fullCast());
                    ElementBlast.crater(p, "pyreArrow", base, ElementBlast.charged(c), el);
                    blastHits(p, base, domeR, dmg * 0.6, 8, el, HitJuice.Weight.HEAVY, c.fullCast());
                });
        arrow.setPos(origin);
        arrow.setDeltaMovement(MagicSpells.aimAssist(p, origin, p.getLookAngle()).scale(2.6 + 0.3 * t));
        level.addFreshEntity(arrow);
        sound(level, origin, SoundEvents.CROSSBOW_SHOOT, 1.0F, 0.6F);
        sound(level, origin, SoundEvents.BLAZE_SHOOT, 0.8F, 0.8F);
        return true;
    }

    private static void tickDomes(MinecraftServer server) {
        for (Iterator<Dome> it = DOMES.iterator(); it.hasNext(); ) {
            Dome d = it.next();
            ServerLevel level = d.caster.serverLevel();
            long now = level.getGameTime();
            if (now >= d.until || d.caster.isRemoved()) {
                it.remove();
                continue;
            }
            if (now % 10 == 0) {
                for (LivingEntity e : around(d.caster, d.center, d.radius)) {
                    MagicDamage.hit(d.caster, e, d.dmg, 1.0, d.el, null, HitJuice.Weight.LIGHT);
                    e.igniteForSeconds(3);
                }
            }
            if (now % 3 == 0) {
                Vec3 at = d.center.add((level.random.nextDouble() - 0.5) * d.radius * 1.6, level.random.nextDouble() * d.radius * 0.8,
                        (level.random.nextDouble() - 0.5) * d.radius * 1.6);
                level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 4, 0.3, 0.3, 0.3, 0.02);
            }
            if (now % 16 == 0) level.playSound(null, d.center.x, d.center.y, d.center.z, SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 1.4F, 0.7F);
        }
    }

    // ================= Zero Point (ultimate) =================

    private static boolean zeroPoint(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        Vec3 center = Ultimates.target(p);
        double r = Ultimates.radius(c);
        MagicElement el = c.spec().element();
        double dmg = c.damage(d(params, "damage", 40.0));
        int delay = i(params, "detonate_ticks", 50);
        Ultimates.sky(p, center, r, el, delay + 30);
        sound(level, center, SoundEvents.BEACON_ACTIVATE, 6.0F, 0.3F);
        // The light gathers to a point over the target...
        for (int k = 0; k < delay; k += 5) {
            int kk = k;
            MagicScheduler.later(k, () -> {
                if (p.serverLevel() != level) return;
                float g = kk / (float) delay;
                level.sendParticles(Fx.glow(el.core, 1.5F + 6F * g), center.x, center.y + 6, center.z, 3, 0.2, 0.2, 0.2, 0);
                level.sendParticles(Fx.mote(el.edge, 1.0F), center.x, center.y + 6, center.z, 20, r * 0.5 * (1 - g), 4, r * 0.5 * (1 - g), -0.2);
            });
        }
        // ...then everything goes white.
        MagicScheduler.later(delay, () -> {
            if (p.serverLevel() != level) return;
            for (ServerPlayer near : level.players()) {
                if (near.distanceToSqr(center) < 160 * 160) ModNetwork.sendToPlayer(near, new SpellFxPacket(SpellFxPacket.KIND_FLASH,
                        center.x, center.y, center.z, 0, 0, 0, 1.0F, 0xFFFFFF, 16, 0));
            }
            boom(p, center, r, el, true);
            for (LivingEntity e : Ultimates.victims(p, center, r * 1.2, 12)) {
                ImpactFrames.onHit(p, e, MagicDamage.hit(p, e, dmg, 30.0, el, null, HitJuice.Weight.FINISHER));
            }
            ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_RING, center.x, center.y + 0.3, center.z,
                    0, 0, 0, (float) (r * 2.0), 0xFFFFFF, 30, 100));
            ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_DOME, center.x, center.y, center.z, 0, 0, 0,
                    (float) (r * 0.8), 0xFFFFFF, 26, el.ordinal()));
            ElementBlast.crater(p, "zeroPoint", center, ElementBlast.radius(c, ElementBlast.Tier.ULT), el);
            ImpactFrames.trigger(p, center);
            level.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 8.0F, 0.4F);
        });
        return true;
    }

    // ================= Great Lattice =================

    private record Lattice(ServerPlayer caster, Vec3 center, Vec3 normal, Vec3 u, Vec3 v, double halfU, double halfV, long until) {}

    private static final List<Lattice> LATTICES = new ArrayList<>();

    private static boolean greatLattice(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        int ticks = i(params, "duration_ticks", 200);
        double halfW = c.area(d(params, "half_width", 7.0)) / MagicRules.SPELL_AREA_SCALE;
        double halfH = c.area(d(params, "half_height", 4.5)) / MagicRules.SPELL_AREA_SCALE;
        Lattice l;
        if (p.getXRot() > 50) {
            // Aimed down: a floor under you to bounce on.
            Vec3 c0 = p.position().add(0, -0.1, 0);
            l = new Lattice(p, c0, new Vec3(0, 1, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), halfW, halfW, level.getGameTime() + ticks);
        } else {
            double yaw = Math.toRadians(p.getYRot());
            Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
            Vec3 c0 = p.position().add(fwd.scale(d(params, "distance", 4.0))).add(0, halfH - 0.5, 0);
            l = new Lattice(p, c0, fwd, new Vec3(-fwd.z, 0, fwd.x), new Vec3(0, 1, 0), halfW, halfH, level.getGameTime() + ticks);
        }
        LATTICES.add(l);
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_LATTICE, l.center.x, l.center.y, l.center.z,
                l.normal.x, l.normal.y, l.normal.z, (float) l.halfU, c.spec().element().edge, ticks, (int) (l.halfV * 100)));
        sound(level, l.center, SoundEvents.BEACON_POWER_SELECT, 2.0F, 1.4F);
        sound(level, l.center, SoundEvents.AMETHYST_BLOCK_RESONATE, 2.0F, 0.6F);
        return true;
    }

    private static void tickLattices(MinecraftServer server) {
        for (Iterator<Lattice> it = LATTICES.iterator(); it.hasNext(); ) {
            Lattice l = it.next();
            ServerLevel level = l.caster.serverLevel();
            if (level.getGameTime() >= l.until || l.caster.isRemoved()) {
                it.remove();
                continue;
            }
            double reach = Math.max(l.halfU, l.halfV) + 2;
            for (Entity e : level.getEntities((Entity) null, new AABB(l.center, l.center).inflate(reach), Entity::isAlive)) {
                Vec3 mid = e.position().add(0, e.getBbHeight() * 0.5, 0);
                Vec3 rel = mid.subtract(l.center);
                double along = rel.dot(l.normal);
                double half = Math.max(0.6, e.getBbHeight() * 0.5);
                if (Math.abs(along) > half + 0.4) continue;
                if (Math.abs(rel.dot(l.u)) > l.halfU || Math.abs(rel.dot(l.v)) > l.halfV) continue;
                if (e instanceof Projectile proj) {
                    Entity owner = proj.getOwner();
                    boolean friendly = owner == l.caster || (owner instanceof Player pl && !MagicDamage.canHit(l.caster, pl));
                    if (!friendly) {
                        level.sendParticles(Fx.spark(0xBFE8FF, 1.0F), e.getX(), e.getY(), e.getZ(), 8, 0.2, 0.2, 0.2, 0.1);
                        e.discard();
                    }
                    continue;
                }
                if (!(e instanceof LivingEntity le)) continue;
                double side = along >= 0 ? 1 : -1;
                boolean friend = le == l.caster || (le instanceof Player pl && !MagicDamage.canHit(l.caster, pl));
                if (l.normal.y > 0.5) {
                    // Floor: everyone landing on top bounces; nothing passes up through it.
                    if (side > 0 && le.getDeltaMovement().y <= 0.05) {
                        le.setDeltaMovement(le.getDeltaMovement().x, friend ? 1.15 : 0.9, le.getDeltaMovement().z);
                        le.resetFallDistance();
                        le.hurtMarked = true;
                        level.playSound(null, le.getX(), le.getY(), le.getZ(), SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 0.7F, 1.4F);
                    }
                } else if (!friend) {
                    // Wall: mobs are thrown back off whichever face they hit.
                    Vec3 push = l.normal.scale(side * 1.0).add(0, 0.35, 0);
                    le.setDeltaMovement(push);
                    le.hurtMarked = true;
                    if (le.tickCount % 10 == 0) level.playSound(null, le.getX(), le.getY(), le.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.6F, 1.5F);
                } else if (le.getDeltaMovement().y < -0.25 && Math.abs(rel.dot(l.v) - l.halfV) < 1.2) {
                    // You can bounce off the top edge of a wall too.
                    le.setDeltaMovement(le.getDeltaMovement().x, 1.0, le.getDeltaMovement().z);
                    le.resetFallDistance();
                    le.hurtMarked = true;
                }
            }
        }
    }

    // ---- ticking and cleanup ----

    public static void tick(MinecraftServer server) {
        if (!ORBITS.isEmpty()) tickOrbits(server);
        if (!VORTICES.isEmpty()) tickVortices(server);
        if (!DOMES.isEmpty()) tickDomes(server);
        if (!LATTICES.isEmpty()) tickLattices(server);
        PULL_ORBS.values().removeIf(o -> !o.isAlive());
    }

    public static void clear(ServerPlayer p) {
        ORBITS.removeIf(o -> {
            if (o.caster != p) return false;
            o.rocks.forEach(Entity::discard);
            return true;
        });
        consumePull(p);
        DOMES.removeIf(d -> d.caster == p);
        LATTICES.removeIf(l -> l.caster == p);
    }

    public static void clearAll() {
        ORBITS.clear();
        VORTICES.clear();
        PULL_ORBS.clear();
        DOMES.clear();
        LATTICES.clear();
    }
}
