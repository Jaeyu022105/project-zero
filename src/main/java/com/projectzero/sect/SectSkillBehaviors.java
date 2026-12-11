package com.projectzero.sect;

import com.google.gson.JsonObject;
import com.projectzero.ProjectZero;
import com.projectzero.combat.PoiseService;
import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.WeaponClassRules;
import com.projectzero.combat.WeaponFeelRules;
import com.projectzero.economy.WalletService;
import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueOption.OptionKind;
import com.projectzero.npc.dialogue.DialogueView;
import com.projectzero.skills.Skill;
import com.projectzero.skills.SkillBehaviors;
import com.projectzero.skills.SkillRegistry;
import com.projectzero.skills.SkillService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-authoritative implementations and Elder teaching hooks for the six learnable
 * Hanging Mist Sect techniques (DESIGN-DOCUMENT.md §22c).
 *
 * <p>TODO(claude-art): replace vanilla particle bursts and sounds with custom mist/chi FX.
 */
public final class SectSkillBehaviors {
    private SectSkillBehaviors() {}

    public static final ResourceLocation CLOUD_STEP = ProjectZero.id("cloud_step");
    public static final ResourceLocation FALLING_LEAF = ProjectZero.id("falling_leaf");
    public static final ResourceLocation STILL_WATER_BREATH = ProjectZero.id("still_water_breath");
    public static final ResourceLocation IRON_PALM = ProjectZero.id("iron_palm");
    public static final ResourceLocation ROOTED_STANCE = ProjectZero.id("rooted_stance");
    public static final ResourceLocation NINEFOLD_STAFF = ProjectZero.id("ninefold_staff");
    public static final ResourceLocation MIST_MIRROR = ProjectZero.id("mist_mirror");

    private record StillWaterState(Vec3 origin, long expiresAt) {}
    private record ComboState(int step, long expiresAt) {}

    private static final Set<UUID> USED_CLOUD_STEP = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, StillWaterState> STILL_WATER = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> ROOTED_UNTIL = new ConcurrentHashMap<>();
    private static final Map<UUID, ComboState> NINEFOLD_COMBO = new ConcurrentHashMap<>();

    public static void registerAll() {
        SkillBehaviors.register(CLOUD_STEP, SectSkillBehaviors::castCloudStep);
        SkillBehaviors.register(FALLING_LEAF, (p, s, params) -> false); // passive
        SkillBehaviors.register(STILL_WATER_BREATH, SectSkillBehaviors::castStillWaterBreath);
        SkillBehaviors.register(IRON_PALM, SectSkillBehaviors::castIronPalm);
        SkillBehaviors.register(ROOTED_STANCE, SectSkillBehaviors::castRootedStance);
        SkillBehaviors.register(NINEFOLD_STAFF, SectSkillBehaviors::castNinefoldStaff);
        SkillBehaviors.register(MIST_MIRROR, SectSkillBehaviors::castMistMirror);
    }

    // ---- 7. Mist Mirror (Elder's Chosen) ----
    private static boolean castMistMirror(ServerPlayer player, Skill skill, JsonObject params) {
        ServerLevel level = player.serverLevel();
        com.projectzero.mobs.ape.MistDoubleEntity.spawnForPlayer(level, player);
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1.0, player.getZ(),
                18, 0.5, 0.6, 0.5, 0.05);
        level.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                SoundEvents.BREEZE_INHALE, SoundSource.PLAYERS, 0.9F, 1.15F);
        return true;
    }

    public static void clearPlayer(UUID id) {
        USED_CLOUD_STEP.remove(id);
        STILL_WATER.remove(id);
        ROOTED_UNTIL.remove(id);
        NINEFOLD_COMBO.remove(id);
    }

    public static void clearAll() {
        USED_CLOUD_STEP.clear();
        STILL_WATER.clear();
        ROOTED_UNTIL.clear();
        NINEFOLD_COMBO.clear();
    }

    public static boolean isStillWaterActive(Player player) {
        StillWaterState st = STILL_WATER.get(player.getUUID());
        return st != null && player.level().getGameTime() < st.expiresAt;
    }

    public static void breakStillWater(ServerPlayer player) {
        STILL_WATER.remove(player.getUUID());
    }

    public static boolean isRooted(Player player) {
        Long until = ROOTED_UNTIL.get(player.getUUID());
        return until != null && player.level().getGameTime() < until;
    }

    public static void tickPlayer(ServerPlayer player) {
        long now = player.serverLevel().getGameTime();

        // 1. Reset Cloud Step single-use-per-jump flag on landing or entering water.
        if (player.onGround() || player.isInWater()) {
            USED_CLOUD_STEP.remove(player.getUUID());
        }

        // 2. Falling Leaf passive: hold sneak in mid-air to drift down slowly with no fall damage.
        if (!player.onGround() && !player.isInWater() && !player.isFallFlying()
                && player.isShiftKeyDown()
                && SkillService.get(player).hasLearned(FALLING_LEAF)) {
            Vec3 vel = player.getDeltaMovement();
            if (vel.y < SectRules.FALLING_LEAF_MAX_FALL) {
                player.setDeltaMovement(vel.x, SectRules.FALLING_LEAF_MAX_FALL, vel.z);
                player.hurtMarked = true;
            }
            player.fallDistance = 0.0F;
        }

        // 3. Still Water Breath channel: ends if player moves or expires after 8s.
        StillWaterState sw = STILL_WATER.get(player.getUUID());
        if (sw != null) {
            if (now >= sw.expiresAt || player.position().distanceToSqr(sw.origin) > 0.09) {
                STILL_WATER.remove(player.getUUID());
            } else if (player.tickCount % 10 == 0) {
                player.serverLevel().sendParticles(ParticleTypes.CLOUD,
                        player.getX(), player.getY() + 0.9, player.getZ(), 3, 0.25, 0.2, 0.25, 0.01);
            }
        }

        // 4. Rooted Stance: no knockback, walk-speed cap, no sprinting.
        boolean rooted = isRooted(player);
        AttributeInstance kb = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        AttributeInstance spd = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (rooted) {
            player.setSprinting(false);
            if (kb != null && kb.getModifier(SectRules.ROOTED_KB_MOD_ID) == null) {
                kb.addTransientModifier(new AttributeModifier(
                        SectRules.ROOTED_KB_MOD_ID, 1.0, AttributeModifier.Operation.ADD_VALUE));
            }
            if (spd != null && spd.getModifier(SectRules.ROOTED_SPD_MOD_ID) == null) {
                spd.addTransientModifier(new AttributeModifier(
                        SectRules.ROOTED_SPD_MOD_ID, -0.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        } else {
            if (kb != null && kb.getModifier(SectRules.ROOTED_KB_MOD_ID) != null) {
                kb.removeModifier(SectRules.ROOTED_KB_MOD_ID);
            }
            if (spd != null && spd.getModifier(SectRules.ROOTED_SPD_MOD_ID) != null) {
                spd.removeModifier(SectRules.ROOTED_SPD_MOD_ID);
            }
            ROOTED_UNTIL.remove(player.getUUID());
        }
    }

    // ---- 1. Cloud Step ----
    private static boolean castCloudStep(ServerPlayer player, Skill skill, JsonObject params) {
        if (player.onGround() || player.isInWater() || player.isFallFlying() || player.getAbilities().flying) {
            return false;
        }
        if (!USED_CLOUD_STEP.add(player.getUUID())) {
            return false;
        }
        Vec3 look = player.getLookAngle();
        Vec3 horiz = new Vec3(look.x, 0.0, look.z);
        horiz = horiz.lengthSqr() > 1.0E-4 ? horiz.normalize().scale(SectRules.CLOUD_STEP_FORWARD) : Vec3.ZERO;
        Vec3 cur = player.getDeltaMovement();
        player.setDeltaMovement(cur.x * 0.6 + horiz.x, SectRules.CLOUD_STEP_VERTICAL, cur.z * 0.6 + horiz.z);
        player.fallDistance = 0.0F;
        player.hurtMarked = true;

        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.1, player.getZ(),
                10, 0.3, 0.05, 0.3, 0.04);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BREEZE_JUMP, SoundSource.PLAYERS, 0.85F, 1.25F);
        SectTrialService.onTechniqueUsed(player, CLOUD_STEP);
        return true;
    }

    // ---- 3. Still Water Breath ----
    private static boolean castStillWaterBreath(ServerPlayer player, Skill skill, JsonObject params) {
        if (!player.onGround()) return false;
        long until = player.serverLevel().getGameTime() + SectRules.STILL_WATER_MAX_TICKS;
        STILL_WATER.put(player.getUUID(), new StillWaterState(player.position(), until));
        player.serverLevel().playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7F, 1.1F);
        SectTrialService.onTechniqueUsed(player, STILL_WATER_BREATH);
        return true;
    }

    // ---- 4. Iron Palm ----
    private static boolean castIronPalm(ServerPlayer player, Skill skill, JsonObject params) {
        WeaponClass wc = WeaponClassRules.classify(player.getMainHandItem(), WeaponFeelRules.attackSpeed(player));
        if (wc != WeaponClass.FIST && wc != WeaponClass.GAUNTLET) {
            player.displayClientMessage(Component.translatable("message.projectzero.sect.need_bare_hand")
                    .withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        // TODO(claude-art): link into client boxing combo chain when a server->client boxing hook exists.
        ServerLevel level = player.serverLevel();
        LivingEntity target = findFrontTarget(player, SectRules.IRON_PALM_REACH, 0.45);
        level.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.0F, 0.75F);
        if (target != null) {
            double techMult = com.projectzero.grandmaster.GrandmasterService.sectTechniqueMultiplier(player);
            float dmg = (float) ((SectRules.IRON_PALM_DAMAGE + player.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.5) * techMult);
            target.hurt(level.damageSources().playerAttack(player), dmg);
            PoiseService.damagePoise(target, SectRules.IRON_PALM_POISE_DAMAGE * techMult, player);
            target.knockback(0.55, player.getX() - target.getX(), player.getZ() - target.getZ());
            level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + target.getBbHeight() * 0.5,
                    target.getZ(), 12, 0.3, 0.3, 0.3, 0.15);
            SectTrialService.onTechniqueUsed(player, IRON_PALM);
        }
        return true;
    }

    // ---- 5. Rooted Stance ----
    private static boolean castRootedStance(ServerPlayer player, Skill skill, JsonObject params) {
        long until = player.serverLevel().getGameTime() + SectRules.ROOTED_STANCE_TICKS;
        ROOTED_UNTIL.put(player.getUUID(), until);
        player.setSprinting(false);
        player.serverLevel().playSound(null, player.getX(), player.getY() + 0.5, player.getZ(),
                SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.5F, 0.75F);
        player.serverLevel().sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                player.getX(), player.getY() + 0.1, player.getZ(), 8, 0.35, 0.05, 0.35, 0.02);
        SectTrialService.onTechniqueUsed(player, ROOTED_STANCE);
        return true;
    }

    // ---- 6. Ninefold Staff ----
    private static boolean castNinefoldStaff(ServerPlayer player, Skill skill, JsonObject params) {
        WeaponClass wc = WeaponClassRules.classify(player.getMainHandItem(), WeaponFeelRules.attackSpeed(player));
        if (wc != WeaponClass.SPEAR && wc != WeaponClass.STAFF) {
            player.displayClientMessage(Component.translatable("message.projectzero.sect.need_polearm")
                    .withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        ComboState prev = NINEFOLD_COMBO.get(player.getUUID());
        int step = (prev != null && now <= prev.expiresAt) ? (prev.step + 1) % 3 : 0;
        if (step == 2) {
            NINEFOLD_COMBO.remove(player.getUUID());
        } else {
            NINEFOLD_COMBO.put(player.getUUID(), new ComboState(step, now + SectRules.NINEFOLD_COMBO_WINDOW_TICKS));
        }

        boolean finisher = step == 2;
        double reach = finisher ? SectRules.NINEFOLD_FINISHER_REACH : SectRules.NINEFOLD_BASE_REACH;
        double minDot = finisher ? SectRules.NINEFOLD_FINISHER_ARC_COS : 0.4;
        float mult = (float) ((finisher ? 1.35 : (step == 1 ? 1.1 : 1.0))
                * com.projectzero.grandmaster.GrandmasterService.sectTechniqueMultiplier(player));
        float baseAtk = (float) Math.max(4.0, player.getAttributeValue(Attributes.ATTACK_DAMAGE));

        Vec3 look = player.getLookAngle();
        Vec3 fwd = new Vec3(look.x, 0.0, look.z);
        fwd = fwd.lengthSqr() > 1.0E-4 ? fwd.normalize() : new Vec3(0.0, 0.0, 1.0);

        AABB box = player.getBoundingBox().inflate(reach + 0.5, 1.5, reach + 0.5);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != player && e.isAlive() && !e.isSpectator());
        boolean hitAny = false;
        for (LivingEntity target : targets) {
            Vec3 to = target.position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
            double dist = to.length();
            if (dist > reach + target.getBbWidth() * 0.5) continue;
            if (dist > 0.25 && fwd.dot(to.normalize()) < minDot) continue;
            if (target.hurt(level.damageSources().playerAttack(player), baseAtk * mult)) {
                hitAny = true;
                if (finisher) {
                    PoiseService.damagePoise(target, 16.0, player);
                    target.knockback(0.6, player.getX() - target.getX(), player.getZ() - target.getZ());
                }
            }
        }

        level.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                finisher ? SoundEvents.TRIDENT_RIPTIDE_2.value() : SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, 0.9F, finisher ? 0.95F : 1.15F);
        level.sendParticles(ParticleTypes.CLOUD,
                player.getX() + fwd.x * (reach * 0.6), player.getY() + 1.0, player.getZ() + fwd.z * (reach * 0.6),
                finisher ? 16 : 6, finisher ? 1.2 : 0.4, 0.15, finisher ? 1.2 : 0.4, 0.05);
        if (hitAny) {
            SectTrialService.onTechniqueUsed(player, NINEFOLD_STAFF);
        }
        return true;
    }

    private static @Nullable LivingEntity findFrontTarget(ServerPlayer player, double reach, double minDot) {
        Vec3 look = player.getLookAngle();
        Vec3 fwd = new Vec3(look.x, 0.0, look.z);
        if (fwd.lengthSqr() < 1.0E-4) fwd = new Vec3(0.0, 0.0, 1.0);
        else fwd = fwd.normalize();
        Vec3 finalFwd = fwd;
        AABB box = player.getBoundingBox().inflate(reach + 0.5, 1.5, reach + 0.5);
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class, box, e -> {
            if (e == player || !e.isAlive() || e.isSpectator()) return false;
            Vec3 to = e.position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
            double d = to.length();
            if (d > reach + e.getBbWidth() * 0.5) return false;
            return d <= 0.25 || finalFwd.dot(to.normalize()) >= minDot;
        }).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);
    }

    // ---- Elder lesson teaching contributor ----

    public record LessonOffer(String optionId, ResourceLocation skillId, SectRole elder,
                              SectRank requiredRank, int standingCost, long marksCost,
                              @Nullable com.projectzero.standing.StandingRequirement minStanding) {}

    public static final List<LessonOffer> LESSONS = List.of(
            new LessonOffer("learn_cloud_step", CLOUD_STEP, SectRole.ELDER_OF_STEPS,
                    SectRank.OUTER_DISCIPLE, SectRules.LEARN_OUTER_STANDING, SectRules.LEARN_OUTER_MARKS,
                    new com.projectzero.standing.StandingRequirement(
                            com.projectzero.standing.StandingService.FACTION_HANGING_MIST,
                            com.projectzero.standing.StandingBand.NEUTRAL)),
            new LessonOffer("learn_falling_leaf", FALLING_LEAF, SectRole.ELDER_OF_STEPS,
                    SectRank.OUTER_DISCIPLE, SectRules.LEARN_OUTER_STANDING, SectRules.LEARN_OUTER_MARKS,
                    new com.projectzero.standing.StandingRequirement(
                            com.projectzero.standing.StandingService.FACTION_HANGING_MIST,
                            com.projectzero.standing.StandingBand.NEUTRAL)),
            new LessonOffer("learn_still_water", STILL_WATER_BREATH, SectRole.ELDER_OF_STILLNESS,
                    SectRank.INNER_DISCIPLE, SectRules.LEARN_INNER_STANDING, SectRules.LEARN_INNER_MARKS,
                    new com.projectzero.standing.StandingRequirement(
                            com.projectzero.standing.StandingService.FACTION_HANGING_MIST,
                            com.projectzero.standing.StandingBand.FRIENDLY)),
            new LessonOffer("learn_iron_palm", IRON_PALM, SectRole.ELDER_OF_PALM,
                    SectRank.INNER_DISCIPLE, SectRules.LEARN_INNER_STANDING, SectRules.LEARN_INNER_MARKS,
                    new com.projectzero.standing.StandingRequirement(
                            com.projectzero.standing.StandingService.FACTION_HANGING_MIST,
                            com.projectzero.standing.StandingBand.FRIENDLY)),
            new LessonOffer("learn_rooted_stance", ROOTED_STANCE, SectRole.ELDER_OF_PALM,
                    SectRank.CORE_DISCIPLE, SectRules.LEARN_CORE_STANDING, SectRules.LEARN_CORE_MARKS,
                    new com.projectzero.standing.StandingRequirement(
                            com.projectzero.standing.StandingService.FACTION_HANGING_MIST,
                            com.projectzero.standing.StandingBand.HONORED)),
            new LessonOffer("learn_ninefold_staff", NINEFOLD_STAFF, SectRole.ELDER_OF_STAFF,
                    SectRank.CORE_DISCIPLE, SectRules.LEARN_CORE_STANDING, SectRules.LEARN_CORE_MARKS,
                    new com.projectzero.standing.StandingRequirement(
                            com.projectzero.standing.StandingService.FACTION_HANGING_MIST,
                            com.projectzero.standing.StandingBand.HONORED))
    );

    public static SectDialogue.OptionContributor dialogueContributor() {
        return new SectDialogue.OptionContributor() {
            @Override
            public void addOptions(SectMemberEntity npc, ServerPlayer player, List<DialogueOption> options) {
                var learned = SkillService.get(player);
                for (LessonOffer offer : LESSONS) {
                    if (offer.elder() != npc.role()) continue;
                    if (learned.hasLearned(offer.skillId())) continue;
                    options.add(new DialogueOption(offer.optionId(),
                            Component.translatable("dialogue.projectzero.sect.opt.learn",
                                    Skill.displayName(offer.skillId()), offer.marksCost()),
                            OptionKind.ACTION));
                }
            }

            @Override
            public @Nullable DialogueView handle(SectMemberEntity npc, ServerPlayer player, String optionId) {
                for (LessonOffer offer : LESSONS) {
                    if (!offer.optionId().equals(optionId) || offer.elder() != npc.role()) continue;
                    if (!SectService.get(player).rank().atLeast(offer.requiredRank())) {
                        return SectDialogue.simpleReply(npc, Component.translatable("dialogue.projectzero.sect.learn_need_rank",
                                Component.translatable(offer.requiredRank().displayKey())));
                    }
                    if (offer.minStanding() != null && !offer.minStanding().isMet(player)) {
                        return SectDialogue.simpleReply(npc, Component.translatable("dialogue.projectzero.sect.learn_need_band",
                                offer.minStanding().minBand().displayName()));
                    }
                    if (SectService.standing(player) < offer.standingCost()) {
                        return SectDialogue.simpleReply(npc, Component.translatable("dialogue.projectzero.sect.learn_need_standing",
                                offer.standingCost()));
                    }
                    Skill skill = SkillRegistry.get(offer.skillId());
                    if (skill == null) return null;
                    if (!WalletService.charge(player, offer.marksCost())) {
                        return SectDialogue.simpleReply(npc, Component.translatable("dialogue.projectzero.sect.learn_need_marks",
                                offer.marksCost()));
                    }
                    SkillService.learn(player, skill, true);
                    return SectDialogue.simpleReply(npc, Component.translatable("dialogue.projectzero.sect.learn_success",
                            skill.displayName()));
                }
                return null;
            }
        };
    }
}
