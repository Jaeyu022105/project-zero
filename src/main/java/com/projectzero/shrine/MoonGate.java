package com.projectzero.shrine;

import com.projectzero.ProjectZero;
import com.projectzero.lairs.LairHeartBlockEntity;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The way from the Moon Gate pond to the fox shrine: the moon's reflection, on a clear night (DESIGN-DOCUMENT §28d). */
public final class MoonGate {
    private MoonGate() {}

    private static final ResourceKey<Structure> SHRINE = ResourceKey.create(Registries.STRUCTURE, ProjectZero.id("fox_shrine"));
    private static final Map<Long, BlockPos> FOUND = new HashMap<>();
    private static final Map<UUID, Long> NEXT = new HashMap<>();

    static void clear() {
        FOUND.clear();
        NEXT.clear();
    }

    /** A night with a moon and no rain. The client calls this as well. */
    public static boolean shining(Level level, BlockPos pos) {
        long t = level.getDayTime() % 24000;
        return t > 13200 && t < 22800 && !level.isRaining() && level.getMoonBrightness() > 0.05F && level.canSeeSky(pos.above());
    }

    public static void step(ServerLevel level, BlockPos pos, ServerPlayer p) {
        long now = level.getGameTime();
        if (now < NEXT.getOrDefault(p.getUUID(), 0L)) return;
        NEXT.put(p.getUUID(), now + 100);
        if (!shining(level, pos)) {
            p.displayClientMessage(Component.translatable("message.projectzero.moon_gate.dark"), true);
            return;
        }
        long key = new ChunkPos(pos).toLong();
        BlockPos to = FOUND.containsKey(key) ? FOUND.get(key) : find(level, pos);
        FOUND.put(key, to);
        if (to == null) {
            SystemNotices.system(p, NoticeType.STORY, Component.translatable("message.projectzero.moon_gate.nowhere"));
            return;
        }
        level.playSound(null, pos, SoundEvents.AMBIENT_UNDERWATER_ENTER, SoundSource.PLAYERS, 1.2F, 0.7F);
        p.stopRiding();
        p.teleportTo(level, to.getX() + 0.5, to.getY(), to.getZ() + 0.5, p.getYRot(), 0);
        p.fallDistance = 0;
        level.playSound(null, to, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.4F, 0.6F);
        SystemNotices.system(p, NoticeType.STORY, Component.translatable("message.projectzero.moon_gate.through"));
    }

    private static @Nullable BlockPos find(ServerLevel level, BlockPos from) {
        var holder = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(SHRINE).orElse(null);
        if (holder == null) return null;
        var hit = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(holder), from, ShrineRules.MOON_SEARCH_CHUNKS, false);
        if (hit == null) return null;
        ChunkPos mid = new ChunkPos(hit.getFirst());
        for (int r = 0; r <= 5; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
            for (BlockEntity be : level.getChunk(mid.x + dx, mid.z + dz).getBlockEntities().values()) {
                if (be instanceof LairHeartBlockEntity) return landing(level, be.getBlockPos());
            }
        }
        return landing(level, hit.getFirst().atY(level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, hit.getFirst().getX(), hit.getFirst().getZ())));
    }

    /** Dry, open footing some way in front of the fox's own place. */
    private static BlockPos landing(ServerLevel level, BlockPos heart) {
        for (int r : new int[]{16, 14, 18, 12, 20, 10, 24, 8}) for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8;
            int x = heart.getX() + (int) Math.round(Math.cos(a) * r), z = heart.getZ() + (int) Math.round(Math.sin(a) * r);
            for (int dy = 5; dy >= -6; dy--) {
                BlockPos p = new BlockPos(x, heart.getY() + dy, z);
                if (level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP) && level.getFluidState(p).isEmpty()
                        && level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()) return p;
            }
        }
        return heart.above(2);
    }
}
