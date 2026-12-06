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
 *   <li>Storm: no body, a jittering bolt sigil that flickers every tick.</li>
 *   <li>Hex: a crying-obsidian core inside a slow violet halo.</li>
 *   <li>Soul: no body, a pale wisp that wobbles with a soul-teal rim.</li>
 *   <li>Blight: a lumpy moss clump that wobbles as it flies.</li>
 *   <li>Geomancy: a heavy tumbling stone block, bigger than the rest.</li>
 *   <li>Arcane: the plain bright bolt with its square sigil turning inside.</li>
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
        float size = 0.3F + entity.size();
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

        // 2. The glow, always facing the camera.
        VertexConsumer vc = buffer.getBuffer(RenderType.eyes(GLOW));
        pose.pushPose();
        pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
        pose.mulPose(Axis.ZP.rotationDegrees(t * 18F));
        float halo = body != null ? 1.35F : 1F;
        if (el == MagicElement.HEX) halo = 1.7F;
        quad(pose, vc, size * pulse * halo, el.edge, glowK * (body != null ? 0.7F : 1F));
        if (body == null) quad(pose, vc, size * 0.45F, el.core, glowK);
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
