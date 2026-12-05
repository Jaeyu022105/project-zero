package com.projectzero.gates;

import com.projectzero.ProjectZero;
import com.projectzero.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Locks and unlocks a dungeon boss cavern's entrance tunnel with {@code projectzero:rift_seal} blocks
 * and persists the sealed coordinates in {@link DungeonSavedData} so crashes/restarts never leave
 * stale barriers behind (DESIGN-DOCUMENT.md §10).
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BossArenaLockService {
    private BossArenaLockService() {}

    /**
     * Seals the tunnel mouth into the boss cavern of dungeon {@code slot}.
     * No-op if already sealed, if {@code dungeonLevel} is not the dungeon dimension, or if it is a sea gate.
     */
    public static boolean lockArena(ServerLevel dungeonLevel, int slot) {
        if (!dungeonLevel.dimension().equals(GateService.DUNGEON)) return false;
        DungeonSavedData data = DungeonSavedData.get(dungeonLevel);
        DungeonSavedData.DungeonRecord rec = data.record(slot);
        if (rec == null || rec.cleared || rec.sea) return false;
        if (!rec.sealedBlocks.isEmpty()) return false;

        List<BlockPos> candidates = GateDungeonArena.bossTunnelMouthPositions(slot, rec.size, rec.sea);
        if (candidates.isEmpty()) return false;

        // Never seal a block a player is standing in: they would suffocate inside the plug.
        // Wait (the Sentinel retries every few ticks) until the tunnel mouth is clear.
        for (net.minecraft.server.level.ServerPlayer player : dungeonLevel.players()) {
            net.minecraft.world.phys.AABB box = player.getBoundingBox();
            for (BlockPos pos : candidates) {
                if (box.intersects(new net.minecraft.world.phys.AABB(pos))) return false;
            }
        }

        BlockState seal = ModBlocks.RIFT_SEAL.get().defaultBlockState();
        List<BlockPos> placed = new ArrayList<>();
        for (BlockPos pos : candidates) {
            if (dungeonLevel.getBlockState(pos).isAir()) {
                dungeonLevel.setBlock(pos, seal, 3);
                placed.add(pos.immutable());
            }
        }
        if (placed.isEmpty()) return false;

        data.setSealedBlocks(slot, placed);
        BlockPos mid = placed.get(placed.size() / 2);
        dungeonLevel.playSound(null, mid.getX() + 0.5, mid.getY() + 0.5, mid.getZ() + 0.5,
                SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.BLOCKS, 1.0F, 0.7F);
        return true;
    }

    /** Removes every recorded {@code rift_seal} block for dungeon {@code slot}. */
    public static boolean unlockArena(ServerLevel dungeonLevel, int slot) {
        if (!dungeonLevel.dimension().equals(GateService.DUNGEON)) return false;
        DungeonSavedData data = DungeonSavedData.get(dungeonLevel);
        DungeonSavedData.DungeonRecord rec = data.record(slot);
        if (rec == null || rec.sealedBlocks.isEmpty()) return false;

        BlockPos mid = rec.sealedBlocks.get(rec.sealedBlocks.size() / 2);
        for (BlockPos pos : rec.sealedBlocks) {
            if (dungeonLevel.getBlockState(pos).is(ModBlocks.RIFT_SEAL.get())) {
                dungeonLevel.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
        }
        data.clearSealedBlocks(slot);
        dungeonLevel.playSound(null, mid.getX() + 0.5, mid.getY() + 0.5, mid.getZ() + 0.5,
                SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.9F, 0.85F);
        return true;
    }

    public static boolean isLocked(ServerLevel dungeonLevel, int slot) {
        if (!dungeonLevel.dimension().equals(GateService.DUNGEON)) return false;
        DungeonSavedData.DungeonRecord rec = DungeonSavedData.get(dungeonLevel).record(slot);
        return rec != null && !rec.sealedBlocks.isEmpty();
    }

    /** Clears any stale seals left over from a cleared dungeon on server startup. */
    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        ServerLevel dungeonLevel = server.getLevel(GateService.DUNGEON);
        if (dungeonLevel == null) return;
        DungeonSavedData data = DungeonSavedData.get(dungeonLevel);
        int clearedCount = 0;
        for (DungeonSavedData.DungeonRecord rec : data.records()) {
            if (rec.cleared && !rec.sealedBlocks.isEmpty()) {
                for (BlockPos pos : rec.sealedBlocks) {
                    if (dungeonLevel.getBlockState(pos).is(ModBlocks.RIFT_SEAL.get())) {
                        dungeonLevel.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
                data.clearSealedBlocks(rec.slot);
                clearedCount++;
            }
        }
        if (clearedCount > 0) {
            ProjectZero.LOGGER.info("Cleared stale boss arena seals for {} cleared dungeon(s)", clearedCount);
        }
    }
}
