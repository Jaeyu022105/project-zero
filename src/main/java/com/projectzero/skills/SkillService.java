package com.projectzero.skills;

import com.projectzero.ProjectZero;
import com.projectzero.domain.LibraryDomain;
import com.projectzero.domain.ReawakeningVision;
import com.projectzero.jobs.JobRules;
import com.projectzero.leveling.LevelingService;
import com.projectzero.leveling.StatEffects;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncSkillsPacket;
import com.projectzero.ui.NoticeRules;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Server-side API for player skills, mana, slots, and cooldowns (DESIGN-DOCUMENT.md §4).
 */
public final class SkillService {
    private SkillService() {}

    public static final String DATA_KEY = ProjectZero.MOD_ID + ":skills";

    public static int maxMana(Player player) {
        // Mana attunement grows max mana from use (MAGIC-COMBAT-PLAN §10d).
        return StatEffects.maxMana(player, LevelingService.get(player))
                + com.projectzero.magic.MageProgress.attunementBonus(player)
                + com.projectzero.magic.armor.MageArmor.bonusMana(player);
    }

    public static PlayerSkills get(Player player) {
        PlayerSkills data = PlayerSkills.load(player.getPersistentData().getCompound(DATA_KEY));
        data.ensureInitialized(maxMana(player));
        return data;
    }

    public static void set(ServerPlayer player, PlayerSkills skills) {
        skills.ensureInitialized(maxMana(player));
        player.getPersistentData().put(DATA_KEY, skills.save());
        sync(player, skills);
    }

    /** Saves without sending a network packet (used by per-tick cooldown/regen updates; synced once/sec or on change). */
    private static void saveQuiet(ServerPlayer player, PlayerSkills skills) {
        player.getPersistentData().put(DATA_KEY, skills.save());
    }

    public static void sync(ServerPlayer player) {
        sync(player, get(player));
    }

    private static void sync(ServerPlayer player, PlayerSkills skills) {
        int max = maxMana(player);
        skills.ensureInitialized(max);
        Map<ResourceLocation, SyncSkillsPacket.SkillMeta> meta = new HashMap<>();
        ResourceLocation currentJob = com.projectzero.jobs.JobService.get(player).jobId();
        for (ResourceLocation id : skills.learned()) {
            Skill def = SkillRegistry.get(id);
            if (def != null) {
                int keep = SyncSkillsPacket.KEEP_NONE;
                if (currentJob != null && def.source() == SkillSource.JOB && def.job().filter(currentJob::equals).isPresent()) {
                    keep = skills.isPermanentlyKept(currentJob, id) ? SyncSkillsPacket.KEEP_BANKED : SyncSkillsPacket.KEEP_PICKABLE;
                }
                meta.put(id, new SyncSkillsPacket.SkillMeta(def.type() == SkillType.ACTIVE,
                        effectiveManaCost(def, skills.tierOf(id)), keep));
            }
        }
        ModNetwork.sendToPlayer(player, new SyncSkillsPacket(skills, max, meta));
    }

    /** Teaches a skill to the player (auto-slotting into a free keybind slot if active). */
    public static boolean learn(ServerPlayer player, Skill skill, boolean notify) {
        PlayerSkills data = get(player);
        if (!data.addSkill(skill.id(), skill.type() == SkillType.ACTIVE)) {
            return false;
        }
        set(player, data);
        if (notify) {
            Component chat = Component.literal("Skill learned: ").withStyle(ChatFormatting.WHITE)
                    .append(skill.displayName().copy().withStyle(ChatFormatting.AQUA));
            SystemNotices.system(player, NoticeType.SKILL, NoticeType.SKILL.defaultTitle(),
                    skill.displayName().copy().withStyle(ChatFormatting.AQUA), chat);
        }
        return true;
    }

    /** Auto-grants any basic skills unlocked up to {@code playerLevel}. */
    public static void grantBasicSkillsForLevel(ServerPlayer player, int playerLevel, boolean notify) {
        for (Skill skill : SkillRegistry.basicSkillsForLevel(playerLevel)) {
            learn(player, skill, notify);
        }
    }

    /** Auto-grants any job skills unlocked for {@code jobId} up to {@code jobLevel}. */
    public static void grantJobSkills(ServerPlayer player, ResourceLocation jobId, int jobLevel, boolean notify) {
        for (Skill skill : SkillRegistry.jobSkillsFor(jobId, jobLevel)) {
            learn(player, skill, notify);
        }
    }

    public static boolean forget(ServerPlayer player, ResourceLocation skillId) {
        PlayerSkills data = get(player);
        if (!data.removeSkill(skillId)) return false;
        set(player, data);
        return true;
    }

    public static boolean assignSlot(ServerPlayer player, int slotIndex, ResourceLocation skillId) {
        return assignSlot(player, get(player).activePreset(), slotIndex, skillId);
    }

    /** Puts a learned active skill (or nothing) in a slot of any preset. Sent from the Skills window. */
    public static boolean assignSlot(ServerPlayer player, int preset, int slotIndex, ResourceLocation skillId) {
        if (slotIndex < 0 || slotIndex >= SkillRules.ACTIVE_SLOTS) return false;
        if (preset < 0 || preset >= SkillRules.PRESETS) return false;
        PlayerSkills data = get(player);
        if (skillId != null) {
            if (!data.hasLearned(skillId)) return false;
            Skill def = SkillRegistry.get(skillId);
            if (def == null || def.type() != SkillType.ACTIVE) return false;
        }
        data.setSlot(preset, slotIndex, skillId);
        set(player, data);
        return true;
    }

    /** Game time until which a player who just swapped presets cannot cast. Not saved. */
    private static final java.util.Map<java.util.UUID, Long> SWAP_LOCK = new java.util.HashMap<>();

    /** Makes {@code preset} live ({@code -1} = next). Casting is locked briefly after a swap. */
    public static void switchPreset(ServerPlayer player, int preset) {
        PlayerSkills data = get(player);
        int target = preset < 0 ? (data.activePreset() + 1) % SkillRules.PRESETS : preset;
        if (target >= SkillRules.PRESETS || target == data.activePreset()) return;
        data.setActivePreset(target);
        set(player, data);
        SWAP_LOCK.put(player.getUUID(), player.level().getGameTime() + SkillRules.PRESET_SWAP_LOCK_TICKS);
        player.displayClientMessage(Component.literal("[System] ").withStyle(ChatFormatting.AQUA)
                .append(Component.literal("Preset " + roman(target + 1)).withStyle(ChatFormatting.WHITE)), true);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, net.minecraft.sounds.SoundSource.PLAYERS, 0.7F, 1.6F);
    }

    public static String roman(int n) {
        return switch (n) { case 1 -> "I"; case 2 -> "II"; case 3 -> "III"; case 4 -> "IV"; case 5 -> "V"; default -> String.valueOf(n); };
    }

    public static void setMana(ServerPlayer player, double amount) {
        PlayerSkills data = get(player);
        data.setMana(amount, maxMana(player));
        set(player, data);
    }

    /** Attempts to cast the active skill in {@code slotIndex} (0..3). Server-authoritative. */
    public static boolean castSlot(ServerPlayer player, int slotIndex) {
        if (slotIndex < 0 || slotIndex >= SkillRules.ACTIVE_SLOTS) return false;
        if (LibraryDomain.isInDomain(player) || ReawakeningVision.isInVision(player)) return false;
        if (player.getVehicle() instanceof com.projectzero.city.BicycleEntity) return false;

        Long lock = SWAP_LOCK.get(player.getUUID());
        if (lock != null) {
            if (player.level().getGameTime() < lock) return false;
            SWAP_LOCK.remove(player.getUUID());
        }

        PlayerSkills data = get(player);
        ResourceLocation skillId = data.slot(slotIndex);
        if (skillId == null || !data.hasLearned(skillId)) return false;

        Skill skill = SkillRegistry.get(skillId);
        if (skill == null || skill.type() != SkillType.ACTIVE) return false;

        // Block summoning skills during the Hanging Mist Grandmaster Duel (§22i: no summons).
        if (com.projectzero.grandmaster.GrandmasterService.isInMasterDuel(player)) {
            String bp = skill.behavior().getPath().toLowerCase(java.util.Locale.ROOT);
            if (bp.contains("summon") || bp.contains("hound") || bp.contains("raise")
                    || bp.contains("companion") || bp.contains("mist_mirror") || bp.contains("golem")) {
                player.displayClientMessage(Component.translatable("message.projectzero.grandmaster.duel_no_summons")
                        .withStyle(ChatFormatting.YELLOW), true);
                return false;
            }
        }

        int cd = data.cooldownRemaining(skillId);
        if (cd > 0) {
            player.displayClientMessage(Component.literal("Cooldown: " + String.format("%.1fs", cd / 20.0))
                    .withStyle(ChatFormatting.GRAY), true);
            return false;
        }

        // Spells run through the cast state machine (wind-up, charge tiers, release): MAGIC-COMBAT-PLAN §3b.
        if (skill.isSpell()) {
            return com.projectzero.magic.CastService.pressSlot(player, slotIndex, skill);
        }

        int tier = data.tierOf(skillId);
        int manaCost = effectiveManaCost(skill, tier);
        if (data.currentMana() < manaCost) {
            player.displayClientMessage(Component.literal("Not enough mana (" + manaCost + " MP)")
                    .withStyle(ChatFormatting.RED), true);
            return false;
        }

        SkillBehavior behavior = SkillBehaviors.get(skill.behavior());
        if (behavior == null) {
            ProjectZero.LOGGER.warn("Missing SkillBehavior {} for skill {}", skill.behavior(), skill.id());
            return false;
        }

        boolean cast;
        com.projectzero.combat.BossAffinity.begin(player, skill.behavior());
        try {
            cast = behavior.execute(player, skill, skill.params());
        } finally {
            com.projectzero.combat.BossAffinity.end();
        }
        if (!cast) {
            return false;
        }
        com.projectzero.anim.PlayerAnim anim = com.projectzero.anim.PlayerAnim.forBehavior(skill.behavior());
        if (anim != null) {
            com.projectzero.network.ModNetwork.sendToTrackingAndSelf(player, new com.projectzero.network.SkillVisualPacket(
                    player.getId(), com.projectzero.client.ClientSkillVisuals.Kind.ANIM.ordinal(), anim.ordinal(), anim.ticks));
        }

        int max = maxMana(player);
        data.setMana(data.rawMana() - manaCost, max);
        int effCd = effectiveCooldownTicks(skill, tier);
        if (effCd > 0) {
            data.setCooldown(skillId, effCd);
        }
        set(player, data);
        return true;
    }

    /** Effective mana cost after skill upgrade tier discount. */
    public static int effectiveManaCost(Skill skill, int tier) {
        if (skill.manaCost() <= 0) return 0;
        return Math.max(1, (int) Math.round(skill.manaCost() * SkillRules.tierManaCostMultiplier(tier)));
    }

    /** Effective cooldown ticks after skill upgrade tier reduction. */
    public static int effectiveCooldownTicks(Skill skill, int tier) {
        if (skill.cooldownTicks() <= 0) return 0;
        return Math.max(5, (int) Math.round(skill.cooldownTicks() * SkillRules.tierCooldownMultiplier(tier)));
    }

    /** Power/damage multiplier for a player's skill based on its current upgrade tier (1..5). */
    public static double skillPowerMultiplier(ServerPlayer player, ResourceLocation skillId) {
        return SkillRules.tierPowerMultiplier(get(player).tierOf(skillId));
    }

    /** Awards +1 Skill Point for every new 5-level milestone reached (never re-farmed after reroll). */
    public static void awardSkillPointsForLevel(ServerPlayer player, int playerLevel, boolean notify) {
        PlayerSkills data = get(player);
        int prevMilestones = data.highestSkillPointLevel() / SkillRules.SKILL_POINT_LEVEL_INTERVAL;
        int curMilestones = Math.max(0, playerLevel) / SkillRules.SKILL_POINT_LEVEL_INTERVAL;
        if (curMilestones <= prevMilestones) return;

        int gained = curMilestones - prevMilestones;
        data.addSkillPoints(gained);
        data.setHighestSkillPointLevel(playerLevel);
        set(player, data);
        if (notify) {
            Component chat = Component.literal("Earned +" + gained + " Skill Point" + (gained > 1 ? "s" : "")
                    + " (Total: " + data.skillPoints() + "). Use /pz skill upgrade <skill>.").withStyle(ChatFormatting.AQUA);
            SystemNotices.system(player, NoticeType.SKILL, Component.literal("SKILL POINT"),
                    Component.literal("+" + gained + " SP").withStyle(ChatFormatting.AQUA), chat);
        }
    }

    /** Attempts to upgrade a learned skill to the next tier (2..5), checking level gate and SP cost. */
    public static String upgradeSkill(ServerPlayer player, ResourceLocation skillId) {
        PlayerSkills data = get(player);
        if (!data.hasLearned(skillId)) return "You have not learned " + skillId + ".";
        int current = data.tierOf(skillId);
        if (current >= SkillRules.MAX_SKILL_TIER) return "Skill is already at maximum tier (Tier " + roman(current) + ").";

        int nextTier = current + 1;
        int reqLevel = SkillRules.requiredLevelForTier(nextTier);
        int playerLevel = LevelingService.get(player).level();
        if (playerLevel < reqLevel) {
            return "Requires character level " + reqLevel + " for Tier " + roman(nextTier) + " (currently level " + playerLevel + ").";
        }
        int cost = SkillRules.skillPointCostForTier(nextTier);
        if (data.skillPoints() < cost) {
            return "Requires " + cost + " Skill Point" + (cost > 1 ? "s" : "") + " (you have " + data.skillPoints() + ").";
        }

        data.addSkillPoints(-cost);
        data.setTier(skillId, nextTier);
        set(player, data);
        Skill def = SkillRegistry.get(skillId);
        Component name = def != null ? def.displayName() : Skill.displayName(skillId);
        Component chat = Component.literal("Upgraded ").withStyle(ChatFormatting.WHITE)
                .append(name.copy().withStyle(ChatFormatting.AQUA))
                .append(Component.literal(" to Tier " + roman(nextTier) + " (SP left: " + data.skillPoints() + ").").withStyle(ChatFormatting.WHITE));
        SystemNotices.system(player, NoticeType.SKILL, Component.literal("SKILL UPGRADE"),
                name.copy().append(" " + roman(nextTier)).withStyle(ChatFormatting.AQUA), chat);
        return null; // null = success
    }

    public static void addSkillPoints(ServerPlayer player, int amount) {
        PlayerSkills data = get(player);
        data.addSkillPoints(amount);
        set(player, data);
    }

    /** Toggles a current-job skill in the player's chosen reroll-keep list (max 3; §6). */
    public static String toggleChosenRerollKeep(ServerPlayer player, ResourceLocation skillId) {
        PlayerSkills data = get(player);
        if (!data.hasLearned(skillId)) return "You have not learned " + skillId + ".";
        Skill def = SkillRegistry.get(skillId);
        var currentJob = com.projectzero.jobs.JobService.get(player).jobId();
        if (currentJob == null) return "You do not have an active job yet.";
        if (def == null || def.source() != SkillSource.JOB || def.job().filter(currentJob::equals).isEmpty()) {
            return "Only skills belonging to your current job need to be picked for reroll retention.";
        }
        if (data.isPermanentlyKept(currentJob, skillId)) {
            return "That skill is already permanently banked from a previous reroll!";
        }
        boolean wasChosen = data.chosenRerollKeeps().contains(skillId);
        if (!wasChosen && data.chosenRerollKeeps().size() >= JobRules.REROLL_KEPT_JOB_SKILLS) {
            return "You already picked " + JobRules.REROLL_KEPT_JOB_SKILLS + " skills to keep. Unpick one first.";
        }
        data.toggleChosenRerollKeep(skillId, JobRules.REROLL_KEPT_JOB_SKILLS);
        set(player, data);
        return null;
    }

    /** Called each server tick on the player to decrement cooldowns and regenerate mana once per second. */
    public static void tickPlayer(ServerPlayer player) {
        PlayerSkills data = get(player);
        List<ResourceLocation> readySkills = data.tickCooldownsReady();
        boolean cdFinished = !readySkills.isEmpty();
        boolean changed = cdFinished || !data.cooldownsView().isEmpty();

        for (ResourceLocation readyId : readySkills) {
            if (data.slotOf(readyId) >= 0) {
                Skill def = SkillRegistry.get(readyId);
                if (def != null && def.cooldownTicks() >= NoticeRules.COOLDOWN_NOTICE_MIN_TICKS) {
                    SystemNotices.send(player, NoticeType.COOLDOWN, NoticeType.COOLDOWN.defaultTitle(),
                            def.displayName().copy().withStyle(ChatFormatting.AQUA));
                }
            }
        }

        boolean syncNow = cdFinished;
        if (player.tickCount % 20 == 0) {
            int max = maxMana(player);
            int beforeInt = data.currentMana();
            double pressed = com.projectzero.continent.HostileTraits.manaDrain(player, data.rawMana(), max);
            if (pressed > 0.0) {
                data.setMana(data.rawMana() - pressed, max);
                changed = true;
                if (data.currentMana() != beforeInt) syncNow = true;
            } else if (data.rawMana() < max) {
                double regen = SkillRules.manaRegenPerSecond(max)
                        + com.projectzero.equipment.EquipmentService.manaRegenBonus(player);
                if (com.projectzero.sect.SectSkillBehaviors.isStillWaterActive(player)) {
                    regen *= com.projectzero.sect.SectRules.STILL_WATER_REGEN_MULT;
                }
                long clearBreathUntil = player.getPersistentData().getLong("projectzero:clear_breath_until");
                if (clearBreathUntil > 0L && player.serverLevel().getGameTime() < clearBreathUntil) {
                    regen += com.projectzero.sect.SectRules.CLEAR_BREATH_MANA_PER_SEC;
                }
                // Calm bonus, mana veins and mana-dead areas (MAGIC-COMBAT-PLAN §4a).
                regen *= com.projectzero.magic.ManaControl.regenMult(player);
                regen *= com.projectzero.continent.HostileTraits.manaRegen(player);
                data.setMana(data.rawMana() + regen, max);
                changed = true;
                if (data.currentMana() != beforeInt) syncNow = true;
            }
            for (ResourceLocation id : data.learned()) {
                Skill s = SkillRegistry.get(id);
                if (s != null && s.type() == SkillType.PASSIVE) {
                    SkillBehavior b = SkillBehaviors.get(s.behavior());
                    if (b != null) b.onPassiveSecond(player, s, s.params());
                }
            }
        }

        if (changed) {
            if (syncNow) {
                set(player, data);
            } else {
                saveQuiet(player, data);
            }
        }
    }

    /**
     * Job reroll retention (DESIGN-DOCUMENT.md §6 — chosen and stacking per job):
     * keeps all previously banked skills for {@code previousJobId}, adds up to
     * {@link JobRules#REROLL_KEPT_JOB_SKILLS} newly chosen skills (filling any unpicked slots
     * randomly from remaining unbanked skills of that job) into the permanent per-job bank,
     * and removes only the unkept skills of {@code previousJobId}.
     */
    public static void retainRandomJobSkillsOnReroll(ServerPlayer player, ResourceLocation previousJobId) {
        PlayerSkills data = get(player);
        List<ResourceLocation> unbankedJobSkills = new ArrayList<>();
        for (ResourceLocation id : data.learned()) {
            Skill def = SkillRegistry.get(id);
            if (def != null && def.source() == SkillSource.JOB
                    && def.job().filter(previousJobId::equals).isPresent()
                    && !data.isPermanentlyKept(previousJobId, id)) {
                unbankedJobSkills.add(id);
            }
        }

        // 1. Bank player's chosen picks first (up to REROLL_KEPT_JOB_SKILLS).
        List<ResourceLocation> newlyKept = new ArrayList<>();
        for (ResourceLocation pick : data.chosenRerollKeeps()) {
            if (newlyKept.size() >= JobRules.REROLL_KEPT_JOB_SKILLS) break;
            if (unbankedJobSkills.contains(pick)) {
                newlyKept.add(pick);
            }
        }
        // 2. Fill remaining keep slots randomly if the player picked fewer than 3.
        List<ResourceLocation> remainder = new ArrayList<>();
        for (ResourceLocation id : unbankedJobSkills) {
            if (!newlyKept.contains(id)) remainder.add(id);
        }
        RandomSource random = player.getRandom();
        for (int i = remainder.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            ResourceLocation tmp = remainder.get(i);
            remainder.set(i, remainder.get(j));
            remainder.set(j, tmp);
        }
        for (ResourceLocation id : remainder) {
            if (newlyKept.size() >= JobRules.REROLL_KEPT_JOB_SKILLS) break;
            newlyKept.add(id);
        }

        // 3. Permanently stack newly kept skills into this job's bank and remove unkept ones.
        for (ResourceLocation keep : newlyKept) {
            data.bankKeptSkillForJob(previousJobId, keep);
        }
        for (ResourceLocation id : unbankedJobSkills) {
            if (!newlyKept.contains(id)) {
                data.removeSkill(id);
            }
        }
        data.clearChosenRerollKeeps();
        set(player, data);
    }

    public static void reset(ServerPlayer player) {
        PlayerSkills fresh = new PlayerSkills();
        fresh.ensureInitialized(maxMana(player));
        set(player, fresh);
    }

    public static void copy(Player from, Player to) {
        CompoundTag data = from.getPersistentData().getCompound(DATA_KEY);
        to.getPersistentData().put(DATA_KEY, data.copy());
    }
}
