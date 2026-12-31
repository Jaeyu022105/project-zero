package com.projectzero.gates.red;

import com.projectzero.instance.InstanceRules;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The survival hazards a red world's JSON can ask for (§9), on the gate's own inside clock (never level.isNight()):
 * {@code chill} (cold nights: a roof or a fire helps), {@code frost} (snowfields: only fire or lava helps, a roof does
 * not) and {@code heat} (a burning day: shade, night or water helps). A world with a hazard of its own (the Quiet
 * After's fade, the Underside's searchlights) names it in the JSON for the clock and runs it itself.
 */
public final class RedHazards {
    private RedHazards() {}

    /** How far each hunter has been cooked, 0 to 1. */
    private static final Map<UUID, Float> HEAT = new ConcurrentHashMap<>();

    /** Ticks in the open sun, at strength 1, before heat starts to wound. */
    private static final float HEAT_TICKS = 1200F;

    public static float exposure(ServerPlayer p) { return HEAT.getOrDefault(p.getUUID(), 0F); }

    public static void forget(UUID id) { HEAT.remove(id); }

    static void clear() { HEAT.clear(); }

    static void tick(ServerLevel level, RedGateSavedData.RedGateRecord rec, RedWorldDefinition def, List<ServerPlayer> players) {
        RedWorldDefinition.HazardSpec hazard = def.hazard();
        if (hazard == null || hazard.strength() <= 0.0F || "none".equals(hazard.type())) return;
        boolean night = RedTimeDilation.isInsideNight(rec.insideTicks);
        boolean active = switch (hazard.active()) {
            case "always" -> true;
            case "day" -> !night;
            default -> night;
        };
        switch (hazard.type()) {
            case "chill" -> { if (active) chill(level, rec, hazard.strength(), true, players); }
            case "frost" -> { if (active) chill(level, rec, hazard.strength() * (night ? 2F : 1F), false, players); }
            case "heat" -> heat(level, rec, active ? hazard.strength() : 0F, players);
            default -> {}
        }
    }

    /** The sun fills the gauge; past half you tire faster, near the top you stagger, and full it wounds. */
    private static void heat(ServerLevel level, RedGateSavedData.RedGateRecord rec, float strength, List<ServerPlayer> players) {
        if (level.getGameTime() % 10 != 0) return;
        int ceilY = rec.regionOrigin().getY() + InstanceRules.RED_WORLD_CEILING_OFFSET;
        for (ServerPlayer sp : players) {
            if (sp.isCreative() || sp.isSpectator() || !sp.isAlive()) {
                HEAT.remove(sp.getUUID());
                continue;
            }
            float h = exposure(sp);
            boolean wet = sp.isInWaterRainOrBubble() || level.getFluidState(sp.blockPosition().below()).is(FluidTags.WATER);
            boolean cooled = strength <= 0F || wet || sp.hasEffect(MobEffects.FIRE_RESISTANCE) || hasOverheadShelter(level, sp.blockPosition(), ceilY);
            h = cooled ? Math.max(0F, h - (wet ? 0.05F : 0.02F)) : Math.min(1F, h + 10F / HEAT_TICKS * strength * (sp.isSprinting() ? 1.6F : 1F));
            HEAT.put(sp.getUUID(), h);
            if (cooled) continue;
            if (h > 0.5F) sp.causeFoodExhaustion(0.12F * h);
            if (h > 0.8F) sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0, true, false, true));
            if (h >= 1F && level.getGameTime() % 40 == 0) sp.hurt(sp.damageSources().dryOut(), 2F);
        }
    }

    private static void chill(ServerLevel redLevel, RedGateSavedData.RedGateRecord rec,
                                        float strength, boolean roofHelps, List<ServerPlayer> players) {
        int ceilY = rec.regionOrigin().getY() + InstanceRules.RED_WORLD_CEILING_OFFSET;
        for (ServerPlayer sp : players) {
            if (sp.isCreative() || sp.isSpectator() || !sp.isAlive()) continue;
            BlockPos pos = sp.blockPosition();
            if (roofHelps && hasOverheadShelter(redLevel, pos, ceilY)) continue;
            if (isNearWarmth(redLevel, pos, RedGateRules.CHILL_WARMTH_RADIUS)) continue;

            // Vanilla LivingEntity.aiStep() reduces ticksFrozen by 2/tick when not in powder snow.
            // Adding +3/tick outdoors gives net +1/tick (~7s to freeze); in water +4/tick gives net +2/tick (2x speed).
            int netGain = Math.max(1, Math.round(strength));
            if (sp.isInWater()) netGain *= 2;
            int added = 2 + netGain;
            int cap = sp.getTicksRequiredToFreeze() + 40;
            sp.setTicksFrozen(Math.min(cap, sp.getTicksFrozen() + added));
        }
    }

    /**
     * Checks whether solid shelter sits above the hunter, ignoring the invisible {@code BARRIER}
     * instance ceiling cap at {@code ceilY} (which would otherwise falsely block {@code canSeeSky}).
     */
    private static boolean hasOverheadShelter(ServerLevel level, BlockPos feetPos, int ceilY) {
        int maxScan = Math.min(feetPos.getY() + 28, ceilY - 1);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(feetPos.getX(), feetPos.getY() + 2, feetPos.getZ());
        for (int y = feetPos.getY() + 2; y <= maxScan; y++) {
            m.setY(y);
            BlockState st = level.getBlockState(m);
            if (st.isAir() || st.is(Blocks.BARRIER)) continue;
            if (st.blocksMotion()) return true;
        }
        return false;
    }

    private static boolean isNearWarmth(ServerLevel level, BlockPos center, int radius) {
        int r2 = radius * radius;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > r2) continue;
                for (int dy = -3; dy <= 3; dy++) {
                    m.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    BlockState st = level.getBlockState(m);
                    if (st.is(Blocks.FIRE) || st.is(Blocks.SOUL_FIRE) || st.is(Blocks.LAVA)
                            || st.getFluidState().is(Fluids.LAVA) || st.getFluidState().is(Fluids.FLOWING_LAVA)) {
                        return true;
                    }
                    if (st.getBlock() instanceof CampfireBlock && st.getValue(CampfireBlock.LIT)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
