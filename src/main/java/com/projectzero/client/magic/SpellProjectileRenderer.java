package com.projectzero.client.magic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import com.projectzero.magic.MagicElement;
import com.projectzero.magic.SpellProjectileEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * A spell in flight, drawn per element (owner, 2026-12-06: "each element its own attack design").
 * Every spell keeps the element-rim glow around a white-hot core (§9d); most also carry a small
 * blocky body that fits the Minecraft look:
 * <ul>
 *   <li>Sun: a tumbling magma cube wrapped in flame glow (a fireball).</li>
 *   <li>Frost: a long packed-ice shard pointing where it flies.</li>
 *   <li>Storm: no body, a jittering bolt sigil with crackling arcs that re-roll every tick.</li>
 *   <li>Hex: a crying-obsidian core inside a slow violet halo.</li>
 *   <li>Soul: no body, a pale wisp with a long swaying ghost tail.</li>
 *   <li>Blight: a lumpy moss clump that wobbles as it flies.</li>
 *   <li>Geomancy: a heavy tumbling stone block, bigger than the rest.</li>
 *   <li>Arcane: the bright bolt with its square sigil turning inside and three rune motes orbiting it.</li>
 * </ul>
 */
public class SpellProjectileRenderer extends EntityRenderer<SpellProjectileEntity> {
    private static final ResourceLocation GLOW = ProjectZero.id("textures/entity/magic/glow.png");
    private static final ResourceLocation[] GEO = new ResourceLocation[MagicElement.values().length];

    static {
        for (MagicElement e : MagicElement.values()) GEO[e.ordinal()] = ProjectZero.id("textures/entity/magic/geo_" + e.id() + ".png");
    }

    public SpellProjectileRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(SpellProjectileEntity entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight) {
        MagicElement el = entity.element();
        float t = entity.tickCount + partialTick;
        int vm = entity.model() - SpellProjectileEntity.VOID_ORB_MODEL;
        if (vm >= 0 && vm < 3 && VoidFxRenderer.ready()) {
            pose.pushPose();
            pose.translate(0, entity.getBbHeight() / 2, 0);
            VoidFxRenderer.entityOrb(pose, buffer, vm, (0.3F + entity.size()) * com.projectzero.magic.MagicRules.SPELL_VISUAL_SCALE * 0.8F,
                    entity.held(), entity.tickCount, partialTick);
            pose.popPose();
            return;
        }
        switch (entity.kind()) {
            case SpellProjectileEntity.KIND_ROCK -> {
                rock(entity, t, partialTick, pose, buffer);
                return;
            }
            case SpellProjectileEntity.KIND_WEAPON -> {
                weapon(entity, t, partialTick, pose, buffer);
                return;
            }
            case SpellProjectileEntity.KIND_ORB -> {
                orb(entity, t, pose, buffer);
                return;
            }
            default -> {}
        }
        float size = (0.3F + entity.size()) * com.projectzero.magic.MagicRules.SPELL_VISUAL_SCALE; // big spells
        float pulse = 0.92F + 0.08F * Mth.sin(t * 0.9F);
        float glowK = 1F;
        switch (el) {
            case SUN -> pulse *= 0.9F + 0.15F * Mth.sin(t * 2.3F) * Mth.sin(t * 0.7F); // fire flickers
            case STORM -> glowK = (entity.tickCount % 3 == 0) ? 1.3F : 0.75F;           // lightning flickers
            case SOUL -> size *= 1F + 0.08F * Mth.sin(t * 0.5F);                        // a wisp breathes
            default -> {}
        }

        // 1. The blocky body, turned to its flight.
        BlockState body = body(el);
        if (body != null) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTick, entity.yRotO, entity.getYRot())));
            pose.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partialTick, entity.xRotO, entity.getXRot())));
            float s = size * bodyScale(el);
            switch (el) {
                case FROST -> pose.scale(s * 0.45F, s * 0.45F, s * 1.6F);         // a long shard
                case BLIGHT -> pose.scale(s * (1F + 0.12F * Mth.sin(t * 0.8F)), s * (1F - 0.1F * Mth.sin(t * 0.8F)), s);
                default -> pose.scale(s, s, s);
            }
            switch (el) {
                case SUN, GEOMANCY -> {
                    pose.mulPose(Axis.XP.rotationDegrees(t * (el == MagicElement.GEOMANCY ? 9F : 17F)));
                    pose.mulPose(Axis.YP.rotationDegrees(t * 11F));
                }
                case FROST -> pose.mulPose(Axis.ZP.rotationDegrees(t * 20F));
                case HEX -> pose.mulPose(Axis.YP.rotationDegrees(t * 6F));
                default -> {}
            }
            pose.translate(-0.5F, -0.5F, -0.5F);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(body, pose, buffer,
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }

        VertexConsumer vc = buffer.getBuffer(RenderType.eyes(GLOW));
        // 2. Tails and orbits in world space (owner, 2026-12-06: every element its own attack design).
        net.minecraft.world.phys.Vec3 vel = entity.getDeltaMovement();
        net.minecraft.world.phys.Vec3 back = vel.lengthSqr() < 1.0E-6 ? new net.minecraft.world.phys.Vec3(0, 0, -1) : vel.normalize().scale(-1);
        switch (el) {
            case SUN -> tail(pose, vc, back, size, t, 7, 0.16F, 0.0F, 0xFF6A1E, 0xFFD24A);   // a comet of flame
            case SOUL -> tail(pose, vc, back, size, t, 9, 0.2F, 0.22F, el.edge, 0xE9FFFB);   // a swaying ghost tail
            case FROST -> tail(pose, vc, back, size * 0.6F, t, 4, 0.18F, 0.0F, el.edge, 0xFFFFFF); // a cold streak
            case BLIGHT -> tail(pose, vc, back, size * 0.7F, t, 5, 0.14F, 0.1F, 0x6BBF3A, 0x3E7A22);
            case ARCANE -> {
                // Three rune motes orbiting the flight line.
                net.minecraft.world.phys.Vec3 side = back.cross(new net.minecraft.world.phys.Vec3(0, 1, 0));
                if (side.lengthSqr() < 1.0E-6) side = new net.minecraft.world.phys.Vec3(1, 0, 0);
                side = side.normalize();
                net.minecraft.world.phys.Vec3 up = side.cross(back).normalize();
                for (int i = 0; i < 3; i++) {
                    double a = t * 0.45 + i * Math.PI * 2 / 3;
                    net.minecraft.world.phys.Vec3 o = side.scale(Math.cos(a) * size * 1.4).add(up.scale(Math.sin(a) * size * 1.4));
                    pose.pushPose();
                    pose.translate(o.x, o.y, o.z);
                    pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
                    pose.mulPose(Axis.ZP.rotationDegrees(45F));
                    quad(pose, vc, size * 0.28F, 0xC8F0FF, 0.9F);
                    pose.popPose();
                }
            }
            default -> {}
        }

        // 3. The glow, always facing the camera.
        pose.pushPose();
        pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
        pose.mulPose(Axis.ZP.rotationDegrees(t * 18F));
        float halo = body != null ? 1.35F : 1F;
        if (el == MagicElement.HEX) halo = 1.7F;
        quad(pose, vc, size * pulse * halo, el.edge, glowK * (body != null ? 0.7F : 1F));
        if (body == null) quad(pose, vc, size * 0.45F, el.core, glowK);
        if (el == MagicElement.STORM) {
            // Crackling arcs out of the ball, re-rolled every tick.
            java.util.Random rnd = new java.util.Random(entity.getId() * 31L + entity.tickCount);
            for (int i = 0; i < 4; i++) {
                float a = rnd.nextFloat() * Mth.TWO_PI, len = size * (1.1F + rnd.nextFloat() * 0.9F);
                float kink = (rnd.nextFloat() - 0.5F) * 0.9F;
                float mx = Mth.cos(a + kink) * len * 0.5F, my = Mth.sin(a + kink) * len * 0.5F;
                line(pose, vc, 0, 0, mx, my, size * 0.12F, 0xFFFDE0);
                line(pose, vc, mx, my, Mth.cos(a) * len, Mth.sin(a) * len, size * 0.09F, el.edge);
            }
        }
        // 3. A sigil inside the bodiless spells: the storm bolt jitters, the soul wisp sways, arcane turns.
        if (el == MagicElement.STORM || el == MagicElement.SOUL || el == MagicElement.ARCANE) {
            float rot = switch (el) {
                case STORM -> (entity.tickCount * 137) % 360;
                case SOUL -> 25F * Mth.sin(t * 0.3F);
                default -> t * 12F;
            };
            pose.mulPose(Axis.ZP.rotationDegrees(rot - t * 18F));
            quad(pose, buffer.getBuffer(RenderType.eyes(GEO[el.ordinal()])), size * 0.8F, el.core, glowK);
        }
        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffer, packedLight);
    }

    /** A torn-up block (Terrakinesis, Spiral Drill): the real block model, tumbling or spinning on its flight line. */
    private void rock(SpellProjectileEntity e, float t, float partial, PoseStack pose, MultiBufferSource buffer) {
        BlockState st = net.minecraft.world.level.block.Block.stateById(e.model());
        if (st.isAir()) st = Blocks.COBBLESTONE.defaultBlockState();
        float s = e.size();
        MagicElement el = e.element();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partial, e.yRotO, e.getYRot())));
        pose.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partial, e.xRotO, e.getXRot())));
        boolean drill = s > 1.2F;
        if (drill) {
            // A drill: spins fast around its flight line, stretched forward.
            pose.mulPose(Axis.ZP.rotationDegrees(t * 38F));
            pose.scale(s * 0.8F, s * 0.8F, s * 1.5F);
        } else {
            pose.mulPose(Axis.XP.rotationDegrees(t * 13F + e.getId() * 40));
            pose.mulPose(Axis.YP.rotationDegrees(t * 9F));
            pose.scale(s, s, s);
        }
        pose.translate(-0.5F, -0.5F, -0.5F);
        int light = net.minecraft.client.renderer.LevelRenderer.getLightColor(e.level(), e.blockPosition());
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(st, pose, buffer, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        // A faint element rim so it reads as magic.
        pose.pushPose();
        pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
        quad(pose, buffer.getBuffer(RenderType.eyes(GLOW)), s * (drill ? 1.3F : 0.9F), el.edge, 0.35F);
        pose.popPose();
    }

    /** Conjured weapons (Thousand-Blade Gate, Blade Rain): vanilla tools and swords, point first, glowing. */
    private static final net.minecraft.world.item.ItemStack[] WEAPONS = {
            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD),
            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLDEN_SWORD),
            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD),
            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_AXE),
            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_SWORD),
            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TRIDENT),
            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE_SWORD),
            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_AXE)};

    /** Volley Crown's floating firing line. */
    private static final net.minecraft.world.item.ItemStack CROSSBOW =
            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CROSSBOW);

    public static int weaponCount() {
        return WEAPONS.length;
    }

    /** God Wand's golden falling blades (HyIsNoob, used with permission; see CREDITS.md), 176x715, tip up. */
    private static final ResourceLocation[] GOLD_BLADES = {
            ProjectZero.id("textures/godwand/misc/golden_blade_0.png"),
            ProjectZero.id("textures/godwand/misc/golden_blade_1.png"),
            ProjectZero.id("textures/godwand/misc/golden_blade_2.png")};
    /** Weapon models from here up are golden blades (Blade Rain, Hanging Armory). */
    public static final int GOLD_BLADE_MODEL = com.projectzero.magic.SpellProjectileEntity.GOLD_BLADE_MODEL;

    /** A golden blade: two crossed planes along the flight line, tip first. */
    private void goldBlade(SpellProjectileEntity e, float partial, PoseStack pose, MultiBufferSource buffer) {
        float len = e.size() * 2.4F, half = len * 0.5F, wid = len * 176F / 715F * 0.5F;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partial, e.yRotO, e.getYRot())));
        pose.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partial, e.xRotO, e.getXRot())));
        VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucent(GOLD_BLADES[Math.floorMod(e.model() - GOLD_BLADE_MODEL, GOLD_BLADES.length)]));
        PoseStack.Pose p = pose.last();
        for (int plane = 0; plane < 2; plane++) {
            float ax = plane == 0 ? wid : 0, ay = plane == 0 ? 0 : wid;
            float[][] q = {{-ax, -ay, -half, 0, 1}, {ax, ay, -half, 1, 1}, {ax, ay, half, 1, 0}, {-ax, -ay, half, 0, 0}};
            for (int side = 0; side < 2; side++) {
                for (int i = 0; i < 4; i++) {
                    float[] c = q[side == 0 ? i : 3 - i];
                    vc.addVertex(p, c[0], c[1], c[2]).setColor(255, 255, 255, 255).setUv(c[3], c[4])
                            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0, 1, 0);
                }
            }
        }
        pose.popPose();
        pose.pushPose();
        pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
        quad(pose, buffer.getBuffer(RenderType.eyes(GLOW)), e.size() * 0.9F, 0xFFD27A, 0.4F);
        pose.popPose();
    }

    private void weapon(SpellProjectileEntity e, float t, float partial, PoseStack pose, MultiBufferSource buffer) {
        if (e.model() >= GOLD_BLADE_MODEL && com.projectzero.config.ClientConfig.GODWAND_ART.get()) {
            goldBlade(e, partial, pose, buffer);
            return;
        }
        net.minecraft.world.item.ItemStack stack = e.model() == com.projectzero.magic.legendary.VolleyCrownItem.CROSSBOW_MODEL
                ? CROSSBOW : WEAPONS[Math.floorMod(e.model(), WEAPONS.length)];
        float s = e.size();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partial, e.yRotO, e.getYRot())));
        pose.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partial, e.xRotO, e.getXRot())));
        // Item art points up-right: turn it so the tip leads the flight (+Z).
        pose.mulPose(Axis.XP.rotationDegrees(90F));
        pose.mulPose(Axis.ZP.rotationDegrees(-45F));
        pose.scale(s, s, s);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, net.minecraft.world.item.ItemDisplayContext.FIXED,
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, buffer, e.level(), e.getId());
        pose.popPose();
        pose.pushPose();
        pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
        quad(pose, buffer.getBuffer(RenderType.eyes(GLOW)), s * 0.9F, e.element().edge, 0.45F);
        pose.popPose();
    }

    /** Pull's orb: a black core (drawn translucent so it darkens) inside a turning element ring. */
    private void orb(SpellProjectileEntity e, float t, PoseStack pose, MultiBufferSource buffer) {
        float s = e.size();
        MagicElement el = e.element();
        pose.pushPose();
        pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
        VertexConsumer dark = buffer.getBuffer(RenderType.entityTranslucent(DARK));
        PoseStack.Pose p = pose.last();
        float[][] q = {{-s, -s, 0, 1}, {s, -s, 1, 1}, {s, s, 1, 0}, {-s, s, 0, 0}};
        for (float[] c : q) {
            dark.addVertex(p, c[0], c[1], 0).setColor(0, 0, 0, 255).setUv(c[2], c[3])
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0, 0, 1);
        }
        VertexConsumer vc = buffer.getBuffer(RenderType.eyes(GLOW));
        pose.mulPose(Axis.ZP.rotationDegrees(t * 25F));
        quad(pose, vc, s * 1.8F, el.edge, 0.55F + 0.15F * Mth.sin(t * 0.6F));
        pose.popPose();
    }

    /** A soft round alpha mask (black, so the translucent orb darkens what is behind it). */
    private static final ResourceLocation DARK = ProjectZero.id("textures/entity/magic/orb_dark.png");

    /** A tail of shrinking glows behind the spell, fading from {@code head} to {@code tip}, with an optional sway. */
    private void tail(PoseStack pose, VertexConsumer vc, net.minecraft.world.phys.Vec3 back, float size, float t, int n,
                      float spacing, float sway, int head, int tip) {
        net.minecraft.world.phys.Vec3 side = back.cross(new net.minecraft.world.phys.Vec3(0, 1, 0));
        if (side.lengthSqr() < 1.0E-6) side = new net.minecraft.world.phys.Vec3(1, 0, 0);
        side = side.normalize();
        for (int i = 1; i <= n; i++) {
            float f = i / (float) n;
            double d = i * spacing * (1 + size);
            net.minecraft.world.phys.Vec3 o = back.scale(d).add(side.scale(Math.sin(t * 0.5 - i * 0.8) * sway * f));
            int rgb = lerpRgb(head, tip, f);
            pose.pushPose();
            pose.translate(o.x, o.y, o.z);
            pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
            quad(pose, vc, size * (1F - f * 0.75F), rgb, 0.8F * (1F - f * 0.8F));
            pose.popPose();
        }
    }

    private static int lerpRgb(int a, int b, float f) {
        int r = (int) Mth.lerp(f, (a >> 16) & 0xFF, (b >> 16) & 0xFF), g = (int) Mth.lerp(f, (a >> 8) & 0xFF, (b >> 8) & 0xFF),
                bl = (int) Mth.lerp(f, a & 0xFF, b & 0xFF);
        return (r << 16) | (g << 8) | bl;
    }

    /** A thin flat line in the billboard plane. */
    private static void line(PoseStack pose, VertexConsumer vc, float x0, float y0, float x1, float y1, float w, int rgb) {
        float dx = x1 - x0, dy = y1 - y0, l = Mth.sqrt(dx * dx + dy * dy);
        if (l < 1.0E-4F) return;
        float nx = -dy / l * w, ny = dx / l * w;
        PoseStack.Pose p = pose.last();
        float r = ((rgb >> 16) & 0xFF) / 255F, g = ((rgb >> 8) & 0xFF) / 255F, b = (rgb & 0xFF) / 255F;
        float[][] q = {{x0 - nx, y0 - ny, 0.5F, 1}, {x1 - nx, y1 - ny, 0.5F, 1}, {x1 + nx, y1 + ny, 0.5F, 0}, {x0 + nx, y0 + ny, 0.5F, 0}};
        for (float[] c : q) MagicRenderer.vertex(vc, p, c[0], c[1], 0, c[2], c[3], r, g, b, 0, 0, 1);
    }

    private static @Nullable BlockState body(MagicElement el) {
        return switch (el) {
            case SUN -> Blocks.MAGMA_BLOCK.defaultBlockState();
            case FROST -> Blocks.PACKED_ICE.defaultBlockState();
            case HEX -> Blocks.CRYING_OBSIDIAN.defaultBlockState();
            case BLIGHT -> Blocks.MOSS_BLOCK.defaultBlockState();
            case GEOMANCY -> Blocks.COBBLED_DEEPSLATE.defaultBlockState();
            default -> null;
        };
    }

    private static float bodyScale(MagicElement el) {
        return switch (el) {
            case GEOMANCY -> 0.95F;
            case HEX -> 0.45F;
            case BLIGHT -> 0.7F;
            default -> 0.6F;
        };
    }

    private static void quad(PoseStack pose, VertexConsumer vc, float s, int rgb, float k) {
        PoseStack.Pose p = pose.last();
        k = Math.min(1F, k);
        float r = ((rgb >> 16) & 0xFF) / 255F * k, g = ((rgb >> 8) & 0xFF) / 255F * k, b = (rgb & 0xFF) / 255F * k;
        float[][] front = {{-s, -s, 0, 1}, {s, -s, 1, 1}, {s, s, 1, 0}, {-s, s, 0, 0}};
        for (float[] c : front) MagicRenderer.vertex(vc, p, c[0], c[1], 0, c[2], c[3], r, g, b, 0, 0, 1);
    }

    @Override
    public ResourceLocation getTextureLocation(SpellProjectileEntity entity) {
        return GLOW;
    }
}
