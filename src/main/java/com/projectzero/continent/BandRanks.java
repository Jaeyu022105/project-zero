package com.projectzero.continent;

import com.projectzero.ProjectZero;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateRules;
import com.projectzero.gates.MobScaling;
import com.projectzero.mobs.WildRanks;
import com.projectzero.worldgen.continent.Continent;
import com.projectzero.worldgen.town.TownSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

/** Gates and wild monsters of a continent roll their rank inside its level band (DESIGN-DOCUMENT §16g, §16k). */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BandRanks {
    private BandRanks() {}

    /** Set on monsters that came with the land rather than from a gate, a lair or a summoner, until they are ranked. */
    private static final String WILD = "pz_band_wild";

    private static @Nullable ContinentRules bandOf(Level level) {
        Continent c = Continent.of(level);
        return c == null || !(level instanceof ServerLevel s) || !s.getGameRules().getBoolean(ContinentRules.RULE_HOSTILE_LANDS)
                ? null : ContinentRules.of(c);
    }

    /** Distance from the edge of the nearest frontier town, or infinity. */
    private static double fromTown(ServerLevel level, double x, double z) {
        double best = Double.POSITIVE_INFINITY;
        for (TownSavedData.TownRecord t : TownSavedData.get(level).all()) {
            if (t.tier() != 1) continue;
            double dx = x - t.center().getX(), dz = z - t.center().getZ();
            best = Math.min(best, Math.sqrt(dx * dx + dz * dz) - t.radius());
        }
        return Math.max(0, best);
    }

    private static GateRank cap(ContinentRules r, ServerLevel level, double x, double z) {
        return r == ContinentRules.ONE ? GateRank.S : ContinentRules.ringCap(fromTown(level, x, z));
    }

    /** {@code shift} is the biome and town shift of §23b; the town's share counts only where the ring does not do its work. */
    public static GateRank gate(ServerLevel level, BlockPos pos, RandomSource random, int shift) {
        ContinentRules r = bandOf(level);
        if (r == null) return GateRules.randomRank(random, shift);
        GateRank rank = GateRules.shiftRank(r.gateRank(random), shift), cap = cap(r, level, pos.getX(), pos.getZ());
        return rank.ordinal() > cap.ordinal() ? cap : rank;
    }

    /** The odds of {@link #gate} in percent, E to S. */
    public static int[] gateOdds(ServerLevel level, BlockPos pos, int shift) {
        ContinentRules r = bandOf(level);
        if (r == null) return GateRules.shiftedRankWeights(shift);
        int[] in = r.gateWeights(), out = new int[in.length];
        int cap = cap(r, level, pos.getX(), pos.getZ()).ordinal();
        for (int i = 0; i < in.length; i++) out[Math.min(cap, Math.max(0, Math.min(in.length - 1, i + shift)))] += in[i];
        return out;
    }

    /** Gates that come with the terrain. World generation has no towns to ask, so only the band counts. */
    public static GateRank worldgenGate(@Nullable Continent continent, RandomSource random) {
        return continent == null ? GateRules.randomRank(random) : ContinentRules.of(continent).gateRank(random);
    }

    // ------------------------------------------------------------------ wild monsters

    @SubscribeEvent
    public static void onFinalizeSpawn(MobSpawnEvent.FinalizeSpawn event) {
        Mob mob = event.getEntity();
        MobSpawnType why = event.getSpawnType();
        if (why != MobSpawnType.NATURAL && why != MobSpawnType.CHUNK_GENERATION && why != MobSpawnType.PATROL
                && why != MobSpawnType.STRUCTURE && why != MobSpawnType.SPAWNER && why != MobSpawnType.REINFORCEMENT) return;
        if (Continent.of(event.getLevel().getLevel()) == null || !(mob instanceof Enemy)) return;
        mob.getPersistentData().putBoolean(WILD, true);
    }

    /** Before {@link WildRanks}, which gives a creature its fixed rank; on the harder continents the band goes first. */
    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof LivingEntity mob) || !(mob instanceof Enemy)) return;
        CompoundTag data = mob.getPersistentData();
        boolean wild = data.getBoolean(WILD) || !event.loadedFromDisk() && !MobScaling.isScaled(mob) && !mob.hasCustomName() && WildRanks.has(mob.getType());
        if (!wild) return;
        data.remove(WILD);
        ContinentRules r = bandOf(level);
        if (r == null || mob.getType().is(Tags.EntityTypes.BOSSES) || ContinentRules.ofBoss(mob.getType()) != null) return;
        if (data.getBoolean(MobScaling.GATE_MONSTER_KEY) || data.getBoolean(MobScaling.GATE_BOSS_KEY)) return;
        if (mob.hasCustomName() && !MobScaling.isScaled(mob)) return;
        GateRank rank = r.wildRank(mob.getRandom());
        if (rank == null) return;
        GateRank cap = cap(r, level, mob.getX(), mob.getZ());
        if (rank.ordinal() > cap.ordinal()) MobScaling.apply(mob, cap, cap.randomLevel(mob.getRandom()));
        else MobScaling.apply(mob, rank, r.level(rank, mob.getRandom()));
    }
}
