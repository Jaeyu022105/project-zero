package com.projectzero.gates.hidden.rules;

import com.projectzero.combat.enemy.SlingStoneEntity;
import com.projectzero.gates.hidden.HiddenDungeonRules;
import com.projectzero.gates.hidden.HiddenDungeonSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rule Room 2: **Still Water Gallery** (`still_water`, DESIGN-DOCUMENT.md §9).
 * A thin sheet of water covers the floor. Walking calmly is safe; sprinting or jumping creates
 * ripples that wake recessed wall sentinels, firing fast projectiles at the ripple source (per player).
 */
public final class StillWaterRoom implements HiddenRuleRoom {
    public static final String ID = "still_water";

    private static final Map<UUID, Long> LAST_FIRED = new ConcurrentHashMap<>();
    private static final Map<UUID, Vec3> LAST_POS = new ConcurrentHashMap<>();

    public static void clearCaches() {
        LAST_FIRED.clear();
        LAST_POS.clear();
    }

    @Override
    public String id() { return ID; }

    @Override
    public String crypticLineKey() { return "hidden.projectzero.room.still_water.cryptic"; }

    @Override
    public int length() { return 28; }

    /** TODO(claude-art): restyle Still Water Gallery curbs, shallow basin, and sentinel wall sconces. */
    @Override
    public void buildInterior(ServerLevel level, BlockPos entryFloor, int halfWidth, int height, boolean kneelingCourt) {
        int cx = entryFloor.getX();
        int fy = entryFloor.getY();
        int z0 = entryFloor.getZ();
        int len = length();
        BlockState curb = kneelingCourt ? Blocks.POLISHED_DIORITE.defaultBlockState() : Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState basinFloor = kneelingCourt ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        BlockState sentinelBlock = Blocks.CHISELED_DEEPSLATE.defaultBlockState();

        // Shallow 1-block sunken water basin running down the entire gallery (leaving 2-block dry threshold each end).
        for (int dz = 2; dz < len - 2; dz++) {
            for (int dx = -(halfWidth - 1); dx <= halfWidth - 1; dx++) {
                level.setBlock(new BlockPos(cx + dx, fy - 1, z0 + dz), basinFloor, 2);
                level.setBlock(new BlockPos(cx + dx, fy, z0 + dz), Blocks.WATER.defaultBlockState(), 2);
            }
        }
        // Dry entry and exit stone steps
        for (int dz : new int[]{0, 1, len - 2, len - 1}) {
            for (int dx = -(halfWidth - 1); dx <= halfWidth - 1; dx++) {
                level.setBlock(new BlockPos(cx + dx, fy, z0 + dz), curb, 2);
            }
        }
        // Wall sentinel sconces along both walls every 6 blocks
        for (int dz = 5; dz < len - 3; dz += 6) {
            for (int side : new int[]{-1, 1}) {
                int wx = cx + side * halfWidth;
                level.setBlock(new BlockPos(wx, fy + 3, z0 + dz), sentinelBlock, 2);
                level.setBlock(new BlockPos(wx, fy + 4, z0 + dz), Blocks.SOUL_LANTERN.defaultBlockState(), 2);
            }
        }
    }

    @Override
    public void tick(ServerLevel level, HiddenDungeonSavedData.HiddenSection section,
                     HiddenDungeonSavedData.RoomInstance room, List<ServerPlayer> playersInside) {
        long now = level.getGameTime();
        for (ServerPlayer player : playersInside) {
            if (!player.isAlive() || player.isCreative() || player.isSpectator()) continue;
            checkDisturbance(level, room.minPos.getX() + 1, room.maxPos.getX() - 1, room.entryFloor.getY(), player, now);
        }
    }

    /** Shared per-player ripple check also reused inside the Trial Room's combined rules. */
    public static void checkDisturbance(ServerLevel level, int leftWallX, int rightWallX, int floorY,
                                        ServerPlayer player, long now) {
        Vec3 cur = player.position();
        Vec3 prev = LAST_POS.put(player.getUUID(), cur);
        boolean inWater = player.isInWater() || level.getBlockState(player.blockPosition()).is(Blocks.WATER)
                || level.getBlockState(player.blockPosition().below()).is(Blocks.WATER);
        if (!inWater) return;

        double horizSpeed = prev == null ? 0.0 : Math.hypot(cur.x - prev.x, cur.z - prev.z);
        boolean jumping = !player.onGround() && player.getDeltaMovement().y > 0.08;
        boolean sprinting = player.isSprinting() && horizSpeed > 0.12;
        boolean tooFast = horizSpeed > HiddenDungeonRules.STILL_WATER_MAX_WALK_SPEED;

        if (!(jumping || sprinting || tooFast)) return;

        long last = LAST_FIRED.getOrDefault(player.getUUID(), -1000L);
        if (now - last < HiddenDungeonRules.STILL_WATER_FIRE_COOLDOWN) return;
        LAST_FIRED.put(player.getUUID(), now);

        // Emit water ripple ring and fire a wall sentinel bolt straight at the ripple source.
        fireSentinelAt(level, leftWallX, rightWallX, floorY, cur);
    }

    /** Fires a wall sentinel stone dart at {@code ripplePos} from the nearest side wall. */
    public static void fireSentinelAt(ServerLevel level, int leftWallX, int rightWallX, int floorY, Vec3 ripplePos) {
        for (int i = 0; i < 12; i++) {
            double a = (i / 12.0) * Math.PI * 2.0;
            level.sendParticles(ParticleTypes.SPLASH,
                    ripplePos.x + Math.cos(a) * 0.9, floorY + 1.05, ripplePos.z + Math.sin(a) * 0.9,
                    2, 0.05, 0.05, 0.05, 0.02);
        }
        level.playSound(null, ripplePos.x, floorY + 1.0, ripplePos.z,
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1.0F, 1.55F);

        double originX = Math.abs(ripplePos.x - leftWallX) < Math.abs(ripplePos.x - rightWallX)
                ? leftWallX + 0.6 : rightWallX - 0.6;
        Vec3 origin = new Vec3(originX, floorY + 3.2, ripplePos.z);
        Vec3 aim = ripplePos.add(0, 0.9, 0).subtract(origin);
        SlingStoneEntity dart = new SlingStoneEntity(level, null, HiddenDungeonRules.STILL_WATER_BOLT_DAMAGE, true, 0.35);
        dart.setPos(origin.x, origin.y, origin.z);
        dart.setNoGravity(true);
        dart.shoot(aim.x, aim.y, aim.z, 1.85F, 0.5F);
        level.addFreshEntity(dart);
        level.playSound(null, origin.x, origin.y, origin.z,
                SoundEvents.DISPENSER_LAUNCH, SoundSource.HOSTILE, 1.1F, 0.85F);
    }
}
