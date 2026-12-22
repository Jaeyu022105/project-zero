package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.config.ClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Spray at the foot of every waterfall (DESIGN-DOCUMENT §32g and §35): white mist rolls out low over the pool and drops
 * splash where the water lands. A taller fall throws more. Works on any fall, ours or vanilla's.
 *
 * <p>Client only. A few random columns near you are checked each tick, and the feet found are remembered until
 * they are out of range or the water is gone, so the cost stays flat however many falls are about.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class WaterfallMist {
    private WaterfallMist() {}

    private static final int RADIUS = 40, UP = 24, DOWN = 32, PROBES = 10, MAX_FEET = 96;
    /** A fall shorter than this is a trickle over a step: no mist. */
    private static final int MIN_FALL = 4, TALL_FALL = 20;

    /** Foot of each fall found (the lowest open-sided water block) and how far the water drops to it. */
    private static final Map<BlockPos, Integer> FEET = new LinkedHashMap<>();
    private static ClientLevel feetLevel;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level != feetLevel) {
            FEET.clear();
            feetLevel = level;
        }
        if (level == null || mc.player == null || mc.isPaused() || !ClientConfig.WATERFALL_MIST.get()) return;
        ParticleStatus status = mc.options.particles().get();
        if (status == ParticleStatus.MINIMAL) return;
        RandomSource r = level.random;
        BlockPos at = mc.player.blockPosition();

        for (int i = 0; i < PROBES && FEET.size() < MAX_FEET; i++) {
            probe(level, at, at.getX() + r.nextInt(RADIUS * 2 + 1) - RADIUS, at.getZ() + r.nextInt(RADIUS * 2 + 1) - RADIUS);
        }
        // One foot in four puffs each tick; far fewer on the Decreased setting.
        float chance = status == ParticleStatus.DECREASED ? 0.08F : 0.25F;
        for (Iterator<Map.Entry<BlockPos, Integer>> it = FEET.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<BlockPos, Integer> e = it.next();
            BlockPos foot = e.getKey();
            if (foot.distSqr(at) > (RADIUS + 16) * (RADIUS + 16) || !open(level, foot)) {
                it.remove();
                continue;
            }
            if (r.nextFloat() < chance) puff(level, foot, e.getValue(), r);
        }
    }

    /** Looks down one column for the foot of a fall: a run of open-sided water ending on a pool or the ground. */
    private static void probe(ClientLevel level, BlockPos at, int x, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, at.getY() + UP, z);
        if (!level.isLoaded(p)) return;
        int run = 0;
        for (int y = at.getY() + UP; y >= at.getY() - DOWN; y--) {
            p.setY(y);
            if (open(level, p)) {
                run++;
                continue;
            }
            if (run >= MIN_FALL) {
                FEET.put(new BlockPos(x, y + 1, z), run);
                return;
            }
            run = 0;
        }
    }

    /** Water with air at one of its sides. */
    private static boolean open(ClientLevel level, BlockPos p) {
        if (!level.getFluidState(p).is(FluidTags.WATER)) return false;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (level.getBlockState(p.relative(d)).isAir()) return true;
        }
        return false;
    }

    private static void puff(ClientLevel level, BlockPos foot, int fall, RandomSource r) {
        float force = Math.min(fall, TALL_FALL) / (float) TALL_FALL;
        int n = 1 + (int) (force * 3);
        for (int i = 0; i < n; i++) {
            double ang = r.nextDouble() * Math.PI * 2, out = 0.6 + r.nextDouble() * (0.6 + force);
            double cos = Math.cos(ang), sin = Math.sin(ang);
            double x = foot.getX() + 0.5 + cos * out, y = foot.getY() + 0.2 + r.nextDouble() * 0.5, z = foot.getZ() + 0.5 + sin * out;
            if (!level.getBlockState(BlockPos.containing(x, y, z)).isAir()) continue;   // not inside the rock behind
            double speed = 0.03 + force * 0.09 * r.nextDouble();
            level.addParticle(ParticleTypes.CLOUD, x, y, z, cos * speed, 0.01 + force * 0.03 * r.nextDouble(), sin * speed);
        }
        for (int i = 0; i < 2; i++) {
            level.addParticle(ParticleTypes.SPLASH, foot.getX() + r.nextDouble() * 2 - 0.5, foot.getY() + 0.1,
                    foot.getZ() + r.nextDouble() * 2 - 0.5, 0, 0.1, 0);
        }
    }
}
