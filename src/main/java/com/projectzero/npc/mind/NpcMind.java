package com.projectzero.npc.mind;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.projectzero.ProjectZero;
import com.projectzero.npc.anim.NpcTemperament;
import com.projectzero.npc.dialogue.DialogueMood;
import com.projectzero.npc.schedule.NpcSchedule;
import com.projectzero.npc.schedule.ScheduleBlock;
import com.projectzero.npc.schedule.ScheduleRules;
import com.projectzero.worldgen.town.TownsfolkEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Per-NPC mind container holding {@link Personality}, {@link Needs}, {@link NpcMemory}, and the
 * latest decision choice/score (DESIGN-DOCUMENT.md §26c).
 *
 * <p>Also hosts the {@link Holder} contract, static memory/price helpers, the {@code NEIGHBOUR_LOST}
 * death listener, and the single {@code /pz npc mind} op command.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class NpcMind {
    /** Implemented by every NPC entity that carries an {@link NpcMind}. */
    public interface Holder {
        NpcMind npcMind();

        /** Minimum nerve floor for this NPC's role (guards & smiths >= 0.3, others -1.0). */
        default float mindMinNerve() { return -1.0F; }
    }

    /** Current high-level decision picked by {@link MindGoal}. */
    public enum Choice {
        FOLLOW_SCHEDULE("follow_schedule"),
        EAT("eat"),
        SOCIALISE("socialise"),
        SLEEP_EARLY("sleep_early"),
        FLEE("flee"),
        FACE_PLAYER("face_player"),
        GREET("greet");

        private final String id;

        Choice(String id) {
            this.id = id;
        }

        public String id() { return id; }
    }

    private Personality personality;
    private Needs needs;
    private NpcMemory memory;

    // Ephemeral runtime state (not saved)
    private Choice currentChoice = Choice.FOLLOW_SCHEDULE;
    private float currentScore = 1.0F;
    private @Nullable BlockPos fleeDoorTarget = null;
    private boolean shelteredFromThreat = false;
    private @Nullable UUID staringPlayerId = null;
    private int stareTicks = 0;
    private long lastPeerGreetTick = -1000L;
    private long lastGateScanTick = -1000L;
    private boolean gateBreakNearby = false;

    public NpcMind(Personality personality, Needs needs, NpcMemory memory) {
        this.personality = personality;
        this.needs = needs;
        this.memory = memory;
    }

    public static NpcMind createFresh(UUID uuid, long gameTime, float minNerve) {
        return new NpcMind(
                Personality.roll(uuid, minNerve),
                Needs.initial(uuid, gameTime),
                new NpcMemory()
        );
    }

    public Personality personality() { return personality; }
    public Needs needs() { return needs; }
    public NpcMemory memory() { return memory; }

    public NpcTemperament derivedTemperament() {
        return personality.deriveTemperament();
    }

    public void enforceMinNerve(float minNerve) {
        this.personality = this.personality.withMinNerve(minNerve);
    }

    public Choice currentChoice() { return currentChoice; }
    public float currentScore() { return currentScore; }

    public void setDecision(Choice choice, float score) {
        this.currentChoice = choice != null ? choice : Choice.FOLLOW_SCHEDULE;
        this.currentScore = score;
    }

    public @Nullable BlockPos fleeDoorTarget() { return fleeDoorTarget; }
    public void setFleeDoorTarget(@Nullable BlockPos pos) { this.fleeDoorTarget = pos == null ? null : pos.immutable(); }
    public boolean isShelteredFromThreat() { return shelteredFromThreat; }
    public void setShelteredFromThreat(boolean sheltered) { this.shelteredFromThreat = sheltered; }
    public @Nullable UUID staringPlayerId() { return staringPlayerId; }
    public int stareTicks() { return stareTicks; }
    public void setStareState(@Nullable UUID playerId, int ticks) {
        this.staringPlayerId = playerId;
        this.stareTicks = Math.max(0, ticks);
    }
    public long lastPeerGreetTick() { return lastPeerGreetTick; }
    public void setLastPeerGreetTick(long tick) { this.lastPeerGreetTick = tick; }
    public long lastGateScanTick() { return lastGateScanTick; }
    public void setLastGateScanTick(long tick) { this.lastGateScanTick = tick; }
    public boolean isGateBreakNearby() { return gateBreakNearby; }
    public void setGateBreakNearby(boolean active) { this.gateBreakNearby = active; }

    /**
     * Bends the base {@link ScheduleBlock} by up to 1 in-game hour (or immediately on urgent need)
     * without replacing the underlying schedule (DESIGN-DOCUMENT.md §26c):
     * <ul>
     *     <li>Hunger below 25 (shifted by drive) → leaves work up to 1 h early to eat (urgent &lt; 14 anytime).</li>
     *     <li>Company below 25 (shifted by drive) → lingers at the tavern up to 1 h longer after leisure ends.</li>
     *     <li>Rest below 20 (shifted by drive) → heads to bed up to 1 h early (urgent &lt; 10 during leisure).</li>
     * </ul>
     */
    public ScheduleBlock effectiveScheduleBlock(NpcSchedule schedule, long fullDayTime) {
        ScheduleBlock base = schedule.blockAt(fullDayTime);
        long t = Math.floorMod(fullDayTime, 24000L);
        // Hard workers (drive > 0) hold out longer before bending; idle workers bend sooner.
        float driveShift = personality.drive() * MindRules.DRIVE_THRESHOLD_SHIFT;
        float hungerThresh = MindRules.HUNGER_LOW_THRESHOLD - driveShift;
        float companyThresh = MindRules.COMPANY_LOW_THRESHOLD - driveShift * 0.7F;
        float restThresh = MindRules.REST_LOW_THRESHOLD - driveShift * 0.7F;

        if (base == ScheduleBlock.WORK) {
            boolean nearMeal = t >= (ScheduleRules.MEAL_START - MindRules.SCHEDULE_BEND_TICKS)
                    && t < ScheduleRules.MEAL_START;
            if ((needs.hunger() < hungerThresh && nearMeal) || needs.hunger() < MindRules.HUNGER_URGENT_THRESHOLD) {
                return ScheduleBlock.MEAL;
            }
        }

        if (base == ScheduleBlock.LEISURE || base == ScheduleBlock.WANDER) {
            boolean nearBed = t >= (ScheduleRules.LEISURE_END - MindRules.SCHEDULE_BEND_TICKS)
                    && t < ScheduleRules.LEISURE_END;
            if ((needs.rest() < restThresh && nearBed) || needs.rest() < MindRules.REST_URGENT_THRESHOLD) {
                return ScheduleBlock.SLEEP;
            }
        }

        if (base == ScheduleBlock.SLEEP) {
            boolean justAfterLeisure = t >= ScheduleRules.LEISURE_END
                    && t < (ScheduleRules.LEISURE_END + MindRules.SCHEDULE_BEND_TICKS);
            if (needs.company() < companyThresh && justAfterLeisure && needs.rest() >= MindRules.REST_LOW_THRESHOLD) {
                return ScheduleBlock.LEISURE;
            }
        }

        return base;
    }

    /** Computes the NPC's first-greeting {@link DialogueMood} toward {@code playerId}. */
    public DialogueMood greetingMoodFor(UUID playerId, long now) {
        if (memory.hasRecent(NpcMemory.MemoryType.PLAYER_HURT, playerId, now)) {
            return DialogueMood.ANGRY;
        }
        if (memory.hasRecent(NpcMemory.MemoryType.GATE_BREAK, null, now)
                || memory.hasRecent(NpcMemory.MemoryType.NEIGHBOUR_LOST, null, now)) {
            return DialogueMood.WORRIED;
        }
        float sentiment = memory.playerSentiment(playerId, now);
        if (sentiment > 0.35F || (sentiment >= 0.0F && personality.warmth() > 0.45F)) {
            return DialogueMood.HAPPY;
        }
        if (personality.warmth() < -0.45F && personality.temper() > 0.35F) {
            return DialogueMood.ANGRY;
        }
        return DialogueMood.NEUTRAL;
    }

    /**
     * Returns a shop buy-price multiplier strictly within {@code [0.90, 1.10]} (±10% cap)
     * driven by {@code warmth} and {@code PLAYER_HELPED}/{@code PLAYER_HURT} memory.
     */
    public double buyPriceMultiplier(UUID playerId, long now) {
        double warmthMod = -personality.warmth() * MindRules.WARMTH_PRICE_WEIGHT;
        float sentiment = memory.playerSentiment(playerId, now);
        double memMod = -Mth.clamp(sentiment, -1.0F, 1.0F) * MindRules.MEMORY_PRICE_WEIGHT;
        double delta = Mth.clamp(warmthMod + memMod, -MindRules.MAX_PRICE_MOD, MindRules.MAX_PRICE_MOD);
        return 1.0 + delta;
    }

    /** Inverse multiplier for selling to this NPC, also capped at ±10%. */
    public double sellPriceMultiplier(UUID playerId, long now) {
        double buy = buyPriceMultiplier(playerId, now);
        return Mth.clamp(2.0 - buy, 1.0 - MindRules.MAX_PRICE_MOD, 1.0 + MindRules.MAX_PRICE_MOD);
    }

    public CompoundTag save() {
        CompoundTag out = new CompoundTag();
        out.put("Personality", personality.save());
        out.put("Needs", needs.save());
        out.put("Memory", memory.save());
        return out;
    }

    public static NpcMind load(CompoundTag tag, UUID fallbackUuid, long nowGameTime, float minNerve) {
        if (tag == null || !tag.contains("Personality")) {
            return createFresh(fallbackUuid, nowGameTime, minNerve);
        }
        Personality p = Personality.load(tag.getCompound("Personality"), fallbackUuid, minNerve);
        Needs n = Needs.load(tag.getCompound("Needs"), fallbackUuid, nowGameTime);
        NpcMemory m = NpcMemory.load(tag.getCompound("Memory"));
        return new NpcMind(p, n, m);
    }

    // ---- Static helper hooks ----

    public static void recordHelped(@Nullable Entity npc, ServerPlayer player, float weight) {
        if (npc instanceof Holder h && !npc.level().isClientSide()) {
            h.npcMind().memory().remember(NpcMemory.MemoryType.PLAYER_HELPED, player.getUUID(),
                    npc.level().getGameTime(), weight);
        }
    }

    public static void recordHurt(@Nullable Entity npc, ServerPlayer attacker) {
        if (npc instanceof Holder h && !npc.level().isClientSide()) {
            h.npcMind().memory().remember(NpcMemory.MemoryType.PLAYER_HURT, attacker.getUUID(),
                    npc.level().getGameTime(), 1.25F);
        }
    }

    public static void onDialogueStarted(@Nullable Entity npc, ServerPlayer player) {
        if (npc instanceof Holder h && !npc.level().isClientSide()) {
            h.npcMind().needs().addCompany(MindRules.DIALOGUE_COMPANY_GAIN);
        }
    }

    // ---- Events & op command (/pz npc mind) ----

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getEntity() instanceof TownsfolkEntity dead)) return;
        if (!(dead.level() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        AABB box = dead.getBoundingBox().inflate(MindRules.NEIGHBOUR_LOST_RADIUS);
        for (PathfinderMob mob : level.getEntitiesOfClass(PathfinderMob.class, box,
                m -> m != dead && m.isAlive() && m instanceof Holder)) {
            ((Holder) mob).npcMind().memory().remember(NpcMemory.MemoryType.NEIGHBOUR_LOST, null, now, 1.3F);
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        registerCommands(event.getDispatcher());
    }

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("npc")
                        .then(Commands.literal("mind")
                                .executes(ctx -> inspectLookedAt(ctx.getSource()))
                                .then(Commands.literal("hunger")
                                        .then(Commands.argument("value", FloatArgumentType.floatArg(0.0F, 100.0F))
                                                .executes(ctx -> setNeedLookedAt(ctx.getSource(), "hunger",
                                                        FloatArgumentType.getFloat(ctx, "value")))))
                                .then(Commands.literal("rest")
                                        .then(Commands.argument("value", FloatArgumentType.floatArg(0.0F, 100.0F))
                                                .executes(ctx -> setNeedLookedAt(ctx.getSource(), "rest",
                                                        FloatArgumentType.getFloat(ctx, "value")))))
                                .then(Commands.literal("company")
                                        .then(Commands.argument("value", FloatArgumentType.floatArg(0.0F, 100.0F))
                                                .executes(ctx -> setNeedLookedAt(ctx.getSource(), "company",
                                                        FloatArgumentType.getFloat(ctx, "value"))))))));
    }

    private static int inspectLookedAt(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        Entity target = findLookedAtMindNpc(player, 14.0);
        if (!(target instanceof Holder holder)) {
            src.sendFailure(Component.literal("Look directly at an NPC within 14 blocks."));
            return 0;
        }
        NpcMind mind = holder.npcMind();
        long now = player.serverLevel().getGameTime();
        mind.memory().prune(now);

        src.sendSuccess(() -> Component.literal("[" + target.getDisplayName().getString() + " · Mind]")
                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), false);
        src.sendSuccess(() -> Component.literal("  Personality: " + mind.personality().summary()
                + " | Temperament: " + mind.derivedTemperament().id())
                .withStyle(ChatFormatting.WHITE), false);
        src.sendSuccess(() -> Component.literal("  Needs: " + mind.needs().summary())
                .withStyle(ChatFormatting.GREEN), false);
        src.sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
                "  Choice: %s (score=%.2f) | Price mult vs you: %.2fx",
                mind.currentChoice().id(), mind.currentScore(),
                mind.buyPriceMultiplier(player.getUUID(), now)))
                .withStyle(ChatFormatting.YELLOW), false);
        List<NpcMemory.Entry> mems = mind.memory().entries();
        if (mems.isEmpty()) {
            src.sendSuccess(() -> Component.literal("  Memories (0): none").withStyle(ChatFormatting.GRAY), false);
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < mems.size(); i++) {
                NpcMemory.Entry e = mems.get(i);
                if (i > 0) sb.append(", ");
                long ageDays = Math.max(0L, now - e.gameTime()) / 24000L;
                sb.append(e.type().name())
                        .append(String.format(Locale.ROOT, "(w=%.1f,%dd)", e.weight(), ageDays));
            }
            String line = "  Memories (" + mems.size() + "): " + sb;
            src.sendSuccess(() -> Component.literal(line).withStyle(ChatFormatting.GRAY), false);
        }
        return 1;
    }

    private static int setNeedLookedAt(CommandSourceStack src, String field, float value)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        Entity target = findLookedAtMindNpc(player, 14.0);
        if (!(target instanceof Holder holder)) {
            src.sendFailure(Component.literal("Look directly at an NPC within 14 blocks."));
            return 0;
        }
        NpcMind mind = holder.npcMind();
        switch (field) {
            case "hunger" -> mind.needs().setHunger(value);
            case "rest" -> mind.needs().setRest(value);
            case "company" -> mind.needs().setCompany(value);
            default -> { return 0; }
        }
        src.sendSuccess(() -> Component.literal("Set " + target.getDisplayName().getString() + " "
                + field + " = " + String.format(Locale.ROOT, "%.1f", value))
                .withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static @Nullable Entity findLookedAtMindNpc(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        AABB box = player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.5);
        Entity best = null;
        double bestScore = Double.MAX_VALUE;
        for (Entity e : player.serverLevel().getEntities(player, box, x -> x.isAlive() && x instanceof Holder)) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double dist = to.length();
            if (dist > range || dist < 0.01) continue;
            double dot = to.normalize().dot(look);
            if (dot < 0.90) continue;
            double score = dist * (1.05 - dot);
            if (score < bestScore) {
                bestScore = score;
                best = e;
            }
        }
        return best;
    }
}
