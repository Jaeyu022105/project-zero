package com.projectzero.magic;

import com.projectzero.ProjectZero;
import com.projectzero.affinity.AilmentService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.fx.Fx;
import com.projectzero.skills.PlayerSkills;
import com.projectzero.skills.Skill;
import com.projectzero.skills.SkillService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stances (MAGIC-COMBAT-PLAN §3c): toggled auras that drain mana each second, one at a time.
 * Casting the stance spell again (or running out of mana) ends it. M5 stances: Frostwalk
 * (freezes water underfoot, leaves a chilling frost trail) and Hailguard (3 ice plates that each
 * absorb one hit, then re-form).
 */
public final class StanceService {
    private StanceService() {}

    public static final ResourceLocation FROSTWALK = ProjectZero.id("frostwalk");
    public static final ResourceLocation HAILGUARD = ProjectZero.id("hailguard");

    private record Trail(BlockPos pos, long until) {}

    public static final class Stance {
        final Skill skill;
        final double drainPerSecond;
        int plates;
        final long[] plateReform = new long[MagicRules.HAILGUARD_PLATES];
        final Deque<Trail> trail = new ArrayDeque<>();

        Stance(Skill skill, double drainPerSecond) {
            this.skill = skill;
            this.drainPerSecond = drainPerSecond;
        }
    }

    private static final Map<UUID, Stance> ACTIVE = new ConcurrentHashMap<>();

    public static @Nullable Stance get(ServerPlayer player) {
        return ACTIVE.get(player.getUUID());
    }

    public static boolean isActive(ServerPlayer player, ResourceLocation id) {
        Stance s = ACTIVE.get(player.getUUID());
        return s != null && s.skill.id().equals(id);
    }

    /** The stance spell fired: toggles it (another stance is replaced). Mana is spent by the caller as usual. */
    public static boolean toggle(CastContext c) {
        ServerPlayer p = c.player();
        Stance cur = ACTIVE.get(p.getUUID());
        if (cur != null && cur.skill.id().equals(c.skill().id())) {
            end(p, true);
            return true;
        }
        double drain = net.minecraft.util.GsonHelper.getAsDouble(c.skill().params(), "drain_per_second",
                c.skill().manaCost() * MagicRules.STANCE_DRAIN_FRACTION);
        Stance s = new Stance(c.skill(), drain);
        if (c.skill().id().equals(HAILGUARD)) s.plates = MagicRules.HAILGUARD_PLATES;
        ACTIVE.put(p.getUUID(), s);
        MagicElement el = c.spec().element();
        // The veil goes quiet: no flare (§9f).
        if (!c.skill().id().equals(ManaControl.MANA_VEIL)) {
            p.serverLevel().sendParticles(Fx.rune(el.edge, 1.0F), p.getX(), p.getY() + 1, p.getZ(), 14, 0.5, 0.6, 0.5, 0.05);
        }
        // TODO(sound): our own stance hum per element.
        p.serverLevel().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.8F, 0.8F);
        p.displayClientMessage(Component.translatable("magic.projectzero.stance.on", c.skill().displayName())
                .withStyle(ChatFormatting.AQUA), true);
        return true;
    }

    public static void end(ServerPlayer p, boolean announce) {
        Stance s = ACTIVE.remove(p.getUUID());
        if (s != null && announce) {
            p.displayClientMessage(Component.translatable("magic.projectzero.stance.off", s.skill.displayName())
                    .withStyle(ChatFormatting.GRAY), true);
        }
    }

    public static void clear(ServerPlayer p) {
        ACTIVE.remove(p.getUUID());
    }

    public static void clearAll() {
        ACTIVE.clear();
    }

    public static void tick(ServerPlayer p) {
        Stance s = ACTIVE.get(p.getUUID());
        if (s == null) return;
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        if (!p.isAlive()) {
            end(p, false);
            return;
        }
        if (now % 20 == 0) {
            CastService.Catalyst cat = CastService.catalyst(p);
            if (!cat.free()) {
                PlayerSkills data = SkillService.get(p);
                if (data.rawMana() < s.drainPerSecond) {
                    end(p, true);
                    return;
                }
                data.setMana(data.rawMana() - s.drainPerSecond, SkillService.maxMana(p));
                SkillService.set(p, data);
            }
        }
        if (s.skill.id().equals(FROSTWALK)) tickFrostwalk(p, s, level, now);
        else if (s.skill.id().equals(HAILGUARD)) tickHailguard(p, s, level, now);
        else if (s.skill.id().equals(ManaControl.MANA_VEIL) && now % MagicRules.VEIL_FLICKER_TICKS == 0) {
            // Veil flicker (§4c, §9f): a one-tick glint at the chest that sharp eyes can catch.
            level.sendParticles(Fx.glow(0xFFFFFF, 0.5F), p.getX(), p.getY() + 1.1, p.getZ(), 1, 0, 0, 0, 0);
        }
    }

    // ---- Frostwalk (§6d) ----

    private static void tickFrostwalk(ServerPlayer p, Stance s, ServerLevel level, long now) {
        if (p.onGround() || p.isInWater()) {
            // Vanilla frost-walker rule: water sources with air above turn to frosted ice that melts on its own.
            BlockPos feet = p.blockPosition();
            int r = MagicRules.FROSTWALK_RADIUS;
            BlockState ice = Blocks.FROSTED_ICE.defaultBlockState();
            for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-r, -1, -r), feet.offset(r, -1, r))) {
                if (pos.distToCenterSqr(p.getX(), pos.getY() + 0.5, p.getZ()) > (r + 0.5) * (r + 0.5)) continue;
                if (!level.getBlockState(pos.above()).isAir()) continue;
                BlockState here = level.getBlockState(pos);
                if (here.is(Blocks.WATER) && here.getFluidState().isSource()
                        && ice.canSurvive(level, pos) && level.isUnobstructed(ice, pos, CollisionContext.empty())) {
                    level.setBlockAndUpdate(pos, ice);
                    level.scheduleTick(pos, Blocks.FROSTED_ICE, 60 + p.getRandom().nextInt(60));
                }
            }
        }
        // Frost trail: a step every 4 ticks, chilling enemies who stand on it.
        if (now % 4 == 0 && p.onGround()) {
            BlockPos at = p.blockPosition();
            if (s.trail.isEmpty() || !s.trail.peekLast().pos.equals(at)) s.trail.addLast(new Trail(at, now + MagicRules.FROST_TRAIL_TICKS));
            level.sendParticles(ParticleTypes.SNOWFLAKE, p.getX(), p.getY() + 0.1, p.getZ(), 3, 0.3, 0.02, 0.3, 0.0);
        }
        while (!s.trail.isEmpty() && s.trail.peekFirst().until < now) s.trail.removeFirst();
        if (now % 20 == 10 && !s.trail.isEmpty()) {
            for (Trail t : s.trail) {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(t.pos).inflate(0.2, 0.5, 0.2),
                        e -> MagicDamage.canHit(p, e))) {
                    AilmentService.applyElementalAilment(DamageTag.FROST, e, p);
                }
            }
        }
    }

    // ---- Hailguard (§6d) ----

    private static void tickHailguard(ServerPlayer p, Stance s, ServerLevel level, long now) {
        for (int i = 0; i < s.plateReform.length; i++) {
            if (s.plateReform[i] != 0 && now >= s.plateReform[i]) {
                s.plateReform[i] = 0;
                s.plates = Math.min(MagicRules.HAILGUARD_PLATES, s.plates + 1);
                level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.PLAYERS, 0.6F, 1.7F);
            }
        }
        // The plates orbit the shoulders: one shard sprite per plate, every other tick.
        if (now % 2 == 0) {
            for (int i = 0; i < s.plates; i++) {
                double a = (now * 0.18) + i * (Math.PI * 2 / MagicRules.HAILGUARD_PLATES);
                level.sendParticles(Fx.shard(MagicElement.FROST.edge, 1.0F), p.getX() + Math.cos(a) * 0.9, p.getY() + 1.2,
                        p.getZ() + Math.sin(a) * 0.9, 1, 0, 0, 0, 0);
            }
        }
    }

    /** Hailguard plates take whole hits before the ward and the body (§6d). Returns true if absorbed. */
    public static boolean absorb(ServerPlayer p, LivingAttackEvent event) {
        Stance s = ACTIVE.get(p.getUUID());
        if (s == null || !s.skill.id().equals(HAILGUARD) || s.plates <= 0) return false;
        if (event.getSource().getEntity() == null && event.getSource().getDirectEntity() == null) return false;
        s.plates--;
        long now = p.serverLevel().getGameTime();
        for (int i = 0; i < s.plateReform.length; i++) {
            if (s.plateReform[i] == 0) {
                s.plateReform[i] = now + MagicRules.HAILGUARD_REFORM_TICKS;
                break;
            }
        }
        ServerLevel level = p.serverLevel();
        level.sendParticles(Fx.shard(MagicElement.FROST.edge, 1.3F), p.getX(), p.getY() + 1.1, p.getZ(), 12, 0.4, 0.4, 0.4, 0.2);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.8F, 1.5F);
        if (event.getSource().getEntity() instanceof LivingEntity attacker && MagicDamage.canHit(p, attacker)
                && attacker.distanceToSqr(p) < 16) {
            AilmentService.applyElementalAilment(DamageTag.FROST, attacker, p);
        }
        return true;
    }
}
