package com.projectzero.client.myth;

import com.projectzero.ProjectZero;
import com.projectzero.myth.MythEntities;
import com.projectzero.myth.projectile.BronzeQuillArrowEntity;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client registration for the §33e myth beasts' projectiles. The beasts themselves are wave mobs: their models and
 * renderers are registered in {@code client/wave/WaveClient} (models from {@code tools/mobs/myth_beasts.py}).
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MythClient {
    private MythClient() {}

    /** Bronze-tipped quill shaft (tools/textures/myth_items.py). */
    private static final ResourceLocation ARROW_TEX = ProjectZero.id("textures/entity/projectiles/bronze_quill_arrow.png");

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(MythEntities.BRONZE_QUILL_ARROW.get(), ctx -> new ArrowRenderer<BronzeQuillArrowEntity>(ctx) {
            @Override
            public ResourceLocation getTextureLocation(BronzeQuillArrowEntity entity) {
                return ARROW_TEX;
            }
        });
        e.registerEntityRenderer(MythEntities.STONE_SPIT.get(), ThrownItemRenderer::new);
    }
}
