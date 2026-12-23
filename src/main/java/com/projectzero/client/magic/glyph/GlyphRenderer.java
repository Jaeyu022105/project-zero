package com.projectzero.client.magic.glyph;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import com.projectzero.combat.enemy.glyph.EnemyGlyph;
import com.projectzero.config.ClientConfig;
import com.projectzero.network.EnemyGlyphPacket;
import com.projectzero.network.WorldGlyphPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/** Draws the monsters' magic circles that hang in the world (DESIGN-DOCUMENT §38); those on weapons are {@link GlyphWeaponLayer}'s. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class GlyphRenderer {
    private GlyphRenderer() {}

    private static final double VIEW = 80;
    private static final GlyphBatch BATCH = new GlyphBatch();

    /** Floor heights around one spot, so a circle lies over steps instead of vanishing in them. */
    private static final class Ground {
        final BlockPos spot;
        final double y;
        final Map<Long, Float> seen = new HashMap<>();

        Ground(BlockPos spot, double y) {
            this.spot = spot;
            this.y = y;
        }

        float at(Level level, double x, double z) {
            int bx = Mth.floor(x), bz = Mth.floor(z);
            return seen.computeIfAbsent(BlockPos.asLong(bx, 0, bz), k -> {
                BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
                for (int by = Mth.floor(y + 1.3); by >= Mth.floor(y - 2.2); by--) {
                    VoxelShape s = level.getBlockState(p.set(bx, by, bz)).getCollisionShape(level, p);
                    if (s.isEmpty()) continue;
                    double top = by + s.max(net.minecraft.core.Direction.Axis.Y);
                    return top > y + 1.3 ? 0F : (float) (top - y);
                }
                return 0F;
            });
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.isPaused() && (mc.level == null || mc.level.tickRateManager().runsNormally())) ClientGlyphs.tick();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientGlyphs.clear();
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (ClientGlyphs.casts().isEmpty() && ClientGlyphs.standing().isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        PoseStack pose = new PoseStack();
        pose.mulPose(event.getPoseStack());
        for (ClientGlyphs.Standing s : ClientGlyphs.standing()) {
            if (s.m.at().distanceToSqr(cam) > VIEW * VIEW) continue;
            pose.pushPose();
            standing(pose, level, s, partial, cam);
            pose.popPose();
        }
        for (ClientGlyphs.Cast c : ClientGlyphs.casts()) {
            Entity e = level.getEntity(c.m.entity());
            if (e == null || e.distanceToSqr(cam) > VIEW * VIEW) continue;
            for (EnemyGlyph g : c.m.glyphs()) {
                if (g.at() == EnemyGlyph.At.WEAPON) continue;
                Phase p = Phase.of(c, g, partial);
                if (p == null) continue;
                pose.pushPose();
                cast(pose, level, e, c, g, p, partial, cam);
                pose.popPose();
            }
        }
        BATCH.onFloor(null);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        BATCH.flush(buffers);
        for (var tex : BATCH.textures()) buffers.endBatch(RenderType.eyes(tex));
    }

    static float flash() {
        return ClientConfig.SPELL_FLASHES.get() ? 1F : 0.25F;
    }

    /**
     * Where a circle is in its life.
     *
     * @param t       age in ticks
     * @param grow    how far it has drawn itself in
     * @param charge  towards the blow
     * @param bright  brightness
     * @param swell   size factor
     * @param shatter how far its wedges have flown
     * @param out     0 to 1 since it let go, -1 before
     */
    record Phase(float t, float grow, float charge, float bright, float swell, float shatter, float out) {
        static @org.jetbrains.annotations.Nullable Phase of(ClientGlyphs.Cast c, EnemyGlyph g, float partial) {
            float t = c.age + partial - g.delay();
            if (t <= 0F) return null;
            float total = c.total(), charge = Mth.clamp((c.age + partial) / total, 0F, 1F);
            float grow = Mth.clamp(t / Math.max(4F, (total - g.delay()) * 0.7F), 0F, 1F);
            float bright = 0.65F + 0.35F * charge + 0.06F * Mth.sin(t * 0.5F);
            if (c.end == 0) return new Phase(t, grow, charge, bright, 1F, 0F, -1F);
            float e = c.endAge + partial;
            return switch (c.end) {
                case EnemyGlyphPacket.RELEASE -> {
                    float pop = Math.max(0F, 1F - e / 4F) * flash(), k = Mth.clamp((e - g.hold()) / ClientGlyphs.BURST_TICKS, 0F, 1F);
                    if (k >= 1F) yield null;
                    yield new Phase(t, 1F, 1F, (1F + pop) * (1F - k), 1F + 0.06F * pop + 0.22F * k * k, 0F, Mth.clamp(e / ClientGlyphs.BURST_TICKS, 0F, 1F));
                }
                case EnemyGlyphPacket.SHATTER -> {
                    float k = e / ClientGlyphs.SHATTER_TICKS;
                    yield k >= 1F ? null : new Phase(t, grow, charge, (1F - k) * (c.endAge % 3 == 1 ? 0.6F : 1.1F), 1F, k, -1F);
                }
                default -> e >= ClientGlyphs.FADE_TICKS ? null : new Phase(t, grow, charge, bright * (1F - e / ClientGlyphs.FADE_TICKS), 1F, 0F, -1F);
            };
        }
    }

    // ---------------------------------------------------------------- the circles of an attack

    private static void cast(PoseStack pose, ClientLevel level, Entity e, ClientGlyphs.Cast c, EnemyGlyph g, Phase p, float partial, Vec3 cam) {
        GlyphBatch.Art art = GlyphBatch.art(g.style().isEmpty() ? c.m.look().style() : g.style());
        int core = c.m.look().core(), edge = c.m.look().edge();
        Vec3 feet = e.getPosition(partial);
        float yaw = e instanceof net.minecraft.world.entity.LivingEntity l ? Mth.rotLerp(partial, l.yBodyRotO, l.yBodyRot) : e.getViewYRot(partial);
        Vec3 ahead = Vec3.directionFromRotation(0, yaw);
        float r = g.radius() * p.swell;
        BATCH.onFloor(null);
        switch (g.at()) {
            case FEET -> {
                floor(pose, level, c, 0, feet, yaw, cam);
                float wall = g.wall() ? -Math.min(1.6F, r * 0.3F) : 0F;
                BATCH.circle(art, pose, r, p.t, p.grow, p.charge, yaw, wall, p.shatter, core, edge, p.bright);
                shock(pose, g.radius(), p, edge);
            }
            case OVERHEAD -> {
                Vec3 at = feet.add(0, e.getBbHeight() + g.height() + 0.05F * Mth.sin(p.t * 0.12F), 0).subtract(cam);
                pose.translate(at.x, at.y, at.z);
                pose.mulPose(Axis.XP.rotationDegrees(90F + g.tilt()));
                for (int i = 0; i < g.count(); i++) {
                    float size = r * (1F - 0.22F * i);
                    BATCH.circle(art, pose, size, i % 2 == 0 ? p.t : -p.t, Mth.clamp(p.grow * 1.4F - i * 0.2F, 0F, 1F), p.charge, yaw + 180F, 0F, p.shatter, core, edge, p.bright);
                    pose.translate(0, 0, -g.dist() * (0.6F + 0.4F * p.grow));
                }
            }
            case BACK, FRONT -> {
                boolean front = g.at() == EnemyGlyph.At.FRONT;
                Vec3 at = feet.add(0, e.getBbHeight() * 0.62 + g.height(), 0).add(ahead.scale(front ? e.getBbWidth() * 0.5 + 0.6 : -e.getBbWidth() * 0.5 - 0.35)).subtract(cam);
                pose.translate(at.x, at.y, at.z);
                pose.mulPose(Axis.YP.rotationDegrees(-yaw));
                pose.mulPose(Axis.XP.rotationDegrees((front ? e.getViewXRot(partial) : 0F) + g.tilt()));
                for (int i = 0; i < g.count(); i++) {
                    float recoil = p.out >= 0F ? Mth.sin(p.out * Mth.PI) * 0.5F * (i + 1) : 0F;
                    pose.pushPose();
                    pose.translate(0, 0, g.dist() * i * (front ? 1F : -1F) + recoil * (front ? 1F : 0F));
                    BATCH.circle(art, pose, r * (1F - 0.24F * i), i % 2 == 0 ? p.t : -p.t * 1.6F, Mth.clamp(p.grow * 1.5F - i * 0.25F, 0F, 1F), p.charge, 0F, 0F, p.shatter, core, edge, p.bright);
                    if (i == 0) shock(pose, g.radius(), p, edge);
                    pose.popPose();
                }
            }
            case FAN -> {
                Vec3 at = feet.add(0, e.getBbHeight() * 0.7 + g.height(), 0).add(ahead.scale(-e.getBbWidth() * 0.4)).subtract(cam);
                pose.translate(at.x, at.y, at.z);
                pose.mulPose(Axis.YP.rotationDegrees(-yaw));
                for (int i = 0; i < g.count(); i++) {
                    float a = (180F * (i + 0.5F) / g.count()) * Mth.DEG_TO_RAD, open = Mth.clamp(p.grow * (1.3F + g.count() * 0.12F) - i * 0.12F, 0F, 1F);
                    pose.pushPose();
                    pose.translate(Mth.cos(a) * g.dist(), Mth.sin(a) * g.dist() * 0.85F, -0.1F * i);
                    BATCH.sign(art, pose, r, 8F * Mth.sin(p.t * 0.1F + i), open, p.shatter, core, edge, p.bright);
                    pose.popPose();
                }
            }
            case ORBIT -> {
                Vec3 at = feet.add(0, e.getBbHeight() * 0.5 + g.height(), 0).subtract(cam);
                pose.translate(at.x, at.y, at.z);
                // They whirl faster as the blow comes nearer, and fly out when it falls.
                float whirl = p.t * 2.2F + p.charge * p.charge * 160F, far = g.dist() * (1F + (p.out > 0F ? p.out * 0.8F : 0F));
                for (int i = 0; i < g.count(); i++) {
                    pose.pushPose();
                    pose.mulPose(Axis.YP.rotationDegrees(whirl + 360F * i / g.count()));
                    pose.translate(0, 0.18F * Mth.sin(p.t * 0.15F + i * 1.7F), far);
                    BATCH.sign(art, pose, r, 0F, Mth.clamp(p.grow * 2F - i * 0.12F, 0F, 1F), p.shatter, core, edge, p.bright);
                    pose.popPose();
                }
            }
            case CAGE -> {
                Vec3 at = feet.add(0, e.getBbHeight() * 0.5 + g.height(), 0).subtract(cam);
                pose.translate(at.x, at.y, at.z);
                for (int i = 0; i < g.count(); i++) {
                    pose.pushPose();
                    pose.mulPose(Axis.YP.rotationDegrees(p.t * (i % 2 == 0 ? 3F : -2.4F) + i * 60F));
                    pose.mulPose(Axis.XP.rotationDegrees(90F + (i - (g.count() - 1) * 0.5F) * 48F));
                    float size = r * (1F + 0.1F * i);
                    BATCH.disc(art.outer(), pose, size, 0.7F, 1.07F, p.t * 2F, Mth.clamp(p.grow * 1.6F - i * 0.2F, 0F, 1F), p.shatter, edge, p.bright);
                    pose.popPose();
                }
            }
            case TARGET, ABOVE_TARGET -> {
                Vec3 at = target(level, c, partial);
                if (at == null) return;
                if (g.at() == EnemyGlyph.At.TARGET) {
                    floor(pose, level, c, 1, at, yaw, cam);
                    BATCH.circle(art, pose, r, p.t, p.grow, p.charge, yaw, g.wall() ? -r * 0.35F : 0F, p.shatter, core, edge, p.bright);
                    BATCH.disc(GlyphBatch.RING, pose, r * (1.7F - 0.7F * p.charge), 0.8F, 1.07F, 0F, 1F, p.shatter, core, p.bright * p.charge);
                } else {
                    float high = g.height();
                    Vec3 c0 = at.add(0, high, 0).subtract(cam);
                    pose.translate(c0.x, c0.y, c0.z);
                    pose.mulPose(Axis.XP.rotationDegrees(90F));
                    BATCH.circle(art, pose, r, p.t, p.grow, p.charge, yaw + 180F, 0F, p.shatter, core, edge, p.bright);
                    if (p.shatter <= 0F) BATCH.wall(GlyphBatch.CONE, pose, r * 1.25F, r * 0.8F, high, 0F, p.t, 2, 1F, edge, p.bright * p.grow * 0.35F);
                }
            }
            case TRAIL -> {
                Vec3 at = target(level, c, partial);
                Vec3 dir = at == null ? ahead : at.subtract(feet).multiply(1, 0, 1).normalize();
                for (int i = 0; i < g.count(); i++) {
                    float open = Mth.clamp(p.grow * 2.2F - i * (1.2F / g.count()), 0F, 1F);
                    if (open <= 0F) break;
                    Vec3 q = feet.add(dir.scale(e.getBbWidth() * 0.5 + g.dist() * (i + 1)));
                    pose.pushPose();
                    floor(pose, level, c, 0, q, yaw, cam);
                    BATCH.sign(art, pose, r, yaw, open, p.shatter, core, edge, p.bright);
                    pose.popPose();
                }
            }
            default -> { }
        }
    }

    /** The ring that runs out over the place when a circle lets go. */
    private static void shock(PoseStack pose, float radius, Phase p, int rgb) {
        if (p.out < 0F || p.out >= 1F) return;
        BATCH.disc(GlyphBatch.RING, pose, radius * (1F + 0.9F * p.out), 0.8F, 1.07F, 0F, 1F, 0F, rgb, (1F - p.out) * (0.4F + 0.6F * flash()));
    }

    private static @org.jetbrains.annotations.Nullable Vec3 target(ClientLevel level, ClientGlyphs.Cast c, float partial) {
        if (!c.locked() && c.end == 0) {
            Entity t = level.getEntity(c.m.target());
            if (t != null) c.target = t.getPosition(partial);
        }
        return c.target;
    }

    /** Lays the pose flat on the floor at {@code at}: local x and y are the world's x and z, local z points down. */
    private static void floor(PoseStack pose, ClientLevel level, ClientGlyphs.Cast c, int slot, Vec3 at, float yaw, Vec3 cam) {
        BlockPos spot = BlockPos.containing(at);
        if (!(c.floors[slot] instanceof Ground g) || !g.spot.equals(spot)) c.floors[slot] = new Ground(spot, footing(level, at));
        lay(pose, level, (Ground) c.floors[slot], at, cam);
    }

    private static void lay(PoseStack pose, ClientLevel level, Ground g, Vec3 at, Vec3 cam) {
        pose.translate(at.x - cam.x, g.y + 0.045 - cam.y, at.z - cam.z);
        pose.mulPose(Axis.XP.rotationDegrees(90F));
        BATCH.onFloor((x, y) -> g.at(level, at.x + x, at.z + y));
    }

    /** The floor under a point, even when whoever stands there has jumped. */
    private static double footing(Level level, Vec3 at) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 8; i++) {
            p.set(Mth.floor(at.x), Mth.floor(at.y + 0.3) - i, Mth.floor(at.z));
            VoxelShape s = level.getBlockState(p).getCollisionShape(level, p);
            if (!s.isEmpty()) return Math.min(at.y + 0.6, p.getY() + s.max(net.minecraft.core.Direction.Axis.Y));
        }
        return at.y;
    }

    // ---------------------------------------------------------------- circles that stand by themselves

    private static void standing(PoseStack pose, ClientLevel level, ClientGlyphs.Standing s, float partial, Vec3 cam) {
        WorldGlyphPacket m = s.m;
        GlyphBatch.Art art = GlyphBatch.art(m.style());
        float t = s.age + partial, total = Math.max(1, m.ticks()), k = Mth.clamp(t / total, 0F, 1F);
        float out = Mth.clamp((t - total) / ClientGlyphs.BURST_TICKS, 0F, 1F), r = m.radius();
        if (m.kind() == WorldGlyphPacket.PORTAL) {
            Vec3 d = m.facing(), at = m.at().subtract(cam);
            BATCH.onFloor(null);
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Axis.YP.rotation((float) Mth.atan2(d.x, d.z)));
            pose.mulPose(Axis.XP.rotation((float) -Mth.atan2(d.y, Math.hypot(d.x, d.z))));
            float open = Mth.clamp(t / 9F, 0F, 1F), kick = out > 0F ? 1F + 0.35F * Mth.sin(Math.min(1F, out * 2F) * Mth.PI) - out * 0.6F : 1F;
            float b = out > 0F ? (1F + flash() * Math.max(0F, 1F - out * 3F)) * (1F - out) : 0.7F + 0.3F * k;
            BATCH.circle(art, pose, r * kick, t, open, k, 0F, 0F, 0F, m.core(), m.edge(), b);
            // A second, smaller one behind it turns the other way, so it reads as a mouth and not a sticker.
            pose.translate(0, 0, -0.45F * open);
            BATCH.sign(art, pose, r * 0.55F * kick, -t * 3F, Mth.clamp(open * 1.5F - 0.5F, 0F, 1F), 0F, m.core(), m.edge(), b * 0.8F);
            return;
        }
        if (!(s.floor instanceof Ground)) s.floor = new Ground(BlockPos.containing(m.at()), footing(level, m.at()));
        lay(pose, level, (Ground) s.floor, m.at(), cam);
        if (m.kind() == WorldGlyphPacket.LANDING) {
            if (out > 0F) {
                BATCH.disc(GlyphBatch.RING, pose, r * (1F + out), 0.8F, 1.07F, 0F, 1F, 0F, m.edge(), 1F - out);
                return;
            }
            BATCH.sign(art, pose, r, t * 2F, Mth.clamp(t / 6F, 0F, 1F), 0F, m.core(), m.edge(), 0.45F + 0.5F * k);
            BATCH.disc(GlyphBatch.RING, pose, r * (2.4F - 1.3F * k), 0.8F, 1.07F, 0F, 1F, 0F, m.edge(), k);
            return;
        }
        float grow = Mth.clamp(t / Math.min(8F, total * 0.6F), 0F, 1F), b = out > 0F ? (1F + flash() * Math.max(0F, 1F - out * 2.5F)) * (1F - out) : 0.55F + 0.45F * k;
        if (r < 1.5F) BATCH.sign(art, pose, r * (1F + 0.2F * out), t * 1.5F, grow, 0F, m.core(), m.edge(), b);
        else BATCH.circle(art, pose, r * (1F + 0.15F * out), t, grow, k, 0F, 0F, 0F, m.core(), m.edge(), b);
        if (out <= 0F) BATCH.disc(GlyphBatch.RING, pose, r * k, 0.8F, 1.07F, 0F, 1F, 0F, m.core(), 0.8F * k);  // full when it reaches the rim
        else BATCH.wall(GlyphBatch.CONE, pose, r * 0.95F, r * 1.1F, -(1.2F + r * 1.3F) * Mth.sin(Math.min(1F, out * 1.6F + 0.2F) * Mth.HALF_PI), 0F, t * 4F, 2, 1F, m.edge(), (1F - out) * 0.8F);
    }
}
