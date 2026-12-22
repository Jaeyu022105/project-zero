package com.projectzero.gates.hidden;

import com.projectzero.gates.GateRank;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

/**
 * Rules, roll chances, geometry dimensions, and trial tuning for Hidden Dungeons
 * (DESIGN-DOCUMENT.md §9, ROADMAP items 9 & 28).
 */
public final class HiddenDungeonRules {
    private HiddenDungeonRules() {}

    /** Enables hidden sections rolling behind gate dungeon boss caverns (default true). */
    public static GameRules.Key<GameRules.BooleanValue> RULE_HIDDEN_DUNGEONS;

    public static void init() {
        if (RULE_HIDDEN_DUNGEONS == null) {
            RULE_HIDDEN_DUNGEONS = GameRules.register(
                    "projectzero:hiddenDungeons",
                    GameRules.Category.MISC,
                    GameRules.BooleanValue.create(true));
        }
    }

    // ---- Hidden section roll & overworld ruin seal constants ----
    /** Rank jump for overworld Hidden Seal ruins (+2 ranks, capped at S). */
    public static final int DOUBLE_DUNGEON_RANK_BOOST = 2;
    /** Mana Crystal Shards needed to unseal a dormant overworld ruin Hidden Seal. */
    public static final int OVERWORLD_SEAL_SHARD_COST = 3;
    /** Extra surge bonus inside overworld Hidden Seal dungeons. */
    public static final int HIDDEN_DUNGEON_SURGE_BONUS = 2;

    /**
     * Rank of the hidden dungeon behind an overworld ruin's seal: C 60%, B 30%, A 10%. The ruins are rare and far
     * apart, so the door is worth coming back for with a stronger party.
     */
    public static GateRank ruinSealRank(RandomSource random) {
        double r = random.nextDouble();
        return r < 0.60 ? GateRank.C : r < 0.90 ? GateRank.B : GateRank.A;
    }

    /**
     * Roll chance when a gate dungeon is built that a physical hidden section generates behind
     * the Great Stone Door in the boss cavern (~2% at E rising to ~10% at S).
     */
    public static double hiddenSectionChance(GateRank rank) {
        return switch (rank) {
            case E -> 0.02;
            case D -> 0.035;
            case C -> 0.05;
            case B -> 0.07;
            case A -> 0.085;
            case S -> 0.10;
        };
    }

    /** Alias kept for compatibility with overworld seal helpers. */
    public static double doubleDungeonChance(GateRank rank) {
        return hiddenSectionChance(rank);
    }

    public static GateRank boostedRank(GateRank base) {
        GateRank[] vals = GateRank.values();
        return vals[Math.min(vals.length - 1, base.ordinal() + DOUBLE_DUNGEON_RANK_BOOST)];
    }

    // ---- Physical layout & Great Stone Door constants ----
    public static final int DOOR_WIDTH = 6;
    public static final int DOOR_HEIGHT = 8;
    public static final int DOOR_OPEN_TICKS = 80;
    public static final int DOOR_SEAL_GRACE_TICKS = 100;

    public static final int PASSAGE_LENGTH = 12;
    public static final int PASSAGE_DROP = 4;
    public static final int CORRIDOR_LENGTH = 8;
    public static final int ROOM_HALF_WIDTH = 7;
    public static final int ROOM_HEIGHT = 9;
    public static final int TRIAL_LENGTH = 30;
    public static final int TRIAL_HALF_WIDTH = 11;
    public static final int TRIAL_HEIGHT = 13;

    // ---- Rule room tuning ----
    /** Minimum view-cone dot product for a player to count as watching a Stone Statue. */
    public static final double STATUE_WATCH_DOT = 0.42;
    public static final double STATUE_MOVE_SPEED = 0.40;
    public static final float STATUE_STRIKE_DAMAGE = 9.0F;
    public static final int STATUE_STRIKE_COOLDOWN = 24;

    /** Horizontal speed threshold above which walking counts as disturbing the Still Water Gallery. */
    public static final double STILL_WATER_MAX_WALK_SPEED = 0.25;
    public static final float STILL_WATER_BOLT_DAMAGE = 6.0F;
    public static final int STILL_WATER_FIRE_COOLDOWN = 18;

    /** Continuous ticks all living players in The Low Arch must crouch facing the arch (3 seconds). */
    public static final int LOW_ARCH_CROUCH_TICKS = 60;
    public static final double LOW_ARCH_FACE_DOT = 0.50;
    public static final double LOW_ARCH_KNOCKBACK = 1.4;

    // ---- Trial Warden & breakable seals ----
    public static final float WARDEN_SCALE = 2.25F;
    public static final float WARDEN_WIDTH = 1.4F * WARDEN_SCALE;
    /** The Warden is a hunched knuckle-walking construct (kin model built at 1.35 blocks), so the hitbox is
     *  ~3 blocks tall, not the 6 a standing giant would need: its seals sit at 1.3 and 2.0 blocks. */
    public static final float WARDEN_HEIGHT = 1.35F * WARDEN_SCALE;
    public static final double WARDEN_BASE_HEALTH = 140.0;
    public static final double WARDEN_BASE_ATTACK = 8.0;
    public static final float WARDEN_SEAL_HP = 26.0F;
    public static final int WARDEN_SEAL_STAGGER_TICKS = 50;

    // ---- Overworld Hidden Seal placement helper ----
    public static final int SEAL_SEARCH_RADIUS = 8;
    public static final int SEAL_PREFERRED_DISTANCE = 4;

    public static @Nullable BlockPos findSealSpot(ServerLevel level, BlockPos center) {
        BlockPos best = null;
        double bestScore = Double.MAX_VALUE;
        int r = SEAL_SEARCH_RADIUS;
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-r, -3, -r), center.offset(r, 3, r))) {
            double horiz = Math.sqrt(p.distSqr(new BlockPos(center.getX(), p.getY(), center.getZ())));
            if (horiz < 2.0 || horiz > r) continue;
            if (!level.getBlockState(p).isAir()) continue;
            if (!level.getBlockState(p.above()).isAir() || !level.getBlockState(p.above(2)).isAir()) continue;
            var floor = level.getBlockState(p.below());
            if (!floor.isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP)) continue;
            if (floor.is(Blocks.LAVA) || floor.is(Blocks.MAGMA_BLOCK)) continue;
            double score = Math.abs(horiz - SEAL_PREFERRED_DISTANCE) + Math.abs(p.getY() - center.getY()) * 0.5;
            if (score < bestScore) {
                bestScore = score;
                best = p.immutable();
            }
        }
        return best;
    }
}
