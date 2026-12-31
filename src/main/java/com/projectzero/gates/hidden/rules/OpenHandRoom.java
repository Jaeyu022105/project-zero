package com.projectzero.gates.hidden.rules;

import com.projectzero.gates.hidden.HiddenDungeonSavedData;
import com.projectzero.skills.SkillFx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rule room: the **Open Hand** ({@code open_hand}, DESIGN-DOCUMENT.md §9). Blades hang under the roof, and they fall on
 * whoever walks through with something in either hand. Empty hands pass in peace.
 */
public final class OpenHandRoom implements HiddenRuleRoom {
    public static final String ID = "open_hand";
    private static final int EVERY = 22, WARNING = 16, SAFE = 3;
    private static final double RADIUS = 1.5;
    private static final float DAMAGE = 7F;
    private static final Map<UUID, Long> LAST = new ConcurrentHashMap<>();

    public static void clearCaches() { LAST.clear(); }

    @Override public String id() { return ID; }
    @Override public String crypticLineKey() { return "hidden.projectzero.room.open_hand.cryptic"; }
    @Override public int length() { return 26; }

    @Override
    public void buildInterior(ServerLevel level, BlockPos entry, int halfWidth, int height, boolean kneelingCourt) {
        for (int dz = SAFE; dz < length() - SAFE; dz++) for (int dx = -(halfWidth - 1); dx <= halfWidth - 1; dx++) {
            level.setBlock(entry.offset(dx, 0, dz), Math.abs(dx) <= 1 ? Blocks.POLISHED_TUFF.defaultBlockState() : Blocks.TUFF_BRICKS.defaultBlockState(), 2);
            // The blades: points of iron and stone, all the way across.
            if (Math.floorMod(dx, 2) == 0 && dz % 2 == 0) {
                level.setBlock(entry.offset(dx, height - 1, dz), Blocks.IRON_BARS.defaultBlockState(), 2);
                level.setBlock(entry.offset(dx, height - 2, dz), Blocks.POINTED_DRIPSTONE.defaultBlockState()
                        .setValue(PointedDripstoneBlock.TIP_DIRECTION, Direction.DOWN), 2 | 16);
            }
        }
        // Open palms of stone along the walls.
        for (int dz = 5; dz < length() - 4; dz += 5) for (int side : new int[]{-1, 1}) {
            level.setBlock(entry.offset(side * (halfWidth - 1), 1, dz), Blocks.POLISHED_TUFF_WALL.defaultBlockState(), 2);
            level.setBlock(entry.offset(side * (halfWidth - 1), 2, dz), Blocks.POLISHED_TUFF_SLAB.defaultBlockState(), 2);
            level.setBlock(entry.offset(side * halfWidth, 4, dz), Blocks.SOUL_LANTERN.defaultBlockState(), 2);
        }
    }

    @Override
    public void tick(ServerLevel level, HiddenDungeonSavedData.HiddenSection section, HiddenDungeonSavedData.RoomInstance room, List<ServerPlayer> playersInside) {
        long now = level.getGameTime();
        for (ServerPlayer p : playersInside) {
            double dz = p.getZ() - room.entryFloor.getZ();
            if (!p.isAlive() || p.isCreative() || p.isSpectator() || dz < SAFE || dz > length() - SAFE) continue;
            if (p.getMainHandItem().isEmpty() && p.getOffhandItem().isEmpty()) continue;
            if (now - LAST.getOrDefault(p.getUUID(), -1000L) < EVERY) continue;
            LAST.put(p.getUUID(), now);
            drop(level, room, new Vec3(p.getX(), room.entryFloor.getY() + 1, p.getZ()));
        }
    }

    /** Marks a place and lets a blade fall on it a moment later, so that a fast walker can still outrun it. */
    private static void drop(ServerLevel level, HiddenDungeonSavedData.RoomInstance room, Vec3 at) {
        SkillFx.ring(level, at.add(0, 0.08, 0), RADIUS, SkillFx.dust(0xD04040, 1.3F));
        level.playSound(null, at.x, at.y + 6, at.z, SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 1.4F, 0.7F);
        FallingBlockEntity blade = FallingBlockEntity.fall(level, BlockPos.containing(at.x, room.maxPos.getY() - 3, at.z), Blocks.POINTED_DRIPSTONE.defaultBlockState()
                .setValue(PointedDripstoneBlock.TIP_DIRECTION, Direction.DOWN));
        blade.dropItem = false;
        blade.setPos(at.x, blade.getY(), at.z);
        SkillFx.later(WARNING, () -> {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.TRIDENT_HIT_GROUND, SoundSource.HOSTILE, 1.6F, 0.6F);
            SkillFx.column(level, at, 2.4, 0.15, 24, ParticleTypes.CRIT);
            SkillFx.shockwave(level, at.add(0, 0.1, 0), 0.2, RADIUS, 4, SkillFx.dust(0xB8C4CC, 1.2F));
            for (ServerPlayer p : level.players()) {
                if (p.isAlive() && !p.isCreative() && !p.isSpectator() && Math.hypot(p.getX() - at.x, p.getZ() - at.z) <= RADIUS && Math.abs(p.getY() - at.y) < 3) {
                    p.hurt(level.damageSources().fallingStalactite(p), DAMAGE);
                }
            }
        });
    }
}
