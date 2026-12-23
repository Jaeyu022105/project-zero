package com.projectzero.den;

import com.projectzero.gates.DungeonSavedData;
import com.projectzero.gates.GateDungeonArena;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateRules;
import com.projectzero.gates.GateService;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** For den blocks that need to know which gate they stand in: its rank, and monsters that belong to it. */
public final class DenGates {
    private DenGates() {}

    /** The gate around {@code pos}, or null outside the dungeon dimension. */
    public static @Nullable DungeonSavedData.DungeonRecord record(ServerLevel level, BlockPos pos) {
        if (!level.dimension().equals(GateService.DUNGEON)) return null;
        return DungeonSavedData.get(level).record(Math.round(pos.getX() / (float) GateRules.DUNGEON_SLOT_STRIDE));
    }

    /** The rank of the gate around {@code pos}; {@code outside} when there is none. */
    public static GateRank rankAt(ServerLevel level, BlockPos pos, GateRank outside) {
        var record = record(level, pos);
        return record == null ? outside : record.rank;
    }

    /** Lets a monster of {@code type} loose on {@code prey}. Inside a gate it belongs to that gate. */
    public static @Nullable Mob release(ServerLevel level, BlockPos pos, EntityType<? extends Mob> type, Vec3 at, @Nullable LivingEntity prey) {
        var record = record(level, pos);
        Mob mob = record == null ? null
                : GateDungeonArena.createGateMonsterOfType(level, record.slot, record.rank, record.surges, type, at, level.random);
        if (mob == null) {
            mob = type.create(level);
            if (mob == null) return null;
            mob.moveTo(at.x, at.y, at.z, level.random.nextFloat() * 360, 0);
        }
        mob.setTarget(prey);
        level.addFreshEntity(mob);
        return mob;
    }
}
