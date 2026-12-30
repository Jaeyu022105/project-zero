package com.projectzero.association.escort;

import com.projectzero.association.FarGround;
import com.projectzero.association.PlayerQuests;
import com.projectzero.association.QuestService;
import com.projectzero.association.QuestTemplate;
import com.projectzero.association.board.BountyEvents;
import com.projectzero.fx.Fx;
import com.projectzero.gates.MobScaling;
import com.projectzero.npc.anim.NpcAnimId;
import com.projectzero.registry.ModEntities;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import com.projectzero.worldgen.town.TownSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

/**
 * Escort contracts: a client waits at the Association, walks behind their hunter to a place outside town, and gets
 * ambushed on the way. The way and the client are kept with the contract ({@link PlayerQuests#extra}).
 */
public final class EscortService {
    private EscortService() {}

    public static void begin(ServerPlayer p, QuestTemplate q, Entity desk) {
        ServerLevel level = p.serverLevel();
        int min = q.distance();
        TownSavedData.TownRecord town = TownSavedData.get(level).findNearest(p.blockPosition());
        if (town != null && Math.sqrt(town.center().distSqr(p.blockPosition())) < town.radius() + 32) {
            min = Math.max(min, town.radius() + EscortRules.OUT_OF_TOWN);
        }
        BlockPos to = FarGround.pick(level, p.blockPosition(), min, min + 100, p.getRandom());
        if (to == null) to = FarGround.pick(level, p.blockPosition(), 80, min, p.getRandom());

        EscortClientEntity client = ModEntities.ESCORT_CLIENT.get().create(level);
        if (client == null || to == null) {
            // nothing but sea around: nobody to walk anywhere, so the contract goes back
            BountyEvents.abandonBounty(p, Component.translatable("message.projectzero.escort.no_way"));
            return;
        }
        BlockPos at = standingSpot(level, p.blockPosition(), 1, 3, p.getRandom());
        if (at == null) at = p.blockPosition();
        client.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getYRot() + 180, 0);
        client.setJob(EscortRules.clientJob(q.target()));
        client.setVariant(p.getRandom().nextInt(3));
        client.hire(p);
        var health = client.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) health.setBaseValue(EscortRules.CLIENT_HEALTH + EscortRules.CLIENT_HEALTH_PER_RANK * q.minimumRank().ordinal());
        client.setHealth(client.getMaxHealth());
        String name = client.folkName();
        level.addFreshEntity(client);
        client.playTimedAnim(NpcAnimId.GREET_WAVE, 40);

        CompoundTag t = new CompoundTag();
        t.putUUID("client", client.getUUID());
        t.putString("name", name);
        t.putString("dim", level.dimension().location().toString());
        t.putLong("to", to.asLong());
        t.putLong("at", client.blockPosition().asLong());
        t.putDouble("way", flat(client.blockPosition(), to));
        PlayerQuests.setExtra(p, t);
        SystemNotices.system(p, NoticeType.QUEST, Component.translatable("message.projectzero.escort.begin", name, Math.round(flat(p.blockPosition(), to))));
    }

    public static boolean isClientOf(ServerPlayer p, EscortClientEntity e) {
        CompoundTag t = PlayerQuests.extra(p);
        return t.hasUUID("client") && t.getUUID("client").equals(e.getUUID());
    }

    private static boolean here(ServerPlayer p, CompoundTag t) {
        return t.contains("to") && t.getString("dim").equals(p.level().dimension().location().toString());
    }

    /** The client if they are loaded near enough to be walked with. */
    private static @Nullable EscortClientEntity client(ServerPlayer p, CompoundTag t) {
        return t.hasUUID("client") && p.serverLevel().getEntity(t.getUUID("client")) instanceof EscortClientEntity e && e.isAlive() ? e : null;
    }

    private static boolean leftBehind(ServerPlayer p, CompoundTag t) {
        return flat(p.blockPosition(), BlockPos.of(t.getLong("at"))) > EscortRules.LOST;
    }

    /** Where to go: the destination, or back to the client when they have been left behind. */
    public static @Nullable BlockPos marker(ServerPlayer p) {
        CompoundTag t = PlayerQuests.extra(p);
        if (!here(p, t)) return null;
        return BlockPos.of(t.getLong(leftBehind(p, t) ? "at" : "to"));
    }

    public static String line(ServerPlayer p, QuestTemplate q) {
        CompoundTag t = PlayerQuests.extra(p);
        String name = t.getString("name");
        return here(p, t) && leftBehind(p, t) ? "Go back for " + name : "Escort " + name;
    }

    /** Called once a second while the contract runs. */
    public static void tick(ServerPlayer p, QuestTemplate q) {
        CompoundTag t = PlayerQuests.extra(p);
        if (!here(p, t)) return;
        boolean behind = leftBehind(p, t);
        EscortClientEntity c = client(p, t);
        if (c != null) {
            t.putLong("at", c.blockPosition().asLong());
            BlockPos to = BlockPos.of(t.getLong("to"));
            double left = flat(c.blockPosition(), to);
            if (left <= EscortRules.ARRIVE && p.distanceTo(c) < EscortRules.LOST) {
                arrive(p, c);
                return;
            }
            int stage = t.getInt("stage");
            if (stage < EscortRules.AMBUSH_AT.length && 1 - left / t.getDouble("way") >= EscortRules.AMBUSH_AT[stage]
                    && p.distanceTo(c) < 32) {
                t.putInt("stage", stage + 1);
                ambush(p, q, c, stage);
            }
            PlayerQuests.setExtra(p, t);
        }
        if (behind != leftBehind(p, t)) QuestService.objective(p, q);
    }

    private static void arrive(ServerPlayer p, EscortClientEntity c) {
        c.getLookControl().setLookAt(p);
        c.playTimedAnim(NpcAnimId.GREET_WAVE, 50);
        c.leave(70);
        p.serverLevel().sendParticles(Fx.spark(0xFFD36A, 1.2F), c.getX(), c.getY() + 1.4, c.getZ(), 16, 0.4, 0.5, 0.4, 0.05);
        p.level().playSound(null, c.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.5F, 1.4F);
        SystemNotices.system(p, NoticeType.QUEST, Component.translatable("message.projectzero.escort.arrived", c.folkName()));
        QuestService.escortArrived(p);
    }

    private static void ambush(ServerPlayer p, QuestTemplate q, EscortClientEntity c, int stage) {
        ServerLevel level = p.serverLevel();
        RandomSource rnd = p.getRandom();
        int placed = 0;
        for (int i = EscortRules.ambushSize(q.minimumRank(), stage); i > 0; i--) {
            BlockPos at = standingSpot(level, c.blockPosition(), (int) EscortRules.AMBUSH_NEAR, (int) EscortRules.AMBUSH_FAR, rnd);
            if (at == null) continue;
            Mob m = EscortRules.ambusher(q.minimumRank(), rnd).spawn(level, at, MobSpawnType.EVENT);
            if (m == null) continue;
            MobScaling.apply(m, EscortRules.mobRank(q.minimumRank()), com.projectzero.leveling.LevelingService.get(p).level());
            m.setTarget(rnd.nextInt(3) == 0 ? p : c);
            placed++;
        }
        if (placed == 0) return;
        c.playTimedAnim(NpcAnimId.REACT_FLINCH, 14);
        level.playSound(null, c.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 1.5F, 1.35F);
        p.displayClientMessage(Component.translatable("message.projectzero.escort.ambush").withStyle(net.minecraft.ChatFormatting.RED), true);
    }

    static void clientDied(ServerPlayer p, EscortClientEntity c) {
        if (!isClientOf(p, c) || PlayerQuests.complete(p)) return;
        BountyEvents.abandonBounty(p, Component.translatable("message.projectzero.escort.died", c.folkName()));
    }

    private static double flat(BlockPos a, BlockPos b) {
        return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
    }

    /** Solid, dry, two blocks of air, on ground that is already loaded and about level with {@code from}. */
    static @Nullable BlockPos standingSpot(ServerLevel level, BlockPos from, int near, int far, RandomSource rnd) {
        for (int i = 0; i < 24; i++) {
            double a = rnd.nextDouble() * Math.PI * 2, d = near + rnd.nextDouble() * (far - near);
            int x = from.getX() + (int) Math.round(Math.cos(a) * d), z = from.getZ() + (int) Math.round(Math.sin(a) * d);
            if (!level.hasChunk(x >> 4, z >> 4)) continue;
            // indoors the ground is where the hunter stands, not the roof the height map knows
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            int from0 = Math.min(top, from.getY() + 5);
            for (int y = from0; y >= from.getY() - 6; y--) {
                BlockPos b = new BlockPos(x, y, z);
                if (level.getBlockState(b.below()).isFaceSturdy(level, b.below(), net.minecraft.core.Direction.UP)
                        && level.getBlockState(b).getCollisionShape(level, b).isEmpty() && level.getFluidState(b).isEmpty()
                        && level.getBlockState(b.above()).getCollisionShape(level, b.above()).isEmpty()) return b;
            }
        }
        return null;
    }
}
