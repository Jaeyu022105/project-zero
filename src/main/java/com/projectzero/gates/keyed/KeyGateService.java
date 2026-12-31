package com.projectzero.gates.keyed;

import com.projectzero.association.AssociationService;
import com.projectzero.fx.Fx;
import com.projectzero.gates.DungeonSavedData;
import com.projectzero.gates.GateBlockEntity;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateService;
import com.projectzero.gates.GateSize;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModSystemContent;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Gates opened with a Rift Key (DESIGN-DOCUMENT.md §51a): an ordinary dungeon behind a rift that belongs to one hunter.
 * It never grows stronger and never breaks. It shuts when its boss falls, or after a day with nobody inside.
 */
public final class KeyGateService {
    private KeyGateService() {}

    /** Why this player cannot turn a key of this rank now, or null when they can. */
    public static @Nullable Component refusal(ServerPlayer p, GateRank rank) {
        if (!Continent.isContinent(p.level())) return no("where");
        if (!p.isCreative() && rank.ordinal() > AssociationService.rank(p).ordinal() + KeyRules.RANKS_ABOVE) return no("rank");
        if (openGate(p) != null) return no("one");
        return spot(p, GateSize.SMALL) == null ? no("room") : null;
    }

    private static Component no(String why) { return Component.translatable("message.projectzero.rift_key.no_" + why).withStyle(ChatFormatting.RED); }

    /** The gate this player's last key opened, while it still stands. */
    private static @Nullable DungeonSavedData.DungeonRecord openGate(ServerPlayer p) {
        ServerLevel dungeon = p.server.getLevel(GateService.DUNGEON);
        if (dungeon == null) return null;
        for (var rec : DungeonSavedData.get(dungeon).records()) {
            if (!p.getUUID().equals(rec.keyOwner) || rec.cleared || rec.keyShut) continue;
            var there = p.server.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, rec.originDim));
            // a rift nobody loads cannot shut itself, so its time counts here as well
            if (there == null || there.getGameTime() - rec.keyOpenedAt > KeyRules.OPEN_TICKS && !GateService.hasPlayerInDungeonSlot(dungeon, rec.slot)
                    || there.isLoaded(rec.gateAnchor) && !there.getBlockState(rec.gateAnchor).is(ModBlocks.GATE_PORTAL.get())) continue;
            return rec;
        }
        return null;
    }

    /** Where a rift of this size fits in front of the player without cutting into anything, or null. */
    private static @Nullable BlockPos spot(ServerPlayer p, GateSize size) {
        boolean alongX = alongX(p);
        Direction ahead = p.getDirection();
        int half = size.portalWidth() / 2;
        for (int far = KeyRules.DISTANCE; far <= KeyRules.DISTANCE + 5; far++) {
            BlockPos mid = p.blockPosition().relative(ahead, far);
            for (int up = 2; up >= -3; up--) {
                BlockPos base = (alongX ? mid.west(half) : mid.north(half)).above(up);
                if (fits(p.serverLevel(), base, size, alongX)) return base;
            }
        }
        return null;
    }

    private static boolean alongX(ServerPlayer p) { return p.getDirection().getAxis() == Direction.Axis.Z; }

    /** Every block of the frame free, and ground under most of it. */
    private static boolean fits(ServerLevel level, BlockPos base, GateSize size, boolean alongX) {
        int standing = 0;
        for (int w = -1; w <= size.portalWidth(); w++) {
            for (int h = 0; h <= size.portalHeight(); h++) {
                BlockPos at = alongX ? base.offset(w, h, 0) : base.offset(0, h, w);
                BlockState s = level.getBlockState(at);
                if (!level.isLoaded(at) || !s.isAir() && !(s.canBeReplaced() && s.getFluidState().isEmpty())) return false;
            }
            BlockPos under = alongX ? base.offset(w, -1, 0) : base.offset(0, -1, w);
            if (level.getBlockState(under).isFaceSturdy(level, under, Direction.UP)) standing++;
        }
        return standing * 3 >= (size.portalWidth() + 2) * 2;
    }

    /** Once a tick while the key is held out. */
    static void turning(ServerPlayer p, GateRank rank, int ticks) {
        Vec3 at = p.getEyePosition().add(p.getLookAngle().scale(1.1)).add(0, -0.25, 0);
        double a = ticks * 0.55, r = 0.9 - ticks * 0.028;
        Vec3 side = p.getLookAngle().cross(new Vec3(0, 1, 0)).normalize();
        for (int i = 0; i < 2; i++) {
            double t = a + i * Math.PI;
            Vec3 q = at.add(side.scale(Math.cos(t) * r)).add(0, Math.sin(t) * r, 0);
            p.serverLevel().sendParticles(Fx.spark(rank.argb() & 0xFFFFFF, 0.6F), q.x, q.y, q.z, 1, 0, 0, 0, 0);
        }
        if (ticks % 6 == 0) p.level().playSound(null, p.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.5F, 0.9F + ticks * 0.03F);
    }

    /** Opens the rift. False when nothing opened and the key should be kept. */
    static boolean open(ServerPlayer p, GateRank rank) {
        Component no = refusal(p, rank);
        if (no != null) {
            p.displayClientMessage(no, true);
            return false;
        }
        ServerLevel level = p.serverLevel();
        GateSize size = KeyRules.size(rank, p.getRandom());
        BlockPos base = spot(p, size);
        if (base == null) base = spot(p, size = GateSize.SMALL);
        if (base == null) return false;
        boolean alongX = alongX(p);
        var rec = GateService.spawnGate(level, base, rank, size, alongX);
        if (rec == null) return false;
        rec.keyOwner = p.getUUID();
        rec.keyOpenedAt = level.getGameTime();
        for (ServerPlayer near : level.players()) {
            if (near != p && !near.isSpectator() && near.distanceToSqr(p) <= KeyRules.GUEST_RANGE * KeyRules.GUEST_RANGE) rec.keyGuests.add(near.getUUID());
        }
        DungeonSavedData.get(p.server.getLevel(GateService.DUNGEON)).setDirty();
        for (int w = 0; w < size.portalWidth(); w++) {
            for (int h = 0; h < size.portalHeight(); h++) {
                if (level.getBlockEntity(alongX ? base.offset(w, h, 0) : base.offset(0, h, w)) instanceof GateBlockEntity be) be.setKeyOwner(p.getUUID());
            }
        }
        Vec3 mid = middle(base, size, alongX);
        level.sendParticles(Fx.shard(0xFFC64A, 1.4F), mid.x, mid.y, mid.z, 60, alongX ? 1.6 : 0.2, 2, alongX ? 0.2 : 1.6, 0.15);
        level.playSound(null, base, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.2F, 0.55F);
        Component body = Component.translatable("message.projectzero.rift_key.opened", rank.name()).withStyle(ChatFormatting.WHITE);
        SystemNotices.system(p, NoticeType.GATE, Component.translatable("notice.projectzero.rift_key"), body, body);
        for (UUID id : rec.keyGuests) {
            ServerPlayer guest = p.server.getPlayerList().getPlayer(id);
            if (guest != null) SystemNotices.system(guest, NoticeType.GATE, Component.translatable("message.projectzero.rift_key.guest", p.getDisplayName(), rank.name()));
        }
        return true;
    }

    private static Vec3 middle(BlockPos base, GateSize size, boolean alongX) {
        double half = size.portalWidth() / 2.0;
        return new Vec3(base.getX() + (alongX ? half : 0.5), base.getY() + size.portalHeight() / 2.0, base.getZ() + (alongX ? 0.5 : half));
    }

    /** The owner and their guests, and nobody else. Says so to whoever is turned away. */
    public static boolean mayEnter(ServerPlayer p, DungeonSavedData.DungeonRecord rec) {
        if (p.getUUID().equals(rec.keyOwner) || rec.keyGuests.contains(p.getUUID()) || p.isCreative()) return true;
        SystemNotices.system(p, NoticeType.WARNING, Component.translatable("message.projectzero.rift_key.locked").withStyle(ChatFormatting.WHITE));
        return false;
    }

    /** From the rift's anchor block. */
    public static void tick(ServerLevel level, BlockPos anchor, GateBlockEntity be) {
        long now = level.getGameTime();
        if (now % 20 != 0) return;
        ServerLevel dungeon = level.getServer().getLevel(GateService.DUNGEON);
        if (dungeon == null) return;
        DungeonSavedData data = DungeonSavedData.get(dungeon);
        var rec = data.record(be.dungeonSlot());
        if (rec != null && !rec.cleared && !rec.keyShut) {
            if (now - rec.keyOpenedAt < KeyRules.OPEN_TICKS || GateService.hasPlayerInDungeonSlot(dungeon, rec.slot)) return;
            rec.keyShut = true;
            data.setDirty();
            ServerPlayer owner = rec.keyOwner == null ? null : level.getServer().getPlayerList().getPlayer(rec.keyOwner);
            if (owner != null) SystemNotices.system(owner, NoticeType.GATE, Component.translatable("message.projectzero.rift_key.shut"));
        }
        GateSize size = be.size();
        boolean alongX = rec != null ? rec.alongX : GateService.detectAlongX(level, anchor);
        for (int w = 0; w < size.portalWidth(); w++) {
            for (int h = 0; h < size.portalHeight(); h++) {
                BlockPos at = alongX ? anchor.offset(w, h, 0) : anchor.offset(0, h, w);
                if (level.getBlockState(at).is(ModBlocks.GATE_PORTAL.get())) level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        Vec3 mid = middle(anchor, size, alongX);
        level.sendParticles(Fx.mote(0xFFC64A, 1.4F), mid.x, mid.y, mid.z, 40, 1, 1.6, 1, 0.05);
        level.playSound(null, anchor, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1.0F, 0.55F);
    }

    public static ItemStack key(GateRank rank) { return new ItemStack(ModSystemContent.RIFT_KEYS.get(rank).get()); }
}
