package com.projectzero.continent;

import com.projectzero.ProjectZero;
import com.projectzero.affinity.AffinityProfile;
import com.projectzero.affinity.AffinityRules;
import com.projectzero.affinity.DamageTag;
import com.projectzero.worldgen.continent.Continent;
import com.projectzero.worldgen.town.TownSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The hostile traits at work (DESIGN-DOCUMENT §16g, §16k). A trait lies over a whole continent except its towns. The seal
 * of the continent before eases it, as does having awakened there; the continent's own seal lifts it, and so for a while
 * does the right drink.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HostileTraits {
    private HostileTraits() {}

    private static final int EASED = 1, FULL = 2;
    /** Mana Pressure, by strength: regeneration left, and the share of all mana lost a second while more than half full. */
    private static final double[] MANA_REGEN = {1.0, 0.7, 0.35}, MANA_DRAIN = {0.0, 0.0, 0.01};
    /** Thin Air. */
    private static final float[] STAMINA_REGEN = {1.0F, 0.75F, 0.5F}, SPRINT_COST = {1.0F, 1.2F, 1.5F};
    /** The sea of clouds of the third continent lies at 214; above it the air is thin. */
    private static final int THIN_AIR_Y = 214;
    private static final int WARMTH_RADIUS = 5;

    private record State(HostileTrait trait, int strength, boolean cold) {}

    private static final State NONE = new State(HostileTrait.NONE, 0, false);
    private static final Map<UUID, State> STATES = new HashMap<>();

    private static int strength(ServerPlayer p, HostileTrait t) {
        State s = STATES.getOrDefault(p.getUUID(), NONE);
        return s.trait == t ? s.strength : 0;
    }

    public static double manaRegen(ServerPlayer p) { return MANA_REGEN[strength(p, HostileTrait.MANA_PRESSURE)]; }

    /** Mana to take this second. */
    public static double manaDrain(ServerPlayer p, double mana, double max) {
        double share = MANA_DRAIN[strength(p, HostileTrait.MANA_PRESSURE)];
        return share == 0 || mana <= max * 0.5 ? 0 : Math.min(share * max, mana - max * 0.5);
    }

    public static float staminaRegen(ServerPlayer p) { return STAMINA_REGEN[strength(p, HostileTrait.THIN_AIR)]; }
    public static float sprintCost(ServerPlayer p) { return SPRINT_COST[strength(p, HostileTrait.THIN_AIR)]; }

    // ------------------------------------------------------------------ what a continent's monsters resist and fear

    /** Adds the continent's leaning to a creature's own affinities, which win where the two speak of the same thing. */
    public static float lean(LivingEntity target, AffinityProfile own, Set<DamageTag> tags, float mult) {
        Continent c = target instanceof Enemy ? Continent.of(target.level()) : null;
        if (c == null) return mult;
        ContinentRules r = ContinentRules.of(c);
        for (DamageTag t : tags) {
            if (own.weak().contains(t) || own.resist().contains(t) || own.immune().contains(t)) continue;
            if (t == r.resists()) mult -= AffinityRules.RESIST_CUT;
            else if (t == r.fears()) mult += AffinityRules.WEAK_BONUS;
        }
        return Math.max(AffinityRules.MIN_MULT, Math.min(AffinityRules.MAX_MULT, mult));
    }

    // ------------------------------------------------------------------ each tick

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player instanceof ServerPlayer p)) return;
        if (p.tickCount % 10 == 0) {
            State before = STATES.getOrDefault(p.getUUID(), NONE), now = look(p);
            STATES.put(p.getUUID(), now);
            if (before.trait != now.trait && before.trait.effect() != null) p.removeEffect(holder(before.trait));
            if (now.strength > 0 && (p.tickCount % 40 == 0 || before.strength != now.strength || before.trait != now.trait)) show(p, now);
        }
        // vanilla thaws by 2 a tick, so this freezes at 1 a tick, twice as fast in the sea
        if (STATES.getOrDefault(p.getUUID(), NONE).cold && p.canFreeze()) {
            p.setTicksFrozen(Math.min(p.getTicksRequiredToFreeze() + 40, p.getTicksFrozen() + (p.isInWater() ? 4 : 3)));
        }
    }

    private static net.minecraft.core.Holder<MobEffect> holder(HostileTrait t) { return t.effect().getHolder().orElseThrow(); }

    private static void show(ServerPlayer p, State s) {
        MobEffectInstance has = p.getEffect(holder(s.trait));
        if (has != null && has.getAmplifier() > s.strength - 1) p.removeEffect(holder(s.trait));
        p.addEffect(new MobEffectInstance(holder(s.trait), 100, s.strength - 1, true, false, true));
    }

    private static State look(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Continent c = Continent.of(level);
        if (c == null || p.isCreative() || p.isSpectator() || !p.isAlive() || !level.getGameRules().getBoolean(ContinentRules.RULE_HOSTILE_LANDS)) return NONE;
        ContinentRules r = ContinentRules.of(c);
        HostileTrait t = r.trait();
        if (t == HostileTrait.NONE || p.hasEffect(t.ward().getHolder().orElseThrow()) || ContinentProgress.hasSeal(p, c.number())) return NONE;
        if (t == HostileTrait.THIN_AIR && p.getY() < THIN_AIR_Y) return NONE;
        if (inTown(level, p)) return NONE;
        int strength = ContinentProgress.hasSeal(p, c.number() - 1) || ContinentProgress.start(p) == c.number() ? EASED : FULL;
        return new State(t, strength, t == HostileTrait.BITTER_COLD && cold(level, p, strength));
    }

    private static boolean inTown(ServerLevel level, ServerPlayer p) {
        TownSavedData.TownRecord t = TownSavedData.get(level).findNearest(p.blockPosition());
        if (t == null) return false;
        double dx = t.center().getX() - p.getX(), dz = t.center().getZ() - p.getZ();
        return dx * dx + dz * dz <= (double) t.radius() * t.radius();
    }

    /** Out in the open at night, in a storm, on frozen ground or in the sea; eased, only in a storm or the sea. */
    private static boolean cold(ServerLevel level, ServerPlayer p, int strength) {
        BlockPos at = p.blockPosition();
        boolean sea = p.isEyeInFluid(FluidTags.WATER) || p.isInWater();
        if (!sea && level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) > at.getY() + 1) return false;
        boolean bites = sea || level.isRaining()
                || strength == FULL && (level.isNight() || level.getBiome(at).value().coldEnoughToSnow(at));
        return bites && !nearWarmth(level, at);
    }

    private static boolean nearWarmth(ServerLevel level, BlockPos center) {
        for (BlockPos q : BlockPos.betweenClosed(center.offset(-WARMTH_RADIUS, -3, -WARMTH_RADIUS), center.offset(WARMTH_RADIUS, 3, WARMTH_RADIUS))) {
            BlockState st = level.getBlockState(q);
            if (st.isAir()) continue;
            if (st.is(net.minecraft.tags.BlockTags.FIRE) || st.getFluidState().is(FluidTags.LAVA) || CampfireBlock.isLitCampfire(st)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ coming and going

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) ContinentProgress.onLogin(p);
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        Continent c = event.getEntity() instanceof ServerPlayer p ? Continent.of(p.level()) : null;
        if (c != null) ContinentProgress.onArrive((ServerPlayer) event.getEntity(), c);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) ContinentProgress.sync(p);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) { STATES.remove(event.getEntity().getUUID()); }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        STATES.clear();
        BossLock.clear();
    }
}
