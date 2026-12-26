package com.projectzero.client.sea.ship;

import com.projectzero.ProjectZero;
import com.projectzero.client.mount.WyvernCameraHooks;
import com.projectzero.client.sea.swell.ClientSwell;
import com.projectzero.client.sea.swell.FoamMap;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.ShipInputPacket;
import com.projectzero.sea.ship.ShipEntity;
import com.projectzero.sea.ship.ShipKind;
import com.projectzero.sea.swell.SeaService;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/** Sailing on the player's own screen: the helm, the camera, the wake and the spray (§36l). */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ShipClient implements ShipEntity.Effects {
    private ShipClient() {}

    static {
        ShipEntity.effects = new ShipClient();
    }

    // ------------------------------------------------------------------ the helm

    @SubscribeEvent
    public static void onTickStart(TickEvent.ClientTickEvent.Pre event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.getVehicle() instanceof ShipEntity ship && ship.getControllingPassenger() == player) {
            boolean up = player.input.up, down = player.input.down, left = player.input.left, right = player.input.right;
            ship.steer((up ? 1 : 0) - (down ? 1 : 0), (left ? 1 : 0) - (right ? 1 : 0));
        }
    }

    @SubscribeEvent
    public static void onTickEnd(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (mc.level == null || mc.isPaused()) return;
        shake *= 0.86F;
        drift();
        if (player != null && player.getVehicle() instanceof ShipEntity ship && ship.getControllingPassenger() == player) {
            ModNetwork.CHANNEL.send(new ShipInputPacket(ship.sail(1), ship.rudder(1), ship.toldRoll()), PacketDistributor.SERVER.noArg());
        }
    }

    // ------------------------------------------------------------------ wake

    /** A bit of the bow wave running out from the hull, leaving foam where it goes. */
    private static final class Ripple {
        double x, z;
        final double vx, vz, size;
        final float strength;
        final int life;
        int age;

        Ripple(double x, double z, double vx, double vz, double size, float strength, int life) {
            this.x = x;
            this.z = z;
            this.vx = vx;
            this.vz = vz;
            this.size = size;
            this.strength = strength;
            this.life = life;
        }
    }

    private static final List<Ripple> RIPPLES = new ArrayList<>();
    private static final int MOST = 1200;

    private static void drift() {
        SeaService.Sea sea = ClientSwell.sea();
        if (sea == null) {
            RIPPLES.clear();
            return;
        }
        RIPPLES.removeIf(r -> {
            r.x += r.vx;
            r.z += r.vz;
            float k = 1F - r.age / (float) r.life;
            FoamMap.stamp(sea, r.x, r.z, r.size, r.strength * k * k);
            return ++r.age >= r.life;
        });
    }

    /** Lays the wake of anything that swims: two arms of a V from its bow and churned water behind it. */
    public static void wake(SeaService.Sea sea, Vec3 bow, Vec3 stern, float yaw, double half, double speed, double full) {
        float hard = (float) Mth.clamp(speed / full, 0, 1.2);
        if (hard < 0.08F) return;
        double a = Math.toRadians(yaw), lx = Math.cos(a), lz = Math.sin(a);
        FoamMap.stamp(sea, stern.x, stern.z, half * 0.8 + 0.4, 0.3F + 0.42F * hard);
        FoamMap.stamp(sea, bow.x, bow.z, half * 0.5 + 0.4, Math.min(1F, 0.3F + 0.6F * hard));
        if (RIPPLES.size() > MOST) return;
        double out = 0.045 + speed * 0.22;
        for (int side = -1; side <= 1; side += 2) {
            RIPPLES.add(new Ripple(bow.x + lx * half * 0.5 * side, bow.z + lz * half * 0.5 * side, lx * out * side, lz * out * side,
                    0.55 + half * 0.16, Math.min(1F, 0.25F + 0.7F * hard), 34 + (int) (half * 10)));
        }
    }

    @Override
    public void tick(ShipEntity ship) {
        SeaService.Sea sea = ClientSwell.sea();
        double speed = Math.abs(ship.speed());
        ShipKind k = ship.kind;
        Vec3 bow = ship.world(0, k.draft, k.length * 0.44), stern = ship.world(0, k.draft, -k.length * 0.46);
        if (sea != null && sea.here(ship.getX(), ship.getZ())) wake(sea, bow, stern, ship.getYRot(), k.beam * 0.5, speed, k.speed);
        if (speed < k.speed * 0.3) return;
        RandomSource r = ship.level().random;
        // the stem cuts the water: fine spray to both sides, more the harder she is driven
        double hard = speed / k.speed, a = Math.toRadians(ship.getYRot());
        int n = (int) (hard * k.beam * 0.7 + r.nextDouble());
        for (int i = 0; i < n; i++) {
            int side = r.nextBoolean() ? 1 : -1;
            double z = k.length * (0.30 + 0.14 * r.nextDouble());
            Vec3 p = ship.world(side * (ship.halfWidth(z) + 0.15), k.draft, z);
            double top = sea != null && sea.here(p.x, p.z) ? sea.surface(p.x, p.z) : p.y;
            if (Math.abs(top - p.y) > 1.2) continue;
            double out = 0.10 + 0.14 * r.nextDouble() * hard;
            ship.level().addParticle(ParticleTypes.SPLASH, p.x, top + 0.1, p.z, Math.cos(a) * side * out, 0.12 + 0.16 * hard * r.nextDouble(), Math.sin(a) * side * out);
        }
    }

    // ------------------------------------------------------------------ slamming down

    private static float shake;

    @Override
    public void slam(ShipEntity ship, Vec3 at, double force) {
        RandomSource r = ship.level().random;
        ShipKind k = ship.kind;
        SeaService.Sea sea = ClientSwell.sea();
        double a = Math.toRadians(ship.getYRot());
        int n = (int) (force * k.beam * 26);
        for (int i = 0; i < n; i++) {
            int side = r.nextBoolean() ? 1 : -1;
            double z = k.length * (0.22 + 0.26 * r.nextDouble());
            Vec3 p = ship.world(side * (ship.halfWidth(z) + 0.2), k.draft + 0.2, z);
            double out = (0.12 + 0.34 * r.nextDouble()) * (0.5 + force), up = (0.2 + 0.5 * r.nextDouble()) * (0.35 + force);
            ship.level().addParticle(i % 4 == 0 ? ParticleTypes.CLOUD : ParticleTypes.SPLASH, p.x, p.y, p.z,
                    Math.cos(a) * side * out * (i % 4 == 0 ? 0.5 : 1), i % 4 == 0 ? up * 0.35 : up, Math.sin(a) * side * out * (i % 4 == 0 ? 0.5 : 1));
        }
        if (sea != null) {
            for (int side = -1; side <= 1; side += 2) {
                for (int i = 0; i < 5; i++) {
                    double z = k.length * (0.18 + 0.07 * i), out = 0.10 + 0.12 * force;
                    Vec3 p = ship.world(side * ship.halfWidth(z), k.draft, z);
                    if (RIPPLES.size() < MOST) RIPPLES.add(new Ripple(p.x, p.z, Math.cos(a) * side * out, Math.sin(a) * side * out, 0.8 + k.beam * 0.25 * force, 1F, 26));
                }
            }
        }
        ship.level().playLocalSound(at.x, at.y, at.z, force > 0.5 ? SoundEvents.PLAYER_SPLASH_HIGH_SPEED : SoundEvents.GENERIC_SPLASH,
                SoundSource.NEUTRAL, (float) (0.35 + 0.65 * force), (float) (0.85 - 0.3 * force * Math.min(1, k.length / 22)), false);
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.getVehicle() == ship) shake = Math.max(shake, (float) force);
    }

    // ------------------------------------------------------------------ the camera

    private static float zoom = 1F;

    @SubscribeEvent
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || !(mc.player.getVehicle() instanceof ShipEntity)
                || mc.options.getCameraType() == CameraType.FIRST_PERSON) return;
        zoom = Mth.clamp(zoom - (float) event.getDeltaY() * 0.1F, 0.4F, 2.5F);
        event.setCanceled(true);
    }

    /** From behind, the camera stands far enough off to see the whole ship and the wave it climbs; it feels part of her roll. */
    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.player.getVehicle() instanceof ShipEntity ship)) return;
        float partial = (float) event.getPartialTick();
        CameraType view = mc.options.getCameraType();
        double turned = Math.toRadians(Mth.wrapDegrees(event.getYaw() - ship.getViewYRot(partial)));
        float share = view == CameraType.FIRST_PERSON ? 0.55F : 0.22F;
        // looking ahead her roll tilts the view; looking over the side her pitch does
        double tilt = ship.roll(partial) * Math.cos(turned) + ship.pitch(partial) * Math.sin(turned);
        float wobble = shake * shake * 2.4F * Mth.sin((ship.tickCount + partial) * 2.3F);
        event.setRoll((float) (event.getRoll() - Math.toDegrees(tilt) * share + wobble));
        event.setPitch(event.getPitch() + shake * shake * 1.8F * Mth.cos((ship.tickCount + partial) * 1.9F));
        if (view == CameraType.FIRST_PERSON) return;
        double far = (ship.kind == ShipKind.LONGSHIP ? 19 : 8) * zoom;
        Vec3 pivot = ship.getPosition(partial).add(0, ship.kind.side + (ship.kind == ShipKind.LONGSHIP ? 3.4 : 1.4), 0);
        Vec3 want = pivot.subtract(Vec3.directionFromRotation(event.getPitch(), event.getYaw()).scale(far));
        HitResult hit = ship.level().clip(new ClipContext(pivot, want, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, ship));
        if (hit.getType() != HitResult.Type.MISS) want = pivot.lerp(hit.getLocation(), 0.93);
        SeaService.Sea sea = ClientSwell.sea();
        if (sea != null && sea.here(want.x, want.z)) want = new Vec3(want.x, Math.max(want.y, sea.surface(want.x, want.z) + 0.7), want.z);
        WyvernCameraHooks.setCameraPosition(event.getCamera(), want);
    }
}
