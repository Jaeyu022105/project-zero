package com.projectzero.reach;

import com.projectzero.reach.mob.FloorKeeperEntity;
import com.projectzero.reach.mob.VeilkeeperEntity;
import com.projectzero.reach.world.ReachMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The two towers. A floor belongs to everybody who is on it; its keeper comes back some time after it fell, and what counts is
 * each player's own list of conquered floors. The way on opens only for those who have conquered the floor they stand on.
 */
public final class ReachTowers {
    private ReachTowers() {}

    /** A keeper returns this long after it fell. */
    private static final int RETURN = 20 * 60 * 8, NEAR = 70;
    private static final String STEP = "pz_reach_step";
    /** Game time from which a floor's keeper may stand there again. Not kept over a restart: then they are all back. */
    private static final Map<Integer, Long> FELL = new HashMap<>();

    /** Somebody walks into the pane of a gate. */
    static void step(ServerPlayer p, BlockPos pos) {
        long now = p.server.overworld().getGameTime();
        if (now < p.getPersistentData().getLong(STEP)) return;
        p.getPersistentData().putLong(STEP, now + 40);
        Realm land = Realm.of(p.level());
        if (land != null) {
            toFloor(p, land, Math.min(ReachProgress.FLOORS - 1, ReachProgress.floor(p, land)), false);
            return;
        }
        int cell = p.level().dimension().equals(Realm.FLOORS) ? ReachMap.cell(pos.getX(), pos.getZ()) : -1;
        if (cell < 0) return;
        Realm r = cell < 4 ? Realm.UPPER : Realm.UNDER;
        int k = cell & 3;
        if (pos.getX() < ReachMap.floorX(r, k)) {
            if (k == 0 || k == 3 && ReachProgress.floor(p, r) >= ReachProgress.FLOORS) toFoot(p, r);
            else toFloor(p, r, k - 1, true);
        } else if (ReachProgress.floor(p, r) > k) {
            toFloor(p, r, k + 1, false);
        } else {
            p.displayClientMessage(Component.translatable("message.projectzero.reach.shut"), true);
            p.level().playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.8F, 1.3F);
            p.knockback(0.8, 1, 0);
            p.hurtMarked = true;
        }
    }

    /** Into a floor, counted from 0; {@code far} from above, at the end behind the keeper. */
    public static void toFloor(ServerPlayer p, Realm r, int k, boolean far) {
        ServerLevel l = p.server.getLevel(Realm.FLOORS);
        if (l == null) return;
        BlockPos at = ReachMap.entry(r, k, far);
        go(p, l, at, far ? 90F : -90F);
        p.displayClientMessage(Component.translatable("floor.projectzero." + r.id + "." + (k + 1)).withColor(r.color), false);
    }

    /** To the gate at the foot of a tower, in the land. */
    public static void toFoot(ServerPlayer p, Realm r) {
        ServerLevel l = p.server.getLevel(r.level);
        if (l == null) return;
        ReachMap.Site t = ReachMap.tower(r);
        go(p, l, r == Realm.UPPER ? new BlockPos(t.x(), t.y() + 5, t.z() - 6) : new BlockPos(t.x(), 14, t.z() + 6), 0F);
    }

    private static void go(ServerPlayer p, ServerLevel l, BlockPos at, float yaw) {
        l.getChunk(at.getX() >> 4, at.getZ() >> 4);
        p.getPersistentData().putLong(STEP, p.server.overworld().getGameTime() + 40);
        p.resetFallDistance();
        p.teleportTo(l, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, 0);
        l.playSound(null, at, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.8F, 1.2F);
    }

    // ------------------------------------------------------------------ keepers

    /** Puts a floor's keeper in its ring when somebody comes near and it is not there. */
    static void tick(ServerLevel l) {
        if (l.players().isEmpty()) return;
        for (ServerPlayer p : l.players()) {
            int cell = ReachMap.cell(p.getX(), p.getZ());
            if (cell < 0 || cell == 7 || p.isSpectator() || l.getGameTime() < FELL.getOrDefault(cell, 0L)) continue;
            Realm r = cell < 4 ? Realm.UPPER : Realm.UNDER;
            BlockPos at = ReachMap.arena(r, cell & 3);
            if (!at.closerToCenterThan(p.position(), NEAR) || !l.isPositionEntityTicking(at)) continue;
            if (!l.getEntitiesOfClass(Mob.class, new AABB(at).inflate(90, 60, 90), m -> m.isAlive() && (m instanceof FloorKeeperEntity || m instanceof VeilkeeperEntity)).isEmpty()) continue;
            Mob keeper = ReachContent.keeper(cell).create(l);
            if (keeper == null) continue;
            keeper.moveTo(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 90F, 0);
            keeper.yBodyRot = keeper.yHeadRot = 90F;
            com.projectzero.gates.MobScaling.apply(keeper, com.projectzero.gates.GateRank.S, 108 + (cell & 3) * 4);
            keeper.setCustomName(null);
            keeper.setPersistenceRequired();
            l.addFreshEntity(keeper);
        }
    }

    /** A keeper fell: everyone who stands on its floor and is alive has conquered it. */
    public static void onFell(ServerLevel l, Mob keeper) {
        int cell = ReachMap.cell(keeper.getX(), keeper.getZ());
        if (cell < 0 || !l.dimension().equals(Realm.FLOORS)) return;
        Realm r = cell < 4 ? Realm.UPPER : Realm.UNDER;
        int k = cell & 3;
        FELL.put(cell, l.getGameTime() + RETURN);
        List<ServerPlayer> here = l.getPlayers(p -> p.isAlive() && !p.isSpectator() && ReachMap.cell(p.getX(), p.getZ()) == cell);
        for (ServerPlayer p : here) {
            boolean first = ReachProgress.floor(p, r) <= k;
            // Floors count in order, so someone who was carried up here gets this one only when the ones before are done.
            if (ReachProgress.floor(p, r) == k) ReachProgress.conquer(p, r, k + 1);
            if (first && ReachProgress.floor(p, r) == k + 1) com.projectzero.standing.StandingService.addStanding(p, r.faction, 40 + 20 * k);
            if (first && keeper instanceof VeilkeeperEntity) theSeventhHour(p);
        }
    }

    /** What the judge leaves to whoever ends his watch, and the first true words of the one who bound him. */
    private static void theSeventhHour(ServerPlayer p) {
        for (var item : List.of(ReachItems.SEVENTH_HOUR.get(), ReachItems.TWELFTH_HAND.get())) {
            var stack = new net.minecraft.world.item.ItemStack(item);
            item.verifyComponentsAfterLoad(stack);
            if (!p.getInventory().add(stack)) p.drop(stack, false);
        }
        com.projectzero.story.StoryService.setFlag(p, "weaver_first_words");
        com.projectzero.story.StoryVoiceQueue.enqueueLines(p, List.of("weaver.projectzero.reach.1", "weaver.projectzero.reach.2", "weaver.projectzero.reach.3", "weaver.projectzero.reach.4"), true);
    }

    static void clear() { FELL.clear(); }
}
