package com.projectzero.magic;

import com.google.gson.JsonObject;
import com.projectzero.ProjectZero;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Domain of Blades (Conjuration ultimate, owner 2026-12-06): the caster and every foe nearby are pulled
 * into the caster's own arena, a rust-red plain under a red sky with weapons planted everywhere. Blades
 * rise from the ground and fire at the foes in volleys until the domain ends (time out, or no foes
 * left); then everyone still alive is sent back where they stood. Our own design.
 * <p>
 * Safety: return points are saved on the players (persistent data) so a crash or logout sends them home
 * on the next login; a server stop ends every domain; anyone falling off the plain is set back on it;
 * bosses that cannot change dimension stay behind.
 */
public final class BladeDomain {
    private BladeDomain() {}

    public static final ResourceKey<Level> DOMAIN = ResourceKey.create(Registries.DIMENSION, ProjectZero.id("blade_domain"));
    public static final ResourceLocation ID = ProjectZero.id("domain_of_blades");
    private static final String RETURN_KEY = ProjectZero.MOD_ID + ":blade_domain_return";

    private record Back(ResourceKey<Level> dim, Vec3 pos, float yaw, float pitch) {}

    private static final class Session {
        final ServerPlayer caster;
        final int slot;
        final Vec3 center;
        final long until;
        final double damage;
        final int volleyEvery;
        final MagicElement el;
        /** Foes in the domain (the entity changes when a mob changes dimension) and where they came from. */
        final Map<Entity, Back> foes = new HashMap<>();
        Back casterBack;
        final List<SpellProjectileEntity> planted = new ArrayList<>();
        final List<SpellProjectileEntity> rising = new ArrayList<>();
        final Map<SpellProjectileEntity, Integer> riseAge = new HashMap<>();

        Session(ServerPlayer caster, int slot, Vec3 center, long until, double damage, int volleyEvery, MagicElement el) {
            this.caster = caster;
            this.slot = slot;
            this.center = center;
            this.until = until;
            this.damage = damage;
            this.volleyEvery = volleyEvery;
            this.el = el;
        }
    }

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    static void register() {
        MagicSpells.register(ID, BladeDomain::cast);
        com.projectzero.skills.SkillBehaviors.register(ID, (player, skill, params) -> false);
    }

    public static boolean inDomain(ServerPlayer p) {
        return SESSIONS.containsKey(p.getUUID());
    }

    private static boolean cast(CastContext c) {
        ServerPlayer p = c.player();
        JsonObject params = c.skill().params();
        MinecraftServer server = p.getServer();
        ServerLevel domain = server == null ? null : server.getLevel(DOMAIN);
        if (domain == null) {
            ProjectZero.LOGGER.error("Blade domain dimension missing (data/projectzero/dimension/blade_domain.json)");
            return false;
        }
        if (p.level().dimension().equals(DOMAIN) || inDomain(p)) return false;
        ServerLevel from = p.serverLevel();
        double r = Ultimates.radius(c);
        List<LivingEntity> caught = Ultimates.victims(p, p.position(), r, 8);
        caught.removeIf(e -> !e.canChangeDimensions(from, domain));
        if (caught.isEmpty()) {
            p.displayClientMessage(Component.translatable("magic.projectzero.domain.no_foes").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        int slot = freeSlot();
        Vec3 center = new Vec3(slot * MagicRules.DOMAIN_SLOT_SPACING + 0.5, MagicRules.DOMAIN_GROUND_Y + 1, 0.5);
        buildArena(domain, BlockPos.containing(center));

        int duration = GsonHelper.getAsInt(params, "duration_ticks", 400);
        Session s = new Session(p, slot, center, domain.getGameTime() + duration,
                c.damage(GsonHelper.getAsDouble(params, "damage", 9.0)), GsonHelper.getAsInt(params, "volley_every", 8),
                c.spec().element());
        SESSIONS.put(p.getUUID(), s);

        // Everyone in, foes on a ring facing the caster.
        s.casterBack = new Back(from.dimension(), p.position(), p.getYRot(), p.getXRot());
        saveReturn(p, s.casterBack);
        p.teleportTo(domain, center.x, center.y, center.z, 0F, 0F);
        int n = caught.size();
        for (int k = 0; k < n; k++) {
            LivingEntity e = caught.get(k);
            double a = k * Math.PI * 2 / n;
            Vec3 at = center.add(Math.cos(a) * MagicRules.DOMAIN_FOE_RING, 0, Math.sin(a) * MagicRules.DOMAIN_FOE_RING);
            float yaw = (float) Math.toDegrees(Math.atan2(-(center.x - at.x), center.z - at.z));
            Back back = new Back(from.dimension(), e.position(), e.getYRot(), e.getXRot());
            if (e instanceof ServerPlayer other) {
                saveReturn(other, back);
                other.teleportTo(domain, at.x, at.y, at.z, yaw, 0F);
                s.foes.put(other, back);
            } else {
                Entity moved = e.changeDimension(new DimensionTransition(domain, at, Vec3.ZERO, yaw, 0F, DimensionTransition.DO_NOTHING));
                if (moved != null) {
                    if (moved instanceof Mob mob) mob.setPersistenceRequired();
                    s.foes.put(moved, back);
                }
            }
        }
        plant(domain, s, GsonHelper.getAsInt(params, "blades", 48));
        title(p, Component.translatable("magic.projectzero.domain.title").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                Component.translatable("magic.projectzero.domain.subtitle").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        domain.playSound(null, center.x, center.y, center.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1.0F, 0.6F);
        ModNetwork.sendToPlayer(p, new SpellFxPacket(SpellFxPacket.KIND_FLASH, 0, 0, 0, 0, 0, 0, 0.7F, 0xFF3020, 10, 0));
        return true;
    }

    /** The plain: rust-red ground with a ragged edge and a hidden barrier ring. Built once per slot. */
    private static void buildArena(ServerLevel level, BlockPos c) {
        if (level.getBlockState(c.below()).is(Blocks.RED_SAND) || level.getBlockState(c.below()).is(Blocks.COARSE_DIRT)
                || level.getBlockState(c.below()).is(Blocks.RED_TERRACOTTA) || level.getBlockState(c.below()).is(Blocks.GRAVEL)) {
            return;
        }
        int R = MagicRules.DOMAIN_RADIUS;
        RandomSource rnd = RandomSource.create(c.asLong());
        BlockState[] top = {Blocks.RED_SAND.defaultBlockState(), Blocks.COARSE_DIRT.defaultBlockState(),
                Blocks.RED_TERRACOTTA.defaultBlockState(), Blocks.GRAVEL.defaultBlockState()};
        for (int dx = -R - 1; dx <= R + 1; dx++) {
            for (int dz = -R - 1; dz <= R + 1; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > R + 1) continue;
                BlockPos col = c.offset(dx, 0, dz);
                if (d > R) {
                    // A barrier ring keeps everyone on the plain.
                    for (int y = -1; y <= 12; y++) level.setBlock(col.above(y), Blocks.BARRIER.defaultBlockState(), Block.UPDATE_CLIENTS);
                    continue;
                }
                for (int y = -4; y <= -2; y++) level.setBlock(col.above(y), Blocks.TERRACOTTA.defaultBlockState(), Block.UPDATE_CLIENTS);
                double n = rnd.nextDouble();
                BlockState st = n < 0.55 ? top[0] : n < 0.8 ? top[1] : n < 0.93 ? top[2] : top[3];
                level.setBlock(col.below(), st, Block.UPDATE_CLIENTS);
            }
        }
    }

    /** Weapons planted point-down all over the plain (held spell projectiles, so they can rise and fire). */
    private static void plant(ServerLevel level, Session s, int count) {
        RandomSource rnd = level.getRandom();
        for (int k = 0; k < count; k++) s.planted.add(plantOne(level, s, rnd));
    }

    private static SpellProjectileEntity plantOne(ServerLevel level, Session s, RandomSource rnd) {
        double a = rnd.nextDouble() * Math.PI * 2, d = 4 + rnd.nextDouble() * (MagicRules.DOMAIN_RADIUS - 6);
        Vec3 at = s.center.add(Math.cos(a) * d, -0.2 + rnd.nextDouble() * 0.3, Math.sin(a) * d);
        SpellProjectileEntity w = SpellProjectileEntity.create(level, s.caster, s.el, 1.2F, (float) s.damage, 6F, 1, 60)
                .kind(SpellProjectileEntity.KIND_WEAPON).model(rnd.nextInt(64)).hold(true);
        w.setPos(at);
        float yaw = rnd.nextFloat() * 360F, pitch = -(62F + rnd.nextFloat() * 25F);
        w.setYRot(yaw);
        w.yRotO = yaw;
        w.setXRot(pitch);
        w.xRotO = pitch;
        level.addFreshEntity(w);
        return w;
    }

    public static void tick(MinecraftServer server) {
        if (SESSIONS.isEmpty()) return;
        ServerLevel domain = server.getLevel(DOMAIN);
        if (domain == null) return;
        long now = domain.getGameTime();
        for (Iterator<Session> it = SESSIONS.values().iterator(); it.hasNext(); ) {
            Session s = it.next();
            s.foes.keySet().removeIf(e -> !e.isAlive() || e.level() != domain);
            boolean casterGone = s.caster.isRemoved() || !s.caster.isAlive() || s.caster.level() != domain;
            if (now >= s.until || s.foes.isEmpty() || casterGone) {
                end(server, domain, s);
                it.remove();
                continue;
            }
            // Nobody leaves the plain by falling.
            for (Entity e : new ArrayList<>(s.foes.keySet())) {
                if (e.getY() < MagicRules.DOMAIN_GROUND_Y - 6) e.teleportTo(s.center.x, s.center.y + 1, s.center.z + 8);
            }
            if (s.caster.getY() < MagicRules.DOMAIN_GROUND_Y - 6) s.caster.teleportTo(s.center.x, s.center.y, s.center.z);
            // Rising blades climb out of the ground, then fly at a foe.
            for (Iterator<SpellProjectileEntity> rit = s.rising.iterator(); rit.hasNext(); ) {
                SpellProjectileEntity w = rit.next();
                int age = s.riseAge.merge(w, 1, Integer::sum);
                if (!w.isAlive()) {
                    rit.remove();
                    continue;
                }
                if (age <= MagicRules.DOMAIN_RISE_TICKS) {
                    w.setPos(w.getX(), w.getY() + 0.35, w.getZ());
                    float pitch = Mth.lerp(age / (float) MagicRules.DOMAIN_RISE_TICKS, -75F, 20F);
                    w.setXRot(pitch);
                    w.xRotO = pitch;
                    continue;
                }
                Entity target = pick(s, domain.getRandom());
                rit.remove();
                s.riseAge.remove(w);
                if (target == null) {
                    w.discard();
                    continue;
                }
                Vec3 dir = target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(w.position()).normalize();
                w.launch(dir.scale(2.1));
                domain.playSound(null, w.getX(), w.getY(), w.getZ(), SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 0.7F,
                        0.9F + domain.getRandom().nextFloat() * 0.4F);
            }
            // A volley every few ticks: blades nearest the foes rise first; the ground replants.
            if (now % s.volleyEvery == 0) {
                int volley = 1 + Math.min(3, s.foes.size());
                for (int k = 0; k < volley; k++) {
                    s.planted.removeIf(w -> !w.isAlive());
                    if (s.planted.isEmpty()) s.planted.add(plantOne(domain, s, domain.getRandom()));
                    SpellProjectileEntity w = s.planted.remove(domain.getRandom().nextInt(s.planted.size()));
                    s.rising.add(w);
                    s.riseAge.put(w, 0);
                    s.planted.add(plantOne(domain, s, domain.getRandom()));
                }
            }
            if (now % 40 == 0) {
                domain.playSound(null, s.center.x, s.center.y, s.center.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.5F, 0.5F);
            }
        }
    }

    private static Entity pick(Session s, RandomSource rnd) {
        if (s.foes.isEmpty()) return null;
        List<Entity> list = new ArrayList<>(s.foes.keySet());
        return list.get(rnd.nextInt(list.size()));
    }

    /** Sends everyone still alive home and clears the blades. */
    private static void end(MinecraftServer server, ServerLevel domain, Session s) {
        s.planted.forEach(Entity::discard);
        s.rising.forEach(Entity::discard);
        for (Map.Entry<Entity, Back> e : s.foes.entrySet()) {
            Entity foe = e.getKey();
            Back b = e.getValue();
            ServerLevel to = server.getLevel(b.dim);
            if (to == null || !foe.isAlive()) continue;
            if (foe instanceof ServerPlayer pl) {
                pl.teleportTo(to, b.pos.x, b.pos.y, b.pos.z, b.yaw, b.pitch);
                pl.getPersistentData().remove(RETURN_KEY);
            } else {
                foe.changeDimension(new DimensionTransition(to, b.pos, Vec3.ZERO, b.yaw, b.pitch, DimensionTransition.DO_NOTHING));
            }
        }
        if (!s.caster.isRemoved() && s.caster.level() == domain) sendHome(s.caster);
        domain.getEntitiesOfClass(SpellProjectileEntity.class,
                new net.minecraft.world.phys.AABB(s.center, s.center).inflate(MagicRules.DOMAIN_RADIUS + 8, 40, MagicRules.DOMAIN_RADIUS + 8))
                .forEach(Entity::discard);
    }

    // ---- return points (crash and logout safe) ----

    private static void saveReturn(ServerPlayer p, Back b) {
        CompoundTag t = new CompoundTag();
        t.putString("dim", b.dim.location().toString());
        t.putDouble("x", b.pos.x);
        t.putDouble("y", b.pos.y);
        t.putDouble("z", b.pos.z);
        t.putFloat("yaw", b.yaw);
        t.putFloat("pitch", b.pitch);
        p.getPersistentData().put(RETURN_KEY, t);
    }

    static void sendHome(ServerPlayer p) {
        MinecraftServer server = p.getServer();
        if (server == null) return;
        CompoundTag t = p.getPersistentData().getCompound(RETURN_KEY);
        ServerLevel to = null;
        if (t.contains("dim")) {
            ResourceLocation dim = ResourceLocation.tryParse(t.getString("dim"));
            if (dim != null) to = server.getLevel(ResourceKey.create(Registries.DIMENSION, dim));
        }
        if (to == null) {
            to = server.overworld();
            BlockPos spawn = to.getSharedSpawnPos();
            p.teleportTo(to, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, 0, 0);
        } else {
            p.teleportTo(to, t.getDouble("x"), t.getDouble("y"), t.getDouble("z"), t.getFloat("yaw"), t.getFloat("pitch"));
        }
        p.getPersistentData().remove(RETURN_KEY);
    }

    /** Someone logging in inside the domain with no domain running goes home. */
    public static void onLogin(ServerPlayer p) {
        if (p.level().dimension().equals(DOMAIN) && SESSIONS.values().stream().noneMatch(s -> s.caster == p || s.foes.containsKey(p))) {
            sendHome(p);
        }
    }

    /** The caster logging out ends their domain; a foe player logging out is sent home on next login. */
    public static void onLogout(ServerPlayer p) {
        Session s = SESSIONS.get(p.getUUID());
        MinecraftServer server = p.getServer();
        if (s != null && server != null && server.getLevel(DOMAIN) instanceof ServerLevel domain) {
            end(server, domain, s);
            SESSIONS.remove(p.getUUID());
        }
    }

    public static void endAll(MinecraftServer server) {
        ServerLevel domain = server.getLevel(DOMAIN);
        if (domain != null) for (Session s : SESSIONS.values()) end(server, domain, s);
        SESSIONS.clear();
    }

    private static int freeSlot() {
        int slot = 0;
        while (true) {
            final int cand = slot;
            if (SESSIONS.values().stream().noneMatch(s -> s.slot == cand)) return slot;
            slot++;
        }
    }

    private static void title(ServerPlayer player, Component title, Component subtitle) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(8, 40, 12));
        player.connection.send(new ClientboundSetTitleTextPacket(title));
        player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
    }
}
