package com.projectzero.client.anim;

import com.projectzero.ProjectZero;
import com.projectzero.anim.PlayerAnim;
import com.projectzero.client.ClientDodgeHandler;
import com.projectzero.client.ClientGuardHandler;
import com.projectzero.client.ClientSkillVisuals;
import com.projectzero.client.ClientStaminaCache;
import com.projectzero.client.mount.ClientWyvernInput;
import com.projectzero.combat.ArmorWeightRules;
import com.projectzero.combat.ShieldKind;
import com.projectzero.combat.ShieldRules;
import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.WeaponClassRules;
import com.projectzero.combat.WeaponFeelRules;
import com.projectzero.combat.hit.HitShapes;
import com.projectzero.combat.moves.MoveDef;
import com.projectzero.combat.moves.MoveInput;
import com.projectzero.combat.moves.MoveRunner;
import com.projectzero.combat.moves.MoveSet;
import com.projectzero.combat.moves.MoveSetLoader;
import com.projectzero.combat.stamina.StaminaRules;
import com.projectzero.magic.CatalystItem;
import com.projectzero.network.MeleeAttackPacket;
import com.projectzero.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Client-side Souls melee input controller (DESIGN-DOCUMENT.md §26a, Tasks 1–3):
 *
 * <ul>
 *   <li>Swings at air or entities at the weapon class's exact reach (no 3.75 crosshair pick).</li>
 *   <li>Tap = Light chain, hold 6+ ticks &amp; release = Heavy, hold 20+ ticks &amp; release = Charged Heavy,
 *       sprint = Running, airborne = Jumping (or Plunge after &gt;3 block fall).</li>
 *   <li>Soft lock-on turns the body (not camera) up to 25 degrees toward a hostile in a 40-degree cone.</li>
 *   <li>Buffers one input during recovery for 8 ticks; cancels cleanly on weapon swap or dodge roll.</li>
 *   <li>Hides the vanilla attack cooldown indicator while holding a melee weapon.</li>
 *   <li>Leaves block breaking, magic catalysts, wyvern riding, and shield bash intact.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class MeleeAttackClient {
    private MeleeAttackClient() {}

    public static final int HEAVY_HOLD_TICKS = 6;
    public static final int CHARGED_HOLD_TICKS = 20;
    private static final int COMBO_RESET_TICKS = 20;
    private static final int INPUT_BUFFER_TICKS = 8;
    private static final int BODY_TURN_TICKS = 3;

    private static final AtomicInteger SWING_IDS = new AtomicInteger();

    // Hold-to-charge state.
    private static boolean holdingAttack;
    private static int holdTicks;
    private static boolean playedChargeCue;
    private static boolean chargePoseStarted;
    private static PlayerAnim chargePose = PlayerAnim.HEAVY_CHARGE;

    // Predicted active move state.
    private static @Nullable MoveDef activeMove;
    private static @Nullable WeaponClass activeClass;
    private static ItemStack activeWeapon = ItemStack.EMPTY;
    private static int activeSwingId;
    private static int moveTick;
    private static int windupTicks;
    private static int activeTicks;
    private static int recoveryTicks;
    private static int selectedSlot;
    /** In the air because of a leaping move, until the feet touch down again. */
    private static boolean leaping;
    private static boolean leftGround;
    private static boolean plungePending;

    // Soft lock-on body turn (body only, never camera).
    private static @Nullable LivingEntity softLockTarget;
    private static float softLockAppliedDeg;

    // Combo & buffer state.
    private static @Nullable MoveDef lastMove;
    private static @Nullable WeaponClass lastClass;
    private static int comboStep;
    private static int lastMoveEndTick = -1000;
    private static @Nullable MoveInput bufferedInput;
    private static int bufferedUntilTick = -1;

    // Draw window tracking.
    private static ItemStack observedWeapon = ItemStack.EMPTY;
    private static int drawUntilTick;
    private static boolean hasObservedWeapon;

    // Reflection handle for LivingEntity.attackStrengthTicker so vanilla cooldown bar stays hidden for melee.
    private static Field attackStrengthTickerField;
    private static boolean attackTickerSearched;

    @SubscribeEvent
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack()) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null) return;
        // Pitfall #4: wyvern riding keeps wyvern attacks untouched.
        if (ClientWyvernInput.isRidingWyvern() || player.isPassenger()) return;
        ItemStack held = player.getMainHandItem();
        // Pitfall #3: catalysts always go through magic.
        if (CatalystItem.isCatalyst(held)) return;
        if (player.isUsingItem() && !ClientGuardHandler.isGuarding()) return;

        observeWeapon(player);
        if (isDrawing(player) || ClientDodgeHandler.isRolling()) {
            event.setCanceled(true);
            event.setSwingHand(false);
            return;
        }

        if (shieldBash(player)) {
            event.setCanceled(true);
            event.setSwingHand(false);
            return;
        }

        WeaponClass wc = WeaponClassRules.forPlayer(player);
        if (wc == null) return;

        // Preserve immediate block breaking when aiming at a block with no mob closer along the weapon's reach.
        if (mc.hitResult instanceof BlockHitResult bhr && bhr.getType() == HitResult.Type.BLOCK) {
            double reach = WeaponClassRules.effectiveReach(player, wc);
            if (!hasLivingEntityBeforeBlock(mc, player, bhr, reach)) {
                return;
            }
        }

        // Consume vanilla attack so our Souls melee system owns the click (air, entity, or mob in front of block).
        event.setCanceled(true);
        event.setSwingHand(false);

        // Off the ground because a move leapt: the next click carries the combo on, it isn't a jump attack.
        if (!player.onGround() && !leaping) {
            MoveInput airIn = player.fallDistance > 3.0F ? MoveInput.PLUNGE : MoveInput.JUMPING;
            submitInput(player, wc, held, airIn);
            return;
        }
        if (player.isSprinting()) {
            submitInput(player, wc, held, MoveInput.RUNNING);
            return;
        }

        // Ground click: start hold-to-charge detector (release < 6t = LIGHT, 6-19t = HEAVY, 20+t = CHARGED_HEAVY).
        if (!holdingAttack) {
            holdingAttack = true;
            holdTicks = 0;
            playedChargeCue = false;
            chargePoseStarted = false;
        }
    }

    /**
     * While an item is in use, a raised shield too, the game throws attack clicks away before {@link #onInteraction}
     * hears of them. So a click behind a raised shield is picked up here first.
     */
    @SubscribeEvent
    public static void onClientTickStart(TickEvent.ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null || !player.isUsingItem() || !player.isBlocking() || player.isPassenger()
                || ShieldRules.activeShieldKind(player) == null || CatalystItem.isCatalyst(player.getMainHandItem())) return;
        boolean clicked = false;
        while (mc.options.keyAttack.consumeClick()) clicked = true;
        if (!clicked) return;
        observeWeapon(player);
        if (!isDrawing(player) && !ClientDodgeHandler.isRolling()) shieldBash(player);
    }

    /** Bashes with the shield if one is raised. */
    private static boolean shieldBash(LocalPlayer player) {
        ShieldKind shield = (ClientGuardHandler.isGuarding() || player.isBlocking()) ? ShieldRules.activeShieldKind(player) : null;
        if (shield == null) return false;
        int id = SWING_IDS.incrementAndGet();
        WeaponClass bashWc = WeaponClassRules.forPlayer(player);
        PlayerAnim bashAnim = PlayerAnim.SHIELD_BASH;
        int bashDur = PlayerAnim.SHIELD_BASH.ticks;
        if (bashWc != null) {
            MoveSet bashSet = MoveSetLoader.clientSet(bashWc);
            MoveDef bashMove = bashSet.get(bashSet.shieldBashMove());
            if (bashMove != null) {
                bashAnim = bashMove.pose();
                bashDur = bashMove.totalTicks(ArmorWeightRules.windupPenalty(player, bashMove.windup()));
            }
        }
        ClientSkillVisuals.add(player.getId(), ClientSkillVisuals.Kind.ANIM.ordinal(),
                bashAnim.ordinal(), bashDur);
        ModNetwork.sendToServer(new MeleeAttackPacket(false, MoveInput.LIGHT.ordinal(), id, player.getYRot(), 0.0F));
        return true;
    }

    /** Returns true if any alive living entity lies along the crosshair ray within {@code reach} before the hit block. */
    private static boolean hasLivingEntityBeforeBlock(Minecraft mc, LocalPlayer player,
                                                      BlockHitResult bhr, double reach) {
        if (mc.level == null) return false;
        Vec3 eye = player.getEyePosition();
        double blockDist = Math.min(reach, eye.distanceTo(bhr.getLocation()));
        Vec3 look = player.getViewVector(1.0F);
        Vec3 end = eye.add(look.scale(blockDist));
        AABB search = player.getBoundingBox().expandTowards(look.scale(blockDist)).inflate(0.75);
        for (Entity e : mc.level.getEntities(player, search, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
            if (e.getBoundingBox().inflate(0.25).clip(eye, end).isPresent()) {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;
        if (mc.isPaused()) return;

        observeWeapon(player);
        hideVanillaAttackIndicator(player);

        // If server rejected/cancelled our pose via ANIM_CANCEL, drop local move state too.
        if (activeMove != null && !plungePending && moveTick > 1
                && ClientSkillVisuals.find(player.getId(), ClientSkillVisuals.Kind.ANIM) == null) {
            clearMove();
        }

        // The lift comes from the server, a little after the move starts here: only a landing ends the leap.
        if (player.onGround() && (leftGround || activeMove == null)) leaping = false;
        leftGround = leaping && !player.onGround();

        // 1. Tap/hold attack detector for Light vs Heavy vs Charged Heavy.
        if (holdingAttack) {
            ItemStack held = player.getMainHandItem();
            WeaponClass wc = WeaponClassRules.forPlayer(player);
            if (mc.screen != null || !player.isAlive() || player.isPassenger()
                    || wc == null || CatalystItem.isCatalyst(held) || ClientDodgeHandler.isRolling()) {
                cancelChargeHold(player);
            } else if (!mc.options.keyAttack.isDown()) {
                // Released!
                MoveInput released = holdTicks >= CHARGED_HOLD_TICKS ? MoveInput.CHARGED_HEAVY
                        : (holdTicks >= HEAVY_HOLD_TICKS ? MoveInput.HEAVY : MoveInput.LIGHT);
                cancelChargeHold(player);
                submitInput(player, wc, held, released);
            } else {
                holdTicks++;
                if (holdTicks == HEAVY_HOLD_TICKS && activeMove == null) {
                    // The blade goes back over the shoulder and down the back (PlayerPoses.HEAVY_CHARGE);
                    // bare fists and gauntlets are drawn to the ribs instead.
                    chargePoseStarted = true;
                    chargePose = wc == WeaponClass.FIST || wc == WeaponClass.GAUNTLET
                            ? PlayerAnim.BOX_CHARGE : PlayerAnim.HEAVY_CHARGE;
                    ClientSkillVisuals.add(player.getId(), ClientSkillVisuals.Kind.ANIM.ordinal(),
                            chargePose.ordinal(), 60);
                }
                if (holdTicks == CHARGED_HOLD_TICKS && !playedChargeCue) {
                    playedChargeCue = true;
                    // Fully charged: a chime and a ring of sparks rising round the stance.
                    // A second, deeper note and gold sparks when it will release the weapon's art.
                    boolean art = com.projectzero.combat.mastery.WeaponMasteryService.artReady(player, wc);
                    player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.75F, 1.35F);
                    if (art) player.playSound(SoundEvents.BEACON_POWER_SELECT, 0.6F, 1.8F);
                    for (int i = 0; i < 14; i++) {
                        double a = i * (Math.PI * 2.0 / 14.0);
                        player.level().addParticle(art ? com.projectzero.fx.Fx.spark(0xFFD36A, 1.4F)
                                        : net.minecraft.core.particles.ParticleTypes.ENCHANTED_HIT,
                                player.getX() + Math.cos(a) * 0.7, player.getY() + 0.1, player.getZ() + Math.sin(a) * 0.7,
                                Math.cos(a) * 0.04, 0.18, Math.sin(a) * 0.04);
                    }
                }
            }
        }

        // 2. Active move progression, soft lock-on body turn, and input buffering.
        if (activeMove != null) {
            if (selectedSlot != player.getInventory().selected
                    || !MoveRunner.isSameWeapon(activeWeapon, player.getMainHandItem())
                    || !player.isAlive() || player.isPassenger()) {
                ModNetwork.sendToServer(new MeleeAttackPacket(true, 0, activeSwingId, player.getYRot(), 0.0F));
                ClientSkillVisuals.remove(player.getId(), ClientSkillVisuals.Kind.ANIM);
                lastMove = null;
                comboStep = 0;
                bufferedInput = null;
                clearMove();
                return;
            }

            if (ClientSkillVisuals.isHitstopped(player.getId())) {
                return;
            }

            if (plungePending) {
                if (player.onGround() || player.isInWater()) {
                    plungePending = false;
                    moveTick = windupTicks;
                } else {
                    return;
                }
            }

            // Soft lock-on turns body (yBodyRot), never the camera (yRot).
            if (moveTick < windupTicks && softLockTarget != null && softLockTarget.isAlive()) {
                double dx = softLockTarget.getX() - player.getX();
                double dz = softLockTarget.getZ() - player.getZ();
                if (dx * dx + dz * dz > 0.04) {
                    float targetYaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
                    float diff = Mth.wrapDegrees(targetYaw - player.yBodyRot);
                    float maxStep = Math.min(HitShapes.SOFT_LOCK_MAX_TURN_DEG - Math.abs(softLockAppliedDeg),
                            Math.max(4.0F, HitShapes.SOFT_LOCK_MAX_TURN_DEG / Math.max(1, windupTicks)));
                    if (maxStep > 0.0F) {
                        float step = Mth.clamp(diff, -maxStep, maxStep);
                        softLockAppliedDeg += step;
                        player.yBodyRot += step;
                    }
                }
            }

            // Heavy-blade light 1 & 2 diagonal swing body turn (~60 deg in swing direction), spread over the strike
            // so the hips are seen turning.
            if (moveTick >= windupTicks - 1 && moveTick < windupTicks - 1 + BODY_TURN_TICKS && activeMove.bodySpinDeg() != 0.0F
                    && Math.abs(activeMove.bodySpinDeg()) <= 90.0F) {
                player.yBodyRot += activeMove.bodySpinDeg() / BODY_TURN_TICKS;
            }

            int activeEnd = windupTicks + activeTicks;
            if (moveTick >= activeEnd) {
                int recTick = moveTick - activeEnd;
                if (recTick >= activeMove.cancelFrom() && bufferedInput != null) {
                    if (player.tickCount <= bufferedUntilTick) {
                        MoveInput next = bufferedInput;
                        bufferedInput = null;
                        WeaponClass wc = WeaponClassRules.forPlayer(player);
                        if (wc != null) {
                            beginLocalMove(player, wc, player.getMainHandItem(), next);
                            return;
                        }
                    } else {
                        bufferedInput = null;
                    }
                }
            }

            moveTick++;
            if (moveTick >= activeEnd + recoveryTicks) {
                lastMoveEndTick = player.tickCount;
                clearMove();
            }
        }
    }

    private static void submitInput(LocalPlayer player, WeaponClass wc, ItemStack held, MoveInput input) {
        if (activeMove != null) {
            int recTick = moveTick - (windupTicks + activeTicks);
            if (!plungePending && recTick >= activeMove.cancelFrom()) {
                beginLocalMove(player, wc, held, input);
            } else {
                bufferedInput = input;
                bufferedUntilTick = player.tickCount + INPUT_BUFFER_TICKS;
                // Also send to server so server's 8-tick buffer stays in sync.
                int id = SWING_IDS.incrementAndGet();
                ModNetwork.sendToServer(new MeleeAttackPacket(false, input.ordinal(), id, player.getYRot(), player.fallDistance));
            }
            return;
        }
        beginLocalMove(player, wc, held, input);
    }

    private static void beginLocalMove(LocalPlayer player, WeaponClass wc, ItemStack held, MoveInput input) {
        if (lastClass != wc || (activeMove == null && player.tickCount - lastMoveEndTick > COMBO_RESET_TICKS)) {
            lastMove = null;
            comboStep = 0;
        }
        MoveSet set = MoveSetLoader.setFor(player, wc);
        MoveDef prev = activeMove != null ? activeMove : lastMove;
        boolean afterRoll = false;
        MoveDef move;
        if (input == MoveInput.LIGHT && set.afterRollMove() != null && set.get(set.afterRollMove()) != null
                && ClientDodgeHandler.consumeAfterRollWindow(player.tickCount, 8)) {
            move = set.get(set.afterRollMove());
            afterRoll = true;
        } else {
            move = set.resolve(input, prev, comboStep);
        }

        float scaledStamina = StaminaRules.scaledCost(player, move.stamina());
        if (!player.getAbilities().instabuild && !ClientStaminaCache.canAfford(scaledStamina)) {
            return;
        }

        int penalty = ArmorWeightRules.windupPenalty(player, move.windup());
        activeMove = move;
        activeClass = wc;
        activeWeapon = held.copy();
        activeSwingId = SWING_IDS.incrementAndGet();
        selectedSlot = player.getInventory().selected;
        moveTick = 0;
        windupTicks = Math.max(1, move.windup() + penalty);
        activeTicks = Math.max(1, move.active());
        recoveryTicks = Math.max(1, move.recovery());
        plungePending = (input == MoveInput.PLUNGE || move.plunge()) && !player.onGround();
        leaping |= move.leap();
        bufferedInput = null;

        double reach = WeaponClassRules.effectiveReach(player, move.gauntlet() ? WeaponClass.GAUNTLET : wc);
        softLockTarget = HitShapes.findSoftLockTarget(player, reach, player.getYRot());
        softLockAppliedDeg = 0.0F;

        lastMove = move;
        lastClass = wc;
        if (input == MoveInput.LIGHT && !afterRoll) {
            comboStep = (set.lightStepIndex(move.id()) + 1) % Math.max(1, set.lightChain().size());
        } else {
            comboStep = 0;
        }

        int duration = windupTicks + activeTicks + recoveryTicks;
        ClientSkillVisuals.add(player.getId(), ClientSkillVisuals.Kind.ANIM.ordinal(),
                move.pose().packMove(windupTicks, activeTicks), duration);
        ModNetwork.sendToServer(new MeleeAttackPacket(false, input.ordinal(), activeSwingId, player.getYRot(), player.fallDistance));
    }

    private static void cancelChargeHold(LocalPlayer player) {
        holdingAttack = false;
        holdTicks = 0;
        playedChargeCue = false;
        if (chargePoseStarted) {
            chargePoseStarted = false;
            ClientSkillVisuals.Visual cur = ClientSkillVisuals.find(player.getId(), ClientSkillVisuals.Kind.ANIM);
            if (cur != null && PlayerAnim.byId(cur.rgb) == chargePose) {
                ClientSkillVisuals.remove(player.getId(), ClientSkillVisuals.Kind.ANIM);
            }
        }
    }

    /** Raising the guard during a wind-up pulls the swing, for those who know the weapon ({@link MoveRunner#canFeint}). */
    public static void feint(LocalPlayer player) {
        if (activeMove == null || moveTick >= windupTicks || !MoveRunner.canFeint(player, activeClass, activeMove)) return;
        ModNetwork.sendToServer(new MeleeAttackPacket(true, 0, 0, player.getYRot(), 0.0F));
        ClientSkillVisuals.remove(player.getId(), ClientSkillVisuals.Kind.ANIM);
        player.playSound(SoundEvents.PLAYER_ATTACK_NODAMAGE, 0.5F, 1.5F);
        bufferedInput = null;
        holdingAttack = false;
        lastMoveEndTick = player.tickCount;
        clearMove();
    }

    /** True when the player is either idle or past {@code cancel_from} in recovery, allowing a dodge roll cancel. */
    public static boolean canCancelWithDodge() {
        if (activeMove == null) return true;
        if (plungePending) return false;
        int recTick = moveTick - (windupTicks + activeTicks);
        return recTick >= activeMove.cancelFrom();
    }

    public static void cancelForDodge() {
        holdingAttack = false;
        holdTicks = 0;
        playedChargeCue = false;
        chargePoseStarted = false;
        bufferedInput = null;
        lastMove = null;
        comboStep = 0;
        clearMove();
    }

    /**
     * Keeps vanilla's {@code attackStrengthTicker} topped up while holding a melee weapon so
     * vanilla's crosshair/hotbar attack cooldown indicator stays hidden (Task 2 point 6).
     */
    private static void hideVanillaAttackIndicator(LocalPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (CatalystItem.isCatalyst(held) || !WeaponFeelRules.isMelee(held)) return;
        if (!attackTickerSearched) {
            attackTickerSearched = true;
            try {
                Field f = net.minecraft.world.entity.LivingEntity.class.getDeclaredField("attackStrengthTicker");
                f.setAccessible(true);
                attackStrengthTickerField = f;
            } catch (ReflectiveOperationException ignored) {
                // Obfuscated/alternate mapping fallback: scan protected int fields isn't needed under official mappings.
            }
        }
        if (attackStrengthTickerField != null) {
            try {
                if (attackStrengthTickerField.getInt(player) < 200) {
                    attackStrengthTickerField.setInt(player, 200);
                }
            } catch (IllegalAccessException ignored) {
            }
        }
    }

    public static boolean isWeaponAnimation(ClientSkillVisuals.Visual visual) {
        if (visual == null || visual.kind != ClientSkillVisuals.Kind.ANIM) return false;
        PlayerAnim anim = PlayerAnim.byId(visual.rgb);
        int ord = anim.ordinal();
        return (ord >= PlayerAnim.WEAPON_FIST.ordinal() && ord <= PlayerAnim.WEAPON_HEAVY.ordinal())
                || anim == PlayerAnim.RUN_SLASH
                || anim == PlayerAnim.RIPOSTE
                || (ord >= PlayerAnim.HEAVY_SLASH_1.ordinal() && ord <= PlayerAnim.DAGGER_POUNCE.ordinal())
                || (ord >= PlayerAnim.BOX_CROSS.ordinal() && ord <= PlayerAnim.HEAVY_METEOR.ordinal())
                || anim.isArt();
    }

    /** An attack that swings the held weapon itself, so its edge leaves a ribbon (gauntlet strikes don't). */
    public static boolean swingsWeapon(ClientSkillVisuals.Visual visual) {
        return isWeaponAnimation(visual) && !PlayerAnim.byId(visual.rgb).isGauntletStrike();
    }

    private static void clearMove() {
        activeMove = null;
        activeClass = null;
        activeWeapon = ItemStack.EMPTY;
        plungePending = false;
        softLockTarget = null;
        softLockAppliedDeg = 0.0F;
    }

    private static void observeWeapon(LocalPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (!hasObservedWeapon) {
            observedWeapon = held.copy();
            hasObservedWeapon = true;
            return;
        }
        if (ItemStack.isSameItemSameComponents(observedWeapon, held)) return;
        if (ItemStack.isSameItem(observedWeapon, held)) {    // wear and tear, not a new weapon: nothing to draw
            observedWeapon = held.copy();
            return;
        }
        WeaponClass from = WeaponClassRules.classifyByItemType(observedWeapon);
        WeaponClass to = WeaponClassRules.forPlayer(player);
        observedWeapon = held.copy();
        if (to != null && to != WeaponClass.FIST && to != WeaponClass.IMPROVISED && to.family() != from) {
            drawUntilTick = player.tickCount + WeaponClassRules.drawTicks(to);
        }
    }

    private static boolean isDrawing(LocalPlayer player) {
        return player.tickCount < drawUntilTick;
    }

    public static void resetDrawState() {
        observedWeapon = ItemStack.EMPTY;
        drawUntilTick = 0;
        hasObservedWeapon = false;
        holdingAttack = false;
        holdTicks = 0;
        playedChargeCue = false;
        chargePoseStarted = false;
        lastMove = null;
        lastClass = null;
        comboStep = 0;
        bufferedInput = null;
        clearMove();
    }
}
