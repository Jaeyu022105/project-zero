package com.projectzero.client.myth;

import com.projectzero.ProjectZero;
import com.projectzero.myth.MythEntities;
import com.projectzero.myth.projectile.BronzeQuillArrowEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client-only placeholder renderer registration for §33e Continent-1 myth entities.
 * TODO(claude-art): swap each entry to its dedicated model/renderer/texture once drawn.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MythClient {
    private MythClient() {}

    // TODO(claude-art): replace placeholder box layer with real per-mob model layers.
    public static final ModelLayerLocation PLACEHOLDER_LAYER =
            new ModelLayerLocation(ProjectZero.id("myth_placeholder"), "main");

    // TODO(claude-art): replace vanilla arrow texture with Bronze Quill Arrow texture.
    private static final ResourceLocation ARROW_TEX =
            ResourceLocation.withDefaultNamespace("textures/entity/projectiles/arrow.png");

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(PLACEHOLDER_LAYER, MythPlaceholderRenderer::createBodyLayer);
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers e) {
        // TODO(claude-art): dedicated models & textures for all 14 myth beasts below.
        e.registerEntityRenderer(MythEntities.TARNMARE.get(), ctx -> new MythPlaceholderRenderer<>(ctx, PLACEHOLDER_LAYER, 1.0F, 1.5F, 1.6F, 0.8F));
        e.registerEntityRenderer(MythEntities.STIFFWALKER.get(), ctx -> new MythPlaceholderRenderer<>(ctx, PLACEHOLDER_LAYER, 0.7F, 1.9F, 0.6F, 0.5F));
        e.registerEntityRenderer(MythEntities.GRAVEWRAPPED.get(), ctx -> new MythPlaceholderRenderer<>(ctx, PLACEHOLDER_LAYER, 0.75F, 2.0F, 0.65F, 0.55F));
        e.registerEntityRenderer(MythEntities.TALISMAN_TORN.get(), ctx -> new MythPlaceholderRenderer<>(ctx, PLACEHOLDER_LAYER, 0.85F, 2.1F, 0.7F, 0.6F));
        e.registerEntityRenderer(MythEntities.SHRIKEFLOCK.get(), ctx -> new MythPlaceholderRenderer<>(ctx, PLACEHOLDER_LAYER, 0.7F, 0.9F, 0.9F, 0.4F));
        e.registerEntityRenderer(MythEntities.SNATCHWING.get(), ctx -> new MythPlaceholderRenderer<>(ctx, PLACEHOLDER_LAYER, 0.8F, 1.3F, 0.8F, 0.45F));
        e.registerEntityRenderer(MythEntities.ONESTILT.get(), ctx -> new MythPlaceholderRenderer<>(ctx, PLACEHOLDER_LAYER, 0.8F, 2.3F, 0.8F, 0.5F));
        e.registerEntityRenderer(MythEntities.HOOKWING.get(), ctx -> new MythPlaceholderRenderer<>(ctx, PLACEHOLDER_LAYER, 1.6F, 2.2F, 2.2F, 1.0F));
        e.registerEntityRenderer(MythEntities.HOARDMAW.get(), ctx -> new MythPlaceholderRenderer<>(ctx, PLACEHOLDER_LAYER, 1.0F, 0.9F, 1.1F, 0.5F));
        e.registerEntityRenderer(MythEntities.LUMENHOOF.get(), ctx -> new MythPlaceholderRenderer<>(ctx, PLACEHOLDER_LAYER, 1.0F, 1.9F, 1.5F, 0.65F));
        e.registerEntityRenderer(MythEntities.LOREHORN.get(), ctx -> new MythPlaceholderRenderer<>(ctx, PLACEHOLDER_LAYER, 1.2F, 2.1F, 1.6F, 0.75F));
        e.registerEntityRenderer(MythEntities.MARBLEWIDOW.get(), ctx -> new MythPlaceholderRenderer<>(ctx, PLACEHOLDER_LAYER, 1.3F, 2.9F, 1.3F, 0.85F));
        e.registerEntityRenderer(MythEntities.MISMANE.get(), ctx -> new MythPlaceholderRenderer<>(ctx, PLACEHOLDER_LAYER, 2.2F, 3.5F, 2.8F, 1.3F));
        e.registerEntityRenderer(MythEntities.THRICEMAW.get(), ctx -> new MythPlaceholderRenderer<>(ctx, PLACEHOLDER_LAYER, 2.6F, 3.6F, 3.0F, 1.5F));

        // Projectiles.
        e.registerEntityRenderer(MythEntities.BRONZE_QUILL_ARROW.get(), ctx -> new ArrowRenderer<BronzeQuillArrowEntity>(ctx) {
            @Override
            public ResourceLocation getTextureLocation(BronzeQuillArrowEntity entity) {
                return ARROW_TEX;
            }
        });
        e.registerEntityRenderer(MythEntities.STONE_SPIT.get(), ThrownItemRenderer::new);
    }
}
