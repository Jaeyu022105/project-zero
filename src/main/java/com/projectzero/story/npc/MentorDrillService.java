package com.projectzero.story.npc;

import com.projectzero.ProjectZero;
import com.projectzero.leveling.LevelingService;
import com.projectzero.leveling.Stat;
import com.projectzero.leveling.StatEffects;
import com.projectzero.story.StoryRules;
import com.projectzero.story.StoryService;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Ysolde Varn's post-cure trainer role (DESIGN-DOCUMENT.md §24c, Act III part 1):
 * teaches one short timed combat drill against a training dummy per Minecraft day,
 * awarding a little XP and a temporary +1 stat bonus for the day.
 */
public final class MentorDrillService {
    private MentorDrillService() {}

    public static final String DATA_KEY = ProjectZero.MOD_ID + ":mentor_drill";
    public static final String DUMMY_TAG = ProjectZero.MOD_ID + ":mentor_drill_dummy";
    private static final String OWNER_TAG = ProjectZero.MOD_ID + ":drill_owner";

    private static final class ActiveDrill {
        final UUID playerId;
        final UUID dummyId;
        final ServerLevel level;
        int hits = 0;
        int ticksLeft;

        ActiveDrill(UUID playerId, UUID dummyId, ServerLevel level, int ticksLeft) {
            this.playerId = playerId;
            this.dummyId = dummyId;
            this.level = level;
            this.ticksLeft = ticksLeft;
        }
    }

    private static final Map<UUID, ActiveDrill> ACTIVE_DRILLS = new ConcurrentHashMap<>();

    public static void clearAll() {
        ACTIVE_DRILLS.clear();
    }

    public static boolean isUnlocked(ServerPlayer player) {
        return StoryService.hasFlag(player, "mentor_cured");
    }

    public static boolean isInDrill(ServerPlayer player) {
        return ACTIVE_DRILLS.containsKey(player.getUUID());
    }

    public static boolean canDrillToday(ServerPlayer player) {
        long today = player.serverLevel().getDayTime() / 24000L;
        CompoundTag tag = player.getPersistentData().getCompound(DATA_KEY);
        if (!tag.contains("LastDrillDay")) return true;
        return tag.getLong("LastDrillDay") != today;
    }

    /** Temporary +1 stat bonus granted by today's drill (called from {@link StatEffects#bonusStatPoints}). */
    public static int temporaryStatBonus(Player player, Stat stat) {
        CompoundTag tag = player.getPersistentData().getCompound(DATA_KEY);
        if (!tag.contains("BuffStat") || !tag.contains("BuffUntil")) return 0;
        long until = tag.getLong("BuffUntil");
        if (player.level().getGameTime() >= until) return 0;
        return stat.name().equals(tag.getString("BuffStat")) ? StoryRules.DRILL_BUFF_STAT_BONUS : 0;
    }

    public static void copy(Player from, Player to) {
        if (from.getPersistentData().contains(DATA_KEY)) {
            to.getPersistentData().put(DATA_KEY, from.getPersistentData().getCompound(DATA_KEY).copy());
        }
    }

    /** Starts a short timed combat drill in the yard near Ysolde. */
    public static boolean startDrill(ServerPlayer player, MentorEntity ysolde) {
        if (!isUnlocked(player) || !canDrillToday(player) || isInDrill(player)) return false;
        ServerLevel level = player.serverLevel();

        // Place drill dummy 3.5 blocks away from Ysolde toward the player (or open ground in front).
        Vec3 dir = player.position().subtract(ysolde.position()).multiply(1.0, 0.0, 1.0);
        if (dir.lengthSqr() < 1.0E-3) dir = new Vec3(0.0, 0.0, 1.0);
        else dir = dir.normalize();
        Vec3 pos = ysolde.position().add(dir.scale(3.5));

        Zombie dummy = EntityType.ZOMBIE.create(level);
        if (dummy == null) return false;
        float yaw = (float) (Math.toDegrees(Math.atan2(player.getZ() - pos.z, player.getX() - pos.x)) - 90.0);
        dummy.moveTo(pos.x, ysolde.getY(), pos.z, yaw, 0.0F);
        dummy.setYHeadRot(yaw);
        dummy.yBodyRot = yaw;
        dummy.setNoAi(true);
        dummy.setPersistenceRequired();
        dummy.setSilent(true);
        if (dummy.getAttribute(Attributes.MAX_HEALTH) != null) {
            dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
        }
        dummy.setHealth(1000.0F);
        dummy.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        dummy.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.WOODEN_SWORD));
        dummy.setDropChance(EquipmentSlot.HEAD, 0.0F);
        dummy.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        dummy.setCustomName(Component.literal("[Drill Dummy · 0/" + StoryRules.DRILL_REQUIRED_HITS + "]")
                .withStyle(ChatFormatting.GOLD));
        dummy.setCustomNameVisible(true);
        dummy.getPersistentData().putBoolean(DUMMY_TAG, true);
        dummy.getPersistentData().putUUID(OWNER_TAG, player.getUUID());
        level.addFreshEntity(dummy);

        ACTIVE_DRILLS.put(player.getUUID(), new ActiveDrill(player.getUUID(), dummy.getUUID(), level, StoryRules.DRILL_DURATION_TICKS));

        level.sendParticles(ParticleTypes.POOF, pos.x, ysolde.getY() + 0.8, pos.z, 12, 0.35, 0.5, 0.35, 0.03);
        level.playSound(null, dummy.blockPosition(), SoundEvents.ARMOR_STAND_PLACE, SoundSource.NEUTRAL, 1.0F, 1.0F);

        // Ysolde's opening drill line (exact prompt text).
        player.sendSystemMessage(Component.literal("Ysolde Varn: ").withStyle(ChatFormatting.GOLD)
                .append(Component.translatable("story.projectzero.step.first_drill.start").withStyle(ChatFormatting.WHITE)));
        SystemNotices.system(player, NoticeType.QUEST,
                Component.translatable("message.projectzero.mentor.drill_begin",
                        StoryRules.DRILL_REQUIRED_HITS, StoryRules.DRILL_DURATION_TICKS / 20));
        return true;
    }

    /** Records a player hit on a drill dummy (called from {@code StoryEvents.onLivingHurt}). */
    public static boolean onDummyHit(ServerPlayer player, Entity target) {
        if (!target.getPersistentData().getBoolean(DUMMY_TAG)) return false;
        ActiveDrill drill = ACTIVE_DRILLS.get(player.getUUID());
        if (drill == null || !drill.dummyId.equals(target.getUUID())) {
            // Keep drill dummies invulnerable to other players.
            return true;
        }
        drill.hits++;
        if (target instanceof Zombie dummy) {
            dummy.setHealth(dummy.getMaxHealth());
            dummy.setCustomName(Component.literal("[Drill Dummy · " + drill.hits + "/" + StoryRules.DRILL_REQUIRED_HITS + "]")
                    .withStyle(ChatFormatting.GOLD));
            drill.level.sendParticles(ParticleTypes.CRIT,
                    dummy.getX(), dummy.getY() + 1.1, dummy.getZ(), 8, 0.3, 0.4, 0.3, 0.05);
            drill.level.playSound(null, dummy.blockPosition(), SoundEvents.WOOD_HIT,
                    SoundSource.PLAYERS, 0.9F, 1.05F + drill.hits * 0.06F);
        }
        if (drill.hits >= StoryRules.DRILL_REQUIRED_HITS) {
            completeDrill(player, drill);
        }
        return true;
    }

    private static void completeDrill(ServerPlayer player, ActiveDrill drill) {
        ACTIVE_DRILLS.remove(player.getUUID());
        discardDummy(drill);

        ServerLevel level = player.serverLevel();
        CompoundTag tag = player.getPersistentData().getCompound(DATA_KEY);
        long today = level.getDayTime() / 24000L;
        int count = tag.getInt("DrillCount");
        Stat[] stats = Stat.values();
        Stat chosen = stats[Math.floorMod(count, stats.length)];

        tag.putLong("LastDrillDay", today);
        tag.putInt("DrillCount", count + 1);
        tag.putString("BuffStat", chosen.name());
        tag.putLong("BuffUntil", level.getGameTime() + StoryRules.DRILL_BUFF_DURATION_TICKS);
        player.getPersistentData().put(DATA_KEY, tag);

        LevelingService.grantXp(player, StoryRules.DRILL_REWARD_XP);
        StatEffects.apply(player, LevelingService.get(player));

        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.85F, 1.2F);
        // Ysolde's closing drill line (exact prompt text).
        player.sendSystemMessage(Component.literal("Ysolde Varn: ").withStyle(ChatFormatting.GOLD)
                .append(Component.translatable("story.projectzero.step.first_drill.end").withStyle(ChatFormatting.WHITE)));
        SystemNotices.system(player, NoticeType.QUEST,
                Component.translatable("message.projectzero.mentor.drill_complete",
                        StoryRules.DRILL_REWARD_XP, chosen.displayName()));

        // Completing any drill sets the story flag for Act III step 5 ("first_drill").
        StoryService.setFlag(player, "first_drill_done", true);
    }

    public static void tickPlayer(ServerPlayer player) {
        // Refresh StatEffects once a daily drill buff expires.
        if (player.tickCount % 40 == 0) {
            CompoundTag tag = player.getPersistentData().getCompound(DATA_KEY);
            if (tag.contains("BuffUntil") && player.serverLevel().getGameTime() >= tag.getLong("BuffUntil")) {
                tag.remove("BuffUntil");
                tag.remove("BuffStat");
                player.getPersistentData().put(DATA_KEY, tag);
                StatEffects.apply(player, LevelingService.get(player));
            }
        }

        ActiveDrill drill = ACTIVE_DRILLS.get(player.getUUID());
        if (drill == null) return;
        drill.ticksLeft--;
        if (drill.ticksLeft <= 0) {
            ACTIVE_DRILLS.remove(player.getUUID());
            discardDummy(drill);
            // TODO(claude-text): polish drill timeout notice.
            SystemNotices.system(player, NoticeType.QUEST,
                    Component.translatable("message.projectzero.mentor.drill_timeout"));
        }
    }

    public static void cancel(ServerPlayer player) {
        ActiveDrill drill = ACTIVE_DRILLS.remove(player.getUUID());
        if (drill != null) {
            discardDummy(drill);
        }
    }

    private static void discardDummy(ActiveDrill drill) {
        Entity e = drill.level.getEntity(drill.dummyId);
        if (e != null) {
            drill.level.sendParticles(ParticleTypes.POOF, e.getX(), e.getY() + 0.9, e.getZ(), 10, 0.3, 0.4, 0.3, 0.03);
            e.discard();
        }
    }
}
