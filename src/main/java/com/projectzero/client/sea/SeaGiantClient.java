package com.projectzero.client.sea;

import com.projectzero.ProjectZero;
import com.projectzero.registry.ModEntities;
import com.projectzero.sea.SeaEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client registration for the Hollowcry, the Moorback and the Mire Hydra (§33b, §33d). */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SeaGiantClient {
    private SeaGiantClient() {}

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(SeaPiece.layer("hollowcry_head"), SeaGiantLayers::hollowcry_head);
        e.registerLayerDefinition(SeaPiece.layer("hollowcry_link"), SeaGiantLayers::hollowcry_link);
        e.registerLayerDefinition(SeaPiece.layer("hollowcry_tail"), SeaGiantLayers::hollowcry_tail);
        e.registerLayerDefinition(SeaPiece.layer("moorback"), SeaGiantLayers::moorback);
        e.registerLayerDefinition(SeaPiece.layer("hydra_body"), SeaGiantLayers::hydra_body);
        e.registerLayerDefinition(SeaPiece.layer("hydra_neck"), SeaGiantLayers::hydra_neck);
        e.registerLayerDefinition(SeaPiece.layer("hydra_head"), SeaGiantLayers::hydra_head);
        e.registerLayerDefinition(SeaPiece.layer("hydra_elder_head"), SeaGiantLayers::hydra_elder_head);
        e.registerLayerDefinition(SeaPiece.layer("hydra_stump"), SeaGiantLayers::hydra_stump);
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(SeaEntities.HOLLOWCRY.get(), HollowcryRenderer::new);
        e.registerEntityRenderer(SeaEntities.MOORBACK.get(), MoorbackRenderer::new);
        e.registerEntityRenderer(ModEntities.MIRE_HYDRA.get(), MireHydraRenderer::new);
    }
}
