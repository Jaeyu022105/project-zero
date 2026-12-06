package com.projectzero.magic;

import com.projectzero.ProjectZero;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.jobs.Job;
import com.projectzero.jobs.JobService;
import com.projectzero.leveling.LevelingService;
import com.projectzero.skills.SkillService;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mage progression (MAGIC-COMBAT-PLAN §10): Mage Circles by level (Circle Trials come with the mage
 * faction, M11), spell tiers gated by Circle, mage job bonuses, mana attunement, spell mastery and
 * spell analysis. Saved in the player's persistent data under {@link #KEY}; copied on respawn.
 */
public final class MageProgress {
    private MageProgress() {}

    public static final String KEY = ProjectZero.MOD_ID + ":mage_progress";

    // ---- data ----

    private static CompoundTag data(Player p) {
        return p.getPersistentData().getCompound(KEY);
    }

    private static void save(Player p, CompoundTag tag) {
        p.getPersistentData().put(KEY, tag);
    }

    public static void copy(Player from, Player to) {
        if (from.getPersistentData().contains(KEY)) to.getPersistentData().put(KEY, data(from).copy());
        com.projectzero.magic.tower.SpireStanding.copy(from, to);
    }

    // ---- Mage Circles (§10b) ----

    /** The Circle the player's level allows (VII needs the grandmaster path, so it never comes from level). */
    public static int circleForLevel(int level) {
        int c = 1;
        for (int i = 1; i < MagicRules.CIRCLE_LEVELS.length; i++) {
            if (level >= MagicRules.CIRCLE_LEVELS[i]) c = i + 1;
        }
        return Math.min(c, CircleRank.MAX - 1);
    }

    /**
     * Circles come from Circle Trials at the mage tower (M11): when the level allows the next one, the
     * System says so once. With {@link MagicRules#CIRCLE_TRIALS_REQUIRED} off, the level alone raises it.
     */
    public static void tickCircle(ServerPlayer p) {
        int allowed = circleForLevel(LevelingService.get(p).level());
        int now = CircleRank.of(p);
        if (MagicRules.CIRCLE_TRIALS_REQUIRED) {
            CompoundTag tag = data(p);
            if (allowed > now && tag.getInt("trial_notice") < now + 1) {
                tag.putInt("trial_notice", now + 1);
                save(p, tag);
                p.sendSystemMessage(Component.translatable("magic.projectzero.trial.ready", SkillService.roman(now + 1))
                        .withStyle(ChatFormatting.AQUA));
            }
            return;
        }
        if (allowed > now) {
            CircleRank.set(p, allowed);
            p.sendSystemMessage(Component.translatable("magic.projectzero.circle_up", SkillService.roman(allowed))
                    .withStyle(ChatFormatting.AQUA));
        }
    }

    /** The highest spell tier this player may cast in {@code spec}'s school (a mage job opens its own school a Circle early). */
    public static int tierCap(Player p, SpellSpec spec) {
        int cap = CircleRank.of(p);
        MagicElement je = jobElement(p);
        if (je != null && spec.school().equals(je.id())) cap++;
        return cap;
    }

    // ---- mage jobs (§10a) ----

    public static @Nullable MagicElement jobElement(Player p) {
        Job job = JobService.currentJob(p);
        return job == null ? null : MagicRules.jobElement(job.id());
    }

    /** Job bonus and, from Circle IV, the element specialty bonus (+10%, §7b). */
    public static double jobPowerMult(Player p, MagicElement el) {
        double m = el == jobElement(p) ? 1.0 + MagicRules.JOB_ELEMENT_POWER : 1.0;
        if (el == specialty(p)) m *= 1.0 + MagicRules.SPECIALTY_POWER;
        if (el == MagicElement.ARCANE && com.projectzero.magic.tower.SpireStanding.purity(p)) m *= 1.0 + MagicRules.PURITY_ARCANE;
        return m;
    }

    // ---- element specialty (§7b, M12b) ----

    /** The player's element specialty from Circle IV: a mage job's own element, else the one they picked. */
    public static @Nullable MagicElement specialty(Player p) {
        if (CircleRank.of(p) < MagicRules.SPECIALTY_CIRCLE) return null;
        MagicElement je = jobElement(p);
        if (je != null) return je;
        String s = data(p).getString("specialty");
        return s.isEmpty() ? null : MagicElement.byName(s);
    }

    /**
     * Picks a specialty (at the tower examiner, or {@code /pz magic specialty} for ops). The first pick
     * is free; a change costs an Awakening Shard (creative: free). Returns an error, or null on success.
     */
    public static @Nullable String setSpecialty(ServerPlayer p, MagicElement el) {
        if (CircleRank.of(p) < MagicRules.SPECIALTY_CIRCLE) return "Element specialty opens at Mage Circle IV.";
        if (jobElement(p) != null) return "Your mage job already sets your specialty.";
        if (el == MagicElement.ARCANE || el == MagicElement.GEOMANCY) return "Pick Sun, Frost, Storm, Hex, Soul or Blight.";
        CompoundTag tag = data(p);
        String old = tag.getString("specialty");
        if (old.equals(el.id())) return "That is already your specialty.";
        if (!old.isEmpty() && !p.getAbilities().instabuild) {
            int slot = -1;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                if (p.getInventory().getItem(i).is(com.projectzero.registry.ModItems.AWAKENING_SHARD.get())) {
                    slot = i;
                    break;
                }
            }
            if (slot < 0) return "Changing your specialty costs an Awakening Shard.";
            p.getInventory().getItem(slot).shrink(1);
        }
        tag.putString("specialty", el.id());
        save(p, tag);
        return null;
    }

    public static double jobCostMult(Player p, MagicElement el) {
        double m = el == jobElement(p) ? 1.0 - MagicRules.JOB_ELEMENT_COST : 1.0;
        if (com.projectzero.magic.tower.SpireStanding.purity(p)) m *= 1.0 - MagicRules.PURITY_COST;
        return m;
    }

    /**
     * From Circle V a specialist knows the weather-shaping ritual of their element (§7b): granted on
     * the Circle V trial and whenever the specialty changes. Never from skillbooks.
     */
    public static void grantRitual(ServerPlayer p) {
        if (CircleRank.of(p) < 5) return;
        MagicElement spec = specialty(p);
        if (spec == null) return;
        for (com.projectzero.skills.Skill s : com.projectzero.skills.SkillRegistry.all()) {
            if (s.isSpell() && WeatherZoneService.isWeatherRitual(s.id()) && s.spell().element() == spec) {
                SkillService.learn(p, s, true);
            }
        }
    }

    // ---- attunement and mastery (§10d, §10f, §12d) ----

    private record Pending(ResourceLocation skill, int cost, long tick) {}

    private static final Map<UUID, Pending> PENDING = new ConcurrentHashMap<>();

    /** A spell fired; its cost counts toward attunement only if it lands on a hostile soon after. */
    static void castFired(ServerPlayer p, ResourceLocation skill, int cost) {
        PENDING.put(p.getUUID(), new Pending(skill, cost, p.serverLevel().getGameTime()));
    }

    /** One of the player's spells hit something hostile: credit the pending cast (once). */
    static void spellLanded(ServerPlayer p) {
        Pending pend = PENDING.remove(p.getUUID());
        if (pend == null || p.serverLevel().getGameTime() - pend.tick > MagicRules.ATTUNE_WINDOW_TICKS) return;
        CompoundTag tag = data(p);
        tag.putDouble("attune", tag.getDouble("attune") + pend.cost);
        CompoundTag mastery = tag.getCompound("mastery");
        String key = pend.skill.toString();
        mastery.putInt(key, Math.min(MagicRules.MASTERY_USES, mastery.getInt(key) + 1));
        tag.put("mastery", mastery);
        save(p, tag);
    }

    /** A ward absorbed real damage for {@code mana}: that counts toward attunement too. */
    static void wardAbsorbed(ServerPlayer p, double mana) {
        if (mana <= 0) return;
        CompoundTag tag = data(p);
        tag.putDouble("attune", tag.getDouble("attune") + mana);
        save(p, tag);
    }

    /** bonusMaxMana = min(5 × level, manaSpentOnValidHits / 50). */
    public static int attunementBonus(Player p) {
        double spent = data(p).getDouble("attune");
        int level = LevelingService.get(p).level();
        return (int) Math.min(MagicRules.ATTUNE_CAP_PER_LEVEL * level, spent / MagicRules.ATTUNE_MANA_PER_POINT);
    }

    public static int masteryUses(Player p, ResourceLocation skill) {
        return data(p).getCompound("mastery").getInt(skill.toString());
    }

    /** Up to -10% wind-up at full mastery. */
    public static double masteryWindupMult(Player p, ResourceLocation skill) {
        double k = Math.min(1.0, masteryUses(p, skill) / (double) MagicRules.MASTERY_USES);
        return 1.0 - MagicRules.MASTERY_WINDUP * k;
    }

    // ---- Spell Analysis (§10e) ----

    /** Adds analysis points for a learnable enemy spell; at the threshold the spell is deciphered. */
    public static void analyse(ServerPlayer p, Mob caster, EnemyAttack atk, int points) {
        if (!atk.isSpell() || !atk.spell().learnable()) return;
        String key = atk.mob() + "/" + atk.id();
        CompoundTag tag = data(p);
        CompoundTag analysis = tag.getCompound("analysis");
        int before = analysis.getInt(key);
        if (before >= MagicRules.ANALYSIS_POINTS) return;
        int after = Math.min(MagicRules.ANALYSIS_POINTS, before + points);
        analysis.putInt(key, after);
        tag.put("analysis", analysis);
        save(p, tag);
        if (after >= MagicRules.ANALYSIS_POINTS) {
            p.sendSystemMessage(Component.translatable("magic.projectzero.deciphered", caster.getDisplayName(), atk.id())
                    .withStyle(ChatFormatting.AQUA));
            // TODO(M8b): Hunter's Notes entry with the spell's timings, and a weaker skillbook at the Skill Workbench.
        }
    }

    public static boolean deciphered(Player p, String mobKey, String attackId) {
        return data(p).getCompound("analysis").getInt(mobKey + "/" + attackId) >= MagicRules.ANALYSIS_POINTS;
    }

    public static void clear(ServerPlayer p) {
        PENDING.remove(p.getUUID());
    }

    public static void clearAll() {
        PENDING.clear();
    }
}
