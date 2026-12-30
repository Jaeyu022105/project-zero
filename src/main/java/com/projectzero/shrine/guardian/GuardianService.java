package com.projectzero.shrine.guardian;

import com.projectzero.companions.CompanionEntry;
import com.projectzero.companions.CompanionKind;
import com.projectzero.companions.CompanionService;
import com.projectzero.companions.PlayerCompanions;
import com.projectzero.gates.GateService;
import com.projectzero.jobs.Job;
import com.projectzero.jobs.JobService;
import com.projectzero.lairs.LairLord;
import com.projectzero.skills.SkillService;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.concurrent.TimeUnit;

/** Passing a guardian's test, binding it, calling it, handing it on and losing it (DESIGN-DOCUMENT §28c). */
public final class GuardianService {
    private GuardianService() {}

    public static boolean isSummoner(ServerPlayer player) {
        Job job = JobService.currentJob(player);
        return job != null && job.companions();
    }

    // ---------------------------------------------------------------- tests

    /** The player has stood a guardian's test. */
    static void pass(ServerPlayer player, GuardianKind kind) {
        GuardianBonds bonds = GuardianBonds.get(player.server);
        GuardianBonds.Bond b = bonds.of(kind);
        b.passed.add(player.getUUID());
        bonds.setDirty();
        if (b.holder != null && !b.holder.equals(player.getUUID()) && !lapsed(player.server, b)) {
            say(player, NoticeType.STORY, Component.translatable("message.projectzero.guardian.bound_already", kind.title(), b.name));
            return;
        }
        ItemStack token = new ItemStack(kind.token());
        if (!player.getInventory().contains(token) && !player.getInventory().add(token)) player.drop(token, false);
        say(player, NoticeType.ITEM, Component.translatable("message.projectzero.guardian.token", kind.title(), kind.token().getDescription()));
        if (isSummoner(player)) bind(player, kind);
        else say(player, NoticeType.STORY, Component.translatable("message.projectzero.guardian.not_summoner", kind.title()));
    }

    // ---------------------------------------------------------------- the bond

    private static boolean lapsed(MinecraftServer server, GuardianBonds.Bond b) {
        return b.holder != null && server.getPlayerList().getPlayer(b.holder) == null
                && System.currentTimeMillis() - b.lastSeen > TimeUnit.DAYS.toMillis(GuardianRules.OFFLINE_DAYS);
    }

    static void bind(ServerPlayer player, GuardianKind kind) {
        GuardianBonds bonds = GuardianBonds.get(player.server);
        GuardianBonds.Bond b = bonds.of(kind);
        if (player.getUUID().equals(b.holder)) return;
        GuardianKind old = bonds.heldBy(player.getUUID());
        if (old != null) release(player.server, old);
        b.holder = player.getUUID();
        b.name = player.getGameProfile().getName();
        b.lastSeen = System.currentTimeMillis();
        b.readyAt = 0;
        bonds.setDirty();
        roster(player);
        tellAll(player.server, Component.translatable("message.projectzero.guardian.bound", kind.title(), b.name));
        say(player, NoticeType.SKILL, Component.translatable("message.projectzero.guardian.how", kind.token().getDescription()));
    }

    /** It goes home and its test opens again. */
    static void release(MinecraftServer server, GuardianKind kind) {
        GuardianBonds bonds = GuardianBonds.get(server);
        GuardianBonds.Bond b = bonds.of(kind);
        if (b.holder == null) return;
        ServerPlayer was = server.getPlayerList().getPlayer(b.holder);
        tellAll(server, Component.translatable("message.projectzero.guardian.free", kind.title(), b.name));
        b.holder = null;
        b.name = "";
        bonds.setDirty();
        if (was != null) roster(was);
    }

    /** Hands the guardian to another summoner who has passed its test. */
    static boolean passDown(ServerPlayer from, ServerPlayer to, GuardianKind kind) {
        GuardianBonds bonds = GuardianBonds.get(from.server);
        GuardianBonds.Bond b = bonds.of(kind);
        if (!from.getUUID().equals(b.holder)) return deny(from, "message.projectzero.guardian.not_yours", kind.title());
        if (!isSummoner(to)) return deny(from, "message.projectzero.guardian.heir_job", to.getDisplayName());
        if (!b.passed.contains(to.getUUID())) return deny(from, "message.projectzero.guardian.heir_test", to.getDisplayName(), kind.title());
        GuardianKind old = bonds.heldBy(to.getUUID());
        if (old != null) release(from.server, old);
        b.holder = to.getUUID();
        b.name = to.getGameProfile().getName();
        b.lastSeen = System.currentTimeMillis();
        bonds.setDirty();
        roster(from);
        roster(to);
        tellAll(from.server, Component.translatable("message.projectzero.guardian.passed_down", kind.title(), from.getDisplayName(), to.getDisplayName()));
        ItemStack token = new ItemStack(kind.token());
        if (!to.getInventory().contains(token) && !to.getInventory().add(token)) to.drop(token, false);
        return true;
    }

    /** Shows the bound guardian in the companion roster, and only the bound one. */
    private static void roster(ServerPlayer player) {
        GuardianKind held = GuardianBonds.get(player.server).heldBy(player.getUUID());
        PlayerCompanions r = CompanionService.get(player);
        boolean there = false, changed = false;
        for (CompanionEntry e : List.copyOf(r.entries())) {
            if (e.kind() != CompanionKind.GUARDIAN) continue;
            if (held != null && e.entityType().equals(held.entityId()) && !there) there = true;
            else changed |= r.remove(e.id());
        }
        if (changed) CompanionService.set(player, r);
        if (held != null && !there) CompanionService.add(player, CompanionKind.GUARDIAN, held.entityId(), held.title().getString());
    }

    /** Called for every change of job. */
    public static void onJobSet(ServerPlayer player) {
        GuardianKind held = GuardianBonds.get(player.server).heldBy(player.getUUID());
        if (held != null && !isSummoner(player)) release(player.server, held);
    }

    /** On login and every so often: the holder is still here. */
    public static void onSeen(ServerPlayer player) {
        GuardianBonds bonds = GuardianBonds.get(player.server);
        for (GuardianKind k : GuardianKind.values()) {
            GuardianBonds.Bond b = bonds.of(k);
            if (player.getUUID().equals(b.holder)) {
                b.lastSeen = System.currentTimeMillis();
                bonds.setDirty();
            } else if (lapsed(player.server, b)) release(player.server, k);
        }
        roster(player);
    }

    // ---------------------------------------------------------------- calling

    /** Uses the token. Binds the guardian if it is free, otherwise calls it. */
    static void use(ServerPlayer player, GuardianKind kind, boolean ferry) {
        GuardianBonds bonds = GuardianBonds.get(player.server);
        GuardianBonds.Bond b = bonds.of(kind);
        if (!isSummoner(player)) {
            deny(player, "message.projectzero.guardian.not_summoner", kind.title());
            return;
        }
        if (!player.getUUID().equals(b.holder)) {
            if (b.holder != null && !lapsed(player.server, b)) deny(player, "message.projectzero.guardian.bound_already", kind.title(), b.name);
            else if (!b.passed.contains(player.getUUID())) deny(player, "message.projectzero.guardian.untested", kind.title());
            else bind(player, kind);
            return;
        }
        ServerLevel level = player.serverLevel();
        if (level.dimension().equals(GateService.DUNGEON) || level.dimensionType().hasCeiling()) {
            deny(player, "message.projectzero.guardian.not_here");
            return;
        }
        if (!level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(GuardianRules.LORD_RANGE), e -> e instanceof LairLord && e.isAlive()).isEmpty()) {
            deny(player, "message.projectzero.guardian.not_near_lord");
            return;
        }
        boolean fighting = !level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, player.getBoundingBox().inflate(24), m -> m instanceof Enemy && m.getTarget() == player).isEmpty();
        if (ferry && (kind != GuardianKind.LANTERNWHALE || fighting)) ferry = false;
        long now = player.server.overworld().getGameTime();
        if (now < b.readyAt) {
            deny(player, "message.projectzero.guardian.resting", kind.title(), (b.readyAt - now) / 20);
            return;
        }
        int max = SkillService.maxMana(player), cost = Math.max(ferry ? 0 : GuardianRules.CALL_MANA_MIN,
                (int) Math.round(max * (ferry ? GuardianRules.FERRY_MANA_SHARE : GuardianRules.CALL_MANA_SHARE)));
        double mana = SkillService.get(player).rawMana();
        if (!player.isCreative() && mana < cost) {
            deny(player, "message.projectzero.guardian.no_mana", cost);
            return;
        }
        GuardianEntity g = kind.entity().create(level);
        if (g == null) return;
        g.answer(player, ferry, ground(level, player));
        if (!level.addFreshEntity(g)) return;
        if (!player.isCreative()) SkillService.setMana(player, mana - cost);
        b.readyAt = now + (player.isCreative() ? 40 : ferry ? GuardianRules.FERRY_COOLDOWN_TICKS : GuardianRules.COOLDOWN_TICKS);
        bonds.setDirty();
        say(player, NoticeType.SKILL, Component.translatable("message.projectzero.guardian." + (ferry ? "ferry" : "answers." + kind.getSerializedName())));
    }

    /** The open ground in front of the caller. */
    private static Vec3 ground(ServerLevel level, ServerPlayer player) {
        Vec3 f = player.getLookAngle().multiply(1, 0, 1);
        f = f.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : f.normalize();
        Vec3 at = player.position().add(f.scale(9));
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(at.x), (int) Math.floor(at.z));
        if (Math.abs(y - player.getY()) > 8) {
            BlockPos.MutableBlockPos p = BlockPos.containing(at.x, player.getY() + 3, at.z).mutable();
            for (int i = 0; i < 9 && level.getBlockState(p).getCollisionShape(level, p).isEmpty(); i++) p.move(0, -1, 0);
            y = p.getY() + 1;
        }
        return new Vec3(at.x, y, at.z);
    }

    // ---------------------------------------------------------------- words

    static void say(ServerPlayer player, NoticeType type, Component text) { SystemNotices.system(player, type, text); }

    private static boolean deny(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(Component.translatable(key, args).withStyle(ChatFormatting.RED), true);
        return false;
    }

    private static void tellAll(MinecraftServer server, Component text) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) SystemNotices.system(p, NoticeType.STORY, text.copy().withStyle(ChatFormatting.AQUA));
    }
}
