package com.projectzero.training;

import com.projectzero.guide.GuideService;
import com.projectzero.guide.PlayerGuide;
import com.projectzero.registry.ModItems;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The training yard's lessons, in the order the Yard Master teaches them. Progress is kept in Hunter's Road
 * guide counters ({@code training_*}), so it lives on the player, survives death, and each lesson is also an
 * entry in chapter I of the book (criterion {@code GUIDE_COUNTER}). Lessons can be done in any order; the
 * Yard Master always points at the first one left.
 */
public final class TrainingLessons {
    private TrainingLessons() {}

    public enum Lesson {
        KIT("training_kit", 1, null),
        STRIKE("training_strike", TrainingRules.STRIKE_HITS, null),
        LOCK_ON("training_lock_on", 1, "key.projectzero.lock_on"),
        GUARD("training_guard", 1, "key.projectzero.guard"),
        PARRY("training_parry", 1, "key.projectzero.guard"),
        DODGE("training_dodge", 1, "key.projectzero.dodge");

        public final String counter;
        public final int goal;
        public final @Nullable String key;

        Lesson(String counter, int goal, @Nullable String key) {
            this.counter = counter;
            this.goal = goal;
            this.key = key;
        }

        public String id() { return name().toLowerCase(java.util.Locale.ROOT); }

        /** What the Yard Master says to teach this lesson (with the player's own key binding filled in). */
        public Component teach() {
            String k = "dialogue.projectzero.yard_master.lesson." + id();
            return key != null ? Component.translatable(k, Component.keybind(key).withStyle(ChatFormatting.AQUA))
                    : Component.translatable(k);
        }
    }

    public static boolean done(ServerPlayer player, Lesson lesson) {
        return PlayerGuide.get(player).counter(lesson.counter) >= lesson.goal;
    }

    public static boolean allDone(ServerPlayer player) {
        return current(player) == null;
    }

    /** The first lesson the player still has to do, or null when they have finished the yard. */
    public static @Nullable Lesson current(ServerPlayer player) {
        for (Lesson l : Lesson.values()) {
            if (!done(player, l)) return l;
        }
        return null;
    }

    public static void onDummyHit(ServerPlayer player, TrainingDummyEntity dummy) {
        if (!dummy.isSparring()) {
            complete(player, Lesson.STRIKE);
        }
    }

    /** Counts one step of {@code lesson}; on the step that finishes it, says what comes next. */
    public static void complete(ServerPlayer player, Lesson lesson) {
        PlayerGuide guide = PlayerGuide.get(player);
        int have = guide.counter(lesson.counter);
        if (have >= lesson.goal) return;
        GuideService.bump(player, lesson.counter, 1);
        if (have + 1 < lesson.goal) return;

        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.35F, 1.6F);
        Lesson next = current(player);
        Component body = next == null
                ? Component.translatable("message.projectzero.training.graduated")
                : Component.translatable("message.projectzero.training.next", next.teach());
        SystemNotices.system(player, NoticeType.QUEST,
                Component.translatable("message.projectzero.training.lesson_done",
                        Component.translatable("guide.projectzero.entry.weakest_hunter.yard_" + lesson.id() + ".title")),
                body, body);
    }

    /** The beginner kit, handed over once (anything that doesn't fit lands at the player's feet). */
    public static void giveKit(ServerPlayer player) {
        if (done(player, Lesson.KIT)) return;
        List<ItemStack> kit = List.of(
                new ItemStack(ModItems.IRON_SHORTSWORD.get()),
                new ItemStack(ModItems.BUCKLER.get()),
                new ItemStack(Items.LEATHER_CHESTPLATE),
                new ItemStack(Items.LEATHER_BOOTS),
                new ItemStack(Items.BREAD, 6),
                new ItemStack(Items.TORCH, 8));
        for (ItemStack stack : kit) {
            ItemStack copy = stack.copy();
            if (!player.getInventory().add(copy) && !copy.isEmpty()) {
                ItemEntity drop = player.drop(copy, false);
                if (drop != null) drop.setNoPickUpDelay();
            }
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.8F, 1.0F);
        complete(player, Lesson.KIT);
    }

    /** "I already know how to fight": records every lesson at once. */
    public static void skipAll(ServerPlayer player) {
        giveKit(player);
        for (Lesson l : Lesson.values()) {
            int have = PlayerGuide.get(player).counter(l.counter);
            if (have < l.goal) GuideService.bump(player, l.counter, l.goal - have);
        }
    }
}
