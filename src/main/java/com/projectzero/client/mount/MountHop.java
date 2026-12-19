package com.projectzero.client.mount;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.drake.AbstractWyrmEntity;
import com.projectzero.mobs.wyvern.YoungWyvernEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Hopping on and off a dragon (owner 2026-12-19: "maybe add a hopping on and off dragon animation for players").
 * Mounting snaps the player onto the seat and dismounting snaps them beside the mount; here the drawn body
 * travels that gap instead: on, a crouch-and-spring up the flank with the arms reaching for the saddle, landing
 * astride; off, a swing of the leg over and a hop down onto bent knees. Purely visual (the real position is the
 * server's), for every player you can see, on every dragon kind.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class MountHop {
    private MountHop() {}

    public static final int MOUNT_TICKS = 11;
    public static final int DISMOUNT_TICKS = 9;

    private record Hop(boolean mounting, Vec3 from, long startTick, int ticks, float height) {}

    private static final Map<Integer, Hop> HOPS = new HashMap<>();
    private static final Map<Integer, Integer> LAST_VEHICLE = new HashMap<>();
    private static final Map<Integer, Vec3> LAST_POS = new HashMap<>();
    private static final Set<Integer> PUSHED = new HashSet<>();

    private static boolean isDragon(Entity e) {
        return e instanceof YoungWyvernEntity || e instanceof AbstractWyrmEntity;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        long now = mc.level.getGameTime();
        Set<Integer> seen = new HashSet<>();
        for (Player p : mc.level.players()) {
            int id = p.getId();
            seen.add(id);
            Entity v = p.getVehicle();
            int vid = v != null && isDragon(v) ? v.getId() : -1;
            Integer last = LAST_VEHICLE.get(id);
            Vec3 lastPos = LAST_POS.get(id);
            if (last != null && lastPos != null && last != vid) {
                if (vid != -1 && last == -1) {
                    // got on: from where they stood, up onto the saddle
                    float h = (float) Mth.clamp(p.getY() - lastPos.y, 0.0, 6.0);
                    HOPS.put(id, new Hop(true, lastPos, now, MOUNT_TICKS, 0.5F + h * 0.25F));
                } else if (vid == -1 && last != -1 && p.position().distanceToSqr(lastPos) < 64.0) {
                    // got off on the ground nearby: from the seat, down beside the mount
                    float h = (float) Mth.clamp(lastPos.y - p.getY(), 0.0, 6.0);
                    HOPS.put(id, new Hop(false, lastPos, now, DISMOUNT_TICKS, 0.35F + h * 0.1F));
                }
            }
            LAST_VEHICLE.put(id, vid);
            LAST_POS.put(id, p.position());
            Hop hop = HOPS.get(id);
            if (hop != null && now - hop.startTick() > hop.ticks()) HOPS.remove(id);
        }
        LAST_VEHICLE.keySet().retainAll(seen);
        LAST_POS.keySet().retainAll(seen);
        HOPS.keySet().retainAll(seen);
    }

    /** 0..1 through the hop, or -1 when not hopping. */
    private static float progress(Player p, float partial, Hop hop) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return -1F;
        float t = (mc.level.getGameTime() - hop.startTick() + partial) / hop.ticks();
        return t >= 1F ? -1F : Mth.clamp(t, 0F, 1F);
    }

    private static float ease(float t) {
        return t * t * (3F - 2F * t);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPre(RenderPlayerEvent.Pre event) {
        Player p = event.getEntity();
        Hop hop = HOPS.get(p.getId());
        if (hop == null) return;
        float pt = event.getPartialTick();
        float t = progress(p, pt, hop);
        if (t < 0F) return;
        Vec3 here = p.getPosition(pt);
        float e = hop.mounting() ? ease(Mth.clamp(t * 1.15F, 0F, 1F)) : ease(t);
        Vec3 off = hop.from().subtract(here).scale(1.0 - e);
        // the arc: a spring up the flank on, a hop down off
        double arc = Math.sin(Math.PI * Math.min(1F, t * (hop.mounting() ? 1.1F : 1F))) * hop.height();
        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        PUSHED.add(p.getId());
        ps.translate(off.x, off.y + arc, off.z);
        // lean into the climb, or back and out on the way down; turned to the body's own heading
        float lean = (hop.mounting() ? 28F : -14F) * Mth.sin(Mth.PI * t);
        float yaw = Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot);
        ps.translate(0F, 0.9F, 0F);
        ps.mulPose(new Quaternionf().rotationY(-yaw * Mth.DEG_TO_RAD).rotateX(lean * Mth.DEG_TO_RAD)
                .rotateY(yaw * Mth.DEG_TO_RAD));
        ps.translate(0F, -0.9F, 0F);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPost(RenderPlayerEvent.Post event) {
        if (PUSHED.remove(event.getEntity().getId())) event.getPoseStack().popPose();
    }

    /**
     * The limbs through the hop, called from the animated player model after its own pose. Returns the extra
     * knee bend (radians) for both legs.
     */
    public static float applyPose(PlayerModel<AbstractClientPlayer> m, AbstractClientPlayer p, float partial) {
        Hop hop = HOPS.get(p.getId());
        if (hop == null) return 0F;
        float t = progress(p, partial, hop);
        if (t < 0F) return 0F;
        float w = Mth.sin(Mth.PI * t);                 // in and out of the hop pose
        if (hop.mounting()) {
            // crouch and spring: arms reach up and forward for the saddle, legs tuck, then swing astride
            float reach = Mth.clamp(1F - t * 1.4F, 0F, 1F);
            m.rightArm.xRot = Mth.lerp(w, m.rightArm.xRot, -2.4F * reach - 1.0F * (1F - reach));
            m.leftArm.xRot = Mth.lerp(w, m.leftArm.xRot, -2.2F * reach - 0.9F * (1F - reach));
            m.rightArm.zRot = Mth.lerp(w, m.rightArm.zRot, 0.25F);
            m.leftArm.zRot = Mth.lerp(w, m.leftArm.zRot, -0.25F);
            float swing = ease(Mth.clamp((t - 0.35F) / 0.5F, 0F, 1F));   // right leg swings over the back
            m.rightLeg.xRot = Mth.lerp(w, m.rightLeg.xRot, -1.0F - 0.4F * swing);
            m.rightLeg.zRot = Mth.lerp(w, m.rightLeg.zRot, 0.9F * swing);
            m.leftLeg.xRot = Mth.lerp(w, m.leftLeg.xRot, -0.5F);
            m.body.xRot = Mth.lerp(w, m.body.xRot, 0.35F);
            return 1.1F * w;
        }
        // off: swing a leg over and drop, arms out for balance, landing on bent knees
        float land = ease(Mth.clamp((t - 0.6F) / 0.4F, 0F, 1F));
        m.rightArm.zRot = Mth.lerp(w, m.rightArm.zRot, 0.7F);
        m.leftArm.zRot = Mth.lerp(w, m.leftArm.zRot, -0.7F);
        m.rightArm.xRot = Mth.lerp(w, m.rightArm.xRot, -0.5F);
        m.leftArm.xRot = Mth.lerp(w, m.leftArm.xRot, -0.5F);
        m.rightLeg.xRot = Mth.lerp(w, m.rightLeg.xRot, -0.6F + 0.3F * land);
        m.leftLeg.xRot = Mth.lerp(w, m.leftLeg.xRot, -0.2F + 0.3F * land);
        m.body.xRot = Mth.lerp(w, m.body.xRot, 0.2F * land);
        return (0.5F + 0.6F * land) * w;
    }
}
