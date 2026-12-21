package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.anim.PlayerAnim;
import com.projectzero.client.anim.MeleeAttackClient;
import com.projectzero.combat.dodge.DodgePacket;
import com.projectzero.combat.dodge.DodgeRules;
import com.projectzero.combat.stamina.StaminaRules;
import com.projectzero.config.ClientConfig;
import com.projectzero.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client-side dodge roll &amp; backstep input handler and movement predictor
 * (DESIGN-DOCUMENT.md §26a, Task 4).
 *
 * <p>Supports the dedicated {@link ModKeyBindings#DODGE} key (default Left Alt) and optional
 * double-tap movement key when {@link ClientConfig#DOUBLE_TAP_DODGE} is enabled.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientDodgeHandler {
    private ClientDodgeHandler() {}

    private static final int DOUBLE_TAP_WINDOW_TICKS = 6;

    private static int rollingTicksLeft;
    private static int recoveryTicksLeft;
    private static int lastRollEndTick = -1000;
    private static boolean lastWasBackstep;
    private static boolean afterRollConsumed = true;
    private static double dirX;
    private static double dirZ;
    private static double speed;

    // Double-tap state for W, S, A, D (indices 0..3).
    private static final boolean[] WAS_DOWN = new boolean[4];
    private static final long[] LAST_TAP_TICK = {-100L, -100L, -100L, -100L};

    public static boolean isRolling() {
        return rollingTicksLeft > 0;
    }

    public static boolean inRecovery() {
        return recoveryTicksLeft > 0;
    }

    /** Client prediction matching {@code DodgeService.consumeAfterRollWindow}. */
    public static boolean consumeAfterRollWindow(int currentTick, int windowTicks) {
        if (lastWasBackstep || afterRollConsumed) return false;
        if (currentTick >= lastRollEndTick && currentTick <= lastRollEndTick + windowTicks) {
            afterRollConsumed = true;
            return true;
        }
        return false;
    }

    /** Called by ModKeyBindings when DODGE is pressed. */
    public static void triggerFromKey() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null || mc.isPaused()) return;
        float fwd = (mc.options.keyUp.isDown() ? 1.0F : 0.0F) - (mc.options.keyDown.isDown() ? 1.0F : 0.0F);
        float strafe = (mc.options.keyLeft.isDown() ? 1.0F : 0.0F) - (mc.options.keyRight.isDown() ? 1.0F : 0.0F);
        boolean backstep = (fwd == 0.0F && strafe == 0.0F);
        tryStartDodge(player, fwd, strafe, backstep);
    }

    private static void tryStartDodge(LocalPlayer player, float fwd, float strafe, boolean backstep) {
        if (!player.isAlive() || player.isSpectator() || player.isPassenger()
                || player.isSwimming() || player.isFallFlying() || player.isSleeping()) {
            return;
        }
        if (recoveryTicksLeft > 0) return;
        if (!MeleeAttackClient.canCancelWithDodge()) return;

        float cost = StaminaRules.scaledCost(player, backstep ? StaminaRules.BACKSTEP_COST : StaminaRules.ROLL_COST);
        if (!player.getAbilities().instabuild && !ClientStaminaCache.canAfford(cost)) {
            return;
        }

        float yawRad = player.getYRot() * ((float) Math.PI / 180.0F);
        double lookX = -Mth.sin(yawRad);
        double lookZ = Mth.cos(yawRad);
        double leftX = Math.cos(yawRad);
        double leftZ = Math.sin(yawRad);

        double wx;
        double wz;
        if (backstep) {
            wx = -lookX;
            wz = -lookZ;
        } else {
            wx = lookX * fwd + leftX * strafe;
            wz = lookZ * fwd + leftZ * strafe;
            double len = Math.hypot(wx, wz);
            if (len < 1.0E-4) {
                backstep = true;
                wx = -lookX;
                wz = -lookZ;
            } else {
                wx /= len;
                wz /= len;
            }
        }

        DodgeRules.Spec spec = DodgeRules.specFor(player, backstep);
        dirX = wx;
        dirZ = wz;
        speed = DodgeRules.horizontalSpeed(spec);
        rollingTicksLeft = spec.durationTicks();
        recoveryTicksLeft = spec.durationTicks() + spec.extraRecoveryTicks();
        lastWasBackstep = backstep;
        afterRollConsumed = true;

        MeleeAttackClient.cancelForDodge();
        PlayerAnim anim = backstep ? PlayerAnim.BACKSTEP : PlayerAnim.DODGE_ROLL;
        ClientSkillVisuals.add(player.getId(), ClientSkillVisuals.Kind.ANIM.ordinal(), anim.ordinal(), spec.durationTicks());
        applyPredictedVelocity(player, 1.0);
        ModNetwork.sendToServer(new DodgePacket((float) wx, (float) wz, backstep));
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.isPaused()) return;

        // Prevent client sprint flicker when stamina is exhausted or empty.
        if (!player.getAbilities().instabuild && !player.isPassenger()
                && (ClientStaminaCache.exhausted() || ClientStaminaCache.current() <= 0.1F)) {
            player.setSprinting(false);
        }

        if (recoveryTicksLeft > 0) {
            recoveryTicksLeft--;
            if (recoveryTicksLeft == 0 && !lastWasBackstep) {
                lastRollEndTick = player.tickCount;
                afterRollConsumed = false;
            }
        }
        if (rollingTicksLeft > 0) {
            double taper = rollingTicksLeft <= 2 ? 0.55 : 1.0;
            applyPredictedVelocity(player, taper);
            rollingTicksLeft--;
        }

        // Optional double-tap movement key to dodge (off by default in ClientConfig).
        if (mc.screen == null && ClientConfig.DOUBLE_TAP_DODGE.get()) {
            boolean[] nowDown = {
                    mc.options.keyUp.isDown(),
                    mc.options.keyDown.isDown(),
                    mc.options.keyLeft.isDown(),
                    mc.options.keyRight.isDown()
            };
            long tick = player.tickCount;
            for (int i = 0; i < 4; i++) {
                if (nowDown[i] && !WAS_DOWN[i]) {
                    if (tick - LAST_TAP_TICK[i] <= DOUBLE_TAP_WINDOW_TICKS) {
                        LAST_TAP_TICK[i] = -100L;
                        float fwd = i == 0 ? 1.0F : (i == 1 ? -1.0F : 0.0F);
                        float strafe = i == 2 ? 1.0F : (i == 3 ? -1.0F : 0.0F);
                        tryStartDodge(player, fwd, strafe, false);
                    } else {
                        LAST_TAP_TICK[i] = tick;
                    }
                }
                WAS_DOWN[i] = nowDown[i];
            }
        }
    }

    private static void applyPredictedVelocity(LocalPlayer player, double scale) {
        Vec3 cur = player.getDeltaMovement();
        player.setDeltaMovement(dirX * speed * scale, cur.y, dirZ * speed * scale);
    }

    public static void reset() {
        rollingTicksLeft = 0;
        recoveryTicksLeft = 0;
        lastRollEndTick = -1000;
        lastWasBackstep = false;
        afterRollConsumed = true;
        for (int i = 0; i < 4; i++) {
            WAS_DOWN[i] = false;
            LAST_TAP_TICK[i] = -100L;
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        reset();
    }
}
