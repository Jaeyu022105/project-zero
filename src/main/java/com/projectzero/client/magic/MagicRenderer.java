package com.projectzero.client.magic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import com.projectzero.config.ClientConfig;
import com.projectzero.magic.MagicElement;
import com.projectzero.network.CastStatePacket;
import com.projectzero.network.SpellFxPacket;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Draws magic as meshes after particles (MAGIC-COMBAT-PLAN §9): casting circles that draw themselves
 * in during the Opening, rotating rune rings, the element's geometry, Mage Circle halos, charge rings
 * that snap in per tier, the staff's ground circle from tier 2, collapse + shockwave on release,
 * flicker-and-shatter on backlash; beams, shockwave rings and blink streaks; Lattice Ward panels.
 * All textures are white masks tinted per element and drawn additively ({@code eyes}).
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class MagicRenderer {
    private MagicRenderer() {}

    private static final ResourceLocation OUTER = ProjectZero.id("textures/entity/magic/circle_outer.png");
    private static final ResourceLocation INNER = ProjectZero.id("textures/entity/magic/circle_inner.png");
    private static final ResourceLocation HALO = ProjectZero.id("textures/entity/magic/circle_halo.png");
    private static final ResourceLocation CHARGE = ProjectZero.id("textures/entity/magic/circle_charge.png");
    private static final ResourceLocation BEAM = ProjectZero.id("textures/entity/magic/beam.png");
    private static final ResourceLocation GLOW = ProjectZero.id("textures/entity/magic/glow.png");
    private static final ResourceLocation HEX = ProjectZero.id("textures/entity/magic/ward_hex.png");
    private static final ResourceLocation CRACK = ProjectZero.id("textures/entity/magic/ward_crack.png");
    private static final ResourceLocation[] GEO = new ResourceLocation[MagicElement.values().length];
    /** Each element's own outer and inner ring band (flames, ice crystals, lightning, thorns, wisps, vines, stone). */
    private static final ResourceLocation[] OUTER_EL = new ResourceLocation[MagicElement.values().length];
    private static final ResourceLocation[] INNER_EL = new ResourceLocation[MagicElement.values().length];
    /** High-res nested circle layers per element: [element][0 = 256 px, 1 = 512 px]. */
    private static final ResourceLocation[][] HD_OUTER = new ResourceLocation[MagicElement.values().length][2];
    private static final ResourceLocation[][] HD_BAND = new ResourceLocation[MagicElement.values().length][2];
    private static final ResourceLocation[][] HD_INNER = new ResourceLocation[MagicElement.values().length][2];
    private static final ResourceLocation[][] HD_SIGIL = new ResourceLocation[MagicElement.values().length][2];
    private static final ResourceLocation[] HD_SUB = new ResourceLocation[MagicElement.values().length];

    static {
        for (MagicElement e : MagicElement.values()) {
            GEO[e.ordinal()] = ProjectZero.id("textures/entity/magic/geo_" + e.id() + ".png");
            OUTER_EL[e.ordinal()] = ProjectZero.id("textures/entity/magic/circle_outer_" + e.id() + ".png");
            INNER_EL[e.ordinal()] = ProjectZero.id("textures/entity/magic/circle_inner_" + e.id() + ".png");
            for (int h = 0; h < 2; h++) {
                String tag = h == 1 ? "_hi" : "";
                HD_OUTER[e.ordinal()][h] = ProjectZero.id("textures/entity/magic/hd/outer_" + e.id() + tag + ".png");
                HD_BAND[e.ordinal()][h] = ProjectZero.id("textures/entity/magic/hd/band_" + e.id() + tag + ".png");
                HD_INNER[e.ordinal()][h] = ProjectZero.id("textures/entity/magic/hd/inner_" + e.id() + tag + ".png");
                HD_SIGIL[e.ordinal()][h] = ProjectZero.id("textures/entity/magic/hd/sigil_" + e.id() + tag + ".png");
            }
            HD_SUB[e.ordinal()] = ProjectZero.id("textures/entity/magic/hd/sub_" + e.id() + ".png");
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        if (Minecraft.getInstance().isPaused()) return;
        ClientCastCache.tick();
        ClientWardCache.tick();
        ClientMagicFx.tick();
        ElementFx.tickCircles();
        ElementFx.tickFx();
        ElementFx.tickWards();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientCastCache.clear();
        ClientWardCache.clear();
        ClientMagicFx.clear();
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (ClientCastCache.all().isEmpty() && ClientWardCache.all().isEmpty() && ClientMagicFx.active().isEmpty()) return;
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 cam = camera.getPosition();
        PoseStack pose = new PoseStack();
        pose.mulPose(event.getPoseStack());
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        for (var entry : ClientCastCache.all().entrySet()) {
            Entity e = mc.level.getEntity(entry.getKey());
            if (e == null) continue;
            if (e != mc.player && e instanceof net.minecraft.world.entity.player.Player
                    && !ClientConfig.OTHER_CASTERS_CIRCLES.get()) continue;
            pose.pushPose();
            circle(pose, buffers, mc, e, entry.getValue(), partial, cam);
            pose.popPose();
        }
        for (var entry : ClientWardCache.all().entrySet()) {
            Entity e = mc.level.getEntity(entry.getKey());
            if (e == null) continue;
            pose.pushPose();
            ward(pose, buffers, mc, e, entry.getValue(), partial, cam);
            pose.popPose();
        }
        for (ClientMagicFx.Fx fx : ClientMagicFx.active()) {
            pose.pushPose();
            switch (fx.m.kind()) {
                case SpellFxPacket.KIND_BEAM -> beam(pose, buffers, camera, fx, partial, cam, 1F);
                case SpellFxPacket.KIND_RING -> shockRing(pose, buffers, fx, partial, cam);
                case SpellFxPacket.KIND_BLINK -> beam(pose, buffers, camera, fx, partial, cam, 0.6F);
                case SpellFxPacket.KIND_ARC -> arc(pose, buffers, fx, partial, cam);
                case SpellFxPacket.KIND_SPIKE -> spike(pose, buffers, fx, partial, cam);
                case SpellFxPacket.KIND_SIGIL -> sigil(pose, buffers, fx, partial, cam);
                case SpellFxPacket.KIND_MIRROR -> mirror(pose, buffers, fx, partial, cam);
                case SpellFxPacket.KIND_SKY -> sky(pose, buffers, fx, partial, cam);
                case SpellFxPacket.KIND_METEOR -> meteor(pose, buffers, camera, fx, partial, cam);
                case SpellFxPacket.KIND_CONJURE -> conjure(pose, buffers, mc, camera, fx, partial, cam);
                case SpellFxPacket.KIND_DEBRIS -> debris(pose, buffers, mc, fx, partial, cam);
                case SpellFxPacket.KIND_LIFT -> lift(pose, buffers, mc, fx, partial, cam);
                case SpellFxPacket.KIND_DOME -> dome(pose, buffers, fx, partial, cam);
                case SpellFxPacket.KIND_LATTICE -> lattice(pose, buffers, fx, partial, cam);
                case SpellFxPacket.KIND_VOID -> VoidFxRenderer.render(pose, buffers, camera, fx, partial, cam);
                case SpellFxPacket.KIND_SPIRAL -> spiral(pose, buffers, mc, fx, partial, cam);
                default -> {}
            }
            pose.popPose();
        }
        for (ResourceLocation tex : new ResourceLocation[] {OUTER, INNER, HALO, CHARGE, BEAM, GLOW, HEX, CRACK}) {
            buffers.endBatch(RenderType.eyes(tex));
        }
        for (ResourceLocation tex : GEO) buffers.endBatch(RenderType.eyes(tex));
        for (ResourceLocation tex : OUTER_EL) buffers.endBatch(RenderType.eyes(tex));
        for (ResourceLocation tex : INNER_EL) buffers.endBatch(RenderType.eyes(tex));
        for (ResourceLocation[][] set : new ResourceLocation[][][] {HD_OUTER, HD_BAND, HD_INNER, HD_SIGIL}) {
            for (ResourceLocation[] pair : set) for (ResourceLocation tex : pair) buffers.endBatch(RenderType.eyes(tex));
        }
        for (ResourceLocation tex : HD_SUB) buffers.endBatch(RenderType.eyes(tex));
        VoidFxRenderer.endBatch(buffers);
        buffers.endBatch(); // debris blocks (solid and cutout block layers)
    }

    /**
     * A tumbling chunk of a broken block thrown out of a spell crater (MagicTerrain): the real block
     * model, shrunk, spinning on a random axis, falling under gravity and shrinking away at the end.
     * Client only; it never lands.
     */
    private static void debris(PoseStack pose, MultiBufferSource buffers, Minecraft mc, ClientMagicFx.Fx fx,
                               float partial, Vec3 cam) {
        SpellFxPacket m = fx.m;
        net.minecraft.world.level.block.state.BlockState st = net.minecraft.world.level.block.Block.stateById(m.extra());
        if (st.isAir() || st.getRenderShape() != net.minecraft.world.level.block.RenderShape.MODEL) return;
        float t = fx.age + partial;
        double g = 0.045;
        double x = m.x0() + m.x1() * t, y = m.y0() + m.y1() * t - 0.5 * g * t * t, z = m.z0() + m.z1() * t;
        float shrink = Mth.clamp((m.ticks() - t) / 8F, 0F, 1F);
        float s = m.width() * shrink;
        if (s <= 0.01F) return;
        java.util.Random seed = new java.util.Random(fx.hashCode());
        org.joml.Vector3f axis = new org.joml.Vector3f(seed.nextFloat() - 0.5F, seed.nextFloat() - 0.5F, seed.nextFloat() - 0.5F);
        if (axis.lengthSquared() < 1.0E-4F) axis.set(0, 1, 0);
        axis.normalize();
        float spin = (8F + seed.nextFloat() * 14F) * t;
        int light = net.minecraft.client.renderer.LevelRenderer.getLightColor(mc.level, net.minecraft.core.BlockPos.containing(x, y, z));
        pose.translate(x - cam.x, y - cam.y, z - cam.z);
        pose.mulPose(new org.joml.Quaternionf().rotateAxis(spin * Mth.DEG_TO_RAD, axis));
        pose.scale(s, s, s);
        pose.translate(-0.5F, -0.5F, -0.5F);
        mc.getBlockRenderer().renderSingleBlock(st, pose, buffers, light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
    }

    /** A chunk of ground an ultimate's wind-up tears loose: eases up to hover, turning slowly and bobbing. */
    private static void lift(PoseStack pose, MultiBufferSource buffers, Minecraft mc, ClientMagicFx.Fx fx,
                             float partial, Vec3 cam) {
        SpellFxPacket m = fx.m;
        net.minecraft.world.level.block.state.BlockState st = net.minecraft.world.level.block.Block.stateById(m.extra());
        if (st.isAir() || st.getRenderShape() != net.minecraft.world.level.block.RenderShape.MODEL) return;
        float t = fx.age + partial;
        float k = Mth.clamp(t / Math.max(1, m.rgb()), 0F, 1F);
        float e = 1F - (1F - k) * (1F - k) * (1F - k); // ease out
        java.util.Random seed = new java.util.Random(fx.hashCode());
        float bob = k >= 1F ? 0.25F * Mth.sin(t * 0.15F + seed.nextFloat() * 6F) : 0F;
        double x = Mth.lerp(e, m.x0(), m.x1()), y = Mth.lerp(e, m.y0(), m.y1()) + bob, z = Mth.lerp(e, m.z0(), m.z1());
        float s = m.width() * Mth.clamp(t / 6F, 0.3F, 1F);
        org.joml.Vector3f axis = new org.joml.Vector3f(seed.nextFloat() - 0.5F, seed.nextFloat() - 0.5F, seed.nextFloat() - 0.5F);
        if (axis.lengthSquared() < 1.0E-4F) axis.set(0, 1, 0);
        axis.normalize();
        float spin = (1.5F + seed.nextFloat() * 3F) * t * e;
        int light = net.minecraft.client.renderer.LevelRenderer.getLightColor(mc.level, net.minecraft.core.BlockPos.containing(x, y, z));
        pose.translate(x - cam.x, y - cam.y, z - cam.z);
        pose.mulPose(new org.joml.Quaternionf().rotateAxis(spin * Mth.DEG_TO_RAD, axis));
        pose.scale(s, s, s);
        pose.translate(-0.5F, -0.5F, -0.5F);
        mc.getBlockRenderer().renderSingleBlock(st, pose, buffers, light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
    }

    /**
     * A block ripped loose by a singularity: it spirals in, faster as it closes, to a tight orbit round the core,
     * tumbling and shrinking a little (God Wand's eaten blocks).
     */
    private static void spiral(PoseStack pose, MultiBufferSource buffers, Minecraft mc, ClientMagicFx.Fx fx,
                               float partial, Vec3 cam) {
        SpellFxPacket m = fx.m;
        net.minecraft.world.level.block.state.BlockState st = net.minecraft.world.level.block.Block.stateById(m.extra());
        if (st.isAir() || st.getRenderShape() != net.minecraft.world.level.block.RenderShape.MODEL) return;
        float t = fx.age + partial;
        float k = Mth.clamp(t / Math.max(1, m.rgb()), 0F, 1F);
        float e = k * k * (3F - 2F * k);
        java.util.Random seed = new java.util.Random(fx.hashCode());
        double ox = m.x0() - m.x1(), oy = m.y0() - m.y1(), oz = m.z0() - m.z1();
        double r0 = Math.sqrt(ox * ox + oz * oz);
        double a0 = Math.atan2(oz, ox);
        double orbit = 1.5 + seed.nextFloat() * 2.5;
        double rr = Mth.lerp(e, r0, orbit);
        double ang = a0 + t * (0.05 + 0.25 * e) * (seed.nextBoolean() ? 1 : -1);
        double y = m.y1() + Mth.lerp(e, oy, (seed.nextFloat() - 0.5) * orbit * 0.8) + (k >= 1F ? 0.3 * Math.sin(t * 0.2 + seed.nextFloat() * 6) : 0);
        double x = m.x1() + Math.cos(ang) * rr, z = m.z1() + Math.sin(ang) * rr;
        float s = m.width() * Mth.clamp(t / 5F, 0.3F, 1F) * (1F - 0.35F * e);
        org.joml.Vector3f axis = new org.joml.Vector3f(seed.nextFloat() - 0.5F, seed.nextFloat() - 0.5F, seed.nextFloat() - 0.5F);
        if (axis.lengthSquared() < 1.0E-4F) axis.set(0, 1, 0);
        axis.normalize();
        float spin = (4F + seed.nextFloat() * 8F) * t;
        int light = net.minecraft.client.renderer.LevelRenderer.getLightColor(mc.level, net.minecraft.core.BlockPos.containing(x, y, z));
        pose.translate(x - cam.x, y - cam.y, z - cam.z);
        pose.mulPose(new org.joml.Quaternionf().rotateAxis(spin * Mth.DEG_TO_RAD, axis));
        pose.scale(s, s, s);
        pose.translate(-0.5F, -0.5F, -0.5F);
        mc.getBlockRenderer().renderSingleBlock(st, pose, buffers, Math.max(light, 0xB000B0), net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
    }

    private static ResourceLocation outer(MagicElement el) {
        return OUTER_EL[el.ordinal()];
    }

    private static ResourceLocation inner(MagicElement el) {
        return INNER_EL[el.ordinal()];
    }

    /**
     * How each element's circle moves (owner, 2026-12-06: every element its own circle). Sun spins fast;
     * Frost and Geomancy tick round in steps like gears of ice and stone; Storm jerks; Hex runs backwards;
     * Soul and Blight drift slowly.
     */
    private static float elementSpin(MagicElement el, float spin) {
        return switch (el) {
            case SUN -> spin * 1.3F;
            case FROST -> (float) Math.floor(spin * 0.6F / 15F) * 15F;
            case GEOMANCY -> (float) Math.floor(spin * 0.4F / 30F) * 30F;
            case STORM -> spin * 1.1F + (Mth.sin(spin * 7.3F) > 0.92F ? 12F : 0F);
            case HEX -> -spin * 0.9F;
            case SOUL -> spin * 0.5F + 8F * Mth.sin(spin * 0.05F);
            case BLIGHT -> spin * 0.35F;
            default -> spin;
        };
    }

    /** Brightness wobble: fire flickers, lightning flashes, a soul circle breathes, hex pulses like a heartbeat. */
    private static float elementBright(MagicElement el, float t) {
        return switch (el) {
            case SUN -> 0.85F + 0.15F * Mth.sin(t * 1.7F) * Mth.sin(t * 0.63F);
            case STORM -> ((int) t % 11 == 0) ? 1.35F : 0.85F + 0.1F * Mth.sin(t * 3.1F);
            case SOUL -> 0.8F + 0.2F * Mth.sin(t * 0.12F);
            case HEX -> 0.85F + 0.25F * Math.max(0F, Mth.sin(t * 0.4F)) * Math.max(0F, Mth.sin(t * 0.4F));
            default -> 1F;
        };
    }

    /** A soul circle swells and shrinks a little as it breathes. */
    private static float elementScale(MagicElement el, float t) {
        return el == MagicElement.SOUL ? 1F + 0.04F * Mth.sin(t * 0.12F) : 1F;
    }

    // ---- casting circles (§9b) ----

    private static void circle(PoseStack pose, MultiBufferSource buffers, Minecraft mc, Entity e,
                               ClientCastCache.Cast c, float partial, Vec3 cam) {
        if (c.tap) return; // a left-click tap shows only its conjured circles
        MagicElement el = MagicElement.byId(c.element);
        boolean firstPerson = e == mc.player && mc.options.getCameraType().isFirstPerson();
        boolean staff = c.staff();
        float yaw = e.getViewYRot(partial), pitch = e.getViewXRot(partial);
        float t = (c.age + partial);

        // Life of the circle: drawing in, live, or ending.
        float draw = c.phase == CastStatePacket.PHASE_OPENING
                ? Mth.clamp((c.phaseAge + partial) / c.windup, 0F, 1F) : 1F;
        // A tap that became a hold: the circle draws in quickly from the moment it turned.
        if (c.fromTap && c.phase == CastStatePacket.PHASE_CHARGING) draw = Mth.clamp((c.phaseAge + partial) / 4F, 0F, 1F);
        float scale = 1F, bright = 1F, shock = -1F;
        if (c.ending()) {
            float k = Mth.clamp((c.endAge + partial) / ClientCastCache.END_TICKS, 0F, 1F);
            switch (c.endPhase) {
                case CastStatePacket.PHASE_RELEASE -> {
                    // Collapse into the cast point, with a shockwave ring thrown outward (§9b).
                    float col = Mth.clamp((c.endAge + partial) / 4F, 0F, 1F);
                    scale = 1F - col * col;
                    bright = 1F + (FLASHES() ? 0.6F : 0F) * (1F - col);
                    shock = k;
                }
                case CastStatePacket.PHASE_BACKLASH -> {
                    // Flicker, then shatter outward.
                    bright = ((c.endAge * 7) % 3 == 0 ? 1.1F : 0.25F) * (1F - k);
                    scale = 1F + 0.35F * k;
                }
                default -> bright = 1F - k;
            }
            draw = Math.max(draw, 1F);
            if (bright <= 0.01F && shock < 0) return;
        }

        // Where the circle hangs (§9b): in front of the casting hand; first person pushed out and scaled.
        Vec3 eye = e.getEyePosition(partial);
        Vec3 look = Vec3.directionFromRotation(pitch, yaw);
        double dist = circleDistance(firstPerson, staff, c.circle);
        Vec3 at = eye.add(look.scale(dist)).add(0, firstPerson ? -0.12 : -0.2, 0).subtract(cam);
        float radius = c.circle * scale * (firstPerson ? 0.8F : 1F);
        // Pressure (the last charge tier, held): the circle tightens and shakes before it lets go.
        boolean pressure = !c.ending() && c.phase == CastStatePacket.PHASE_CHARGING && c.maxTier >= 2 && c.tier >= c.maxTier;
        if (pressure) {
            float p = Mth.clamp((c.tierAge + partial) / 10F, 0F, 1F);
            radius *= 1F - 0.1F * p;
            java.util.Random shake = new java.util.Random(c.age * 31L + e.getId());
            float amp = 0.03F * p * (1F + c.circle * 0.2F);
            at = at.add((shake.nextFloat() - 0.5F) * amp, (shake.nextFloat() - 0.5F) * amp, (shake.nextFloat() - 0.5F) * amp);
        }
        // Never hidden by the ground: a big circle rises until its lowest point clears the caster's feet.
        double lowest = at.y - radius * Math.cos(Math.toRadians(pitch));
        double feetY = e.getPosition(partial).y - cam.y + 0.08;
        if (lowest < feetY) at = at.add(0, feetY - lowest, 0);
        float fp = firstPerson ? 0.6F : 1F; // keep the centre readable when it fills the view

        // Staff ground circle from tier 2 (§9b).
        if (staff && c.tier >= 2 && (c.phase == CastStatePacket.PHASE_CHARGING || c.ending())) {
            pose.pushPose();
            Vec3 feet = e.getPosition(partial).subtract(cam);
            pose.translate(feet.x, feet.y + 0.03, feet.z);
            pose.mulPose(Axis.XP.rotationDegrees(90F));
            float gr = (c.circle * 1.6F + 0.15F * c.tier) * scale;
            float gb = bright * (0.5F + 0.1F * c.tier);
            nested(pose, buffers, el, gr, elementSpin(el, t * 0.6F), 1F, gb, t, 1F);
            pose.popPose();
        }

        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.mulPose(Axis.XP.rotationDegrees(pitch));

        if (shock >= 0F) {
            float sr = c.circle * (1F + shock * 2.2F) * (firstPerson ? 0.8F : 1F);
            float sb = (1F - shock) * (1F - shock) * 0.9F;
            ring(pose, buffers.getBuffer(RenderType.eyes(HALO)), sr * 0.9F, sr, 0F, 1F, 48, 6, el.edge, sb);
        }
        if (radius > 0.01F && bright > 0.01F) {
            float pulse = 0.9F + 0.1F * Mth.sin(t * 0.35F);
            float b = bright * pulse * elementBright(el, t);
            float spin = elementSpin(el, t * (staff ? 1.6F : 2.4F));
            radius *= elementScale(el, t);
            nested(pose, buffers, el, radius, spin, draw, b, t, fp);
            // Mage Circle halos: one thin ring per Circle past the first (§9b, §12b).
            int halos = Math.min(3, Math.max(0, c.rank - 1));
            for (int k = 0; k < halos && draw >= 1F; k++) {
                float hr = radius * (1.08F + 0.07F * k);
                ring(pose, buffers.getBuffer(RenderType.eyes(HALO)), hr - 0.025F, hr + 0.025F, 0F, 1F, 48, 6,
                        el.core, b * 0.6F);
            }
            // Upgrade tiers II-V (§10f): a thin counter-spinning rune band inside the geometry per tier,
            // and from tier IV a second dotted outer band.
            int up = c.upgrade() - 1;
            for (int k = 0; k < up && draw >= 1F; k++) {
                float ur = radius * (0.36F - 0.06F * k);
                ring(pose, buffers.getBuffer(RenderType.eyes(INNER)), ur - 0.02F, ur, spin * (k % 2 == 0 ? -2.2F : 1.8F), 1F,
                        32, 4, k >= 2 ? el.core : el.edge, b * 0.7F);
            }
            if (up >= 3 && draw >= 1F) {
                ring(pose, buffers.getBuffer(RenderType.eyes(OUTER)), radius * 1.3F, radius * 1.36F, -spin * 0.7F, 1F,
                        64, 16, el.edge, b * 0.45F);
            }
            // Charge rings stack forward along the cast axis and snap in per tier (§3c).
            for (int k = 1; k <= c.tier; k++) {
                boolean fresh = k == c.tier && c.tierAge < 4;
                float snap = fresh ? 1F + 0.5F * (1F - c.tierAge / 4F) : 1F;
                float cr = radius * (0.62F + 0.1F * k) * (fresh ? 1F + 0.25F * (1F - c.tierAge / 4F) : 1F);
                pose.pushPose();
                pose.translate(0, 0, 0.14F * k * (staff ? 1.3F : 1F));
                ring(pose, buffers.getBuffer(RenderType.eyes(CHARGE)), cr - 0.05F, cr, spin * (k % 2 == 0 ? -2F : 2F), 1F,
                        48, 6, k == c.maxTier ? el.core : el.edge, b * 0.8F * snap);
                pose.popPose();
            }
        }
        pose.popPose();
    }

    // ---- Lattice Ward (§9e) ----

    private static void ward(PoseStack pose, MultiBufferSource buffers, Minecraft mc, Entity e,
                             ClientWardCache.Ward w, float partial, Vec3 cam) {
        int n = w.hp.length;
        if (n == 0) return;
        MagicElement el = MagicElement.byId(w.element);
        boolean firstPerson = e == mc.player && mc.options.getCameraType().isFirstPerson();
        float fade = w.active ? 1F : 1F - Mth.clamp((w.dropAge + partial) / ClientWardCache.FADE_TICKS, 0F, 1F);
        float unfold = w.active ? Mth.clamp((w.age + partial) / 4F, 0F, 1F) : 1F;
        float perfect = w.perfectAge < 6 ? (1F - (w.perfectAge + partial) / 6F) * (FLASHES() ? 1F : 0.35F) : 0F;
        float base = (firstPerson ? 0.45F : 0.75F) * fade * elementBright(el, w.age + partial);

        Vec3 feet = e.getPosition(partial).subtract(cam);
        pose.translate(feet.x, feet.y, feet.z);
        pose.mulPose(Axis.YP.rotationDegrees(-e.getViewYRot(partial)));

        float radius = (n > 3 ? 1.25F : 1.0F) * (1F + 0.08F * perfect);
        float step = (float) (com.projectzero.magic.MagicRules.WARD_ARC_DEGREES / n);
        float half = (float) (com.projectzero.magic.MagicRules.WARD_ARC_DEGREES / 2.0);
        float bottom = 0.05F, top = e.getBbHeight() + 0.15F;
        float mid = (n - 1) / 2F;
        for (int i = 0; i < n; i++) {
            float spread = Math.abs(i - mid) / ((n + 1) / 2F);
            if (spread > unfold) continue;
            float hp = w.hp[i];
            boolean shattering = hp <= 0F && w.shatter[i] < 6;
            if (hp <= 0F && !shattering) continue;
            float r = radius + (shattering ? (w.shatter[i] + partial) * 0.12F : 0F);
            float k = shattering ? base * (1F - (w.shatter[i] + partial) / 6F) * 1.4F
                    : base * (0.35F + 0.45F * hp);
            if (w.flash[i] < 4) k += (FLASHES() ? 0.8F : 0.3F) * (1F - (w.flash[i] + partial) / 4F) * fade;
            k += perfect * 0.9F * fade;
            // Panel i spans its slice of the arc: negative angles are on the caster's left (local +X).
            float a0 = (-half + i * step + 1.2F) * Mth.DEG_TO_RAD, a1 = (-half + (i + 1) * step - 1.2F) * Mth.DEG_TO_RAD;
            float x0 = -Mth.sin(a0) * r, z0 = Mth.cos(a0) * r, x1 = -Mth.sin(a1) * r, z1 = Mth.cos(a1) * r;
            int rgb = perfect > 0.5F ? el.core : el.edge;
            panel(pose, buffers.getBuffer(RenderType.eyes(HEX)), x0, z0, x1, z1, bottom, top, rgb, k);
            if (hp < 0.99F && !shattering) {
                panel(pose, buffers.getBuffer(RenderType.eyes(CRACK)), x0 * 0.99F, z0 * 0.99F, x1 * 0.99F, z1 * 0.99F,
                        bottom, top, el.core, (1F - hp) * base * 1.2F);
            }
        }
        if (w.domeAge < DOME_TICKS) {
            float angle = (-half + (Math.min(w.domePanel, n - 1) + 0.5F) * step) * Mth.DEG_TO_RAD;
            dome(pose, buffers.getBuffer(RenderType.eyes(HEX)), angle, e.getBbHeight() * 0.6F, radius * 1.12F,
                    w.domeAge + partial, w.domePierced, el, firstPerson ? 0.4F : 0.85F);
        }
    }

    private static final int DOME_TICKS = 11;

    /**
     * The shell answering a blow: a curved patch of hex tiles that snaps out from the point of impact, brightest at
     * its running edge, then fades. A blow that got through leaves a dark hole in the middle.
     */
    private static void dome(PoseStack pose, VertexConsumer vc, float yaw, float cy, float r, float t, boolean pierced,
                             MagicElement el, float strength) {
        PoseStack.Pose p = pose.last();
        float snap = 1F - (float) Math.pow(1F - Mth.clamp(t / 4F, 0F, 1F), 3);
        float reach = 0.25F + 0.95F * snap;
        float fade = 1F - Mth.clamp((t - 3F) / (DOME_TICKS - 3F), 0F, 1F);
        float flash = (FLASHES() ? 1F : 0.4F) * strength;
        final int cells = 8;
        final float span = 1.2F, cell = 2F * span / cells;
        float rr = r * (1F + 0.06F * snap);
        for (int i = 0; i < cells; i++) {
            for (int j = 0; j < cells; j++) {
                float a = -span + (i + 0.5F) * cell, b = -span + (j + 0.5F) * cell;
                float d = Mth.sqrt(a * a + b * b);
                if (d > reach || pierced && d < 0.3F * snap) continue;
                float edge = Math.max(0F, 1F - Math.abs(reach - d) * 2.6F);
                float k = (0.30F + 0.9F * edge) * fade * flash;
                if (k < 0.02F) continue;
                int rgb = pierced && d < 0.55F ? 0xFF8A6A : edge > 0.6F ? el.core : el.edge;
                float cr = ((rgb >> 16) & 0xFF) / 255F * k, cg = ((rgb >> 8) & 0xFF) / 255F * k, cb = (rgb & 0xFF) / 255F * k;
                float[][] q = new float[4][];
                for (int c = 0; c < 4; c++) {
                    float ca = yaw + a + (c == 0 || c == 3 ? -0.5F : 0.5F) * cell;
                    float pitch = (b + (c < 2 ? -0.5F : 0.5F) * cell) * 0.85F;
                    q[c] = new float[] {-Mth.sin(ca) * Mth.cos(pitch) * rr, cy + Mth.sin(pitch) * rr,
                            Mth.cos(ca) * Mth.cos(pitch) * rr, c == 0 || c == 3 ? 0 : 1, c < 2 ? 1 : 0};
                }
                for (float[] c : q) vertex(vc, p, c[0], c[1], c[2], c[3], c[4], cr, cg, cb, 0, 0, 1);
                for (int c = 3; c >= 0; c--) vertex(vc, p, q[c][0], q[c][1], q[c][2], q[c][3], q[c][4], cr, cg, cb, 0, 0, -1);
            }
        }
    }

    /** A vertical panel from (x0,z0) to (x1,z1), hex-tiled up its height (textures clamp: one tile per quad). */
    private static void panel(PoseStack pose, VertexConsumer vc, float x0, float z0, float x1, float z1,
                              float bottom, float top, int rgb, float k) {
        if (k <= 0.01F) return;
        PoseStack.Pose p = pose.last();
        float w = Mth.sqrt((x1 - x0) * (x1 - x0) + (z1 - z0) * (z1 - z0));
        int tiles = Math.max(1, Math.round((top - bottom) / Math.max(0.2F, w)));
        float h = (top - bottom) / tiles;
        float r = ((rgb >> 16) & 0xFF) / 255F * k, g = ((rgb >> 8) & 0xFF) / 255F * k, b = (rgb & 0xFF) / 255F * k;
        for (int t = 0; t < tiles; t++) {
            float y0 = bottom + t * h, y1 = y0 + h;
            float[][] q = {{x0, y0, z0, 0, 1}, {x1, y0, z1, 1, 1}, {x1, y1, z1, 1, 0}, {x0, y1, z0, 0, 0}};
            for (float[] c : q) vertex(vc, p, c[0], c[1], c[2], c[3], c[4], r, g, b, 0, 0, 1);
            for (int j = 3; j >= 0; j--) { float[] c = q[j]; vertex(vc, p, c[0], c[1], c[2], c[3], c[4], r, g, b, 0, 0, -1); }
        }
    }

    // ---- one-off meshes ----

    /** A camera-facing beam (Piercing Ray, blink streak) that thins out over its life, with glow caps. */
    private static void beam(PoseStack pose, MultiBufferSource buffers, Camera camera, ClientMagicFx.Fx fx,
                             float partial, Vec3 cam, float strength) {
        SpellFxPacket m = fx.m;
        float life = fx.progress(partial);
        Vec3 a = new Vec3(m.x0(), m.y0(), m.z0()).subtract(cam), b = new Vec3(m.x1(), m.y1(), m.z1()).subtract(cam);
        Vec3 dir = b.subtract(a);
        double len = dir.length();
        if (len < 1.0E-3) return;
        Vec3 mid = a.add(b).scale(0.5);
        Vec3 side = dir.cross(mid.scale(-1));
        if (side.lengthSqr() < 1.0E-6) side = dir.cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < 1.0E-6) side = new Vec3(1, 0, 0);
        float fade = (1F - life);
        float width = m.width() * VS * (0.35F + 0.65F * fade * fade) * (1F + 0.15F * m.extra());
        Vec3 s = side.normalize().scale(width / 2);
        float k = fade * strength * (0.8F + 0.1F * m.extra());
        int rgb = m.rgb();
        VertexConsumer vc = buffers.getBuffer(RenderType.eyes(BEAM));
        PoseStack.Pose p = pose.last();
        int segs = Math.max(1, (int) Math.ceil(len / 1.5));
        float cr = ((rgb >> 16) & 0xFF) / 255F * k, cg = ((rgb >> 8) & 0xFF) / 255F * k, cb = (rgb & 0xFF) / 255F * k;
        for (int i = 0; i < segs; i++) {
            Vec3 p0 = a.add(dir.scale(i / (double) segs)), p1 = a.add(dir.scale((i + 1) / (double) segs));
            float u0 = 0F, u1 = 1F;
            Vec3[] q = {p0.add(s), p1.add(s), p1.subtract(s), p0.subtract(s)};
            float[][] uv = {{u0, 0}, {u1, 0}, {u1, 1}, {u0, 1}};
            for (int j = 0; j < 4; j++) vertex(vc, p, (float) q[j].x, (float) q[j].y, (float) q[j].z, uv[j][0], uv[j][1], cr, cg, cb, 0, 1, 0);
            for (int j = 3; j >= 0; j--) vertex(vc, p, (float) q[j].x, (float) q[j].y, (float) q[j].z, uv[j][0], uv[j][1], cr, cg, cb, 0, -1, 0);
        }
        // White-hot core: a narrower pass in white.
        Vec3 sc = s.scale(0.35);
        float wk = k * 0.8F;
        for (int i = 0; i < segs; i++) {
            Vec3 p0 = a.add(dir.scale(i / (double) segs)), p1 = a.add(dir.scale((i + 1) / (double) segs));
            Vec3[] q = {p0.add(sc), p1.add(sc), p1.subtract(sc), p0.subtract(sc)};
            float[][] uv = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
            for (int j = 0; j < 4; j++) vertex(vc, p, (float) q[j].x, (float) q[j].y, (float) q[j].z, uv[j][0], uv[j][1], wk, wk, wk, 0, 1, 0);
            for (int j = 3; j >= 0; j--) vertex(vc, p, (float) q[j].x, (float) q[j].y, (float) q[j].z, uv[j][0], uv[j][1], wk, wk, wk, 0, -1, 0);
        }
        beamDeco(pose, vc, ElementFx.byColor(rgb), a, b, width, k, fx.age + partial,
                (long) (m.x0() * 977 + m.z1() * 131 + m.y1() * 17));
        // Glow caps at both ends, facing the camera.
        if (!FLASHES()) return;
        VertexConsumer glow = buffers.getBuffer(RenderType.eyes(GLOW));
        for (Vec3 end : new Vec3[] {a, b}) {
            pose.pushPose();
            pose.translate(end.x, end.y, end.z);
            pose.mulPose(camera.rotation());
            quad(pose, glow, width * 1.4F, rgb, k);
            pose.popPose();
        }
    }

    /** A flat shockwave ring on the ground that expands and thins (Repulse, impacts). */
    private static void shockRing(PoseStack pose, MultiBufferSource buffers, ClientMagicFx.Fx fx, float partial, Vec3 cam) {
        SpellFxPacket m = fx.m;
        float life = fx.progress(partial);
        float ease = 1F - (1F - life) * (1F - life);
        float r = Mth.lerp(ease, m.extra() / 100F, m.width());
        float thick = (0.45F * (1F - life) + 0.05F) * VS;
        pose.translate(m.x0() - cam.x, m.y0() - cam.y + 0.05, m.z0() - cam.z);
        pose.mulPose(Axis.XP.rotationDegrees(90F));
        ring(pose, buffers.getBuffer(RenderType.eyes(HALO)), Math.max(0F, r - thick), r, 0F, 1F, 64, 8, m.rgb(),
                (1F - life) * 0.9F);
        ring(pose, buffers.getBuffer(RenderType.eyes(inner(ElementFx.byColor(m.rgb())))), Math.max(0F, r * 0.92F - 0.12F), r * 0.92F,
                life * 40F, 1F, 64, 8, m.rgb(), (1F - life) * 0.6F);
    }

    /**
     * Ultimate sky circle (§6n, §9g): rune rings the size of the ultimate hang overhead, counter-
     * rotating, with the element geometry in the middle. Fades in over 10 ticks and out over 15.
     */
    private static void sky(PoseStack pose, MultiBufferSource buffers, ClientMagicFx.Fx fx, float partial, Vec3 cam) {
        SpellFxPacket m = fx.m;
        float t = fx.age + partial;
        int total = Math.max(1, m.ticks());
        float k = Math.min(1F, t / 10F) * Math.min(1F, (total - t) / 15F);
        if (k <= 0.01F) return;
        float r = m.width();
        int rgb = m.rgb();
        pose.translate(m.x0() - cam.x, m.y0() - cam.y, m.z0() - cam.z);
        pose.mulPose(Axis.XP.rotationDegrees(90F));
        MagicElement el = MagicElement.byId(m.extra());
        k *= elementBright(el, t);
        nested(pose, buffers, el, r, elementSpin(el, t * 0.6F), 1F, k, t, 1F);
    }

    /** A meteor: a burning head with a long tail, falling from the sky ring to its landing point. */
    private static void meteor(PoseStack pose, MultiBufferSource buffers, Camera camera, ClientMagicFx.Fx fx, float partial, Vec3 cam) {
        SpellFxPacket m = fx.m;
        float life = fx.progress(partial);
        Vec3 a = new Vec3(m.x0(), m.y0(), m.z0()).subtract(cam), b = new Vec3(m.x1(), m.y1(), m.z1()).subtract(cam);
        float ease = life * life; // speeds up as it falls
        Vec3 head = a.add(b.subtract(a).scale(ease));
        Vec3 tail = a.add(b.subtract(a).scale(Math.max(0F, ease - 0.35F)));
        float w = m.width();
        strip(pose, buffers.getBuffer(RenderType.eyes(BEAM)), tail, head, w * 1.6F, m.rgb(), 0.9F);
        strip(pose, buffers.getBuffer(RenderType.eyes(BEAM)), tail.add(head.subtract(tail).scale(0.5)), head, w * 0.6F, 0xFFFFFF, 0.8F);
        pose.pushPose();
        pose.translate(head.x, head.y, head.z);
        pose.mulPose(camera.rotation());
        quad(pose, buffers.getBuffer(RenderType.eyes(GLOW)), w * 2.2F, m.rgb(), 1F);
        quad(pose, buffers.getBuffer(RenderType.eyes(GLOW)), w * 1.0F, 0xFFFFFF, 1F);
        pose.popPose();
    }

    /** Mirror Ward (§5d): a flat silver pane of hex tiles that flashes in and thins out over its second. */
    private static void mirror(PoseStack pose, MultiBufferSource buffers, ClientMagicFx.Fx fx, float partial, Vec3 cam) {
        SpellFxPacket m = fx.m;
        float life = fx.progress(partial);
        float k = life < 0.15F ? life / 0.15F : 1F - (life - 0.15F) / 0.85F * 0.7F;
        float half = m.width();
        pose.translate(m.x0() - cam.x, m.y0() - cam.y, m.z0() - cam.z);
        pose.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(Math.atan2(m.x1(), m.z1()))));
        panel(pose, buffers.getBuffer(RenderType.eyes(HEX)), -half, 0F, half, 0F, -half, half, m.rgb(), k * 0.8F);
        quad(pose, buffers.getBuffer(RenderType.eyes(GLOW)), half * 1.1F, m.rgb(), k * 0.35F);
    }

    /**
     * A tether between two points, shaped by its element (owner, 2026-12-06): Storm is jagged lightning
     * that re-rolls every tick (§9d); Sun a flame whip; Frost a straight ice line strung with crystals;
     * Hex a sagging chain of links; Soul a slow wave; Blight a twisting vine with thorns; Geomancy a thick
     * rough cord of stone; Arcane a clean thread with turning rune beads.
     */
    private static void arc(PoseStack pose, MultiBufferSource buffers, ClientMagicFx.Fx fx, float partial, Vec3 cam) {
        SpellFxPacket m = fx.m;
        float life = fx.progress(partial);
        float t = fx.age + partial;
        Vec3 a = new Vec3(m.x0(), m.y0(), m.z0()).subtract(cam), b = new Vec3(m.x1(), m.y1(), m.z1()).subtract(cam);
        Vec3 dir = b.subtract(a);
        double len = dir.length();
        if (len < 1.0E-3) return;
        MagicElement el = ElementFx.byColor(m.rgb());
        int segs = Math.max(3, (int) Math.ceil(len / (el == MagicElement.STORM ? 0.7 : 0.3)));
        java.util.Random rnd = new java.util.Random(fx.age * 31L + (long) (m.x0() * 977 + m.z1() * 131));
        Vec3 side = dir.cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < 1.0E-6) side = new Vec3(1, 0, 0);
        side = side.normalize();
        Vec3 up = side.cross(dir).normalize();
        double jag = switch (el) {
            case STORM -> Math.min(0.5, len * 0.08);
            case GEOMANCY -> Math.min(0.08, len * 0.02);
            default -> 0.0;
        };
        Vec3[] pts = new Vec3[segs + 1];
        for (int i = 0; i <= segs; i++) {
            double f = i / (double) segs, env = Math.sin(Math.PI * f);
            Vec3 p = a.add(dir.scale(f));
            switch (el) {
                case SUN -> p = p.add(side.scale(Math.sin(f * len * 1.8 - t * 0.9) * 0.25 * env)).add(up.scale(Math.cos(f * len * 2.6 - t * 1.3) * 0.12 * env));
                case HEX -> p = p.add(0, -env * Math.min(1.2, len * 0.12), 0);
                case SOUL -> p = p.add(up.scale(Math.sin(f * len * 1.1 - t * 0.3) * 0.35 * env));
                case BLIGHT -> p = p.add(side.scale(Math.sin(f * len * 3.0) * 0.12 * env)).add(up.scale(Math.cos(f * len * 3.0) * 0.12 * env));
                default -> {}
            }
            if (jag > 0 && i > 0 && i < segs) p = p.add(side.scale((rnd.nextDouble() - 0.5) * 2 * jag)).add(up.scale((rnd.nextDouble() - 0.5) * 2 * jag));
            pts[i] = p;
        }
        float k = (1F - life) * (FLASHES() ? 1.1F : 0.8F);
        float w = m.width() * VS * (el == MagicElement.GEOMANCY ? 1.8F : el == MagicElement.HEX ? 0.7F : 1F);
        int coreRgb = switch (el) {
            case SUN -> 0xFFE27A;
            case HEX -> 0x2A0A48;
            case SOUL -> 0xB8FFF4;
            case BLIGHT -> 0x3E7A22;
            case GEOMANCY -> 0x5E4E38;
            default -> 0xFFFFFF;
        };
        VertexConsumer vc = buffers.getBuffer(RenderType.eyes(BEAM));
        for (int i = 0; i < segs; i++) {
            strip(pose, vc, pts[i], pts[i + 1], w, m.rgb(), k);
            strip(pose, vc, pts[i], pts[i + 1], w * 0.35F, coreRgb, k * 0.9F);
        }
        // Beads along the tether: links, crystals, thorns, rune beads.
        double step = switch (el) {
            case HEX -> 0.35;
            case FROST, ARCANE -> 0.7;
            case BLIGHT -> 0.45;
            default -> 0.0;
        };
        if (step <= 0) return;
        Vec3 fwd = dir.normalize();
        int beads = (int) Math.min(64, len / step);
        for (int j = 1; j < beads; j++) {
            double f = j * step / len;
            int i = Math.min(segs - 1, (int) (f * segs));
            Vec3 c = pts[i].lerp(pts[i + 1], f * segs - i);
            switch (el) {
                case HEX -> {
                    // Links alternate flat and edge-on, so the chain reads as links.
                    Vec3 o = (j % 2 == 0 ? side : up).scale(w * 1.2);
                    strip(pose, vc, c.subtract(fwd.scale(0.16)), c.add(fwd.scale(0.16)), w * (j % 2 == 0 ? 2.4F : 1.2F), 0xB06CFF, k * 0.9F);
                    strip(pose, vc, c.subtract(o.scale(0.3)), c.add(o.scale(0.3)), w * 0.25F, 0xE3B6FF, k * 0.5F);
                }
                case FROST -> strip(pose, vc, c.subtract(fwd.scale(0.18)), c.add(fwd.scale(0.18)), w * 3.0F, 0xDDF6FF, k * 0.8F);
                case ARCANE -> {
                    double ang = t * 0.4 + j;
                    Vec3 o = side.scale(Math.cos(ang)).add(up.scale(Math.sin(ang))).scale(w * 1.6);
                    strip(pose, vc, c.add(o).subtract(fwd.scale(0.1)), c.add(o).add(fwd.scale(0.1)), w * 1.6F, m.rgb(), k * 0.8F);
                }
                case BLIGHT -> {
                    Vec3 o = (j % 2 == 0 ? side : up).scale((j % 4 < 2 ? 1 : -1) * w * 2.5);
                    strip(pose, vc, c, c.add(o).add(fwd.scale(0.08)), w * 0.4F, 0x8FD14F, k * 0.8F);
                }
                default -> {}
            }
        }
    }

    /**
     * Each element's beam shape on top of the plain beam (owner, 2026-12-06: each element its own attack
     * design). Sun: flame tongues licking along it. Frost: ice crystals strung along it. Storm: two
     * crackling strands that re-jag every two ticks. Hex: a violet double helix. Soul: a slow ghostly wave.
     * Blight: dripping globs. Geomancy: chunks of rock. Arcane: rune beads orbiting the lance.
     */
    private static void beamDeco(PoseStack pose, VertexConsumer vc, MagicElement el, Vec3 a, Vec3 b, float width,
                                 float k, float t, long seed) {
        if (k <= 0.01F) return;
        Vec3 dir = b.subtract(a);
        double len = dir.length();
        if (len < 0.5) return;
        Vec3 fwd = dir.scale(1.0 / len);
        Vec3 side = fwd.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(fwd).normalize();
        int n = (int) Math.min(160, Math.ceil(len / 0.25));
        java.util.Random rnd = new java.util.Random(seed + (el == MagicElement.STORM ? (long) (t / 2) * 7919L : 0L));
        switch (el) {
            case SUN -> {
                // Two tongues of flame, flickering, wrapped round the beam.
                for (int s = 0; s < 2; s++) {
                    Vec3 prev = null;
                    for (int i = 0; i <= n; i++) {
                        double f = i / (double) n;
                        double ang = f * len * 2.4 + t * 0.9 + s * Math.PI;
                        double r = width * (0.6 + 0.35 * Math.sin(f * 37 + t * 1.3 + s));
                        Vec3 pnt = a.add(dir.scale(f)).add(side.scale(Math.cos(ang) * r)).add(up.scale(Math.sin(ang) * r + width * 0.2));
                        if (prev != null) strip(pose, vc, prev, pnt, width * 0.35F, s == 0 ? 0xFF5A1E : 0xFFD24A, k * 0.9F);
                        prev = pnt;
                    }
                }
            }
            case FROST -> {
                // Diamonds of ice every ~0.9 blocks, with small side spikes.
                for (double d = 0.4; d < len; d += 0.9) {
                    Vec3 c = a.add(fwd.scale(d));
                    strip(pose, vc, c.subtract(fwd.scale(0.3)), c.add(fwd.scale(0.3)), width * 2.2F, 0xDDF6FF, k * 0.8F);
                    Vec3 sp = (rnd.nextBoolean() ? side : up).scale((rnd.nextBoolean() ? 1 : -1) * width * 1.6);
                    strip(pose, vc, c, c.add(sp).add(fwd.scale(0.15)), width * 0.3F, 0xFFFFFF, k * 0.7F);
                }
            }
            case STORM -> {
                for (int s = 0; s < 2; s++) {
                    Vec3 prev = a;
                    int segs = (int) Math.max(3, len / 0.6);
                    for (int i = 1; i <= segs; i++) {
                        Vec3 pnt = a.add(dir.scale(i / (double) segs));
                        if (i < segs) pnt = pnt.add(side.scale((rnd.nextDouble() - 0.5) * width * 4)).add(up.scale((rnd.nextDouble() - 0.5) * width * 4));
                        strip(pose, vc, prev, pnt, width * 0.25F, s == 0 ? 0xFFFDE0 : 0x9AB6FF, k);
                        prev = pnt;
                    }
                }
            }
            case HEX -> {
                for (int s = 0; s < 2; s++) {
                    Vec3 prev = null;
                    for (int i = 0; i <= n; i++) {
                        double f = i / (double) n;
                        double ang = f * len * 1.6 - t * 0.35 + s * Math.PI;
                        double r = width * 1.1;
                        Vec3 pnt = a.add(dir.scale(f)).add(side.scale(Math.cos(ang) * r)).add(up.scale(Math.sin(ang) * r));
                        if (prev != null) strip(pose, vc, prev, pnt, width * 0.28F, s == 0 ? 0xB06CFF : 0x3A1060, k * 0.95F);
                        prev = pnt;
                    }
                }
            }
            case SOUL -> {
                Vec3 prev = null;
                for (int i = 0; i <= n; i++) {
                    double f = i / (double) n;
                    Vec3 pnt = a.add(dir.scale(f)).add(up.scale(Math.sin(f * len * 1.2 - t * 0.25) * width * 1.4));
                    if (prev != null) strip(pose, vc, prev, pnt, width * 0.5F, 0x9FFFF0, k * 0.6F * (float) (1.0 - f * 0.5));
                    prev = pnt;
                }
            }
            case BLIGHT -> {
                for (double d = 0.3; d < len; d += 0.7 + rnd.nextDouble() * 0.6) {
                    Vec3 c = a.add(fwd.scale(d));
                    double drip = (0.15 + rnd.nextDouble() * 0.35) * Math.min(1.0, t / 8.0);
                    strip(pose, vc, c.subtract(fwd.scale(0.15)), c.add(fwd.scale(0.15)), width * 1.8F, 0x8FD14F, k * 0.85F);
                    strip(pose, vc, c, c.add(0, -drip, 0), width * 0.4F, 0x6BBF3A, k * 0.8F);
                }
            }
            case GEOMANCY -> {
                for (double d = 0.2; d < len; d += 0.6 + rnd.nextDouble() * 0.5) {
                    Vec3 c = a.add(fwd.scale(d)).add(side.scale((rnd.nextDouble() - 0.5) * width)).add(up.scale((rnd.nextDouble() - 0.5) * width));
                    double sz = 0.12 + rnd.nextDouble() * 0.18;
                    strip(pose, vc, c.subtract(fwd.scale(sz)), c.add(fwd.scale(sz)), (float) (sz * 2.2), 0xB89A6A, k * 0.9F);
                }
            }
            case ARCANE -> {
                // Rune beads orbiting the lance, three to a turn.
                for (double d = 0.5; d < len; d += 0.8) {
                    for (int s = 0; s < 3; s++) {
                        double ang = t * 0.35 + d * 1.3 + s * Math.PI * 2 / 3;
                        Vec3 c = a.add(fwd.scale(d)).add(side.scale(Math.cos(ang) * width * 1.5)).add(up.scale(Math.sin(ang) * width * 1.5));
                        strip(pose, vc, c.subtract(fwd.scale(0.08)), c.add(fwd.scale(0.08)), width * 0.7F, 0xC8F0FF, k * 0.8F);
                    }
                }
            }
            default -> {}
        }
    }

    /** One camera-facing quad from a to b (camera-relative points). */
    private static void strip(PoseStack pose, VertexConsumer vc, Vec3 a, Vec3 b, float width, int rgb, float k) {
        if (k <= 0.01F) return;
        Vec3 dir = b.subtract(a);
        Vec3 side = dir.cross(a.add(b).scale(-0.5));
        if (side.lengthSqr() < 1.0E-8) return;
        Vec3 s = side.normalize().scale(width / 2);
        PoseStack.Pose p = pose.last();
        float r = ((rgb >> 16) & 0xFF) / 255F * k, g = ((rgb >> 8) & 0xFF) / 255F * k, bl = (rgb & 0xFF) / 255F * k;
        Vec3[] q = {a.add(s), b.add(s), b.subtract(s), a.subtract(s)};
        float[][] uv = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
        for (int j = 0; j < 4; j++) vertex(vc, p, (float) q[j].x, (float) q[j].y, (float) q[j].z, uv[j][0], uv[j][1], r, g, bl, 0, 1, 0);
        for (int j = 3; j >= 0; j--) vertex(vc, p, (float) q[j].x, (float) q[j].y, (float) q[j].z, uv[j][0], uv[j][1], r, g, bl, 0, -1, 0);
    }

    /**
     * A spike that shoots from (x0,y0,z0) towards (x1,y1,z1) in 3 ticks, holds, then sinks back. Any
     * direction: up for Glacial Spire, slanted for Hex Chains and Thornbind, straight down for Spectral
     * Blade. Shaped by element (owner, 2026-12-06): Frost a sharp ice spike with side shards, Geomancy a
     * flat-topped stone pillar, Hex a chain of links, Blight a twisting thorny vine, Arcane a blade with a
     * crossguard, the rest a tapered spike.
     */
    private static void spike(PoseStack pose, MultiBufferSource buffers, ClientMagicFx.Fx fx, float partial, Vec3 cam) {
        SpellFxPacket m = fx.m;
        float t = fx.age + partial;
        float life = fx.progress(partial);
        float rise = Math.min(1F, t / 3F);
        rise = 1F - (1F - rise) * (1F - rise);
        float sink = life > 0.7F ? 1F - (life - 0.7F) / 0.3F : 1F;
        Vec3 a = new Vec3(m.x0(), m.y0(), m.z0()).subtract(cam), b = new Vec3(m.x1(), m.y1(), m.z1()).subtract(cam);
        Vec3 dir = b.subtract(a);
        double full = dir.length();
        double h = full * rise * sink;
        if (h <= 0.02) return;
        Vec3 axis = dir.scale(1.0 / full);
        Vec3 u = axis.cross(Math.abs(axis.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        double spin = (m.x0() * 37 + m.z0() * 91) % 360 * Mth.DEG_TO_RAD;
        u = u.scale(Math.cos(spin)).add(axis.cross(u).scale(Math.sin(spin))).normalize();
        Vec3 v = axis.cross(u).normalize();
        Vec3 tip = a.add(axis.scale(h));
        float w = m.width() * (1F + (VS - 1F) * 0.5F); // spikes mark real ground: half the visual boost
        float k = 0.85F * sink;
        int rgb = m.rgb();
        MagicElement el = ElementFx.byColor(rgb);
        VertexConsumer vc = buffers.getBuffer(RenderType.eyes(BEAM));
        PoseStack.Pose p = pose.last();
        switch (el) {
            case HEX -> {
                for (double d = 0; d < h; d += 0.3) {
                    Vec3 c = a.add(axis.scale(d + 0.15));
                    boolean flat = ((int) (d / 0.3)) % 2 == 0;
                    strip(pose, vc, c.subtract(axis.scale(0.15)), c.add(axis.scale(0.15)), w * (flat ? 2.2F : 1.1F), rgb, k);
                    strip(pose, vc, c.subtract(axis.scale(0.12)), c.add(axis.scale(0.12)), w * (flat ? 0.9F : 0.4F), 0x2A0A48, k * 0.8F);
                }
            }
            case BLIGHT -> {
                int n = Math.max(3, (int) (h / 0.15));
                Vec3 prev = a;
                for (int i = 1; i <= n; i++) {
                    double f = i / (double) n, ang = f * h * 4 + t * 0.2;
                    double r = w * 0.8 * (1 - f * 0.6);
                    Vec3 pnt = a.add(axis.scale(f * h)).add(u.scale(Math.cos(ang) * r)).add(v.scale(Math.sin(ang) * r));
                    strip(pose, vc, prev, pnt, w * 0.7F * (float) (1 - f * 0.6), rgb, k);
                    if (i % 3 == 0) strip(pose, vc, pnt, pnt.add(u.scale(Math.cos(ang) * w * 1.4)).add(v.scale(Math.sin(ang) * w * 1.4)), w * 0.25F, 0x8FD14F, k * 0.8F);
                    prev = pnt;
                }
            }
            default -> {
                float topW = el == MagicElement.GEOMANCY ? 0.75F : el == MagicElement.ARCANE ? 0.0F : 0.05F;
                float baseW = el == MagicElement.ARCANE ? 0.45F : 1F;
                for (Vec3 o : new Vec3[] {u, v}) {
                    blade(vc, p, a, tip, o.scale(w * baseW), o.scale(w * topW), rgb, k);
                    if (el != MagicElement.GEOMANCY) blade(vc, p, a, tip, o.scale(w * baseW * 0.35), o.scale(0.01), 0xFFFFFF, k * 0.6F);
                }
                if (el == MagicElement.ARCANE) {
                    // Crossguard and grip at the base of the blade.
                    Vec3 guard = a.add(axis.scale(Math.min(h, full * 0.12)));
                    strip(pose, vc, guard.subtract(u.scale(w * 1.3)), guard.add(u.scale(w * 1.3)), w * 0.35F, rgb, k);
                    strip(pose, vc, a, guard, w * 0.3F, el.core, k * 0.8F);
                }
                if (el == MagicElement.FROST && h > 0.6) {
                    // Two smaller shards leaning out of the base.
                    for (int s = -1; s <= 1; s += 2) {
                        Vec3 base = a.add(u.scale(s * w * 0.8));
                        Vec3 st = base.add(axis.scale(h * 0.45)).add(u.scale(s * h * 0.18));
                        blade(vc, p, base, st, v.scale(w * 0.45), v.scale(0.01), rgb, k * 0.9F);
                    }
                }
                if (el == MagicElement.GEOMANCY) {
                    // Strata: darker bands across the pillar.
                    for (double d = 0.25; d < h; d += 0.45) {
                        Vec3 c = a.add(axis.scale(d));
                        double hw = w * (1 - (1 - topW) * d / Math.max(h, 0.01));
                        strip(pose, vc, c.subtract(u.scale(hw)), c.add(u.scale(hw)), 0.08F, 0x5E4E38, k * 0.7F);
                    }
                }
            }
        }
    }

    /** A flat tapered quad from base to tip, half-width {@code baseHalf} at the base and {@code tipHalf} at the tip. */
    private static void blade(VertexConsumer vc, PoseStack.Pose p, Vec3 base, Vec3 tip, Vec3 baseHalf, Vec3 tipHalf, int rgb, float k) {
        if (k <= 0.01F) return;
        float r = ((rgb >> 16) & 0xFF) / 255F * k, g = ((rgb >> 8) & 0xFF) / 255F * k, b = (rgb & 0xFF) / 255F * k;
        Vec3[] q = {base.subtract(baseHalf), base.add(baseHalf), tip.add(tipHalf), tip.subtract(tipHalf)};
        float[][] uv = {{0, 1}, {1, 1}, {1, 0}, {0, 0}};
        for (int j = 0; j < 4; j++) vertex(vc, p, (float) q[j].x, (float) q[j].y, (float) q[j].z, uv[j][0], uv[j][1], r, g, b, 0, 1, 0);
        for (int j = 3; j >= 0; j--) vertex(vc, p, (float) q[j].x, (float) q[j].y, (float) q[j].z, uv[j][0], uv[j][1], r, g, b, 0, -1, 0);
    }

    /**
     * A click bolt's small circle beside the caster (owner, 2026-12-06): it draws in, the bolt forms as a
     * growing light in its core, then the circle flares and fades as the bolt leaves. In first person the
     * caster's own circles are pushed forward to the edges of the view so they show without covering the
     * crosshair.
     */
    private static void conjure(PoseStack pose, MultiBufferSource buffers, Minecraft mc, Camera camera,
                                ClientMagicFx.Fx fx, float partial, Vec3 cam) {
        SpellFxPacket m = fx.m;
        int extra = m.extra();
        MagicElement[] els = MagicElement.values();
        MagicElement el = els[Math.min(els.length - 1, extra & 15)];
        int launch = Math.max(1, (extra >> 4) & 15);
        int owner = extra >>> 8;
        float t = fx.age + partial;
        float draw = Mth.clamp(t / launch, 0F, 1F);
        float fade = t < launch ? 1F : Mth.clamp(1F - (t - launch) / Math.max(1F, m.ticks() - launch), 0F, 1F);
        if (fade <= 0.01F) return;
        Vec3 at = new Vec3(m.x0(), m.y0(), m.z0());
        Vec3 dir = new Vec3(m.x1(), m.y1(), m.z1());
        boolean fp = mc.player != null && owner == mc.player.getId() && mc.options.getCameraType().isFirstPerson();
        float radius = m.width();
        if (fp) {
            // Camera space: keep the circle in view at the edge, never over the centre.
            Vec3 fwd = new Vec3(camera.getLookVector());
            Vec3 up = new Vec3(camera.getUpVector());
            Vec3 right = fwd.cross(up);
            Vec3 rel = at.subtract(cam);
            double r = rel.dot(right), u = rel.dot(up), f = rel.dot(fwd);
            f = Math.max(f, Math.max(Math.abs(r) * 1.25, Math.abs(u) * 2.0));
            f = Math.max(f, 0.9);
            at = cam.add(right.scale(r)).add(up.scale(u)).add(fwd.scale(f));
            radius *= 0.8F;
        }
        float flare = t >= launch ? 1F + 0.35F * (1F - fade) : 1F;
        float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
        float pitch = (float) Math.toDegrees(-Math.asin(Mth.clamp(dir.y, -1.0, 1.0)));
        pose.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        float b = fade * elementBright(el, t);
        nested(pose, buffers, el, radius * flare * (0.7F + 0.3F * draw), elementSpin(el, t * 4F), draw, b, t, fp ? 0.7F : 1F);
        // The bolt forming in the core, gone once it leaves.
        if (t < launch + 1) {
            float core = Mth.clamp(t / launch, 0F, 1F);
            pose.translate(0, 0, 0.01F);
            quad(pose, buffers.getBuffer(RenderType.eyes(GLOW)), radius * (0.15F + 0.3F * core), el.core, core);
        }
    }

    /**
     * A dome of the element's fire or light (Pyre Arrow, Zero Point's blast): latitude rings and
     * meridian arcs that rise from the ground, turning slowly, flickering for fire, then fading.
     */
    private static void dome(PoseStack pose, MultiBufferSource buffers, ClientMagicFx.Fx fx, float partial, Vec3 cam) {
        SpellFxPacket m = fx.m;
        float t = fx.age + partial;
        float life = fx.progress(partial);
        float rise = Mth.clamp(t / 6F, 0F, 1F);
        float k = (life > 0.75F ? (1F - life) / 0.25F : 1F) * (0.75F + 0.25F * Mth.sin(t * 0.9F));
        float r = m.width() * (0.6F + 0.4F * rise);
        int rgb = m.rgb();
        VertexConsumer vc = buffers.getBuffer(RenderType.eyes(HALO));
        pose.translate(m.x0() - cam.x, m.y0() - cam.y + 0.05, m.z0() - cam.z);
        pose.mulPose(Axis.YP.rotationDegrees(t * 2F));
        // Latitude rings.
        for (int i = 0; i < 5; i++) {
            float lat = i / 5F * Mth.HALF_PI;
            float rr = r * Mth.cos(lat), h = r * Mth.sin(lat) * rise;
            pose.pushPose();
            pose.translate(0, h, 0);
            pose.mulPose(Axis.XP.rotationDegrees(90F));
            float w = Math.max(0.08F, r * 0.04F);
            ring(pose, vc, rr - w, rr + w, t * 3F, 1F, 48, 6, rgb, k * (0.9F - i * 0.1F));
            pose.popPose();
        }
        // Meridian arcs over the top.
        for (int i = 0; i < 6; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(i * 30F));
            pose.scale(1F, rise, 1F);
            pose.mulPose(Axis.ZP.rotationDegrees(90F));
            float w = Math.max(0.06F, r * 0.03F);
            ring(pose, vc, r - w, r + w, 0F, 0.5F, 40, 4, rgb, k * 0.7F);
            pose.popPose();
        }
        // A soft glow at the heart.
        pose.mulPose(Axis.XP.rotationDegrees(90F));
        quad(pose, buffers.getBuffer(RenderType.eyes(GLOW)), r * 1.1F, rgb, k * 0.35F);
    }

    /**
     * Great Lattice: a huge flat ward of hexagon tiles (a wall, or a floor when cast looking down) with a
     * bright rim, flickering in as it forms and out as it fades.
     */
    private static void lattice(PoseStack pose, MultiBufferSource buffers, ClientMagicFx.Fx fx, float partial, Vec3 cam) {
        SpellFxPacket m = fx.m;
        float t = fx.age + partial;
        float life = fx.progress(partial);
        float in = Mth.clamp(t / 8F, 0F, 1F);
        float k = in * (life > 0.85F ? (1F - life) / 0.15F : 1F) * (0.8F + 0.2F * Mth.sin(t * 0.25F));
        float hu = m.width(), hv = m.extra() / 100F;
        pose.translate(m.x0() - cam.x, m.y0() - cam.y, m.z0() - cam.z);
        if (m.y1() > 0.5) {
            pose.mulPose(Axis.XP.rotationDegrees(90F));
        } else {
            pose.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(Math.atan2(m.x1(), m.z1()))));
        }
        VertexConsumer vc = buffers.getBuffer(RenderType.eyes(HEX));
        float tile = 1.5F;
        int nu = Math.max(1, Math.round(hu * 2 / tile)), nv = Math.max(1, Math.round(hv * 2 / tile));
        float du = hu * 2 / nu, dv = hv * 2 / nv;
        PoseStack.Pose p = pose.last();
        int rgb = m.rgb();
        for (int a = 0; a < nu; a++) {
            for (int b = 0; b < nv; b++) {
                float x0 = -hu + a * du, y0 = -hv + b * dv, x1 = x0 + du, y1 = y0 + dv;
                // Tiles light up in a sweep from the centre as the lattice forms.
                float dist = Mth.sqrt(((x0 + x1) * 0.5F) * ((x0 + x1) * 0.5F) + ((y0 + y1) * 0.5F) * ((y0 + y1) * 0.5F));
                float on = Mth.clamp(t * 2.5F - dist, 0F, 1F);
                float kk = k * on * 0.75F;
                if (kk <= 0.01F) continue;
                float r = ((rgb >> 16) & 0xFF) / 255F * kk, g = ((rgb >> 8) & 0xFF) / 255F * kk, bl = (rgb & 0xFF) / 255F * kk;
                float[][] q = {{x0, y0, 0, 1}, {x1, y0, 1, 1}, {x1, y1, 1, 0}, {x0, y1, 0, 0}};
                for (float[] c : q) vertex(vc, p, c[0], c[1], 0, c[2], c[3], r, g, bl, 0, 0, 1);
                for (int j = 3; j >= 0; j--) { float[] c = q[j]; vertex(vc, p, c[0], c[1], 0, c[2], c[3], r, g, bl, 0, 0, -1); }
            }
        }
        // The rim.
        VertexConsumer glow = buffers.getBuffer(RenderType.eyes(BEAM));
        float w = 0.12F, kr = k;
        float r = ((rgb >> 16) & 0xFF) / 255F * kr, g = ((rgb >> 8) & 0xFF) / 255F * kr, bl = (rgb & 0xFF) / 255F * kr;
        float[][][] edges = {
                {{-hu, -hv - w}, {hu, -hv - w}, {hu, -hv + w}, {-hu, -hv + w}},
                {{-hu, hv - w}, {hu, hv - w}, {hu, hv + w}, {-hu, hv + w}},
                {{-hu - w, -hv}, {-hu + w, -hv}, {-hu + w, hv}, {-hu - w, hv}},
                {{hu - w, -hv}, {hu + w, -hv}, {hu + w, hv}, {hu - w, hv}}};
        float[][] uv = {{0, 1}, {1, 1}, {1, 0}, {0, 0}};
        for (float[][] e : edges) {
            for (int j = 0; j < 4; j++) vertex(glow, p, e[j][0], e[j][1], 0.01F, uv[j][0], uv[j][1], r, g, bl, 0, 0, 1);
            for (int j = 3; j >= 0; j--) vertex(glow, p, e[j][0], e[j][1], -0.01F, uv[j][0], uv[j][1], r, g, bl, 0, 0, -1);
        }
    }

    /** The caster's own sigil: a ground circle, dim while arming, then bright and slowly turning (§3c). */
    private static void sigil(PoseStack pose, MultiBufferSource buffers, ClientMagicFx.Fx fx, float partial, Vec3 cam) {
        SpellFxPacket m = fx.m;
        float t = fx.age + partial;
        boolean armed = fx.age >= m.extra();
        float draw = Math.min(1F, t / 6F);
        float end = Math.min(1F, (m.ticks() - t) / 10F);
        float k = (armed ? 0.75F + 0.15F * Mth.sin(t * 0.2F) : 0.3F) * Math.max(0F, end);
        float r = m.width();
        MagicElement el = MagicElement.ARCANE;
        for (MagicElement e : MagicElement.values()) if (e.edge == m.rgb()) el = e;
        pose.translate(m.x0() - cam.x, m.y0() - cam.y + 0.02, m.z0() - cam.z);
        pose.mulPose(Axis.XP.rotationDegrees(90F));
        nested(pose, buffers, el, r, elementSpin(el, t * 0.8F), draw, k, t, 1F);
    }

    /**
     * The nested circle every element uses (owner, 2026-12-06: big, crisp, layered circles; high-res
     * line art allowed for magic only). Our own procedural line art (tools/textures/magic_circles_hd.py),
     * outside in: a soft glow, the outer ring of runes, the element's figure, a ring of small orbiting
     * sub-circles each with the element's sign, the inner ring, and the sign in the centre. Every layer
     * turns at its own speed and direction and grows in from the outside as the circle draws. Big circles
     * (staff charges, sky circles, sigils) use the 512 px set. Local XY plane facing +Z, like {@link #ring};
     * {@code fp} dims the centre when it fills the view.
     */
    private static void nested(PoseStack pose, MultiBufferSource buffers, MagicElement el, float radius, float spin,
                               float draw, float b, float t, float fp) {
        if (radius <= 0.01F || b <= 0.01F) return;
        int hi = radius > 1.8F ? 1 : 0;
        int i = el.ordinal();
        float s = radius / 0.98F; // the art fills 98% of its square
        if (draw > 0.3F) quad(pose, buffers.getBuffer(RenderType.eyes(GLOW)), radius * 1.2F, el.edge, b * 0.2F * draw);
        layer(pose, buffers, HD_OUTER[i][hi], s, spin * 0.35F, Mth.clamp(draw * 2F, 0F, 1F), el.edge, b);
        layer(pose, buffers, HD_BAND[i][hi], s, spin, Mth.clamp(draw * 2F - 0.3F, 0F, 1F), el.edge, b);
        // Orbiting sub-circles, each with the element's sign turning inside.
        int n = subCircles(el);
        float orbit = radius * 0.685F, sub = radius * 0.095F;
        VertexConsumer vc = buffers.getBuffer(RenderType.eyes(HD_SUB[i]));
        for (int k = 0; k < n; k++) {
            float appear = Mth.clamp(draw * 2F - 0.8F - k * 0.08F, 0F, 1F);
            if (appear <= 0.01F) continue;
            float a = (-spin * 0.6F + k * 360F / n) * Mth.DEG_TO_RAD;
            pose.pushPose();
            pose.translate(Mth.cos(a) * orbit, Mth.sin(a) * orbit, 0.002F);
            pose.mulPose(Axis.ZP.rotationDegrees(t * (k % 2 == 0 ? 4F : -4F)));
            quad(pose, vc, sub * (0.6F + 0.4F * appear), el.core, b * appear);
            pose.popPose();
        }
        layer(pose, buffers, HD_INNER[i][hi], s, -spin * 1.5F, Mth.clamp(draw * 1.4F - 0.4F, 0F, 1F), el.core, b * 0.9F);
        layer(pose, buffers, HD_SIGIL[i][hi], s, spin * 0.5F, Mth.clamp(draw * 2F - 1F, 0F, 1F) * fp, el.edge, b * 0.9F);
    }

    /** One full-disc layer of a nested circle, grown in by {@code appear} (0..1). */
    private static void layer(PoseStack pose, MultiBufferSource buffers, ResourceLocation tex, float s, float rotDeg,
                              float appear, int rgb, float b) {
        if (appear <= 0.01F) return;
        pose.pushPose();
        pose.translate(0, 0, 0.001F);
        pose.mulPose(Axis.ZP.rotationDegrees(rotDeg));
        quad(pose, buffers.getBuffer(RenderType.eyes(tex)), s * (0.85F + 0.15F * appear), rgb, b * appear);
        pose.popPose();
    }

    /** How many sub-circles orbit an element's circle. */
    private static int subCircles(MagicElement el) {
        return switch (el) {
            case STORM, HEX, SOUL, BLIGHT -> 5;
            default -> 6;
        };
    }

    /** Big-spell visual knob (MagicRules). */
    private static final float VS = com.projectzero.magic.MagicRules.SPELL_VISUAL_SCALE;

    /**
     * How far in front of the eyes a casting circle hangs: bigger circles hang further out, so a 4 m
     * charged circle frames the view in first person instead of swallowing it.
     */
    public static double circleDistance(boolean firstPerson, boolean staff, float circle) {
        return firstPerson ? 1.55 + circle * 0.55 : (staff ? 1.1 : 0.85) + circle * 0.25;
    }

    private static boolean FLASHES() {
        return ClientConfig.SPELL_FLASHES.get();
    }

    // ---- primitives ----

    /**
     * An annulus in the local XY plane facing +Z. {@code sweep} 0..1 draws only that much of it, clockwise
     * from the top (the draw-in). The band texture wraps {@code reps} times; textures clamp, so each
     * segment maps its own slice of one repeat.
     */
    private static void ring(PoseStack pose, VertexConsumer vc, float rIn, float rOut, float rotDeg, float sweep,
                             int segs, int reps, int rgb, float k) {
        if (k <= 0.01F || sweep <= 0F || rOut <= 0F) return;
        PoseStack.Pose p = pose.last();
        float r = ((rgb >> 16) & 0xFF) / 255F * k, g = ((rgb >> 8) & 0xFF) / 255F * k, b = (rgb & 0xFF) / 255F * k;
        int perRep = Math.max(1, segs / reps);
        float rot = rotDeg * Mth.DEG_TO_RAD + Mth.HALF_PI;
        float drawn = segs * Mth.clamp(sweep, 0F, 1F);
        for (int i = 0; i < Mth.ceil(drawn); i++) {
            float f1 = Math.min(1F, drawn - i);
            float a0 = rot - i * Mth.TWO_PI / segs, a1 = rot - (i + f1) * Mth.TWO_PI / segs;
            float u0 = (i % perRep) / (float) perRep, u1 = u0 + f1 / perRep;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            float[][] q = {{c0 * rIn, s0 * rIn, u0, 1}, {c1 * rIn, s1 * rIn, u1, 1},
                           {c1 * rOut, s1 * rOut, u1, 0}, {c0 * rOut, s0 * rOut, u0, 0}};
            for (float[] c : q) vertex(vc, p, c[0], c[1], 0, c[2], c[3], r, g, b, 0, 0, 1);
            for (int j = 3; j >= 0; j--) { float[] c = q[j]; vertex(vc, p, c[0], c[1], 0, c[2], c[3], r, g, b, 0, 0, -1); }
        }
    }

    private static void quad(PoseStack pose, VertexConsumer vc, float s, int rgb, float k) {
        if (k <= 0.01F) return;
        PoseStack.Pose p = pose.last();
        float r = ((rgb >> 16) & 0xFF) / 255F * k, g = ((rgb >> 8) & 0xFF) / 255F * k, b = (rgb & 0xFF) / 255F * k;
        float[][] front = {{-s, -s, 0, 1}, {s, -s, 1, 1}, {s, s, 1, 0}, {-s, s, 0, 0}};
        for (float[] c : front) vertex(vc, p, c[0], c[1], 0, c[2], c[3], r, g, b, 0, 0, 1);
        for (int i = 3; i >= 0; i--) { float[] c = front[i]; vertex(vc, p, c[0], c[1], 0, c[2], c[3], r, g, b, 0, 0, -1); }
    }

    static void vertex(VertexConsumer vc, PoseStack.Pose p, float x, float y, float z, float u, float v,
                       float r, float g, float b, float nx, float ny, float nz) {
        vc.addVertex(p, x, y, z).setColor(Math.min(1F, r), Math.min(1F, g), Math.min(1F, b), 1F).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(p, nx, ny, nz);
    }
}
