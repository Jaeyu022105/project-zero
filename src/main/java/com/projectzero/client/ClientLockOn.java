package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.config.ClientConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.Npc;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;

/**
 * Souls-style target lock-on (DESIGN-DOCUMENT.md §26a, game-feel skill §4). The lock-on key (default Y)
 * locks the view onto the enemy nearest the crosshair; press it again to let go. While locked the view
 * eases onto the target every frame (chest height, lower on tall bosses so the camera never stares at the
 * sky), and a small bracket sits round the crosshair. The lock drops on its own when the target dies, gets
 * too far away or stays out of sight. The {@code lockOn} client option turns the whole feature off.
 *
 * <p>Client only: the server already turns swings toward the nearest enemy in the arc (soft lock-on in
 * {@code combat/hit}), so this only aims the player's view.</p>
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientLockOn {
    private ClientLockOn() {}

    /** Furthest a target can be picked from. */
    private static final double PICK_RANGE = 24.0;
    /** The lock lets go past this distance. */
    private static final double KEEP_RANGE = 32.0;
    /** Half-angle of the cone round the crosshair a target is picked from (degrees). */
    private static final double PICK_CONE = 40.0;
    /** Ticks a target may stay hidden behind blocks before the lock lets go. */
    private static final int LOST_SIGHT_TICKS = 40;
    /** How fast the view follows, per 1/60 s frame (0..1). */
    private static final float FOLLOW = 0.28F;
    /** Never pitch up past this while locked, so a giant boss doesn't point the camera at the sky. */
    private static final float MAX_PITCH_UP = -35.0F;

    private static int targetId = -1;
    private static int hiddenTicks = 0;
    private static long lastFrameNanos = 0L;
    private static boolean hudInstalled = false;

    public static boolean isLocked() {
        return targetId >= 0;
    }

    public static @Nullable LivingEntity target() {
        Minecraft mc = Minecraft.getInstance();
        if (targetId < 0 || mc.level == null) return null;
        Entity e = mc.level.getEntity(targetId);
        return e instanceof LivingEntity le ? le : null;
    }

    /** Lock-on key: lock onto the best target, or let go if already locked. */
    public static void toggle() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;
        if (!ClientConfig.LOCK_ON.get()) {
            player.displayClientMessage(system("notice.projectzero.lock_on.disabled"), true);
            return;
        }
        if (isLocked()) {
            release();
            player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.25F, 0.8F);
            return;
        }
        LivingEntity best = pick(player);
        if (best == null) {
            player.displayClientMessage(system("notice.projectzero.lock_on.none"), true);
            return;
        }
        targetId = best.getId();
        if (best instanceof com.projectzero.training.TrainingDummyEntity) {
            com.projectzero.network.ModNetwork.sendToServer(new com.projectzero.training.TrainingLockOnPacket(best.getId()));
        }
        hiddenTicks = 0;
        lastFrameNanos = 0L;
        player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.3F, 1.4F);
    }

    public static void release() {
        targetId = -1;
        hiddenTicks = 0;
    }

    private static Component system(String key) {
        return Component.literal("[System] ").withStyle(ChatFormatting.AQUA)
                .append(Component.translatable(key).withStyle(ChatFormatting.WHITE));
    }

    private static boolean lockable(LocalPlayer player, Entity e) {
        if (!(e instanceof LivingEntity le) || !le.isAlive() || le == player || le.isSpectator()) return false;
        if (le instanceof ArmorStand || le instanceof Npc) return false;
        if (le instanceof Player other) return !other.isCreative();
        if (le instanceof TamableAnimal t && t.isTame()) return false;
        if (le instanceof Animal && !(le instanceof net.minecraft.world.entity.monster.Enemy)) return false;
        return !le.isAlliedTo(player) && !le.isInvisible();
    }

    private static @Nullable LivingEntity pick(LocalPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        AABB box = player.getBoundingBox().inflate(PICK_RANGE);
        double cosCone = Math.cos(Math.toRadians(PICK_CONE));
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (Entity raw : player.level().getEntities(player, box)) {
            Entity e = raw instanceof PartEntity<?> part ? part.getParent() : raw;
            if (!lockable(player, e)) continue;
            LivingEntity le = (LivingEntity) e;
            Vec3 aim = aimPoint(le).subtract(eye);
            double dist = aim.length();
            if (dist > PICK_RANGE || dist < 0.01) continue;
            double cos = aim.normalize().dot(look);
            if (cos < cosCone) continue;
            if (!canSee(player, le)) continue;
            // mostly "closest to the crosshair", with distance as the tie-breaker
            double score = (1.0 - cos) * 40.0 + dist * 0.15;
            if (score < bestScore) {
                bestScore = score;
                best = le;
            }
        }
        return best;
    }

    /** Where the view aims: chest height, but never above 4 blocks over the target's feet. */
    private static Vec3 aimPoint(LivingEntity e) {
        double h = Math.min(e.getBbHeight() * 0.6, 4.0);
        return new Vec3(e.getX(), e.getY() + h, e.getZ());
    }

    private static boolean canSee(LocalPlayer player, LivingEntity e) {
        Vec3 eye = player.getEyePosition();
        for (double frac : new double[]{0.85, 0.5, 0.15}) {
            Vec3 to = new Vec3(e.getX(), e.getY() + e.getBbHeight() * frac, e.getZ());
            if (player.level().clip(new ClipContext(eye, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                    .getType() == HitResult.Type.MISS) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        installHud(mc);
        if (!isLocked()) return;
        LocalPlayer player = mc.player;
        LivingEntity t = target();
        if (player == null || t == null || !t.isAlive() || !ClientConfig.LOCK_ON.get()
                || player.isDeadOrDying() || player.isSpectator()
                || player.distanceTo(t) > KEEP_RANGE) {
            release();
            return;
        }
        hiddenTicks = canSee(player, t) ? 0 : hiddenTicks + 1;
        if (hiddenTicks > LOST_SIGHT_TICKS) release();
    }

    /** Eases the player's view onto the target every frame, so the follow is smooth at any frame rate. */
    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        LivingEntity t = target();
        long now = System.nanoTime();
        float frames = lastFrameNanos == 0L ? 1F : Mth.clamp((now - lastFrameNanos) / 16_666_667F, 0F, 6F);
        lastFrameNanos = now;
        if (player == null || t == null || mc.screen != null || player.isPassenger()) return;

        float pt = (float) event.getPartialTick();
        Vec3 eye = player.getEyePosition(pt);
        Vec3 aim = new Vec3(Mth.lerp(pt, t.xo, t.getX()), 0, Mth.lerp(pt, t.zo, t.getZ()))
                .add(0, Mth.lerp(pt, t.yo, t.getY()) + Math.min(t.getBbHeight() * 0.6, 4.0), 0);
        Vec3 d = aim.subtract(eye);
        double flat = Math.sqrt(d.x * d.x + d.z * d.z);
        float wantYaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
        float wantPitch = Mth.clamp((float) (-(Mth.atan2(d.y, flat) * Mth.RAD_TO_DEG)), MAX_PITCH_UP, 60.0F);

        float k = 1F - (float) Math.pow(1F - FOLLOW, frames);
        float yaw = player.getYRot() + Mth.wrapDegrees(wantYaw - player.getYRot()) * k;
        float pitch = player.getXRot() + (wantPitch - player.getXRot()) * k;
        player.setYRot(yaw);
        player.setXRot(pitch);
        player.yRotO = yaw;
        player.xRotO = pitch;
        player.setYHeadRot(yaw);
        if (mc.options.getCameraType() == CameraType.FIRST_PERSON) {
            event.setYaw(yaw);
            event.setPitch(pitch);
        }
    }

    // ---------------------------------------------------------------- HUD bracket

    private static void installHud(Minecraft mc) {
        if (hudInstalled || mc.gui == null) return;
        hudInstalled = true;
        try {
            for (Field f : Gui.class.getDeclaredFields()) {
                if (f.getType() == LayeredDraw.class) {
                    f.setAccessible(true);
                    ((LayeredDraw) f.get(mc.gui)).add(ClientLockOn::renderHud);
                    return;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            ProjectZero.LOGGER.warn("Lock-on: could not hook the HUD layers; no bracket drawn", e);
        }
    }

    /** Four System-cyan corner brackets round the crosshair, breathing slowly, while locked. */
    private static void renderHud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!isLocked() || mc.options.hideGui || mc.player == null) return;
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        float pulse = (Mth.sin((mc.player.tickCount + delta.getGameTimeDeltaPartialTick(true)) * 0.25F) + 1F) * 0.5F;
        int r = 8 + Math.round(pulse * 2F);
        int len = 3, col = 0xE05FD8FF;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                int x = cx + sx * r, y = cy + sy * r;
                g.fill(Math.min(x, x - sx * len), y, Math.max(x, x - sx * len) + 1, y + 1, col);
                g.fill(x, Math.min(y, y - sy * len), x + 1, Math.max(y, y - sy * len) + 1, col);
            }
        }
        LivingEntity t = target();
        if (t != null) {
            Component name = t.getDisplayName();
            int w = mc.font.width(name);
            g.drawString(mc.font, name, cx - w / 2, cy + r + 4, 0xC0E6F6FF, true);
        }
    }
}
