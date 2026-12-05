package com.projectzero.sect;

import com.projectzero.ProjectZero;
import com.projectzero.combat.WeaponClassRules;
import com.projectzero.npc.NpcAffinity;
import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueOption.OptionKind;
import com.projectzero.npc.dialogue.DialogueView;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ShieldItem;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Server-side Forge event hooks for Hanging Mist Sect persistence, sync, pill modifiers,
 * NPC affinity penalties, and the four sect trials.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SectEvents {
    private SectEvents() {}

    static {
        SectMemberEntity.onPlayerHostileAttempt = (player, member) -> {
            NpcAffinity.onHostileAttempt(player, NpcAffinity.FACTION_HANGING_MIST);
            SectService.sync(player);
        };

        SectPostBlock.onUseHook = (player, be) -> {
            switch (be.role()) {
                case STEPS_FOOT -> SectTrialService.startThousandSteps(player, be.getBlockPos());
                case GATEKEEPER -> SectTrialService.completeThousandSteps(player);
                case STILLNESS_SEAT -> SectTrialService.startStillness(player, be.getBlockPos());
                default -> {}
            }
        };

        SectDialogue.trialContributor = new SectDialogue.OptionContributor() {
            @Override
            public void addOptions(SectMemberEntity npc, ServerPlayer player, List<DialogueOption> options) {
                SectRole role = npc.role();
                SectRank rank = SectService.get(player).rank();
                if (role == SectRole.GATEKEEPER) {
                    if (SectTrialService.isInTrial(player, SectTrialService.TRIAL_STEPS)) {
                        options.add(new DialogueOption("trial_finish_steps",
                                Component.translatable("dialogue.projectzero.sect.opt.finish_steps"), OptionKind.ACTION));
                    } else if (rank == SectRank.VISITOR) {
                        options.add(new DialogueOption("trial_info_steps",
                                Component.translatable("dialogue.projectzero.sect.opt.info_steps"), OptionKind.TALK));
                    }
                } else if (role == SectRole.SENIOR_DISCIPLE && rank.atLeast(SectRank.OUTER_DISCIPLE)) {
                    options.add(new DialogueOption("trial_start_spar",
                            Component.translatable("dialogue.projectzero.sect.opt.start_spar"), OptionKind.ACTION));
                } else if (role == SectRole.ELDER_OF_STILLNESS && rank.atLeast(SectRank.INNER_DISCIPLE)) {
                    options.add(new DialogueOption("trial_info_stillness",
                            Component.translatable("dialogue.projectzero.sect.opt.info_stillness"), OptionKind.TALK));
                } else if (role == SectRole.SCRIPTURE_KEEPER && rank.atLeast(SectRank.OUTER_DISCIPLE)) {
                    if (SectTrialService.isInTrial(player, SectTrialService.TRIAL_RELICS)) {
                        options.add(new DialogueOption("trial_turnin_relics",
                                Component.translatable("dialogue.projectzero.sect.opt.turnin_relics"), OptionKind.ACTION));
                    } else {
                        options.add(new DialogueOption("trial_start_relics",
                                Component.translatable("dialogue.projectzero.sect.opt.start_relics"), OptionKind.ACTION));
                    }
                } else if (role == SectRole.SECT_MASTER) {
                    options.add(new DialogueOption("trial_return_scripture",
                            Component.translatable("dialogue.projectzero.sect.opt.return_scripture"), OptionKind.ACTION));
                }
                if (isElder(role) && rank.atLeast(SectRank.OUTER_DISCIPLE)) {
                    options.add(new DialogueOption("trial_start_lesson",
                            Component.translatable("dialogue.projectzero.sect.opt.start_lesson"), OptionKind.ACTION));
                }
            }

            @Override
            public @Nullable DialogueView handle(SectMemberEntity npc, ServerPlayer player, String optionId) {
                if ("trial_finish_steps".equals(optionId)) {
                    SectTrialService.completeThousandSteps(player);
                    return SectDialogue.simpleReply(npc, Component.translatable("dialogue.projectzero.sect.steps_greet_pass"));
                }
                if ("trial_info_steps".equals(optionId)) {
                    return SectDialogue.simpleReply(npc, Component.translatable("dialogue.projectzero.sect.info_steps"));
                }
                if ("trial_info_stillness".equals(optionId)) {
                    return SectDialogue.simpleReply(npc, Component.translatable("dialogue.projectzero.sect.info_stillness"));
                }
                if ("trial_start_spar".equals(optionId) && npc.role() == SectRole.SENIOR_DISCIPLE) {
                    SectTrialService.startSpar(player, npc);
                    return null;
                }
                if ("trial_start_lesson".equals(optionId) && isElder(npc.role())) {
                    SectTrialService.startEldersLesson(player, npc, lessonSkillFor(npc.role()));
                    return null;
                }
                if ("trial_start_relics".equals(optionId) && npc.role() == SectRole.SCRIPTURE_KEEPER) {
                    SectTrialService.startStolenRelics(player);
                    return SectDialogue.simpleReply(npc, Component.translatable("dialogue.projectzero.sect.relics_offer"));
                }
                if ("trial_turnin_relics".equals(optionId) && npc.role() == SectRole.SCRIPTURE_KEEPER) {
                    boolean ok = SectTrialService.tryTurnInStolenRelics(player);
                    return SectDialogue.simpleReply(npc, Component.translatable(ok
                            ? "dialogue.projectzero.sect.relics_thanks"
                            : "dialogue.projectzero.sect.relics_missing"));
                }
                if ("trial_return_scripture".equals(optionId) && npc.role() == SectRole.SECT_MASTER) {
                    boolean ok = SectTrialService.tryReturnFoundingScripture(player);
                    return SectDialogue.simpleReply(npc, Component.translatable(ok
                            ? "dialogue.projectzero.sect.scripture_returned"
                            : "dialogue.projectzero.sect.scripture_missing"));
                }
                return null;
            }
        };
        SectDialogue.lessonContributor = SectSkillBehaviors.dialogueContributor();
    }

    private static boolean isElder(SectRole role) {
        return role == SectRole.ELDER_OF_STEPS || role == SectRole.ELDER_OF_PALM
                || role == SectRole.ELDER_OF_STILLNESS || role == SectRole.ELDER_OF_STAFF;
    }

    private static ResourceLocation lessonSkillFor(SectRole role) {
        return switch (role) {
            case ELDER_OF_STEPS -> ProjectZero.id("cloud_step");
            case ELDER_OF_PALM -> ProjectZero.id("iron_palm");
            case ELDER_OF_STILLNESS -> ProjectZero.id("still_water_breath");
            case ELDER_OF_STAFF -> ProjectZero.id("ninefold_staff");
            default -> ProjectZero.id("iron_palm");
        };
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        SectService.copy(event.getOriginal(), event.getEntity());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SectService.sync(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SectTrialService.cancel(player, true);
            SectSkillBehaviors.clearPlayer(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SectService.sync(player);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SectTrialService.cancel(player, false);
            SectService.sync(player);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        SectTrialService.clearAll();
        SectSkillBehaviors.clearAll();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (event.getSource().getDirectEntity() instanceof ServerPlayer player) {
            SectSkillBehaviors.breakStillWater(player);
            if (SectTrialService.shouldCancelSeatedAttack(player, event.getEntity())) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;

        if (victim instanceof ServerPlayer player) {
            SectSkillBehaviors.breakStillWater(player);
            if (event.getSource().is(DamageTypeTags.IS_FALL) && event.getAmount() > 0.0F) {
                if (!player.isInWater() && !player.isFallFlying() && player.isShiftKeyDown()
                        && com.projectzero.skills.SkillService.get(player).hasLearned(SectSkillBehaviors.FALLING_LEAF)) {
                    event.setCanceled(true);
                    return;
                }
                SectTrialService.onPlayerFallDamage(player);
            }
            if (SectTrialService.handleSparDamage(player, player, event.getAmount())) {
                event.setCanceled(true);
                return;
            }
            if (SectTrialService.isSeatedInStillness(player) && event.getAmount() > 0.0F) {
                SectTrialService.onStillnessDamage(player, event.getAmount());
            }
        } else if (victim instanceof SectMemberEntity senior && senior.isSparring()
                && event.getSource().getEntity() instanceof ServerPlayer player) {
            if (SectTrialService.handleSparDamage(player, senior, event.getAmount())) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getEntity() instanceof ServerPlayer player && SectTrialService.isSeatedInStillness(player)) {
            // Allow raising a shield or melee weapon to parry/guard; block other item use while seated.
            if (!(event.getItemStack().getItem() instanceof ShieldItem)
                    && !WeaponClassRules.isMelee(event.getItemStack())) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player instanceof ServerPlayer player)) return;

        SectTrialService.tickPlayer(player);
        SectSkillBehaviors.tickPlayer(player);

        if (player.tickCount % 10 != 0) return;

        // Steady Root pill transient knockback resistance modifier.
        long steadyUntil = player.getPersistentData().getLong("projectzero:steady_root_until");
        boolean active = steadyUntil > 0L && player.serverLevel().getGameTime() < steadyUntil;
        AttributeInstance kb = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kb != null) {
            if (active) {
                if (kb.getModifier(SectRules.STEADY_ROOT_MOD_ID) == null) {
                    kb.addTransientModifier(new AttributeModifier(
                            SectRules.STEADY_ROOT_MOD_ID, SectRules.STEADY_ROOT_KB_RESIST,
                            AttributeModifier.Operation.ADD_VALUE));
                }
            } else if (kb.getModifier(SectRules.STEADY_ROOT_MOD_ID) != null) {
                kb.removeModifier(SectRules.STEADY_ROOT_MOD_ID);
            }
        }
    }
}
