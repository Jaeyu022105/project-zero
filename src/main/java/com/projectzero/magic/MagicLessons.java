package com.projectzero.magic;

import com.projectzero.ProjectZero;
import com.projectzero.gates.GateRank;
import com.projectzero.magic.armor.MageArmor;
import com.projectzero.magic.armor.MageSet;
import com.projectzero.registry.ModItems;
import com.projectzero.skills.Skill;
import com.projectzero.skills.SkillRegistry;
import com.projectzero.skills.SkillbookItem;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Starting out as a mage (MAGIC-COMBAT-PLAN §10a0): the System's first lesson, the first skillbook
 * pick, and how spells reach players through loot. "The Apprentice's First Lesson" is offered the
 * first time a spell hits a monster: defeat 10 monsters with spells and Perfect Ward 3 attacks. The
 * reward is a choice of first skillbook (Ember Lance, Rime Shards or Arc Lash), an Apprentice Tome and
 * the Hedge-mage hat and robe. Saved in {@link MageProgress}'s tag.
 */
public final class MagicLessons {
    private MagicLessons() {}

    public static final int STATE_NONE = 0, STATE_ACTIVE = 1, STATE_PICK = 2, STATE_DONE = 3;
    public static final List<ResourceLocation> FIRST_BOOKS = List.of(
            ProjectZero.id("ember_lance"), ProjectZero.id("rime_shards"), ProjectZero.id("arc_lash"));

    private static CompoundTag tag(ServerPlayer p) {
        return p.getPersistentData().getCompound(MageProgress.KEY);
    }

    private static void save(ServerPlayer p, CompoundTag t) {
        p.getPersistentData().put(MageProgress.KEY, t);
    }

    public static int state(ServerPlayer p) {
        return tag(p).getInt("lesson");
    }

    /** A spell landed on a monster: the System notices and offers the lesson (once). */
    static void spellLanded(ServerPlayer p) {
        CompoundTag t = tag(p);
        if (t.getInt("lesson") != STATE_NONE) return;
        t.putInt("lesson", STATE_ACTIVE);
        save(p, t);
        SystemNotices.system(p, NoticeType.QUEST, Component.translatable("magic.projectzero.lesson.title"),
                Component.translatable("magic.projectzero.lesson.offer").withStyle(ChatFormatting.AQUA),
                Component.translatable("magic.projectzero.lesson.offer_chat", MagicRules.LESSON_KILLS, MagicRules.LESSON_WARDS)
                        .withStyle(ChatFormatting.AQUA));
    }

    public static void spellKill(ServerPlayer p) {
        progress(p, "lesson_kills", MagicRules.LESSON_KILLS);
    }

    public static void perfectWard(ServerPlayer p) {
        progress(p, "lesson_wards", MagicRules.LESSON_WARDS);
    }

    private static void progress(ServerPlayer p, String key, int cap) {
        CompoundTag t = tag(p);
        if (t.getInt("lesson") != STATE_ACTIVE || t.getInt(key) >= cap) return;
        t.putInt(key, t.getInt(key) + 1);
        int kills = t.getInt("lesson_kills"), wards = t.getInt("lesson_wards");
        p.displayClientMessage(Component.translatable("magic.projectzero.lesson.progress",
                kills, MagicRules.LESSON_KILLS, wards, MagicRules.LESSON_WARDS).withStyle(ChatFormatting.YELLOW), true);
        if (kills >= MagicRules.LESSON_KILLS && wards >= MagicRules.LESSON_WARDS) {
            t.putInt("lesson", STATE_PICK);
            save(p, t);
            complete(p);
            return;
        }
        save(p, t);
    }

    private static void complete(ServerPlayer p) {
        give(p, new ItemStack(ModItems.APPRENTICE_TOME.get()));
        give(p, MageArmor.create(ModItems.MAGE_HAT.get(), MageSet.HEDGE));
        give(p, MageArmor.create(ModItems.MAGE_ROBE.get(), MageSet.HEDGE));
        SystemNotices.system(p, NoticeType.QUEST, Component.translatable("magic.projectzero.lesson.title"),
                Component.translatable("magic.projectzero.lesson.done").withStyle(ChatFormatting.GOLD),
                Component.translatable("magic.projectzero.lesson.done").withStyle(ChatFormatting.GOLD));
        offerPick(p);
    }

    /** Sends the three clickable first-book choices. */
    public static void offerPick(ServerPlayer p) {
        MutableComponent line = Component.translatable("magic.projectzero.lesson.pick").withStyle(ChatFormatting.AQUA);
        for (ResourceLocation id : FIRST_BOOKS) {
            Skill s = SkillRegistry.get(id);
            if (s == null) continue;
            line.append(Component.literal("  [").withStyle(ChatFormatting.GRAY))
                    .append(s.displayName().copy().withStyle(style -> style.withColor(ChatFormatting.GOLD).withUnderlined(true)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/pz magic lesson " + id))
                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, s.description()))))
                    .append(Component.literal("]").withStyle(ChatFormatting.GRAY));
        }
        p.sendSystemMessage(line);
    }

    /** The player picked a first book. Returns an error, or null. */
    public static @Nullable String pick(ServerPlayer p, ResourceLocation id) {
        CompoundTag t = tag(p);
        if (t.getInt("lesson") != STATE_PICK) return "You have no skillbook to pick right now.";
        if (!FIRST_BOOKS.contains(id)) return "Pick Ember Lance, Rime Shards or Arc Lash.";
        t.putInt("lesson", STATE_DONE);
        save(p, t);
        give(p, SkillbookItem.createFor(id));
        return null;
    }

    private static void give(ServerPlayer p, ItemStack stack) {
        if (!p.getInventory().add(stack)) p.drop(stack, false);
    }

    // ---- loot (§10a0 step 4, §10g) ----

    /**
     * May a random skillbook teach this skill? Ultimates, weather rituals and spells taught only by
     * the mage tower never drop; spells also stay within the rank's tier band.
     */
    public static boolean droppable(Skill skill, int maxTier) {
        SpellSpec spec = skill.spell();
        if (spec == null) return true;
        if (spec.role() == SpellSpec.Role.ULTIMATE || spec.castType() == CastType.RITUAL) return false;
        if (WeatherZoneService.isWeatherRitual(skill.id())) return false;
        return spec.tier() <= maxTier;
    }

    /** The highest spell tier a gate of this rank can drop: E I, D II, C III, B IV, A-S V. */
    public static int maxTierFor(GateRank rank) {
        return Math.min(5, rank.ordinal() + 1);
    }

    public static @Nullable Skill randomSpell(RandomSource random, int maxTier) {
        List<Skill> pool = new ArrayList<>();
        for (Skill s : SkillRegistry.all()) {
            if (s.isSpell() && droppable(s, maxTier) && s.spell().tier() >= Math.max(1, maxTier - 1)) pool.add(s);
        }
        return pool.isEmpty() ? null : pool.get(random.nextInt(pool.size()));
    }

    /** Gate chests (§10a0, §10g): a spell skillbook, and at E-D a starter wand or a Hedge-mage piece. */
    public static void fillGateChest(Container box, GateRank rank, RandomSource random) {
        if (random.nextFloat() < MagicRules.GATE_SPELLBOOK_CHANCE) {
            Skill s = randomSpell(random, maxTierFor(rank));
            if (s != null) box.setItem(6, SkillbookItem.createFor(s.id()));
        }
        if (rank.ordinal() <= GateRank.D.ordinal()) {
            if (random.nextFloat() < MagicRules.GATE_WAND_CHANCE) box.setItem(20, new ItemStack(ModItems.APPRENTICE_WAND.get()));
            else if (random.nextFloat() < MagicRules.GATE_ROBE_CHANCE) box.setItem(20, MageArmor.randomEarlyPiece(random));
        } else if (random.nextFloat() < MagicRules.GATE_ROBE_CHANCE) {
            box.setItem(20, MageArmor.randomSchoolPiece(random));
        }
    }
}
