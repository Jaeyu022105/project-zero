package com.projectzero.combat;

import com.projectzero.ProjectZero;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Spawns and ticks {@code /pz combat dummy} sparring zombies (NoAI, fixed 40-tick swing cycle,
 * readable 10-tick wind-up swish, 4.0 strike damage) so players can practice parry timing cleanly.
 */
public final class TrainingDummyService {
    private TrainingDummyService() {}

    public static final String DUMMY_TAG = ProjectZero.MOD_ID + ":training_dummy";
    private static final String TIMER_TAG = ProjectZero.MOD_ID + ":dummy_timer";
    private static final String PERIOD_TAG = ProjectZero.MOD_ID + ":dummy_period";
    private static final String UNPARRYABLE_TAG = ProjectZero.MOD_ID + ":dummy_unparryable";
    public static final int SWING_PERIOD_TICKS = 40;
    public static final int WINDUP_OFFSET = 10;
    public static final double REACH = 4.5;
    public static final float STRIKE_DAMAGE = 4.0F;

    public static Zombie spawn(ServerPlayer player) {
        return spawn(player, SWING_PERIOD_TICKS, false);
    }

    public static Zombie spawn(ServerPlayer player, int periodTicks, boolean unparryable) {
        int period = Math.max(15, Math.min(200, periodTicks));
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3 horiz = new Vec3(look.x, 0, look.z);
        horiz = horiz.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : horiz.normalize();
        Vec3 pos = player.position().add(horiz.scale(2.5));

        Zombie dummy = EntityType.ZOMBIE.create(level);
        if (dummy == null) return null;
        float facePlayerYaw = (float) (Math.toDegrees(Math.atan2(player.getZ() - pos.z, player.getX() - pos.x)) - 90.0);
        dummy.moveTo(pos.x, pos.y, pos.z, facePlayerYaw, 0.0F);
        dummy.setYHeadRot(facePlayerYaw);
        dummy.setNoAi(true);
        dummy.setPersistenceRequired();
        dummy.setSilent(true);
        if (dummy.getAttribute(Attributes.MAX_HEALTH) != null) {
            dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
        }
        dummy.setHealth(1000.0F);
        // Iron helmet prevents daylight burning without adding armor clutter.
        dummy.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        dummy.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(unparryable ? Items.IRON_AXE : Items.IRON_SWORD));
        dummy.setDropChance(EquipmentSlot.HEAD, 0.0F);
        dummy.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        String label = unparryable ? "[Training Dummy · Unparryable · " + period + "t]" : "[Training Dummy · " + period + "t]";
        dummy.setCustomName(Component.literal(label).withStyle(unparryable ? ChatFormatting.RED : ChatFormatting.AQUA));
        dummy.setCustomNameVisible(true);
        dummy.getPersistentData().putBoolean(DUMMY_TAG, true);
        dummy.getPersistentData().putInt(TIMER_TAG, 0);
        dummy.getPersistentData().putInt(PERIOD_TAG, period);
        dummy.getPersistentData().putBoolean(UNPARRYABLE_TAG, unparryable);
        level.addFreshEntity(dummy);
        return dummy;
    }

    public static int clearNearby(ServerPlayer player, double radius) {
        int removed = 0;
        for (Zombie z : player.serverLevel().getEntitiesOfClass(Zombie.class,
                player.getBoundingBox().inflate(radius),
                e -> e.getPersistentData().getBoolean(DUMMY_TAG))) {
            z.discard();
            removed++;
        }
        return removed;
    }

    public static void tickServerLevel(ServerLevel level) {
        for (Entity e : level.getAllEntities()) {
            if (!(e instanceof Zombie dummy) || !dummy.isAlive()) continue;
            if (!dummy.getPersistentData().getBoolean(DUMMY_TAG)) continue;

            // Keep dummy alive for endless practice.
            if (dummy.getHealth() < dummy.getMaxHealth() && dummy.hurtTime == 0 && (level.getGameTime() % 40 == 0)) {
                dummy.setHealth(dummy.getMaxHealth());
            }

            if (PoiseService.isStaggered(dummy)) {
                dummy.getPersistentData().putInt(TIMER_TAG, 0);
                continue;
            }

            ServerPlayer target = nearestTarget(level, dummy);
            if (target == null) {
                dummy.getPersistentData().putInt(TIMER_TAG, 0);
                continue;
            }

            // Face target smoothly.
            float yaw = (float) (Math.toDegrees(Math.atan2(target.getZ() - dummy.getZ(), target.getX() - dummy.getX())) - 90.0);
            dummy.setYRot(yaw);
            dummy.setYHeadRot(yaw);
            dummy.yBodyRot = yaw;

            int period = dummy.getPersistentData().contains(PERIOD_TAG)
                    ? Math.max(15, dummy.getPersistentData().getInt(PERIOD_TAG))
                    : SWING_PERIOD_TICKS;
            boolean unparryable = dummy.getPersistentData().getBoolean(UNPARRYABLE_TAG);
            int windupTick = Math.max(1, period - WINDUP_OFFSET);

            int timer = dummy.getPersistentData().getInt(TIMER_TAG) + 1;
            if (timer == windupTick) {
                // Readable wind-up cue (arm swing + swish, no warning overlay).
                dummy.swing(InteractionHand.MAIN_HAND);
                if (unparryable) {
                    ParryableAttack.markUnparryable(dummy, WINDUP_OFFSET + 4);
                }
                level.playSound(null, dummy.getX(), dummy.getY() + 1.0, dummy.getZ(),
                        SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 0.5F, unparryable ? 0.55F : 0.85F);
            } else if (timer >= period) {
                timer = 0;
                dummy.swing(InteractionHand.MAIN_HAND);
                if (unparryable) {
                    ParryableAttack.markUnparryable(dummy, 2);
                }
                target.hurt(level.damageSources().mobAttack(dummy), STRIKE_DAMAGE);
            }
            dummy.getPersistentData().putInt(TIMER_TAG, timer);
        }
    }

    private static ServerPlayer nearestTarget(ServerLevel level, Zombie dummy) {
        ServerPlayer best = null;
        double bestSq = REACH * REACH;
        for (ServerPlayer p : level.players()) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative()) continue;
            double d = p.distanceToSqr(dummy);
            if (d <= bestSq) {
                bestSq = d;
                best = p;
            }
        }
        return best;
    }
}
