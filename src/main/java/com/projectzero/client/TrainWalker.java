package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.TrainUsePacket;
import com.projectzero.network.TrainWalkPacket;
import com.projectzero.registry.ModBlocks;
import com.projectzero.transport.StationTemplate;
import com.projectzero.transport.TrainBox;
import com.projectzero.transport.TrainConsist;
import com.projectzero.transport.TrainRiders;
import com.projectzero.transport.WalkableTrain;
import com.projectzero.transport.block.TrainControlsBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;

/**
 * Walking about in a moving train (DESIGN-DOCUMENT §16f), client side. The passenger stays a passenger, so the game's
 * own walking does nothing for them; this does the same sums (speed, friction, jumping, steps) in the train's own
 * frame against the train's own walls, reports each step to the server, and gives everyone on their feet the walking
 * legs, the bob of the view and the turn of the train under them. It also finds the cord or seat they look at.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class TrainWalker implements TrainRiders.ClientHook {
    private TrainWalker() {}

    static {
        TrainRiders.client = new TrainWalker();
    }

    /** Fastest pace aboard, in ground acceleration: speed potions do not carry anyone through a carriage wall. */
    private static final double MAX_PACE = 0.14;
    private static final double FRICTION = 0.546, AIR_FRICTION = 0.91, AIR_PACE = 0.02;

    // the local player's own walk
    private int train = -1, rev = -1, ticked = -1, quiet;
    private double x, y, z, vx, vy, vz;
    private boolean onGround, wasSitting;
    private float bob, bobBefore;
    private boolean walking;
    private List<Object> peopleOf = List.of();
    private List<VoxelShape> people = List.of();

    private static boolean local(Entity e) {
        return e instanceof LocalPlayer && e == Minecraft.getInstance().player;
    }

    @Override
    public double @Nullable [] walk(WalkableTrain t, Entity rider, TrainRiders.Place place) {
        TrainConsist c = t.consist();
        if (!local(rider) || c == null) return null;
        LocalPlayer p = (LocalPlayer) rider;
        int id = ((Entity) t).getId();
        if (train != id || rev != place.rev) {
            // just stood up, or the server put us back
            train = id;
            rev = place.rev;
            x = place.x;
            y = place.y;
            z = place.z;
            vx = vy = vz = 0;
            onGround = true;
        }
        if (ticked != p.tickCount) {
            ticked = p.tickCount;
            double ox = x, oy = y, oz = z;
            double[] here = t.world(x, y, z);
            if (here != null) step(t, c, p, here[3]);
            boolean moved = Math.abs(x - ox) + Math.abs(y - oy) + Math.abs(z - oz) > 1.0E-4;
            if (moved || ++quiet >= 20) {
                quiet = 0;
                ModNetwork.sendToServer(new TrainWalkPacket(rev, x, y, z));
            }
        }
        return new double[]{x, y, z};
    }

    private void step(WalkableTrain t, TrainConsist c, LocalPlayer p, double turn) {
        double ahead = p.input.forwardImpulse, left = p.input.leftImpulse;
        double len = Math.hypot(ahead, left);
        if (len > 1) {
            ahead /= len;
            left /= len;
        }
        double pace = onGround ? Math.min(MAX_PACE, p.getAttributeValue(Attributes.MOVEMENT_SPEED)) : AIR_PACE;
        double sin = Mth.sin(p.getYRot() * Mth.DEG_TO_RAD), cos = Mth.cos(p.getYRot() * Mth.DEG_TO_RAD);
        double[] push = TrainRiders.toLocal(left * cos - ahead * sin, ahead * cos + left * sin, turn);
        vx += push[0] * pace;
        vz += push[1] * pace;
        if (onGround && p.input.jumping) vy = 0.42;
        AABB box = TrainBox.person(x, y, z);
        Vec3 want = new Vec3(vx, vy, vz);
        Vec3 got = TrainBox.collide(c, box, want, onGround, people(t), t.openDoors());
        // nobody walks out through a gap between the cars, only through a door that stands open at a halt
        if (!TrainBox.doorway(c, t.openDoors(), x + got.x, z + got.z) && !safe(c, x + got.x, y + got.y, z + got.z)) {
            Vec3 alongX = new Vec3(got.x, got.y, 0), alongZ = new Vec3(0, got.y, got.z);
            got = safe(c, x + alongX.x, y + alongX.y, z) ? alongX : safe(c, x, y + alongZ.y, z + alongZ.z) ? alongZ : new Vec3(0, got.y, 0);
        }
        x += got.x;
        y += got.y;
        z += got.z;
        if (got.x != want.x) vx = 0;
        if (got.z != want.z) vz = 0;
        onGround = want.y <= 0 && got.y > want.y + 1.0E-6;
        if (got.y != want.y) vy = 0;
        vy = (vy - 0.08) * 0.98;
        double f = onGround ? FRICTION : AIR_FRICTION;
        vx *= f;
        vz *= f;
    }

    /** Worked out again only when the train or its ticket holders change. */
    private List<VoxelShape> people(WalkableTrain t) {
        List<Object> now = List.of(t.consist().id, t.crew(), Set.copyOf(t.ticketSeats()));
        if (!now.equals(peopleOf)) {
            peopleOf = now;
            people = TrainBox.people(t);
        }
        return people;
    }

    private static boolean safe(TrainConsist c, double x, double y, double z) {
        return x > 0.3 && x < c.length - 0.3 && z > 0.3 && z < c.width - 0.3 && TrainBox.floorUnder(c, x, y, z, 2.5);
    }

    @Override
    public void placed(WalkableTrain t, Entity rider, TrainRiders.Place place, float turned, double dx, double dz) {
        if (!(rider instanceof LivingEntity e)) return;
        if (turned != 0) {
            e.yBodyRot += turned;
            if (local(rider)) {
                e.setYRot(e.getYRot() + turned);
                e.yHeadRot += turned;
            }
        }
        boolean mine = local(rider);
        if (!place.standing()) {
            if (mine) {
                walking = false;
                if (!wasSitting && train == ((Entity) t).getId()) face(t, e, place);
                wasSitting = true;
            }
            return;
        }
        float gone = (float) Math.hypot(dx, dz);
        // the game has just worked their legs out from the train's motion or from none at all: take that back
        float swing = place.swing;
        float now = e.walkAnimation.speed();
        e.walkAnimation.setSpeed(-now);
        e.walkAnimation.update(-now, 0.0F);
        e.walkAnimation.setSpeed(swing);
        e.walkAnimation.update(Math.min(gone * 4.0F, 1.0F), 0.4F);
        place.swing = e.walkAnimation.speed();
        if (mine) {
            wasSitting = false;
            walking = true;
            e.walkDist = e.walkDistO + gone * 0.6F;
            bobBefore = bob;
            bob += ((onGround ? Math.min(0.1F, gone) : 0.0F) - bob) * 0.4F;
        }
    }

    /** Sat down again: look the way the seat does. */
    private static void face(WalkableTrain t, LivingEntity e, TrainRiders.Place place) {
        TrainConsist c = t.consist();
        if (c == null || c.seats.isEmpty()) return;
        StationTemplate.Seat s = c.seats.get(Math.floorMod(place.seat, c.seats.size()));
        double[] w = t.world(s.x() + 0.5, s.y(), s.z() + 0.5);
        if (w == null) return;
        float yaw = TrainRiders.yaw(s.look(), w[3]);
        e.setYRot(yaw);
        e.yRotO = yaw;
        e.yHeadRot = e.yHeadRotO = e.yBodyRot = e.yBodyRotO = yaw;
    }

    // ------------------------------------------------------------------ looks

    /**
     * Light on the train and its people as someone aboard sees it: the lamps hang in every car, but a moving train is
     * no block light, so a carriage went pitch black in a tunnel.
     */
    static int lamplight(int light) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || !(p.getVehicle() instanceof WalkableTrain)) return light;
        return LightTexture.pack(Math.max(10, LightTexture.block(light)), LightTexture.sky(light));
    }

    /** The game asks only the vehicle whether riders sit, so it is told who is being drawn just before. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderRider(RenderLivingEvent.Pre<?, ?> event) {
        boolean up = false;
        if (event.getEntity().getVehicle() instanceof WalkableTrain t) {
            TrainRiders.Place p = t.riders().get(event.getEntity());
            up = p != null && p.standing();
        }
        TrainRiders.drawnStanding = up;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (!(TrainRiders.client instanceof TrainWalker w) || p == null) return;
        if (!(p.getVehicle() instanceof WalkableTrain t)) {
            w.train = -1;
            w.walking = false;
            w.bob = w.bobBefore = 0;
            return;
        }
        if (w.walking) {       // riding resets the bob after every tick
            p.oBob = w.bobBefore;
            p.bob = w.bob;
        }
        if (mc.screen == null && p.tickCount % 5 == 0) {
            BlockHitResult at = lookedAt(t, p);
            if (at != null) {
                BlockPos cell = at.getBlockPos();
                BlockState s = t.consist().stateAt(cell.getX(), cell.getY(), cell.getZ());
                p.displayClientMessage(s.getBlock() instanceof TrainControlsBlock cab ? cab.control(s, inCell(at)).line()
                        : Component.translatable("notice.projectzero.train." + (s.is(ModBlocks.TRAIN_CORD.get()) ? "look_cord"
                        : TrainRiders.cabDoor(t.consist(), cell) ? "look_cab" : "look_seat")).withStyle(ChatFormatting.AQUA), true);
            }
        }
    }

    // ------------------------------------------------------------------ the use key

    /** No outline round the blocks outside. */
    @SubscribeEvent
    public static void onOutline(RenderHighlightEvent.Block event) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null && p.getVehicle() instanceof WalkableTrain) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUse(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.player.getVehicle() instanceof WalkableTrain t)) return;
        if (mc.hitResult instanceof BlockHitResult out && out.getType() == HitResult.Type.BLOCK) {
            // the game looks straight through the train at the land outside: nobody digs or builds there from aboard
            mc.hitResult = BlockHitResult.miss(out.getLocation(), out.getDirection(), out.getBlockPos());
            if (event.isAttack()) event.setCanceled(true);
        }
        if (!event.isUseItem()) return;
        BlockHitResult at = lookedAt(t, mc.player);
        if (at == null) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        mc.player.swing(InteractionHand.MAIN_HAND);
        ModNetwork.sendToServer(new TrainUsePacket(at.getBlockPos(), inCell(at)));
    }

    private static Vec3 inCell(BlockHitResult at) {
        BlockPos p = at.getBlockPos();
        return at.getLocation().subtract(p.getX(), p.getY(), p.getZ());
    }

    /** What the use key works under the crosshair (cord, seat but one's own, cab door, controls), in the train's frame, or null. */
    private static @Nullable BlockHitResult lookedAt(WalkableTrain t, LocalPlayer p) {
        TrainConsist c = t.consist();
        TrainRiders.Place at = t.riders().get(p);
        double[] turn = new double[1];
        Vec3 eye = eye(t, p, turn);
        if (c == null || at == null || eye == null) return null;
        Vec3 end = eye.add(local(p.getViewVector(1.0F), turn[0]).scale(p.blockInteractionRange()));
        BlockHitResult found = BlockGetter.traverseBlocks(eye, end, c, (train, pos) -> {
            BlockState s = TrainBox.state(train, pos.getX(), pos.getY(), pos.getZ());
            if (s == null) return null;
            return s.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).clip(eye, end, pos.immutable());
        }, train -> null);
        if (found == null) return null;
        BlockPos hit = found.getBlockPos();
        BlockState there = c.stateAt(hit.getX(), hit.getY(), hit.getZ());
        if (there.is(ModBlocks.TRAIN_CORD.get()) || there.getBlock() instanceof TrainControlsBlock) return found;
        if (TrainRiders.cabDoor(c, hit)) return at.standing() ? found : null;
        int seat = TrainRiders.seatAt(c, hit);
        return seat >= 0 && (at.standing() || seat != at.seat) ? found : null;
    }

    private static Vec3 local(Vec3 dir, double turn) {
        double[] d = TrainRiders.toLocal(dir.x, dir.z, turn);
        return new Vec3(d[0], dir.y, d[1]);
    }

    /** The player's eye in the train's frame; {@code turn[0]} gets how the train is turned there. */
    private static @Nullable Vec3 eye(WalkableTrain t, LocalPlayer p, double[] turn) {
        TrainConsist c = t.consist();
        TrainRiders.Place at = t.riders().get(p);
        if (c == null || at == null || c.seats.isEmpty()) return null;
        // the eye in the train's frame: undo the turn and the place of the point the player is at
        double fx, fy, fz;
        if (at.standing()) {
            TrainWalker w = (TrainWalker) TrainRiders.client;
            fx = w.x;
            fy = w.y;
            fz = w.z;
        } else {
            StationTemplate.Seat s = c.seats.get(Math.floorMod(at.seat, c.seats.size()));
            fx = s.x() + 0.5;
            fy = s.y();
            fz = s.z() + 0.5;
        }
        double[] w = t.world(fx, fy, fz);
        if (w == null) return null;
        double[] off = TrainRiders.toLocal(p.getX() - w[0], p.getZ() - w[2], w[3]);
        turn[0] = w[3];
        return new Vec3(fx + off[0], fy + p.getEyeY() - w[1], fz + off[1]);
    }

    // ------------------------------------------------------------------ the view from behind

    private static @Nullable Method moveCamera;
    private static boolean cameraStuck;

    /** The game pulls the camera in front of walls made of blocks; a moving train's walls are not, so do it here. */
    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        LocalPlayer p = Minecraft.getInstance().player;
        Camera camera = event.getCamera();
        if (cameraStuck || p == null || !camera.isDetached() || camera.getEntity() != p
                || !(p.getVehicle() instanceof WalkableTrain t)) return;
        TrainConsist c = t.consist();
        double[] turn = new double[1];
        Vec3 eye = eye(t, p, turn);
        if (c == null || eye == null) return;
        double far = camera.getPosition().distanceTo(p.getEyePosition((float) event.getPartialTick()));
        Vec3 back = local(new Vec3(camera.getLookVector()).scale(-1), turn[0]);
        double near = far;
        for (int i = 0; i < 8; i++) {
            Vec3 from = eye.add(((i & 1) * 2 - 1) * 0.1, ((i >> 1 & 1) * 2 - 1) * 0.1, ((i >> 2 & 1) * 2 - 1) * 0.1);
            near = Math.min(near, TrainBox.clip(c, from, from.add(back.scale(far))));
        }
        if (near >= far) return;
        try {
            if (moveCamera == null) {
                moveCamera = Camera.class.getDeclaredMethod("move", float.class, float.class, float.class);
                moveCamera.setAccessible(true);
            }
            moveCamera.invoke(camera, (float) (far - near), 0.0F, 0.0F);
        } catch (ReflectiveOperationException e) {
            cameraStuck = true;
            ProjectZero.LOGGER.warn("Train camera: cannot move the camera", e);
        }
    }
}
