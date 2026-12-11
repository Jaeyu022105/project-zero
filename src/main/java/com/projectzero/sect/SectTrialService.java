package com.projectzero.sect;

import com.projectzero.combat.ParryService;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.MobScaling;
import com.projectzero.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-authoritative manager for the four Hanging Mist Sect trials:
 * <ol>
 *   <li>The Thousand Steps (Visitor -> Outer Disciple)</li>
 *   <li>Sparring with the Senior Disciple (Outer -> Inner Disciple)</li>
 *   <li>Stillness on the waterfall ledge (Inner -> Core Disciple)</li>
 *   <li>The Elder's Lesson (repeatable standing trial)</li>
 * </ol>
 * Active trials are transient and cancel cleanly on logout/dimension change so no player is ever stuck.
 */
public final class SectTrialService {
    private SectTrialService() {}

    public static final String TRIAL_STEPS = "thousand_steps";
    public static final String TRIAL_SPAR = "sparring";
    public static final String TRIAL_STILLNESS = "stillness";
    public static final String TRIAL_LESSON = "elders_lesson";
    public static final String TRIAL_RELICS = "stolen_relics";

    public static final class TrialSession {
        public final SectTrial trial;
        public final long startTick;
        public @Nullable BlockPos anchorPos;
        public @Nullable UUID opponentId;
        public float minPlayerHpRatio = 1.0F;
        public float damageTaken = 0.0F;
        public int nextWraithTicks = 200;
        public boolean sawNight = false;
        public final List<UUID> spawnedWraiths = new ArrayList<>();
        public @Nullable ResourceLocation lessonSkillId;
        public int lessonUses = 0;

        TrialSession(SectTrial trial, long startTick) {
            this.trial = trial;
            this.startTick = startTick;
        }
    }

    private static final Map<UUID, TrialSession> ACTIVE = new ConcurrentHashMap<>();

    public static @Nullable TrialSession active(ServerPlayer player) {
        return ACTIVE.get(player.getUUID());
    }

    public static boolean isInTrial(ServerPlayer player, String trialId) {
        TrialSession s = ACTIVE.get(player.getUUID());
        return s != null && s.trial.id().equals(trialId);
    }

    public static boolean isSeatedInStillness(ServerPlayer player) {
        return isInTrial(player, TRIAL_STILLNESS);
    }

    public static void clearAll() {
        ACTIVE.clear();
    }

    private static boolean checkCooldown(ServerPlayer player) {
        long now = player.serverLevel().getGameTime();
        long until = SectService.get(player).trialCooldownUntil();
        if (now < until) {
            long sec = Math.max(1L, (until - now) / 20L);
            sendSystem(player, Component.translatable("message.projectzero.sect.trial_cooldown", sec), ChatFormatting.YELLOW);
            return false;
        }
        return true;
    }

    // ---- 1. The Thousand Steps ----

    public static boolean startThousandSteps(ServerPlayer player, BlockPos footPos) {
        if (SectService.isColdShouldered(player) || !checkCooldown(player)) return false;
        SectService.ensureVisitor(player);
        cancel(player, false);

        SectTrial trial = new SectTrial() {
            @Override public String id() { return TRIAL_STEPS; }
            @Override public SectRank requiredRank() { return SectRank.VISITOR; }
            @Override public SectRank rewardRank() { return SectRank.OUTER_DISCIPLE; }
            @Override public void onTick(ServerPlayer p, TrialSession s) {
                long timeOfDay = Math.floorMod(p.serverLevel().getDayTime(), 24000L);
                if (timeOfDay >= SectRules.SCHEDULE_DUSK_END) {
                    fail(p, "message.projectzero.sect.steps_dusk");
                }
            }
        };
        TrialSession session = new TrialSession(trial, player.serverLevel().getGameTime());
        session.anchorPos = footPos.immutable();
        ACTIVE.put(player.getUUID(), session);
        sendSystem(player, Component.translatable("message.projectzero.sect.steps_start"), ChatFormatting.AQUA);
        return true;
    }

    public static void completeThousandSteps(ServerPlayer player) {
        if (!isInTrial(player, TRIAL_STEPS)) return;
        succeed(player, SectRank.OUTER_DISCIPLE, "message.projectzero.sect.steps_pass");
    }

    public static void onPlayerFallDamage(ServerPlayer player) {
        if (isInTrial(player, TRIAL_STEPS)) {
            fail(player, "message.projectzero.sect.steps_fell");
        }
    }

    // ---- 2. Sparring (Senior Disciple) ----

    public static boolean startSpar(ServerPlayer player, SectMemberEntity senior) {
        if (SectService.isColdShouldered(player) || !checkCooldown(player)) return false;
        if (!SectService.get(player).rank().atLeast(SectRank.OUTER_DISCIPLE)) {
            sendSystem(player, Component.translatable("message.projectzero.sect.need_outer"), ChatFormatting.YELLOW);
            return false;
        }
        if (senior.isSparring()) {
            sendSystem(player, Component.translatable("message.projectzero.sect.senior_busy"), ChatFormatting.YELLOW);
            return false;
        }
        cancel(player, false);

        // The ring is drawn where the Senior Disciple stands now: by §22i they live by the clock, so they may be
        // in the yard, the hall or their quarters rather than at their post. (anchorPos is a floor block.)
        if (senior.isSleeping()) senior.stopSleeping();
        BlockPos center = senior.blockPosition().below();
        // Scale Senior Disciple to C-rank for a disciplined Souls-like duel.
        MobScaling.apply(senior, GateRank.C, GateRank.C.minLevel());
        senior.setHealth(senior.getMaxHealth());
        player.setHealth(player.getMaxHealth());
        senior.setSparring(true);
        senior.setTarget(player);

        SectTrial trial = new SectTrial() {
            @Override public String id() { return TRIAL_SPAR; }
            @Override public SectRank requiredRank() { return SectRank.OUTER_DISCIPLE; }
            @Override public SectRank rewardRank() { return SectRank.INNER_DISCIPLE; }
            @Override public void onTick(ServerPlayer p, TrialSession s) {
                Entity opp = p.serverLevel().getEntity(s.opponentId);
                if (!(opp instanceof SectMemberEntity sen) || !sen.isAlive()) {
                    fail(p, "message.projectzero.sect.spar_lost");
                    return;
                }
                float ratio = p.getHealth() / Math.max(1.0F, p.getMaxHealth());
                if (ratio < s.minPlayerHpRatio) s.minPlayerHpRatio = ratio;

                double distSq = p.distanceToSqr(s.anchorPos.getX() + 0.5, s.anchorPos.getY() + 1.0, s.anchorPos.getZ() + 0.5);
                if (distSq > SectRules.SPAR_RING_RADIUS * SectRules.SPAR_RING_RADIUS) {
                    fail(p, "message.projectzero.sect.spar_ring_out");
                }
            }
            @Override public void onCancel(ServerPlayer p, TrialSession s, boolean logout) {
                endSparCleanup(p, s);
            }
        };

        TrialSession session = new TrialSession(trial, player.serverLevel().getGameTime());
        session.anchorPos = center.immutable();
        session.opponentId = senior.getUUID();
        ACTIVE.put(player.getUUID(), session);
        sendSystem(player, Component.translatable("message.projectzero.sect.spar_start"), ChatFormatting.AQUA);
        return true;
    }

    /** Returns true if the hurt event was intercepted to prevent death and end the spar. */
    public static boolean handleSparDamage(ServerPlayer player, Entity victim, float amount) {
        TrialSession s = ACTIVE.get(player.getUUID());
        if (s == null || !TRIAL_SPAR.equals(s.trial.id())) return false;

        if (victim == player) {
            float after = player.getHealth() - amount;
            float ratio = Math.max(0.0F, after) / Math.max(1.0F, player.getMaxHealth());
            if (ratio < s.minPlayerHpRatio) s.minPlayerHpRatio = ratio;
            if (after <= 1.0F) {
                player.setHealth(1.0F);
                fail(player, "message.projectzero.sect.spar_yield_player");
                return true;
            }
            return false;
        }

        if (victim instanceof SectMemberEntity senior && senior.getUUID().equals(s.opponentId)) {
            float after = senior.getHealth() - amount;
            if (after <= senior.getMaxHealth() * SectRules.SPAR_SENIOR_YIELD_RATIO) {
                senior.setHealth(Math.max(1.0F, senior.getMaxHealth() * SectRules.SPAR_SENIOR_YIELD_RATIO));
                if (s.minPlayerHpRatio >= SectRules.SPAR_PLAYER_PASS_MIN_HP_RATIO) {
                    succeed(player, SectRank.INNER_DISCIPLE, "message.projectzero.sect.spar_win");
                } else {
                    fail(player, "message.projectzero.sect.spar_too_low");
                }
                return true;
            }
        }
        return false;
    }

    private static void endSparCleanup(ServerPlayer player, TrialSession s) {
        if (s.opponentId != null && player.serverLevel().getEntity(s.opponentId) instanceof SectMemberEntity sen) {
            sen.setSparring(false);
            sen.setHealth(sen.getMaxHealth());
            sen.setCustomName(Component.translatable(sen.role().titleKey()));
        }
        if (player.isAlive()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    // ---- 3. Stillness (Waterfall Ledge) ----

    public static boolean startStillness(ServerPlayer player, BlockPos seatPos) {
        if (SectService.isColdShouldered(player) || !checkCooldown(player)) return false;
        if (!SectService.get(player).rank().atLeast(SectRank.INNER_DISCIPLE)) {
            sendSystem(player, Component.translatable("message.projectzero.sect.need_inner"), ChatFormatting.YELLOW);
            return false;
        }
        if (!SectSchedule.isDuskToDawn(player.serverLevel().getDayTime())) {
            sendSystem(player, Component.translatable("message.projectzero.sect.stillness_wait_dusk"), ChatFormatting.YELLOW);
            return false;
        }
        cancel(player, false);

        SectTrial trial = new SectTrial() {
            @Override public String id() { return TRIAL_STILLNESS; }
            @Override public SectRank requiredRank() { return SectRank.INNER_DISCIPLE; }
            @Override public SectRank rewardRank() { return SectRank.CORE_DISCIPLE; }
            @Override public void onTick(ServerPlayer p, TrialSession s) {
                if (p.isShiftKeyDown()) {
                    fail(p, "message.projectzero.sect.stillness_stood");
                    return;
                }
                // Keep player seated calmly on the ledge.
                Vec3 seat = new Vec3(s.anchorPos.getX() + 0.5, s.anchorPos.getY() + 0.9, s.anchorPos.getZ() + 0.5);
                if (p.position().distanceToSqr(seat) > 0.25) {
                    p.teleportTo(seat.x, seat.y, seat.z);
                }
                p.setDeltaMovement(Vec3.ZERO);

                long tod = Math.floorMod(p.serverLevel().getDayTime(), 24000L);
                if (tod >= SectRules.SCHEDULE_DAY_END) {
                    s.sawNight = true;
                } else if (s.sawNight && SectSchedule.isDawn(tod)) {
                    succeed(p, SectRank.CORE_DISCIPLE, "message.projectzero.sect.stillness_pass");
                    return;
                }

                if (--s.nextWraithTicks <= 0) {
                    s.nextWraithTicks = SectRules.STILLNESS_WRAITH_MIN_TICKS
                            + p.getRandom().nextInt(SectRules.STILLNESS_WRAITH_MAX_TICKS - SectRules.STILLNESS_WRAITH_MIN_TICKS);
                    spawnMistWraith(p, s);
                }
            }
            @Override public void onCancel(ServerPlayer p, TrialSession s, boolean logout) {
                despawnWraiths(p.serverLevel(), s);
            }
        };

        TrialSession session = new TrialSession(trial, player.serverLevel().getGameTime());
        session.anchorPos = seatPos.immutable();
        session.sawNight = true;
        ACTIVE.put(player.getUUID(), session);
        player.teleportTo(seatPos.getX() + 0.5, seatPos.getY() + 0.9, seatPos.getZ() + 0.5);
        sendSystem(player, Component.translatable("message.projectzero.sect.stillness_start"), ChatFormatting.AQUA);
        return true;
    }

    private static void spawnMistWraith(ServerPlayer player, TrialSession s) {
        ServerLevel level = player.serverLevel();
        MistWraithEntity wraith = ModEntities.MIST_WRAITH.get().create(level);
        if (wraith == null) return;
        double angle = player.getRandom().nextDouble() * Math.PI * 2.0;
        double sx = player.getX() + Math.cos(angle) * 7.0;
        double sz = player.getZ() + Math.sin(angle) * 7.0;
        wraith.moveTo(sx, player.getY(), sz, 0.0F, 0.0F);
        wraith.finalizeSpawn(level, level.getCurrentDifficultyAt(wraith.blockPosition()), MobSpawnType.EVENT, null);
        MobScaling.apply(wraith, GateRank.C, GateRank.C.minLevel());
        wraith.setTarget(player);
        level.addFreshEntity(wraith);
        s.spawnedWraiths.add(wraith.getUUID());
        level.playSound(null, sx, player.getY() + 1.0, sz,
                SoundEvents.PHANTOM_AMBIENT, SoundSource.HOSTILE, 0.9F, 0.7F);
    }

    private static void despawnWraiths(ServerLevel level, TrialSession s) {
        for (UUID id : s.spawnedWraiths) {
            Entity e = level.getEntity(id);
            if (e != null && e.isAlive()) {
                level.sendParticles(ParticleTypes.CLOUD, e.getX(), e.getY() + 1.0, e.getZ(), 10, 0.3, 0.4, 0.3, 0.04);
                e.discard();
            }
        }
        s.spawnedWraiths.clear();
    }

    public static void onStillnessDamage(ServerPlayer player, float amount) {
        TrialSession s = ACTIVE.get(player.getUUID());
        if (s == null || !TRIAL_STILLNESS.equals(s.trial.id())) return;
        s.damageTaken += amount;
        if (s.damageTaken > player.getMaxHealth() * SectRules.STILLNESS_MAX_DAMAGE_FRACTION) {
            fail(player, "message.projectzero.sect.stillness_hurt");
        }
    }

    /** While seated in Stillness, normal attacks are blocked; riposte on a parried wraith is allowed. */
    public static boolean shouldCancelSeatedAttack(ServerPlayer player, Entity target) {
        if (!isSeatedInStillness(player)) return false;
        if (target instanceof net.minecraft.world.entity.LivingEntity living && ParryService.canRiposte(player, living)) {
            return false;
        }
        return true;
    }

    // ---- 4. The Elder's Lesson (Repeatable Standing) ----

    public static boolean startEldersLesson(ServerPlayer player, SectMemberEntity elder, ResourceLocation skillId) {
        if (SectService.isColdShouldered(player) || !checkCooldown(player)) return false;
        cancel(player, false);

        // Elder demonstrates with a calm burst & sound.
        if (elder.level() instanceof ServerLevel sLevel) {
            sLevel.sendParticles(ParticleTypes.CLOUD, elder.getX(), elder.getY() + 1.1, elder.getZ(),
                    14, 0.4, 0.3, 0.4, 0.06);
            sLevel.playSound(null, elder.getX(), elder.getY() + 1.0, elder.getZ(),
                    SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.NEUTRAL, 0.9F, 1.1F);
        }

        SectTrial trial = new SectTrial() {
            @Override public String id() { return TRIAL_LESSON; }
            @Override public SectRank requiredRank() { return SectRank.OUTER_DISCIPLE; }
            @Override public @Nullable SectRank rewardRank() { return null; }
            @Override public void onTick(ServerPlayer p, TrialSession s) {}
        };
        TrialSession session = new TrialSession(trial, player.serverLevel().getGameTime());
        session.lessonSkillId = skillId;
        ACTIVE.put(player.getUUID(), session);
        sendSystem(player, Component.translatable("message.projectzero.sect.lesson_start",
                SectRules.ELDER_LESSON_REQUIRED_USES), ChatFormatting.AQUA);
        return true;
    }

    /** Called when a player uses a sect technique on a target (or casts a lesson technique). */
    public static void onTechniqueUsed(ServerPlayer player, ResourceLocation skillId) {
        TrialSession s = ACTIVE.get(player.getUUID());
        if (s == null || !TRIAL_LESSON.equals(s.trial.id())) return;
        if (s.lessonSkillId != null && !s.lessonSkillId.equals(skillId)) return;

        s.lessonUses++;
        if (s.lessonUses >= SectRules.ELDER_LESSON_REQUIRED_USES) {
            ACTIVE.remove(player.getUUID());
            SectService.addStanding(player, SectRules.STANDING_LESSON_REWARD);
            sendSystem(player, Component.translatable("message.projectzero.sect.lesson_pass",
                    SectRules.STANDING_LESSON_REWARD), ChatFormatting.GREEN);
        } else {
            sendSystem(player, Component.translatable("message.projectzero.sect.lesson_progress",
                    s.lessonUses, SectRules.ELDER_LESSON_REQUIRED_USES), ChatFormatting.AQUA);
        }
    }

    // ---- 5. The Stolen Relics (Mist Macaques) & Founding Scripture Return (Ape King) ----

    public static boolean startStolenRelics(ServerPlayer player) {
        if (SectService.isColdShouldered(player) || !checkCooldown(player)) return false;
        cancel(player, false);
        SectTrial trial = new SectTrial() {
            @Override public String id() { return TRIAL_RELICS; }
            @Override public SectRank requiredRank() { return SectRank.OUTER_DISCIPLE; }
            @Override public @Nullable SectRank rewardRank() { return null; }
            @Override public void onTick(ServerPlayer p, TrialSession s) {}
        };
        ACTIVE.put(player.getUUID(), new TrialSession(trial, player.serverLevel().getGameTime()));
        sendSystem(player, Component.translatable("message.projectzero.sect.relics_start"), ChatFormatting.AQUA);
        return true;
    }

    public static boolean tryTurnInStolenRelics(ServerPlayer player) {
        var relicItem = com.projectzero.registry.ModItems.STOLEN_SECT_RELIC.get();
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            var st = player.getInventory().getItem(i);
            if (st.is(relicItem)) count += st.getCount();
        }
        if (count < 3) return false;
        int rem = 3;
        for (int i = 0; i < player.getInventory().getContainerSize() && rem > 0; i++) {
            var st = player.getInventory().getItem(i);
            if (st.is(relicItem)) {
                int take = Math.min(rem, st.getCount());
                st.shrink(take);
                rem -= take;
            }
        }
        player.inventoryMenu.broadcastChanges();
        succeed(player, null, "message.projectzero.sect.relics_pass");
        return true;
    }

    /** Returns the Founding Scripture to the Sect Master: grants Elder's Chosen + Mist Mirror. */
    public static boolean tryReturnFoundingScripture(ServerPlayer player) {
        // TODO: add optional "keep the scripture" branch once the owner decides (§22c).
        var scriptureItem = com.projectzero.registry.ModItems.FOUNDING_SCRIPTURE.get();
        int slot = -1;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(scriptureItem)) {
                slot = i;
                break;
            }
        }
        if (slot < 0) return false;
        player.getInventory().getItem(slot).shrink(1);
        player.inventoryMenu.broadcastChanges();

        SectService.addStanding(player, 100);
        SectService.promoteTo(player, SectRank.ELDERS_CHOSEN);
        var mirror = com.projectzero.skills.SkillRegistry.get(SectSkillBehaviors.MIST_MIRROR);
        if (mirror != null) {
            com.projectzero.skills.SkillService.learn(player, mirror, true);
        }
        return true;
    }

    // ---- Shared lifecycle ----

    public static void tickPlayer(ServerPlayer player) {
        TrialSession s = ACTIVE.get(player.getUUID());
        if (s == null) return;
        if (!player.isAlive()) {
            fail(player, "message.projectzero.sect.trial_died");
            return;
        }
        s.trial.onTick(player, s);
    }

    public static void succeed(ServerPlayer player, @Nullable SectRank rewardRank, String msgKey) {
        TrialSession removed = ACTIVE.remove(player.getUUID());
        if (removed != null) {
            removed.trial.onCancel(player, removed, false);
        }
        SectService.addStanding(player, SectRules.STANDING_TRIAL_REWARD);
        sendSystem(player, Component.translatable(msgKey, SectRules.STANDING_TRIAL_REWARD), ChatFormatting.GREEN);

        if (rewardRank != null && rewardRank != SectRank.ELDERS_CHOSEN) {
            int standing = SectService.standing(player);
            if (standing >= rewardRank.standingRequired()) {
                SectService.promoteTo(player, rewardRank);
            } else {
                sendSystem(player, Component.translatable("message.projectzero.sect.need_standing",
                        rewardRank.standingRequired(), standing), ChatFormatting.YELLOW);
            }
        }
    }

    public static void fail(ServerPlayer player, String msgKey) {
        TrialSession removed = ACTIVE.remove(player.getUUID());
        if (removed != null) {
            removed.trial.onCancel(player, removed, false);
        }
        SectData data = SectService.get(player);
        data.setTrialCooldownUntil(player.serverLevel().getGameTime() + SectRules.TRIAL_FAIL_COOLDOWN_TICKS);
        SectService.set(player, data);
        com.projectzero.standing.StandingService.addStanding(
                player, com.projectzero.standing.StandingService.FACTION_HANGING_MIST,
                -com.projectzero.standing.StandingRules.TRIAL_FAIL_PENALTY);
        sendSystem(player, Component.translatable(msgKey), ChatFormatting.RED);
    }

    public static void cancel(ServerPlayer player, boolean logout) {
        TrialSession removed = ACTIVE.remove(player.getUUID());
        if (removed != null) {
            removed.trial.onCancel(player, removed, logout);
        }
    }

    private static void sendSystem(ServerPlayer player, Component body, ChatFormatting color) {
        player.sendSystemMessage(Component.literal("[System] ").withStyle(ChatFormatting.AQUA)
                .append(body.copy().withStyle(color)));
    }
}
