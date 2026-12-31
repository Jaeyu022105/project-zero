package com.projectzero.grandmaster;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.ape.MistMacaqueEntity;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncGrandmasterPacket;
import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueOption.OptionKind;
import com.projectzero.npc.dialogue.DialogueView;
import com.projectzero.registry.ModEntities;
import com.projectzero.registry.ModItems;
import com.projectzero.sect.SectMemberEntity;
import com.projectzero.sect.SectPlaces;
import com.projectzero.sect.SectRank;
import com.projectzero.sect.SectRole;
import com.projectzero.sect.SectSchedule;
import com.projectzero.sect.SectService;
import com.projectzero.standing.StandingBand;
import com.projectzero.standing.StandingService;
import com.projectzero.titles.MilestoneTracker;
import com.projectzero.titles.TitleService;
import com.projectzero.towers.boss.FloorBossController;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-authoritative manager for Grandmaster Paths (DESIGN-DOCUMENT.md §22i, ROADMAP item 44),
 * starting with the Hanging Mist Sect path (4 steps + Martial Sum 6th stat) and extensible to
 * future faction paths via {@link GrandmasterPathRegistry}.
 */
public final class GrandmasterService {
    private GrandmasterService() {}

    public static final String DATA_KEY = ProjectZero.MOD_ID + ":grandmaster";

    /** Transient state for Step 1 dawn drill accumulation. */
    private static final Map<UUID, Integer> MORNING_DRILL_TICKS = new ConcurrentHashMap<>();

    /** Transient state for Step 2 (The Unfallen Step — Pillar Way crossing). */
    public static final class PillarSession {
        public final BlockPos startPos;
        public final double startY;
        public final long startTick;
        public int macaqueCooldown = 80;
        public final List<UUID> spawnedMacaques = new ArrayList<>();

        PillarSession(BlockPos startPos, double startY, long startTick) {
            this.startPos = startPos.immutable();
            this.startY = startY;
            this.startTick = startTick;
        }
    }

    /** Transient state for Step 4 (The Duel — Sect Master 3-bar non-lethal boss fight). */
    public static final class MasterDuelSession {
        public final UUID masterId;
        public final BlockPos ringCenter;
        public final FloorBossController bossController;
        public final double savedMaxHp;
        public final double savedAttack;
        public final double savedArmor;

        MasterDuelSession(UUID masterId, BlockPos ringCenter, FloorBossController bossController,
                          double savedMaxHp, double savedAttack, double savedArmor) {
            this.masterId = masterId;
            this.ringCenter = ringCenter.immutable();
            this.bossController = bossController;
            this.savedMaxHp = savedMaxHp;
            this.savedAttack = savedAttack;
            this.savedArmor = savedArmor;
        }
    }

    private static final Map<UUID, PillarSession> PILLAR_SESSIONS = new ConcurrentHashMap<>();
    private static final Map<UUID, MasterDuelSession> DUEL_SESSIONS = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> QUESTION_PROGRESS = new ConcurrentHashMap<>();

    public static void clearServerCaches() {
        MORNING_DRILL_TICKS.clear();
        PILLAR_SESSIONS.clear();
        DUEL_SESSIONS.clear();
        QUESTION_PROGRESS.clear();
    }

    public static PlayerGrandmaster get(Player player) {
        return PlayerGrandmaster.load(player.getPersistentData().getCompound(DATA_KEY));
    }

    public static void set(ServerPlayer player, PlayerGrandmaster data) {
        player.getPersistentData().put(DATA_KEY, data.save());
        sync(player, data);
    }

    public static void sync(ServerPlayer player) {
        sync(player, get(player));
    }

    private static void sync(ServerPlayer player, PlayerGrandmaster d) {
        ModNetwork.sendToPlayer(player, new SyncGrandmasterPacket(
                d.activePathId(), d.currentStep(), d.masteredPathId(), d.specialStatValue(), d.morningsDone()));
    }

    public static void copy(Player from, Player to) {
        if (from.getPersistentData().contains(DATA_KEY)) {
            to.getPersistentData().put(DATA_KEY, from.getPersistentData().getCompound(DATA_KEY).copy());
        }
    }

    public static boolean isInMasterDuel(Player player) {
        return DUEL_SESSIONS.containsKey(player.getUUID());
    }

    public static @Nullable MasterDuelSession duelOf(Player player) {
        return DUEL_SESSIONS.get(player.getUUID());
    }

    public static @Nullable MasterDuelSession duelByMaster(UUID masterId) {
        for (MasterDuelSession s : DUEL_SESSIONS.values()) {
            if (s.masterId.equals(masterId)) return s;
        }
        return null;
    }

    // ---- Martial Sum stat queries & slow growth with use ----

    public static int martialSum(Player player) {
        PlayerGrandmaster d = get(player);
        return d.holdsMartialSum() ? d.specialStatValue() : 0;
    }

    public static double unarmedStaffDamageMultiplier(Player player) {
        return GrandmasterRules.unarmedStaffDamageMultiplier(martialSum(player));
    }

    public static double poiseDamageMultiplier(Player player) {
        return GrandmasterRules.poiseDamageMultiplier(martialSum(player));
    }

    public static double sectTechniqueMultiplier(Player player) {
        return GrandmasterRules.sectTechniqueMultiplier(martialSum(player));
    }

    /** Grants slow Martial Sum practice XP (respects daily cap). */
    public static void awardMartialPractice(ServerPlayer player, int amount) {
        practice(player, GrandmasterRules.PATH_HANGING_MIST, amount);
    }

    /** Slow growth of a path's sixth stat with use. */
    public static void practice(ServerPlayer player, String pathId, int amount) {
        if (amount <= 0) return;
        PlayerGrandmaster d = get(player);
        if (!d.hasMasteredPath() || !pathId.equals(d.masteredPathId()) || d.specialStatValue() >= GrandmasterRules.STAT_MAX) return;

        long today = Math.floorDiv(Math.max(0L, player.serverLevel().getDayTime()), GrandmasterRules.TICKS_PER_DAY);
        if (d.lastXpDay() != today) {
            d.setLastXpDay(today);
            d.setDailyXpEarned(0);
        }
        int remaining = GrandmasterRules.DAILY_GROWTH_XP_CAP - d.dailyXpEarned();
        if (remaining <= 0) return;

        int gained = Math.min(amount, remaining);
        d.setDailyXpEarned(d.dailyXpEarned() + gained);
        d.setStatXp(d.statXp() + gained);

        int needed = GrandmasterRules.xpNeededForNextPoint(d.specialStatValue());
        boolean leveled = false;
        while (d.statXp() >= needed && d.specialStatValue() < GrandmasterRules.STAT_MAX) {
            d.setStatXp(d.statXp() - needed);
            d.setSpecialStatValue(d.specialStatValue() + 1);
            needed = GrandmasterRules.xpNeededForNextPoint(d.specialStatValue());
            leveled = true;
        }
        set(player, d);
        if (leveled) {
            Component msg = Component.translatable("message.projectzero.grandmaster.stat_up",
                    Component.translatable(GrandmasterPathRegistry.get(pathId).statNameKey()), d.specialStatValue())
                    .withStyle(ChatFormatting.GOLD);
            SystemNotices.system(player, NoticeType.LEVEL_UP, Component.translatable("message.projectzero.grandmaster.stat_header"), msg, msg);
            player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                    SoundSource.PLAYERS, 0.7F, 1.3F);
        }
    }

    // ---- Start requirements & switching ----

    public static @Nullable String validateStart(ServerPlayer player, String pathId) {
        GrandmasterPath path = GrandmasterPathRegistry.get(pathId);
        if (path == null) return "Unknown grandmaster path: " + pathId;
        if (!path.implemented()) {
            return Component.translatable(path.nameKey()).getString() + " grandmaster trials are not open yet.";
        }
        PlayerGrandmaster d = get(player);
        long now = player.serverLevel().getDayTime();
        if (path.id().equals(d.activePathId()) && d.currentStep() >= 1 && d.currentStep() <= path.totalSteps()) {
            return "You are already walking this grandmaster path (step " + d.currentStep() + ").";
        }
        if (path.id().equals(d.masteredPathId())) {
            return "You have already mastered this grandmaster path.";
        }
        if ((d.hasActivePath() || d.hasMasteredPath()) && now < d.switchCooldownUntil()) {
            long daysLeft = Math.max(1L, (d.switchCooldownUntil() - now + GrandmasterRules.TICKS_PER_DAY - 1)
                    / GrandmasterRules.TICKS_PER_DAY);
            return "Switching grandmaster paths is on cooldown (" + daysLeft + " in-game day(s) remaining).";
        }
        if (GrandmasterRules.PATH_HANGING_MIST.equals(path.id())) {
            if (StandingService.band(player, StandingService.FACTION_HANGING_MIST) != StandingBand.EXALTED) {
                return "Requires Exalted standing with the Hanging Mist Sect.";
            }
            if (!SectService.get(player).rank().atLeast(SectRank.CORE_DISCIPLE)) {
                return "Requires completing all Hanging Mist Sect trials (Core Disciple rank).";
            }
            ResourceLocation houzhanId = ForgeRegistries.ENTITY_TYPES.getKey(ModEntities.HOUZHAN.get());
            int houzhanKills = houzhanId == null ? 0 : MilestoneTracker.get(player).killsOf(houzhanId);
            if (houzhanKills <= 0) {
                return "Requires defeating the Ape King Houzhan.";
            }
        }
        Component need = com.projectzero.peoples.FolkTrials.startRequirement(player, path.id());
        return need == null ? null : need.getString();
    }

    /** Starts a grandmaster path. If switching from another path, resets the old stat and applies switch cooldown. */
    public static @Nullable String startPath(ServerPlayer player, String pathId, boolean bypassChecks) {
        if (!bypassChecks) {
            String err = validateStart(player, pathId);
            if (err != null) return err;
        }
        GrandmasterPath path = GrandmasterPathRegistry.get(pathId);
        if (path == null) return "Unknown grandmaster path: " + pathId;
        if (!path.implemented()) return "This grandmaster path is not open yet.";

        PlayerGrandmaster d = get(player);
        long now = player.serverLevel().getDayTime();
        if ((d.hasMasteredPath() && !path.id().equals(d.masteredPathId()))
                || (d.hasActivePath() && !path.id().equals(d.activePathId()))) {
            // Switching paths: full reset of old path's stat + long switch cooldown.
            d.setMasteredPathId("");
            d.setSpecialStatValue(0);
            d.setStatXp(0);
            d.setSwitchCooldownUntil(now + GrandmasterRules.SWITCH_PATH_COOLDOWN_TICKS);
        }
        d.setActivePathId(path.id());
        d.setCurrentStep(1);
        d.setMorningsDone(0);
        d.setLastMorningDay(-1L);
        d.setStepCooldownUntil(0L);
        set(player, d);

        Component msg = Component.translatable("message.projectzero.grandmaster.started",
                Component.translatable(path.nameKey()), Component.translatable(path.steps().get(0).nameKey())).withStyle(ChatFormatting.GOLD);
        SystemNotices.system(player, NoticeType.QUEST, Component.literal("GRANDMASTER PATH"), msg, msg);
        return null;
    }

    public static long cooldownDaysRemaining(ServerPlayer player, PlayerGrandmaster d) {
        long now = player.serverLevel().getDayTime();
        if (now >= d.stepCooldownUntil()) return 0L;
        return Math.max(1L, (d.stepCooldownUntil() - now + GrandmasterRules.TICKS_PER_DAY - 1)
                / GrandmasterRules.TICKS_PER_DAY);
    }

    private static void advanceStep(ServerPlayer player, PlayerGrandmaster d, int nextStep, String noticeKey) {
        long now = player.serverLevel().getDayTime();
        d.setCurrentStep(nextStep);
        d.setStepCooldownUntil(now + GrandmasterRules.STEP_COOLDOWN_TICKS);
        set(player, d);

        Component msg = Component.translatable(noticeKey, GrandmasterRules.STEP_COOLDOWN_DAYS)
                .withStyle(ChatFormatting.AQUA);
        SystemNotices.system(player, NoticeType.QUEST, Component.literal("GRANDMASTER TRIAL"), msg, msg);
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                SoundSource.PLAYERS, 0.85F, 1.15F);
    }

    /** For the trials of other paths (peoples/FolkTrials): on to the next step, with the usual wait before it. */
    public static void advance(ServerPlayer player, int nextStep, String noticeKey) {
        advanceStep(player, get(player), nextStep, noticeKey);
    }

    /** A lost trial: the same step again after the usual wait. */
    public static void failStep(ServerPlayer player) {
        PlayerGrandmaster d = get(player);
        d.setStepCooldownUntil(player.serverLevel().getDayTime() + GrandmasterRules.STEP_COOLDOWN_TICKS);
        set(player, d);
    }

    /** The last trial of a path is won. */
    public static void complete(ServerPlayer player, String pathId) {
        PlayerGrandmaster d = get(player);
        d.setActivePathId("");
        d.setCurrentStep(5);
        d.setMasteredPathId(pathId);
        d.setSpecialStatValue(Math.max(GrandmasterRules.STAT_START, d.specialStatValue()));
        d.setStatXp(0);
        d.setStepCooldownUntil(0L);
        set(player, d);

        GrandmasterPath path = GrandmasterPathRegistry.get(pathId);
        if (path != null) {
            TitleService.unlockDirect(player, path.titleId());
        }
        player.connection.send(new ClientboundSetTitleTextPacket(
                Component.literal("GRANDMASTER").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
        player.connection.send(new ClientboundSetSubtitleTextPacket(
                Component.translatable(path != null ? "title.projectzero." + path.titleId().getPath() : "").withStyle(ChatFormatting.AQUA)));
        Component msg = Component.translatable(GrandmasterRules.PATH_HANGING_MIST.equals(pathId)
                        ? "message.projectzero.grandmaster.completed" : "message.projectzero.grandmaster.completed." + pathId)
                .withStyle(ChatFormatting.GOLD);
        SystemNotices.system(player, NoticeType.TITLE, Component.literal("GRANDMASTER"), msg, msg);
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    // ---- Step 1: The Hundred Mornings ----

    public static void tickPlayer(ServerPlayer player) {
        PlayerGrandmaster d = get(player);
        tickMorningDrill(player, d);
        tickPillarCrossing(player, d);
        tickMasterDuel(player);
    }

    private static void tickMorningDrill(ServerPlayer player, PlayerGrandmaster d) {
        if (!GrandmasterRules.PATH_HANGING_MIST.equals(d.activePathId()) || d.currentStep() != 1) {
            MORNING_DRILL_TICKS.remove(player.getUUID());
            return;
        }
        ServerLevel level = player.serverLevel();
        long dayTime = level.getDayTime();
        if (!SectSchedule.isDawn(dayTime)) {
            MORNING_DRILL_TICKS.remove(player.getUUID());
            return;
        }
        long today = Math.floorDiv(Math.max(0L, dayTime), GrandmasterRules.TICKS_PER_DAY);
        if (d.lastMorningDay() == today) return;

        BlockPos yard = SectPlaces.pick(level, SectRole.TRAINING_YARD, player.blockPosition(),
                GrandmasterRules.TRAINING_MARKER_RADIUS, player.getUUID());
        if (yard == null) {
            MORNING_DRILL_TICKS.remove(player.getUUID());
            return;
        }
        // Check that at least one disciple is nearby training in the yard
        List<SectMemberEntity> disciples = level.getEntitiesOfClass(SectMemberEntity.class,
                new AABB(yard).inflate(GrandmasterRules.DISCIPLE_NEARBY_RADIUS),
                m -> m.isAlive() && (m.role() == SectRole.OUTER_DISCIPLE || m.role() == SectRole.SENIOR_DISCIPLE));
        if (disciples.isEmpty()) return;

        int ticks = MORNING_DRILL_TICKS.merge(player.getUUID(), 1, Integer::sum);
        if (ticks == 1) {
            player.displayClientMessage(Component.translatable("message.projectzero.grandmaster.morning_begin",
                    d.morningsDone() + 1, GrandmasterRules.MORNINGS_REQUIRED).withStyle(ChatFormatting.AQUA), true);
        }
        if (ticks % 20 == 0) {
            level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.3, player.getZ(),
                    4, 0.4, 0.1, 0.4, 0.01);
        }
        if (ticks >= GrandmasterRules.MORNING_DRILL_TICKS) {
            MORNING_DRILL_TICKS.remove(player.getUUID());
            d.setLastMorningDay(today);
            d.setMorningsDone(d.morningsDone() + 1);
            if (d.morningsDone() >= GrandmasterRules.MORNINGS_REQUIRED) {
                advanceStep(player, d, 2, "message.projectzero.grandmaster.step1_done");
            } else {
                set(player, d);
                Component msg = Component.translatable("message.projectzero.grandmaster.morning_done",
                        d.morningsDone(), GrandmasterRules.MORNINGS_REQUIRED).withStyle(ChatFormatting.AQUA);
                SystemNotices.system(player, NoticeType.QUEST, Component.literal("DAWN DRILL"), msg, msg);
            }
        }
    }

    // ---- Step 2: The Unfallen Step (Pillar Way crossing) ----

    public static boolean startUnfallenStep(ServerPlayer player) {
        PlayerGrandmaster d = get(player);
        if (!GrandmasterRules.PATH_HANGING_MIST.equals(d.activePathId()) || d.currentStep() != 2) return false;
        long cd = cooldownDaysRemaining(player, d);
        if (cd > 0) {
            SystemNotices.system(player, NoticeType.WARNING, Component.literal("COOLDOWN"),
                    Component.translatable("message.projectzero.grandmaster.step_cooldown", cd)
                            .withStyle(ChatFormatting.YELLOW), null);
            return false;
        }
        if (player.isPassenger()) {
            player.stopRiding();
        }
        cancelPillarSession(player, false);
        PillarSession s = new PillarSession(player.blockPosition(), player.getY(), player.serverLevel().getGameTime());
        PILLAR_SESSIONS.put(player.getUUID(), s);
        Component msg = Component.translatable("message.projectzero.grandmaster.step2_start",
                (int) GrandmasterRules.PILLAR_CROSS_DISTANCE, GrandmasterRules.PILLAR_TIME_LIMIT_TICKS / 20)
                .withStyle(ChatFormatting.AQUA);
        SystemNotices.system(player, NoticeType.QUEST, Component.literal("THE UNFALLEN STEP"), msg, msg);
        return true;
    }

    private static void tickPillarCrossing(ServerPlayer player, PlayerGrandmaster d) {
        PillarSession s = PILLAR_SESSIONS.get(player.getUUID());
        if (s == null) return;
        ServerLevel level = player.serverLevel();
        long elapsed = level.getGameTime() - s.startTick;

        if (player.isPassenger()) {
            failPillarSession(player, "message.projectzero.grandmaster.step2_mount");
            return;
        }
        if (elapsed > GrandmasterRules.PILLAR_TIME_LIMIT_TICKS) {
            failPillarSession(player, "message.projectzero.grandmaster.step2_timeout");
            return;
        }
        if (player.onGround() && player.getY() < s.startY - GrandmasterRules.PILLAR_GROUND_DROP_TOLERANCE) {
            failPillarSession(player, "message.projectzero.grandmaster.step2_fell");
            return;
        }

        double horiz = Math.hypot(player.getX() - (s.startPos.getX() + 0.5), player.getZ() - (s.startPos.getZ() + 0.5));
        if (elapsed % 20 == 0) {
            long secLeft = Math.max(0L, (GrandmasterRules.PILLAR_TIME_LIMIT_TICKS - elapsed) / 20L);
            player.displayClientMessage(Component.literal(String.format(
                    "Unfallen Step: %.0f / %.0fm · %ds left",
                    horiz, GrandmasterRules.PILLAR_CROSS_DISTANCE, secLeft)).withStyle(ChatFormatting.AQUA), true);
        }

        // Spawn harassing Mist Macaques along the way
        s.macaqueCooldown--;
        if (s.macaqueCooldown <= 0 && s.spawnedMacaques.size() < GrandmasterRules.MAX_HARASS_MACAQUES) {
            s.macaqueCooldown = GrandmasterRules.MACAQUE_HARASS_INTERVAL_TICKS;
            MistMacaqueEntity ape = ModEntities.MIST_MACAQUE.get().create(level);
            if (ape != null) {
                Vec3 ahead = player.position().add(player.getLookAngle().scale(6.0));
                ape.moveTo(ahead.x, player.getY() + 1.5, ahead.z, player.getYRot() + 180.0F, 0.0F);
                ape.finalizeSpawn(level, level.getCurrentDifficultyAt(ape.blockPosition()), MobSpawnType.EVENT, null);
                ape.setTarget(player);
                level.addFreshEntity(ape);
                s.spawnedMacaques.add(ape.getUUID());
            }
        }

        if (horiz >= GrandmasterRules.PILLAR_CROSS_DISTANCE) {
            cancelPillarSession(player, true);
            advanceStep(player, d, 3, "message.projectzero.grandmaster.step2_done");
        }
    }

    public static void onPlayerFallDamage(ServerPlayer player) {
        if (PILLAR_SESSIONS.containsKey(player.getUUID())) {
            failPillarSession(player, "message.projectzero.grandmaster.step2_fell");
        }
    }

    private static void failPillarSession(ServerPlayer player, String reasonKey) {
        cancelPillarSession(player, true);
        Component msg = Component.translatable(reasonKey).withStyle(ChatFormatting.RED);
        SystemNotices.system(player, NoticeType.WARNING, Component.literal("TRIAL FAILED"), msg, msg);
    }

    public static void cancelPillarSession(ServerPlayer player, boolean discardMacaques) {
        PillarSession s = PILLAR_SESSIONS.remove(player.getUUID());
        if (s != null && discardMacaques) {
            for (UUID id : s.spawnedMacaques) {
                Entity e = player.serverLevel().getEntity(id);
                if (e != null) e.discard();
            }
        }
    }

    // ---- Step 4: The Duel (Sect Master, 3 bars, non-lethal yield at 15% HP) ----

    public static boolean startMasterDuel(ServerPlayer player, SectMemberEntity master) {
        PlayerGrandmaster d = get(player);
        if (!GrandmasterRules.PATH_HANGING_MIST.equals(d.activePathId()) || d.currentStep() != 4) return false;
        long cd = cooldownDaysRemaining(player, d);
        if (cd > 0) {
            SystemNotices.system(player, NoticeType.WARNING, Component.literal("COOLDOWN"),
                    Component.translatable("message.projectzero.grandmaster.step_cooldown", cd)
                            .withStyle(ChatFormatting.YELLOW), null);
            return false;
        }
        if (master.isSparring()) return false;
        if (player.isPassenger()) player.stopRiding();

        // Dismiss any active companions/summons before the duel (no summons allowed!)
        dismissPlayerSummons(player);

        if (master.isSleeping()) master.stopSleeping();
        BlockPos ring = master.blockPosition().immutable();

        AttributeInstance hp = master.getAttribute(Attributes.MAX_HEALTH);
        AttributeInstance atk = master.getAttribute(Attributes.ATTACK_DAMAGE);
        AttributeInstance arm = master.getAttribute(Attributes.ARMOR);
        double savedHp = hp != null ? hp.getBaseValue() : 20.0;
        double savedAtk = atk != null ? atk.getBaseValue() : 6.0;
        double savedArm = arm != null ? arm.getBaseValue() : 4.0;

        if (hp != null) hp.setBaseValue(GrandmasterRules.DUEL_MASTER_BAR_HP);
        if (atk != null) atk.setBaseValue(GrandmasterRules.DUEL_MASTER_ATTACK);
        if (arm != null) arm.setBaseValue(GrandmasterRules.DUEL_MASTER_ARMOR);
        master.setHealth(master.getMaxHealth());
        master.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.IRON_SHOD_STAFF.get()));
        master.setSparring(true);
        master.setTarget(player);
        player.setHealth(player.getMaxHealth());

        FloorBossController ctrl = FloorBossController.forArenaBoss(
                player.serverLevel(), "gm_master_duel_" + player.getUUID(), ring,
                GrandmasterRules.DUEL_RING_RADIUS, GrandmasterRules.DUEL_BARS, master);
        DUEL_SESSIONS.put(player.getUUID(),
                new MasterDuelSession(master.getUUID(), ring, ctrl, savedHp, savedAtk, savedArm));

        Component msg = Component.translatable("message.projectzero.grandmaster.duel_start")
                .withStyle(ChatFormatting.GOLD);
        SystemNotices.system(player, NoticeType.WARNING, Component.literal("THE DUEL"), msg, msg);
        return true;
    }

    private static void dismissPlayerSummons(ServerPlayer player) {
        AABB box = player.getBoundingBox().inflate(48.0);
        for (Entity e : player.serverLevel().getEntities(player, box)) {
            if (e.getPersistentData().hasUUID("OwnerUUID")
                    && player.getUUID().equals(e.getPersistentData().getUUID("OwnerUUID"))) {
                e.discard();
            } else if (e instanceof net.minecraft.world.entity.TamableAnimal t && player.getUUID().equals(t.getOwnerUUID())) {
                t.setOrderedToSit(true);
            }
        }
    }

    private static void tickMasterDuel(ServerPlayer player) {
        MasterDuelSession s = DUEL_SESSIONS.get(player.getUUID());
        if (s == null) return;
        ServerLevel level = player.serverLevel();
        Entity ent = level.getEntity(s.masterId);
        if (!(ent instanceof SectMemberEntity master) || !master.isAlive()) {
            endMasterDuel(player, false, "message.projectzero.grandmaster.duel_aborted");
            return;
        }
        if (player.isPassenger()) {
            player.stopRiding();
        }
        if (player.blockPosition().distSqr(s.ringCenter) > (GrandmasterRules.DUEL_RING_RADIUS + 4.0)
                * (GrandmasterRules.DUEL_RING_RADIUS + 4.0)) {
            endMasterDuel(player, false, "message.projectzero.grandmaster.duel_ring_out");
            return;
        }
        s.bossController.tick(level, List.of(player));
        // Enforce Mist Mirror visual pulse when master uses Mist Mirror attack
        if ("master_mist_mirror".equals(master.syncedAttackId()) && master.tickCount % 6 == 0) {
            level.sendParticles(ParticleTypes.CLOUD, master.getX(), master.getY() + 1.0, master.getZ(),
                    8, 0.5, 0.5, 0.5, 0.04);
        }
    }

    /** Handles non-lethal 15% HP yield & 3-bar transitions during Step 4 Duel. Returns true if hurt should cancel. */
    public static boolean handleDuelDamage(ServerPlayer player, Entity victim, float amount) {
        MasterDuelSession s = DUEL_SESSIONS.get(player.getUUID());
        if (s == null) return false;

        if (victim == player) {
            float yieldFloor = Math.max(1.0F, player.getMaxHealth() * GrandmasterRules.DUEL_YIELD_RATIO);
            if (player.getHealth() - amount <= yieldFloor) {
                player.setHealth(yieldFloor);
                endMasterDuel(player, false, "message.projectzero.grandmaster.duel_yield_player");
                return true;
            }
            return false;
        }

        if (victim instanceof SectMemberEntity master && master.getUUID().equals(s.masterId)) {
            if (s.bossController.currentBar() < s.bossController.totalBars()) {
                return s.bossController.interceptDamage(player.serverLevel(), master, amount);
            }
            // Final bar (Bar 3): Sect Master yields non-lethally at 15% HP!
            float yieldFloor = Math.max(1.0F, master.getMaxHealth() * GrandmasterRules.DUEL_YIELD_RATIO);
            if (master.getHealth() - amount <= yieldFloor) {
                master.setHealth(yieldFloor);
                endMasterDuel(player, true, "message.projectzero.grandmaster.duel_win");
                return true;
            }
        }
        return false;
    }

    public static void endMasterDuel(ServerPlayer player, boolean victory, @Nullable String msgKey) {
        MasterDuelSession s = DUEL_SESSIONS.remove(player.getUUID());
        if (s == null) return;
        s.bossController.clearBossBar();

        Entity ent = player.serverLevel().getEntity(s.masterId);
        if (ent instanceof SectMemberEntity master) {
            master.setSparring(false);
            AttributeInstance hp = master.getAttribute(Attributes.MAX_HEALTH);
            AttributeInstance atk = master.getAttribute(Attributes.ATTACK_DAMAGE);
            AttributeInstance arm = master.getAttribute(Attributes.ARMOR);
            if (hp != null) hp.setBaseValue(s.savedMaxHp);
            if (atk != null) atk.setBaseValue(s.savedAttack);
            if (arm != null) arm.setBaseValue(s.savedArmor);
            master.setHealth(master.getMaxHealth());
        }
        if (player.isAlive()) {
            player.setHealth(player.getMaxHealth());
        }
        if (msgKey != null) {
            Component msg = Component.translatable(msgKey)
                    .withStyle(victory ? ChatFormatting.GOLD : ChatFormatting.YELLOW);
            SystemNotices.system(player, victory ? NoticeType.QUEST : NoticeType.WARNING,
                    Component.literal("THE DUEL"), msg, msg);
        }
        if (victory) {
            complete(player, GrandmasterRules.PATH_HANGING_MIST);
        } else {
            PlayerGrandmaster d = get(player);
            d.setStepCooldownUntil(player.serverLevel().getDayTime() + GrandmasterRules.STEP_COOLDOWN_TICKS);
            set(player, d);
        }
    }

    public static void onPlayerDisconnect(ServerPlayer player) {
        MORNING_DRILL_TICKS.remove(player.getUUID());
        QUESTION_PROGRESS.remove(player.getUUID());
        cancelPillarSession(player, true);
        endMasterDuel(player, false, null);
    }

    // ---- Dialogue contributor for Sect Master & Elder of Steps ----

    public static void addDialogueOptions(SectMemberEntity npc, ServerPlayer player, List<DialogueOption> options) {
        PlayerGrandmaster d = get(player);
        SectRole role = npc.role();

        if (role == SectRole.SECT_MASTER) {
            if (!GrandmasterRules.PATH_HANGING_MIST.equals(d.activePathId())
                    && !GrandmasterRules.PATH_HANGING_MIST.equals(d.masteredPathId())) {
                options.add(new DialogueOption("gm_ask_start",
                        Component.translatable("dialogue.projectzero.grandmaster.opt.ask_start"), OptionKind.ACTION));
            } else if (GrandmasterRules.PATH_HANGING_MIST.equals(d.activePathId())) {
                if (d.currentStep() == 2) {
                    options.add(new DialogueOption("gm_start_step2",
                            Component.translatable("dialogue.projectzero.grandmaster.opt.step2"), OptionKind.ACTION));
                } else if (d.currentStep() == 3) {
                    options.add(new DialogueOption("gm_start_step3",
                            Component.translatable("dialogue.projectzero.grandmaster.opt.step3"), OptionKind.ACTION));
                } else if (d.currentStep() == 4) {
                    options.add(new DialogueOption("gm_start_step4",
                            Component.translatable("dialogue.projectzero.grandmaster.opt.step4"), OptionKind.ACTION));
                }
            }
        } else if (role == SectRole.ELDER_OF_STEPS
                && GrandmasterRules.PATH_HANGING_MIST.equals(d.activePathId()) && d.currentStep() == 2) {
            options.add(new DialogueOption("gm_start_step2",
                    Component.translatable("dialogue.projectzero.grandmaster.opt.step2"), OptionKind.ACTION));
        }
    }

    public static @Nullable DialogueView handleDialogueChoice(SectMemberEntity npc, ServerPlayer player, String optionId) {
        if ("gm_ask_start".equals(optionId)) {
            String err = validateStart(player, GrandmasterRules.PATH_HANGING_MIST);
            if (err != null) {
                return masterView(npc, Component.literal(err), List.of(
                        new DialogueOption("back", Component.translatable("dialogue.projectzero.choice.back"), OptionKind.TALK),
                        new DialogueOption("close", Component.translatable("dialogue.projectzero.sect.opt.leave"), OptionKind.LEAVE)
                ));
            }
            return masterView(npc, Component.translatable("dialogue.projectzero.grandmaster.confirm_start"), List.of(
                    new DialogueOption("gm_confirm_start",
                            Component.translatable("dialogue.projectzero.grandmaster.opt.confirm_start"), OptionKind.ACTION),
                    new DialogueOption("close", Component.translatable("dialogue.projectzero.sect.opt.leave"), OptionKind.LEAVE)
            ));
        }
        if ("gm_confirm_start".equals(optionId)) {
            String err = startPath(player, GrandmasterRules.PATH_HANGING_MIST, false);
            Component reply = err != null
                    ? Component.literal(err)
                    : Component.translatable("dialogue.projectzero.grandmaster.started_reply");
            return masterView(npc, reply, List.of(
                    new DialogueOption("close", Component.translatable("dialogue.projectzero.sect.opt.leave"), OptionKind.LEAVE)));
        }
        if ("gm_start_step2".equals(optionId)) {
            startUnfallenStep(player);
            return null;
        }
        if ("gm_start_step3".equals(optionId)) {
            PlayerGrandmaster d = get(player);
            long cd = cooldownDaysRemaining(player, d);
            if (cd > 0) {
                return masterView(npc,
                        Component.translatable("message.projectzero.grandmaster.step_cooldown", cd),
                        List.of(new DialogueOption("close", Component.translatable("dialogue.projectzero.sect.opt.leave"), OptionKind.LEAVE)));
            }
            QUESTION_PROGRESS.put(player.getUUID(), 0);
            return buildQuestionView(npc, 0, null);
        }
        if (optionId.startsWith("gm_q_")) {
            return handleQuestionAnswer(npc, player, optionId);
        }
        if ("gm_q_next".equals(optionId)) {
            int nextIdx = QUESTION_PROGRESS.getOrDefault(player.getUUID(), 0);
            return buildQuestionView(npc, nextIdx, null);
        }
        if ("gm_start_step4".equals(optionId)) {
            startMasterDuel(player, npc);
            return null;
        }
        return null;
    }

    private static DialogueView buildQuestionView(SectMemberEntity npc, int qIdx, @Nullable String prefixReply) {
        List<GrandmasterPathRegistry.MistQuestion> qs = GrandmasterPathRegistry.mistQuestions();
        if (qIdx < 0 || qIdx >= qs.size()) {
            return masterView(npc, Component.literal("No questions loaded."), List.of(
                    new DialogueOption("close", Component.translatable("dialogue.projectzero.sect.opt.leave"), OptionKind.LEAVE)));
        }
        GrandmasterPathRegistry.MistQuestion q = qs.get(qIdx);
        List<DialogueOption> opts = new ArrayList<>();
        for (int i = 0; i < q.answers().size(); i++) {
            opts.add(new DialogueOption("gm_q_" + qIdx + "_" + i,
                    Component.literal(q.answers().get(i)), OptionKind.TALK));
        }
        String text = prefixReply != null ? (prefixReply + " " + q.question()) : q.question();
        return masterView(npc, Component.literal(text), opts);
    }

    private static DialogueView handleQuestionAnswer(SectMemberEntity npc, ServerPlayer player, String optionId) {
        String[] parts = optionId.split("_");
        if (parts.length != 4) return null;
        int qIdx = Integer.parseInt(parts[2]);
        int ansIdx = Integer.parseInt(parts[3]);

        List<GrandmasterPathRegistry.MistQuestion> qs = GrandmasterPathRegistry.mistQuestions();
        if (qIdx < 0 || qIdx >= qs.size()) return null;
        GrandmasterPathRegistry.MistQuestion q = qs.get(qIdx);
        String reply = ansIdx >= 0 && ansIdx < q.replies().size() ? q.replies().get(ansIdx) : "";

        if (ansIdx != q.correctIndex()) {
            // Wrong answer -> reset Step 3 progress + apply step cooldown!
            QUESTION_PROGRESS.remove(player.getUUID());
            PlayerGrandmaster d = get(player);
            d.setStepCooldownUntil(player.serverLevel().getDayTime() + GrandmasterRules.STEP_COOLDOWN_TICKS);
            set(player, d);
            return masterView(npc, Component.literal(reply), List.of(
                    new DialogueOption("close", Component.translatable("dialogue.projectzero.sect.opt.leave"), OptionKind.LEAVE)));
        }

        int next = qIdx + 1;
        if (next >= qs.size()) {
            QUESTION_PROGRESS.remove(player.getUUID());
            advanceStep(player, get(player), 4, "message.projectzero.grandmaster.step3_done");
            return masterView(npc, Component.literal(reply), List.of(
                    new DialogueOption("close", Component.translatable("dialogue.projectzero.sect.opt.leave"), OptionKind.LEAVE)));
        }
        QUESTION_PROGRESS.put(player.getUUID(), next);
        return buildQuestionView(npc, next, reply);
    }

    private static DialogueView masterView(SectMemberEntity npc, Component body, List<DialogueOption> options) {
        return new DialogueView(
                npc.getId(),
                Component.translatable(npc.role().titleKey()),
                Component.translatable("grandmaster.projectzero.path.hanging_mist"),
                body,
                options);
    }
}
