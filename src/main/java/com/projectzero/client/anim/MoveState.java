package com.projectzero.client.anim;

import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.WeaponClassRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Per-player movement state for the locomotion animations, ticked on the client for every player:
 * airborne blend, landing squash timer (scaled by how hard you fell), sprint and crouch blends,
 * and turn speed for first-person weapon sway. Blends are smoothed so poses never pop.
 */
public final class MoveState {
    /** Ticks of standing still on the ground (small habits, §47). */
    public int still;
    public float air, airO;          // 0 grounded .. 1 fully airborne
    public float sprint, sprintO;    // 0 .. 1
    public float crouch, crouchO;    // 0 .. 1
    public float land, landO;        // 1 on the landing tick, decays to 0
    public float landPower = 0.5F;   // 0.3 small hop .. 1 big drop
    public float turn, turnO;        // smoothed yaw speed (deg/tick), signed
    public float fly, flyO;          // 0 .. 1 creative/ability flight (not elytra)
    public float flySpeed, flySpeedO; // 0 .. 1 horizontal flight speed
    public float flyForward, flyForwardO; // -1 backward .. +1 forward, relative to body yaw
    public float flyStrafe, flyStrafeO;   // -1 left .. +1 right, relative to body yaw
    public float climb, climbO;      // 0 .. 1 on a ladder or vines, off the ground
    public float climbPhase, climbPhaseO; // advances with vertical movement on a ladder
    public float rise;               // + going up, - falling (for jump vs fall poses)
    /** Blade combo step (index into PlayerPoses.COMBO) and the tick its swing started. */
    public int combo;
    private int lastSwing = -1000;
    /** Bare-hand guard blend: up while you've been punching, eases down after a few seconds. */
    public float boxing, boxingO;
    private int lastFist = -1000;
    /** How long (ticks) the guard stays up after the last punch. */
    public static final int GUARD_HOLD = 50;
    /** How worked up heavy attacks have left you (0..1), and the breathing cycle it speeds up. */
    private float effort, effortO, breathPhase, breathPhaseO;
    /** The weapon whose stance is drawn, how far into it the body is, and how far its easy carry has become a guard. */
    public @org.jetbrains.annotations.Nullable WeaponClass stance;
    private float armed, armedO, ready, readyO;
    private int lastFight = -1000, lastTick;
    /** How long (ticks) the guard stays up after a fight goes quiet. */
    private static final int READY_HOLD = 120;
    private boolean wasGround = true;
    private float lastYaw = Float.NaN;
    private int airTicks;
    private double peakY;
    private boolean jumpPoseCaptured;
    private float jumpLead = 1F;
    private float jumpArmPhase;

    private static final Map<Player, MoveState> STATES = new WeakHashMap<>();

    public static MoveState of(Player p) {
        return STATES.computeIfAbsent(p, k -> new MoveState());
    }

    public static void tickAll() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        for (AbstractClientPlayer p : mc.level.players()) of(p).tick(p);
    }

    private void tick(AbstractClientPlayer p) {
        airO = air; sprintO = sprint; crouchO = crouch; landO = land; turnO = turn; flyO = fly; flySpeedO = flySpeed;
        flyForwardO = flyForward; flyStrafeO = flyStrafe;
        effortO = effort;
        breathPhaseO = breathPhase;
        float work = PoseTiming.effort(com.projectzero.client.ClientSkillVisuals.find(p.getId(),
                com.projectzero.client.ClientSkillVisuals.Kind.ANIM));
        effort = work > 0F ? Math.min(1F, effort + work * 0.025F) : effort * 0.982F;
        breathPhase += 0.075F + 0.11F * effort;
        still = p.onGround() && p.getDeltaMovement().horizontalDistanceSqr() < 1.0E-4 && !p.isCrouching() && !p.swinging
                && (p.xo - p.getX()) * (p.xo - p.getX()) + (p.zo - p.getZ()) * (p.zo - p.getZ()) < 1.0E-5 ? still + 1 : 0;
        boolean flying = p.getAbilities().flying && !p.onGround() && !p.isPassenger();
        fly += ((flying ? 1F : 0F) - fly) * 0.2F;
        float hs = (float) p.getDeltaMovement().horizontalDistance();
        flySpeed += (Mth.clamp(hs / 0.5F, 0F, 1F) - flySpeed) * 0.2F;
        float yawRad = p.yBodyRot * Mth.DEG_TO_RAD;
        double dx = p.getDeltaMovement().x, dz = p.getDeltaMovement().z;
        float forwardTarget = Mth.clamp((float) (-dx * Mth.sin(yawRad) + dz * Mth.cos(yawRad)) / 0.5F, -1F, 1F);
        float strafeTarget = Mth.clamp((float) (dx * Mth.cos(yawRad) + dz * Mth.sin(yawRad)) / 0.5F, -1F, 1F);
        flyForward += (forwardTarget - flyForward) * 0.2F;
        flyStrafe += (strafeTarget - flyStrafe) * 0.2F;
        climbO = climb; climbPhaseO = climbPhase;
        boolean climbing = p.onClimbable() && !p.onGround() && !flying;
        climb += ((climbing ? 1F : 0F) - climb) * 0.3F;
        if (climbing) climbPhase += (float) Math.abs(p.getDeltaMovement().y) * 9F;
        boolean ground = p.onGround() || p.isPassenger() || p.isInWater() || p.getAbilities().flying || p.onClimbable();
        air += ((ground ? 0F : 1F) - air) * (ground ? 0.6F : 0.35F);
        sprint += ((p.isSprinting() && !p.isSwimming() ? 1F : 0F) - sprint) * 0.32F;
        crouch += ((p.isCrouching() ? 1F : 0F) - crouch) * 0.4F;
        boxingO = boxing;
        // Our melee owns the click, so a punch shows up as an animation, not as a vanilla swing.
        com.projectzero.client.ClientSkillVisuals.Visual hit = com.projectzero.client.ClientSkillVisuals.find(p.getId(),
                com.projectzero.client.ClientSkillVisuals.Kind.ANIM);
        if (hit != null && com.projectzero.anim.PlayerAnim.byId(hit.rgb).isBoxing()) lastFist = p.tickCount;
        boolean guardUp = p.getMainHandItem().isEmpty() && p.tickCount - lastFist < GUARD_HOLD
                && !p.isUsingItem() && fly < 0.5F && climb < 0.5F && !p.isSwimming();
        boxing += ((guardUp ? 1F : 0F) - boxing) * 0.15F;
        armedO = armed;
        lastTick = p.tickCount;
        if (lastFight > lastTick) lastFight = -1000;      // tickCount starts over on respawn
        readyO = ready;
        if (hit != null && (hit.windup > 0 || com.projectzero.anim.PlayerAnim.byId(hit.rgb) == com.projectzero.anim.PlayerAnim.GUARD_RAISE)
                || p.hurtTime > 0 && p.getLastHurtByMob() != null
                || p == Minecraft.getInstance().player && com.projectzero.client.ClientLockOn.isLocked()) lastFight = p.tickCount;
        WeaponClass held = WeaponClassRules.forPlayer(p);
        if (held != stance) {
            armed = armedO = 0F;      // a new weapon: take up its stance from the arms' own swing
            stance = held;
        }
        boolean free = !p.isUsingItem() && !p.isPassenger() && !p.isSwimming() && !p.isFallFlying() && !p.isSleeping()
                && fly < 0.5F && climb < 0.5F;
        armed += ((free ? 1F : 0F) - armed) * 0.2F;
        ready += ((inFight() && !p.isSprinting() ? 1F : 0F) - ready) * (inFight() ? 0.3F : 0.1F);
        rise += ((float) Mth.clamp(p.getDeltaMovement().y * 4, -1, 1) - rise) * 0.4F;
        if (!ground) {
            if (wasGround) { airTicks = 0; peakY = p.getY(); jumpPoseCaptured = false; }
            airTicks++;
            peakY = Math.max(peakY, p.getY());
        } else if (!wasGround && airTicks > 2) {
            float drop = (float) (peakY - p.getY());
            landPower = Mth.clamp(0.3F + drop * 0.12F, 0.3F, 1F);
            land = 1F;
            jumpPoseCaptured = false;
        }
        land = Math.max(0F, land - 0.16F);
        wasGround = ground;
        float yaw = p.getYRot();
        if (!Float.isNaN(lastYaw)) turn += (Mth.clamp(Mth.wrapDegrees(yaw - lastYaw), -30F, 30F) - turn) * 0.4F;
        lastYaw = yaw;
    }

    /** Gap (ticks) after which a new swing restarts the combo. */
    public static final int COMBO_WINDOW = 16;

    /**
     * Called when a main-hand swing starts: next combo step, or back to the first after a pause.
     * The step is a running count (12 = every set length divides it); each key set takes it modulo its own length.
     */
    public int nextSwing(int tick, boolean fist) {
        combo = tick - lastSwing <= COMBO_WINDOW ? (combo + 1) % 12 : 0;
        lastSwing = tick;
        if (fist) lastFist = tick;
        return combo;
    }

    public float boxing(float pt) { return Mth.lerp(pt, boxingO, boxing); }

    /** Has fought within the last few seconds, or is locked on to somebody. */
    public boolean inFight() { return lastFight >= lastTick - READY_HOLD; }
    public float armed(float pt) { return Mth.lerp(pt, armedO, armed); }
    public float ready(float pt) { return Mth.lerp(pt, readyO, ready); }

    public float effort(float pt) { return Mth.lerp(pt, effortO, effort); }
    public float breathPhase(float pt) { return Mth.lerp(pt, breathPhaseO, breathPhase); }
    public float air(float pt) { return Mth.lerp(pt, airO, air); }
    public float sprint(float pt) { return Mth.lerp(pt, sprintO, sprint); }
    public float crouch(float pt) { return Mth.lerp(pt, crouchO, crouch); }
    public float land(float pt) { return Mth.lerp(pt, landO, land); }
    public float turn(float pt) { return Mth.lerp(pt, turnO, turn); }
    public float fly(float pt) { return Mth.lerp(pt, flyO, fly); }
    public float climb(float pt) { return Mth.lerp(pt, climbO, climb); }
    public float climbPhase(float pt) { return Mth.lerp(pt, climbPhaseO, climbPhase); }
    public float flySpeed(float pt) { return Mth.lerp(pt, flySpeedO, flySpeed); }
    public float flyForward(float pt) { return Mth.lerp(pt, flyForwardO, flyForward); }
    public float flyStrafe(float pt) { return Mth.lerp(pt, flyStrafeO, flyStrafe); }

    /** Freezes the leg lead and arm phase once per jump so the air pose follows take-off. */
    public void captureJumpPose(float phase) {
        if (jumpPoseCaptured) return;
        jumpLead = Mth.cos(phase) >= 0F ? 1F : -1F;
        jumpArmPhase = phase;
        jumpPoseCaptured = true;
    }

    public float jumpLead() { return jumpLead; }
    public float jumpArmPhase() { return jumpArmPhase; }
    public float airTicks() { return airTicks; }
}
