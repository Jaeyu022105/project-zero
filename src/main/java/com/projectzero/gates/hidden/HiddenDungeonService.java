package com.projectzero.gates.hidden;

import com.projectzero.ProjectZero;
import com.projectzero.equipment.AccessorySlotType;
import com.projectzero.equipment.EquipmentRules;
import com.projectzero.gates.DungeonSavedData;
import com.projectzero.gates.GateDungeonArena;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateSize;
import com.projectzero.gates.GateService;
import com.projectzero.gates.hidden.rules.HiddenRuleRoom;
import com.projectzero.gates.hidden.rules.HiddenRuleRoomRegistry;
import com.projectzero.gates.hidden.rules.LowArchRoom;
import com.projectzero.gates.hidden.rules.StillWaterRoom;
import com.projectzero.den.shade.MonarchAuthority;
import com.projectzero.den.shade.ShadeRules;
import com.projectzero.jobs.Job;
import com.projectzero.jobs.JobRarity;
import com.projectzero.jobs.JobService;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.OpenHiddenTrialPacket;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import com.projectzero.registry.ModEntities;
import com.projectzero.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Server coordinator for physical Hidden Dungeon sections built beyond gate dungeon boss caverns
 * (DESIGN-DOCUMENT.md §9, ROADMAP items 9 & 28).
 */
public final class HiddenDungeonService {
    private HiddenDungeonService() {}

    /** Story/Act II hook interface so Task 3 plugs in cleanly without circular dependencies. */
    public interface StoryCallbacks {
        default void onDoorWoken(ServerLevel dungeonLevel, HiddenDungeonSavedData.HiddenSection section) {}
        default void onPlayerEnteredHidden(ServerPlayer player, HiddenDungeonSavedData.HiddenSection section) {}
        default void onPlayerTrialChoice(ServerPlayer player, HiddenDungeonSavedData.HiddenSection section, boolean beJudged) {}
        default void onPlayerTrialOutcome(ServerPlayer player, HiddenDungeonSavedData.HiddenSection section, String outcome) {}
    }

    private static StoryCallbacks storyCallbacks = new StoryCallbacks() {};
    private static boolean forceNextHidden = false;
    private static int testDebugSlot = -1;

    public static void setStoryCallbacks(StoryCallbacks callbacks) {
        storyCallbacks = callbacks != null ? callbacks : new StoryCallbacks() {};
    }

    public static boolean toggleForceNext() {
        forceNextHidden = !forceNextHidden;
        return forceNextHidden;
    }

    public static void setForceNext(boolean value) {
        forceNextHidden = value;
    }

    public static boolean isForceNext() {
        return forceNextHidden;
    }

    /**
     * Called when a gate dungeon slot is built by {@link GateDungeonArena}. Decides whether a
     * physical Hidden Section generates behind the boss cavern wall and builds it in place.
     */
    public static @Nullable HiddenDungeonSavedData.HiddenSection maybeBuildHiddenSection(
            ServerLevel dungeonLevel, int slot, GateRank rank, GateSize size, boolean sea) {
        if (sea) return null; // Sea dungeons are flooded; hidden sections live in dry stone caverns.

        DungeonSavedData.DungeonRecord rec = DungeonSavedData.get(dungeonLevel).record(slot);
        boolean kneelingCourt = rec != null && rec.scriptedKneelingCourt;
        UUID storyOwner = rec != null ? rec.storyOwner : null;

        boolean shouldBuild;
        if (kneelingCourt) {
            shouldBuild = true;
        } else if (forceNextHidden) {
            forceNextHidden = false;
            shouldBuild = true;
        } else {
            boolean enabled = HiddenDungeonRules.RULE_HIDDEN_DUNGEONS == null
                    || dungeonLevel.getGameRules().getBoolean(HiddenDungeonRules.RULE_HIDDEN_DUNGEONS);
            if (!enabled) return null;
            // A dungeon behind an overworld ruin's seal always holds the hidden section: that is what the seal hides.
            shouldBuild = rec != null && rec.hidden
                    || dungeonLevel.random.nextDouble() < HiddenDungeonRules.hiddenSectionChance(rank);
        }
        if (!shouldBuild) return null;

        HiddenDungeonSavedData.HiddenSection section = HiddenSectionBuilder.build(
                dungeonLevel, slot, rank, size, false, kneelingCourt, storyOwner);
        HiddenDungeonSavedData.get(dungeonLevel).put(section);
        ProjectZero.LOGGER.info("[HiddenDungeon] Built physical hidden section in slot {} (rank={}, kneelingCourt={})",
                slot, rank, kneelingCourt);
        return section;
    }

    /** Called when the gate dungeon boss dies. Wakes the dormant Great Stone Door if present. */
    public static void wakeGreatDoor(ServerLevel dungeonLevel, int slot) {
        HiddenDungeonSavedData data = HiddenDungeonSavedData.get(dungeonLevel);
        HiddenDungeonSavedData.HiddenSection section = data.get(slot);
        if (section == null || section.doorState != HiddenDungeonSavedData.DoorState.DORMANT) return;

        section.doorState = HiddenDungeonSavedData.DoorState.OPENING;
        section.doorAnimTick = 0;
        data.setDirty();

        BlockPos door = section.doorCenter;
        dungeonLevel.playSound(null, door.getX() + 0.5, door.getY() + 3.0, door.getZ() + 0.5,
                SoundEvents.WARDEN_EMERGE, SoundSource.BLOCKS, 1.8F, 0.55F);

        for (ServerPlayer p : playersInBossOrSection(dungeonLevel, section)) {
            if (!section.kneelingCourt) {
                SystemNotices.system(p, NoticeType.STORY,
                        Component.translatable("hidden.projectzero.door.title"),
                        Component.translatable("hidden.projectzero.door.wakes"),
                        Component.translatable("hidden.projectzero.door.wakes").withStyle(ChatFormatting.AQUA));
            }
        }
        storyCallbacks.onDoorWoken(dungeonLevel, section);
    }

    /** Server tick for all active Hidden Sections inside {@code projectzero:dungeon}. */
    public static void tickDungeonLevel(ServerLevel dungeonLevel) {
        HiddenDungeonSavedData data = HiddenDungeonSavedData.get(dungeonLevel);
        for (HiddenDungeonSavedData.HiddenSection section : data.all()) {
            tickSection(dungeonLevel, data, section);
        }
    }

    private static void tickSection(ServerLevel level, HiddenDungeonSavedData data,
                                    HiddenDungeonSavedData.HiddenSection section) {
        // 1. Animate the Great Stone Door waking and parting open.
        if (section.doorState == HiddenDungeonSavedData.DoorState.OPENING) {
            section.doorAnimTick++;
            int t = section.doorAnimTick;
            BlockPos d = section.doorCenter;
            if (t % 6 == 0) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE.defaultBlockState()),
                        d.getX() + 0.5, d.getY() + 4.0, d.getZ() - 0.4, 18, 2.2, 3.0, 0.3, 0.06);
                level.sendParticles(ParticleTypes.END_ROD,
                        d.getX() + 0.5, d.getY() + 4.0, d.getZ() - 0.3, 8, 0.25, 2.8, 0.15, 0.01);
            }
            if (t == 15 || t == 40 || t == 65) {
                level.playSound(null, d.getX() + 0.5, d.getY() + 3.0, d.getZ() + 0.5,
                        SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.6F, 0.45F);
            }
            if (t == 20) HiddenSectionBuilder.setGreatDoorOpenStep(level, section, 1);
            else if (t == 42) HiddenSectionBuilder.setGreatDoorOpenStep(level, section, 2);
            else if (t == 62) HiddenSectionBuilder.setGreatDoorOpenStep(level, section, 3);
            else if (t >= HiddenDungeonRules.DOOR_OPEN_TICKS) {
                HiddenSectionBuilder.setGreatDoorOpenStep(level, section, 4);
                section.doorState = HiddenDungeonSavedData.DoorState.OPEN;
                level.playSound(null, d.getX() + 0.5, d.getY() + 3.0, d.getZ() + 0.5,
                        SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.5F, 0.5F);
                data.setDirty();
            }
            return;
        }

        List<ServerPlayer> insidePlayers = new ArrayList<>();
        List<ServerPlayer> bossCavernPlayers = new ArrayList<>();
        for (ServerPlayer sp : level.players()) {
            if (!sp.isAlive() || sp.isSpectator()) continue;
            if (section.isInsideHiddenSection(sp.blockPosition())) {
                insidePlayers.add(sp);
            } else if (Math.abs(sp.getX() - section.doorCenter.getX()) <= 34
                    && sp.getZ() >= section.doorCenter.getZ() - 56
                    && sp.getZ() < section.doorCenter.getZ() + 2) {
                bossCavernPlayers.add(sp);
            }
        }

        // 2. Track players crossing the Great Door threshold & grind the door shut behind the party.
        for (ServerPlayer sp : insidePlayers) {
            if (section.enteredPlayers.add(sp.getUUID())) {
                data.setDirty();
                if (section.kneelingCourt) {
                    SystemNotices.system(sp, NoticeType.STORY,
                            Component.translatable("story.projectzero.act2.court.title"),
                            Component.translatable("story.projectzero.act2.court.enter1"),
                            Component.translatable("story.projectzero.act2.court.enter1").withStyle(ChatFormatting.AQUA));
                    SystemNotices.system(sp, NoticeType.STORY,
                            Component.translatable("story.projectzero.act2.court.title"),
                            Component.translatable("story.projectzero.act2.court.enter2"),
                            Component.translatable("story.projectzero.act2.court.enter2").withStyle(ChatFormatting.AQUA));
                }
                storyCallbacks.onPlayerEnteredHidden(sp, section);
            }
        }

        if (section.doorState == HiddenDungeonSavedData.DoorState.OPEN && !insidePlayers.isEmpty()) {
            boolean allPastThreshold = insidePlayers.stream().allMatch(p -> p.getZ() >= section.doorCenter.getZ() + 5.0);
            if (bossCavernPlayers.isEmpty() && allPastThreshold) {
                sealGreatDoorShut(level, data, section, insidePlayers);
            } else {
                if (section.sealCountdown < 0) {
                    section.sealCountdown = HiddenDungeonRules.DOOR_SEAL_GRACE_TICKS;
                } else if (section.sealCountdown > 0) {
                    section.sealCountdown--;
                } else if (allPastThreshold) {
                    sealGreatDoorShut(level, data, section, insidePlayers);
                }
            }
        }

        if (insidePlayers.isEmpty() && section.trialState != HiddenDungeonSavedData.TrialState.ACTIVE) {
            return;
        }

        // 3. Tick rule rooms.
        for (HiddenDungeonSavedData.RoomInstance room : section.rooms) {
            HiddenRuleRoom rule = HiddenRuleRoomRegistry.get(room.ruleId);
            if (rule == null) continue;
            AABB box = room.bounds();
            List<ServerPlayer> inRoom = new ArrayList<>();
            for (ServerPlayer sp : insidePlayers) {
                if (box.contains(sp.position())) {
                    inRoom.add(sp);
                }
            }
            if (!inRoom.isEmpty()) {
                if (!room.initialized) {
                    room.initialized = true;
                    rule.onInitialize(level, section, room);
                    data.setDirty();
                }
                for (ServerPlayer sp : inRoom) {
                    if (room.announcedPlayers.add(sp.getUUID())) {
                        Component line = Component.translatable(rule.crypticLineKey());
                        SystemNotices.system(sp, NoticeType.STORY,
                                Component.translatable("hidden.projectzero.system.header"),
                                line, line.copy().withStyle(ChatFormatting.AQUA));
                        data.setDirty();
                    }
                }
                rule.tick(level, section, room, inRoom);
            }
        }

        // 4. Trial Room detection, judgement window, and combined-rules Warden fight.
        AABB trialBox = section.trialBounds();
        List<ServerPlayer> inTrial = new ArrayList<>();
        for (ServerPlayer sp : insidePlayers) {
            if (trialBox.contains(sp.position())) {
                inTrial.add(sp);
            }
        }

        if (section.trialState == HiddenDungeonSavedData.TrialState.WAITING && !inTrial.isEmpty()) {
            for (ServerPlayer sp : inTrial) {
                if (section.leftPlayers.contains(sp.getUUID()) || section.diedPlayers.contains(sp.getUUID())) continue;
                if (section.promptedPlayers.add(sp.getUUID())) {
                    SystemNotices.system(sp, NoticeType.STORY,
                            Component.translatable("hidden.projectzero.trial.title"),
                            Component.translatable("hidden.projectzero.trial.line1"),
                            Component.translatable("hidden.projectzero.trial.line1").withStyle(ChatFormatting.AQUA));
                    ModNetwork.sendToPlayer(sp, new OpenHiddenTrialPacket(section.slot, section.kneelingCourt));
                    data.setDirty();
                }
            }
        } else if (section.trialState == HiddenDungeonSavedData.TrialState.ACTIVE) {
            tickActiveTrial(level, data, section, inTrial);
        }
    }

    private static void sealGreatDoorShut(ServerLevel level, HiddenDungeonSavedData data,
                                          HiddenDungeonSavedData.HiddenSection section,
                                          List<ServerPlayer> insidePlayers) {
        HiddenSectionBuilder.setGreatDoorOpenStep(level, section, 0);
        section.doorState = HiddenDungeonSavedData.DoorState.SEALED_SHUT;
        section.sealCountdown = -1;
        data.setDirty();

        BlockPos d = section.doorCenter;
        level.playSound(null, d.getX() + 0.5, d.getY() + 3.0, d.getZ() + 0.5,
                SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1.6F, 0.45F);
        for (ServerPlayer sp : insidePlayers) {
            sp.displayClientMessage(Component.translatable("hidden.projectzero.door.sealed")
                    .withStyle(ChatFormatting.GRAY), true);
        }
    }

    private static void tickActiveTrial(ServerLevel level, HiddenDungeonSavedData data,
                                        HiddenDungeonSavedData.HiddenSection section,
                                        List<ServerPlayer> inTrial) {
        // Combined rules in the Trial Room:
        // (a) Flank Stone Statues move when unwatched.
        List<StoneStatueEntity> statues = level.getEntitiesOfClass(StoneStatueEntity.class, section.trialBounds().inflate(1.5));
        for (StoneStatueEntity statue : statues) {
            statue.tickTurnedFaceRule(level, inTrial, null);
        }

        // (b) Flanking water troughs punish sprinting or jumping with wall sentinel bolts.
        long now = level.getGameTime();
        int leftWallX = section.trialMin.getX() + 1;
        int rightWallX = section.trialMax.getX() - 1;
        int floorY = section.trialMin.getY();
        for (ServerPlayer sp : inTrial) {
            if (sp.isCreative() || sp.isSpectator()) continue;
            StillWaterRoom.checkDisturbance(level, leftWallX, rightWallX, floorY, sp, now);
        }

        // Check if any living judged player remains inside the Trial Room.
        boolean anyJudgedAlive = false;
        for (ServerPlayer sp : inTrial) {
            if (section.judgedPlayers.contains(sp.getUUID()) && sp.isAlive()) {
                anyJudgedAlive = true;
                break;
            }
        }
        if (!anyJudgedAlive && !section.judgedPlayers.isEmpty()) {
            // Everyone being judged died or left the dimension.
            section.trialState = HiddenDungeonSavedData.TrialState.CLOSED;
            cleanupTrialEntities(level, section);
            HiddenSectionBuilder.setTrialEntranceSealed(level, section, false);
            data.setDirty();
            return;
        }

        // Fallback safety: if Warden entity disappeared without calling die(), pass cleanly.
        if (section.wardenUuid != null) {
            Entity warden = level.getEntity(section.wardenUuid);
            if (warden == null || !warden.isAlive()) {
                onWardenDefeated(level, section.slot);
            }
        }
    }

    /** Server-validated handler for {@link com.projectzero.network.HiddenTrialChoicePacket}. */
    public static void handleTrialChoice(ServerPlayer player, int slot, boolean beJudged) {
        ServerLevel level = player.serverLevel();
        if (!level.dimension().equals(GateService.DUNGEON)) return;

        HiddenDungeonSavedData data = HiddenDungeonSavedData.get(level);
        HiddenDungeonSavedData.HiddenSection section = data.get(slot);
        if (section == null) return;
        if (!player.isAlive() || !section.trialBounds().inflate(2.0).contains(player.position())) return;
        if (section.leftPlayers.contains(player.getUUID()) || section.diedPlayers.contains(player.getUUID())) return;

        storyCallbacks.onPlayerTrialChoice(player, section, beJudged);

        if (!beJudged) {
            // "Leave with your life": open side passage back to boss cavern, no advancement, close section for them.
            section.leftPlayers.add(player.getUUID());
            HiddenSectionBuilder.setSidePassageOpen(level, section, true);
            BlockPos sideDoor = new BlockPos(section.trialMax.getX(), section.trialMin.getY() + 2, section.trialMin.getZ() + 4);
            level.playSound(null, sideDoor.getX(), sideDoor.getY(), sideDoor.getZ(),
                    SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 1.3F, 0.6F);
            level.sendParticles(ParticleTypes.END_ROD, sideDoor.getX(), sideDoor.getY(), sideDoor.getZ(),
                    20, 0.4, 1.0, 0.8, 0.03);

            SystemNotices.system(player, NoticeType.STORY,
                    Component.translatable("hidden.projectzero.trial.title"),
                    Component.translatable("hidden.projectzero.trial.left"),
                    Component.translatable("hidden.projectzero.trial.left").withStyle(ChatFormatting.GRAY));

            if (section.trialState == HiddenDungeonSavedData.TrialState.WAITING && section.judgedPlayers.isEmpty()) {
                // If nobody chose to be judged yet and nobody else is waiting, close the trial cleanly.
                boolean othersWaiting = false;
                for (ServerPlayer sp : level.players()) {
                    if (sp != player && sp.isAlive() && section.trialBounds().contains(sp.position())
                            && !section.leftPlayers.contains(sp.getUUID())) {
                        othersWaiting = true;
                        break;
                    }
                }
                if (!othersWaiting) {
                    section.trialState = HiddenDungeonSavedData.TrialState.CLOSED;
                }
            }
            data.setDirty();
            storyCallbacks.onPlayerTrialOutcome(player, section, "left");
            return;
        }

        // "Be judged": seal the Trial Room, spawn the Warden + 2 flank statues if not already active.
        if (section.trialState == HiddenDungeonSavedData.TrialState.PASSED
                || section.trialState == HiddenDungeonSavedData.TrialState.CLOSED) {
            return;
        }
        section.judgedPlayers.add(player.getUUID());
        if (section.trialState == HiddenDungeonSavedData.TrialState.WAITING) {
            section.trialState = HiddenDungeonSavedData.TrialState.ACTIVE;
            HiddenSectionBuilder.setTrialEntranceSealed(level, section, true);
            HiddenSectionBuilder.setSidePassageOpen(level, section, false);
            spawnTrialEncounter(level, section);
        }
        data.setDirty();
    }

    private static void spawnTrialEncounter(ServerLevel level, HiddenDungeonSavedData.HiddenSection section) {
        int cx = section.doorCenter.getX();
        int fy = section.trialMin.getY();
        int z0 = section.trialMin.getZ();
        int zLen = section.trialMax.getZ() - z0;

        // Spawn the Warden (or "The Kneeling Warden" rising from the front row of the Kneeling Court).
        HiddenWardenEntity warden = ModEntities.HIDDEN_WARDEN.get().create(level);
        if (warden != null) {
            double wz = z0 + zLen - 7.5;
            warden.moveTo(cx + 0.5, fy + 1.0, wz, 180.0F, 0.0F);
            warden.configure(section.slot, section.rank, section.kneelingCourt);
            level.addFreshEntity(warden);
            section.wardenUuid = warden.getUUID();

            level.playSound(null, cx + 0.5, fy + 2.0, wz, SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 1.5F, 0.75F);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, cx + 0.5, fy + 2.5, wz, 35, 1.5, 2.0, 1.5, 0.06);
        }

        // Spawn 2 flanking Stone Statues so the Turned Faces rule stays active during the trial.
        for (int side : new int[]{-1, 1}) {
            StoneStatueEntity statue = ModEntities.STONE_STATUE.get().create(level);
            if (statue == null) continue;
            double sx = cx + side * 6.5 + 0.5;
            double sz = z0 + 11.5;
            float yaw = side < 0 ? -90.0F : 90.0F;
            statue.moveTo(sx, fy + 1.0, sz, yaw, 0.0F);
            statue.yBodyRot = yaw;
            statue.yHeadRot = yaw;
            statue.setHiddenSlot(section.slot);
            level.addFreshEntity(statue);
        }
    }

    /** Called by {@link HiddenWardenEntity#die} when all three glowing seals have been broken. */
    public static void onWardenDefeated(ServerLevel level, int slot) {
        HiddenDungeonSavedData data = HiddenDungeonSavedData.get(level);
        HiddenDungeonSavedData.HiddenSection section = data.get(slot);
        if (section == null || section.trialState == HiddenDungeonSavedData.TrialState.PASSED) return;

        section.trialState = HiddenDungeonSavedData.TrialState.PASSED;
        section.wardenUuid = null;
        cleanupTrialEntities(level, section);

        // Reopen Trial Room entrance, side return passage, and Great Stone Door!
        HiddenSectionBuilder.setTrialEntranceSealed(level, section, false);
        HiddenSectionBuilder.setSidePassageOpen(level, section, true);
        HiddenSectionBuilder.setGreatDoorOpenStep(level, section, 4);
        section.doorState = HiddenDungeonSavedData.DoorState.REOPENED;
        data.setDirty();

        // Judge every living player inside the trial room separately.
        AABB box = section.trialBounds().inflate(3.0);
        for (ServerPlayer sp : level.players()) {
            if (!sp.isAlive() || sp.isSpectator()) continue;
            if (!box.contains(sp.position())) continue;
            if (section.leftPlayers.contains(sp.getUUID()) || section.diedPlayers.contains(sp.getUUID())) continue;

            // Fire story outcome first so Kneeling Court judgement lines lead into the advancement notice.
            storyCallbacks.onPlayerTrialOutcome(sp, section, "judged");
            rewardTrialPass(sp, section);
        }
    }

    private static void rewardTrialPass(ServerPlayer player, HiddenDungeonSavedData.HiddenSection section) {
        if (monarchAwakens(player, section.rank)) return;
        String source = section.kneelingCourt ? "kneeling_court" : "hidden_dungeon";
        Job advanced = JobService.advance(player, source);
        if (advanced != null) {
            return;
        }

        // Player already holds an advanced form or has no base job: grant an Awakening Shard + Rare accessory.
        ItemStack shard = new ItemStack(ModItems.AWAKENING_SHARD.get());
        if (!player.getInventory().add(shard)) {
            player.drop(shard, false);
        }
        AccessorySlotType slotType = EquipmentRules.randomDroppableSlot(player.getRandom());
        ItemStack acc = EquipmentRules.rollItem(player.getRandom(), slotType, JobRarity.RARE, section.rank);
        if (!player.getInventory().add(acc)) {
            player.drop(acc, false);
        }
        SystemNotices.system(player, NoticeType.ITEM,
                Component.translatable("hidden.projectzero.reward.fallback.title"),
                Component.translatable("hidden.projectzero.reward.fallback.body", acc.getHoverName()),
                Component.translatable("hidden.projectzero.reward.fallback.body", acc.getHoverName())
                        .withStyle(ChatFormatting.AQUA));
    }

    /** The rare second awakening of a legendary job, only while nobody on the server holds the authority above it (§8, §24c). */
    private static boolean monarchAwakens(ServerPlayer player, com.projectzero.gates.GateRank rank) {
        Job monarch = MonarchAuthority.crownOver(JobService.currentJob(player)), now = JobService.advancedJob(player);
        if (monarch == null || now != null && now.monarch() || !MonarchAuthority.get(player.server).freeFor(player, monarch.id())
                || player.getRandom().nextDouble() >= ShadeRules.awakeningChance(rank, now != null)) return false;
        JobService.assign(player, monarch);
        return true;
    }

    /** Called when a player dies inside {@code projectzero:dungeon}. */
    public static void onPlayerDeath(ServerPlayer player) {
        if (!player.serverLevel().dimension().equals(GateService.DUNGEON)) return;
        ServerLevel level = player.serverLevel();
        HiddenDungeonSavedData data = HiddenDungeonSavedData.get(level);
        HiddenDungeonSavedData.HiddenSection section = data.findContaining(player.blockPosition());
        if (section == null) return;

        section.diedPlayers.add(player.getUUID());
        data.setDirty();
        SystemNotices.system(player, NoticeType.WARNING,
                Component.translatable("hidden.projectzero.trial.title"),
                Component.translatable("hidden.projectzero.trial.failed"),
                Component.translatable("hidden.projectzero.trial.failed").withStyle(ChatFormatting.RED));
        storyCallbacks.onPlayerTrialOutcome(player, section, "died");
    }

    private static void cleanupTrialEntities(ServerLevel level, HiddenDungeonSavedData.HiddenSection section) {
        AABB box = section.trialBounds().inflate(3.0);
        for (StoneStatueEntity s : level.getEntitiesOfClass(StoneStatueEntity.class, box)) {
            s.discard();
        }
        for (HiddenWardenEntity w : level.getEntitiesOfClass(HiddenWardenEntity.class, box)) {
            if (w.isAlive()) w.discard();
        }
    }

    private static List<ServerPlayer> playersInBossOrSection(ServerLevel level, HiddenDungeonSavedData.HiddenSection section) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer sp : level.players()) {
            if (!sp.isAlive() || sp.isSpectator()) continue;
            if (Math.abs(sp.getX() - section.doorCenter.getX()) <= 40
                    && sp.getZ() >= section.doorCenter.getZ() - 56
                    && sp.getZ() <= section.trialMax.getZ() + 4) {
                out.add(sp);
            }
        }
        return out;
    }

    // ---- Debug / Operator Command Helpers ----

    /** Resets the Hidden Section containing {@code player} (or the last debug slot). */
    public static boolean resetNearest(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return false;
        ServerLevel dungeonLevel = server.getLevel(GateService.DUNGEON);
        if (dungeonLevel == null) return false;

        HiddenDungeonSavedData data = HiddenDungeonSavedData.get(dungeonLevel);
        HiddenDungeonSavedData.HiddenSection section = null;
        if (player.serverLevel().dimension().equals(GateService.DUNGEON)) {
            section = data.findContaining(player.blockPosition());
            if (section == null) {
                int slot = player.getPersistentData().getInt(GateService.ACTIVE_SLOT_KEY);
                section = data.get(slot);
            }
        }
        if (section == null && testDebugSlot >= 0) {
            section = data.get(testDebugSlot);
        }
        if (section == null) return false;

        // Clear all statues & warden in the entire hidden section.
        AABB fullBox = new AABB(
                section.doorCenter.getX() - 25, section.trialMin.getY() - 2, section.doorCenter.getZ() - 2,
                section.doorCenter.getX() + 25, section.trialMax.getY() + 4, section.trialMax.getZ() + 4);
        for (StoneStatueEntity s : dungeonLevel.getEntitiesOfClass(StoneStatueEntity.class, fullBox)) s.discard();
        for (HiddenWardenEntity w : dungeonLevel.getEntitiesOfClass(HiddenWardenEntity.class, fullBox)) w.discard();

        section.doorState = HiddenDungeonSavedData.DoorState.OPEN;
        section.doorAnimTick = HiddenDungeonRules.DOOR_OPEN_TICKS;
        section.sealCountdown = -1;
        section.trialState = HiddenDungeonSavedData.TrialState.WAITING;
        section.wardenUuid = null;
        section.enteredPlayers.clear();
        section.promptedPlayers.clear();
        section.judgedPlayers.clear();
        section.leftPlayers.clear();
        section.diedPlayers.clear();
        for (HiddenDungeonSavedData.RoomInstance r : section.rooms) {
            r.initialized = false;
            r.unlocked = false;
            r.progressTicks = 0;
            r.announcedPlayers.clear();
            if (LowArchRoom.ID.equals(r.ruleId)) {
                LowArchRoom.setSlabOpenRows(dungeonLevel, r.exitFloor.getX(), r.exitFloor.getY(), r.exitFloor.getZ() - 1, 0);
            }
        }
        HiddenSectionBuilder.setGreatDoorOpenStep(dungeonLevel, section, 4);
        HiddenSectionBuilder.setTrialEntranceSealed(dungeonLevel, section, false);
        HiddenSectionBuilder.setSidePassageOpen(dungeonLevel, section, false);
        data.setDirty();
        return true;
    }

    /** Teleports an operator directly to a specific rule room or {@code trial} inside a test hidden build. */
    public static boolean teleportToTestRoom(ServerPlayer player, String roomId) {
        MinecraftServer server = player.getServer();
        if (server == null) return false;
        ServerLevel dungeonLevel = server.getLevel(GateService.DUNGEON);
        if (dungeonLevel == null) return false;

        HiddenDungeonSavedData data = HiddenDungeonSavedData.get(dungeonLevel);
        HiddenDungeonSavedData.HiddenSection section = testDebugSlot >= 0 ? data.get(testDebugSlot) : null;
        // The scripted court has the first three rooms; the others are looked for in an ordinary section of their own.
        boolean special = HiddenRuleRoomRegistry.get(roomId) != null && !List.of("turned_faces", "still_water", "low_arch").contains(roomId);
        if (section != null && special && section.rooms.stream().noneMatch(r -> r.ruleId.equals(roomId))) section = null;
        if (section == null) {
            DungeonSavedData dData = DungeonSavedData.get(dungeonLevel);
            DungeonSavedData.DungeonRecord rec = dData.allocate(
                    GateRank.D, GateSize.SMALL, player.serverLevel().dimension().location(),
                    player.blockPosition(), true, false);
            rec.scriptedKneelingCourt = !special;
            if (special) {
                HiddenRuleRoomRegistry.want(roomId);
                forceNextHidden = true;
            }
            GateDungeonArena.buildAndPopulate(dungeonLevel, rec.slot, rec.rank, rec.size, false, 0);
            dData.markBuilt(rec.slot);
            testDebugSlot = rec.slot;
            section = data.get(rec.slot);
            if (section != null) {
                section.doorState = HiddenDungeonSavedData.DoorState.OPEN;
                HiddenSectionBuilder.setGreatDoorOpenStep(dungeonLevel, section, 4);
                data.setDirty();
            }
        }
        if (section == null) return false;

        BlockPos dest = null;
        if ("trial".equalsIgnoreCase(roomId) || "court".equalsIgnoreCase(roomId)) {
            dest = section.trialEntry;
        } else if ("door".equalsIgnoreCase(roomId)) {
            dest = section.doorCenter.offset(0, 1, -3);
        } else {
            for (HiddenDungeonSavedData.RoomInstance r : section.rooms) {
                if (r.ruleId.equalsIgnoreCase(roomId)) {
                    dest = r.entryFloor.offset(0, 1, 1);
                    break;
                }
            }
        }
        if (dest == null) return false;

        player.getPersistentData().putInt(GateService.ACTIVE_SLOT_KEY, section.slot);
        player.teleportTo(dungeonLevel, dest.getX() + 0.5, dest.getY(), dest.getZ() + 0.5, 0.0F, 0.0F);
        return true;
    }
}
