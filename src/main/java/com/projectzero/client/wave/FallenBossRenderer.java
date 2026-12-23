package com.projectzero.client.wave;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.den.mob.DenBossEntity;
import com.projectzero.den.shade.FallenBossEntity;
import com.projectzero.den.shade.ShadeRules;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.WeakHashMap;

/** The body of a fallen den boss: its own model on its side, with the calls it has left and their chance above it. */
public class FallenBossRenderer extends EntityRenderer<FallenBossEntity> {
    private final Map<FallenBossEntity, DenBossEntity> dolls = new WeakHashMap<>();

    public FallenBossRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        shadowRadius = 1.6F;
    }

    @Override
    public void render(FallenBossEntity body, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        DenBossEntity doll = dolls.get(body);
        if (doll == null) {
            if (!(body.bossType().create(body.level()) instanceof DenBossEntity made)) return;
            dolls.put(body, doll = made);
        }
        doll.setPos(body.position());
        doll.setOnGround(true);
        float stir = body.rousing() <= 0 ? 0F : 1F - (body.rousing() - partial) / ShadeRules.ROUSE_TICKS;
        draw(entityRenderDispatcher.getRenderer(doll), doll, pose, buffers, light, body.getYRot(), Math.max(0F, Math.min(1F, stir)), body.tickCount + partial);
        super.render(body, yaw, partial, pose, buffers, light);
    }

    @SuppressWarnings("unchecked")
    private static void draw(EntityRenderer<?> renderer, DenBossEntity doll, PoseStack pose, MultiBufferSource buffers, int light, float yaw, float stir, float age) {
        if (renderer instanceof WaveRenderer<?> w) ((WaveRenderer<DenBossEntity>) w).renderFallen(doll, pose, buffers, light, yaw, stir, age);
    }

    @Override protected boolean shouldShowName(FallenBossEntity body) { return entityRenderDispatcher.distanceToSqr(body) < 32 * 32; }

    @Override
    protected void renderNameTag(FallenBossEntity body, Component name, PoseStack pose, MultiBufferSource buffers, int light, float partial) {
        pose.pushPose();
        pose.translate(0, 0.9, 0);
        super.renderNameTag(body, Component.translatable("shade.projectzero.corpse.calls", body.tries(), body.chance()).withStyle(ChatFormatting.LIGHT_PURPLE), pose, buffers, light, partial);
        pose.translate(0, 0.28, 0);
        super.renderNameTag(body, body.bossType().getDescription(), pose, buffers, light, partial);
        pose.popPose();
    }

    @Override public ResourceLocation getTextureLocation(FallenBossEntity body) { return ResourceLocation.withDefaultNamespace("textures/misc/white.png"); }
}
