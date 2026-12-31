package com.projectzero.client.reach;

import com.projectzero.ProjectZero;
import com.projectzero.client.wave.WaveClient;
import com.projectzero.client.wave.WaveRenderer;
import com.projectzero.client.wave.WaveRig;
import com.projectzero.reach.ReachContent;
import com.projectzero.reach.ReachHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;
import java.util.function.Supplier;

/** Client registration for the hidden realms (§16h): the bodies come from tools/mobs/reach_beasts.py. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ReachClient {
    private ReachClient() {}

    private record Entry(RegistryObject<? extends EntityType<?>> type, String id, Supplier<LayerDefinition> layer, WaveRig rig, float shadow, float scale) {}

    private static WaveRig rig(float stride, float gait, float bob, float tail) { return new WaveRig(stride, gait, bob, tail, 0.5F, 0.5F, 0F, false, 0.05F, 0F, false); }

    private static final WaveRig GREAT = rig(0.42F, 0.5F, 0.4F, 0.1F);
    private static final List<Entry> ENTRIES = List.of(
            new Entry(ReachContent.PLUMB_WARDEN, "plumb_warden", ReachLayers::plumb_warden, rig(0.5F, 0.6F, 0.3F, 0.1F), 0.6F, 1.2F),
            new Entry(ReachContent.VIGIL_LION, "vigil_lion", ReachLayers::vigil_lion, rig(0.7F, 0.65F, 0.4F, 0.16F), 0.9F, 1.25F),
            new Entry(ReachContent.WATCHWHEEL, "watchwheel", ReachLayers::watchwheel, WaveRig.floater(0.25F, 0.3F, 0.05F), 0.5F, 1.15F),
            new Entry(ReachContent.ASHLISTENER, "ashlistener", ReachLayers::ashlistener, rig(0.8F, 0.75F, 0.4F, 0.3F), 0.7F, 1.15F),
            new Entry(ReachContent.CHAINHAUL, "chainhaul", ReachLayers::chainhaul, rig(0.5F, 0.6F, 0.6F, 0.1F), 0.9F, 1.55F),
            new Entry(ReachContent.CINDERWING, "cinderwing", ReachLayers::cinderwing, WaveRig.bird(0.7F, 0.55F, 0.75F), 0.6F, 1.35F),
            new Entry(ReachContent.DAWNHART, "dawnhart", ReachLayers::dawnhart, rig(0.6F, 0.5F, 0.4F, 0.2F), 1.6F, 2.0F),
            new Entry(ReachContent.STILLWADER, "stillwader", ReachLayers::stillwader, rig(0.45F, 0.5F, 0.4F, 0.15F), 1.4F, 2.2F),
            new Entry(ReachContent.STORMWRIGHT, "stormwright", ReachLayers::stormwright, GREAT, 1.4F, 2.2F),
            new Entry(ReachContent.CAIRNBACK, "cairnback", ReachLayers::cairnback, rig(0.5F, 0.55F, 0.4F, 0.2F), 2.4F, 2.1F),
            new Entry(ReachContent.SLAGWARDEN, "slagwarden", ReachLayers::slagwarden, GREAT, 1.9F, 2.7F),
            new Entry(ReachContent.GLOAMGULLET, "gloamgullet", ReachLayers::gloamgullet, rig(0.45F, 0.6F, 0.5F, 0.2F), 2.4F, 1.7F));
    static final WaveRig KEEPER = rig(0.36F, 0.4F, 0.4F, 0.1F);

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        ReachLayers.init();
        for (Entry x : ENTRIES) e.registerLayerDefinition(WaveClient.layer(x.id), x.layer);
        e.registerLayerDefinition(WaveClient.layer("veilkeeper"), ReachLayers::veilkeeper);
        e.registerLayerDefinition(WaveClient.layer("angel_dress"), ReachLayers::angel_dress);
        e.registerLayerDefinition(WaveClient.layer("devil_dress"), ReachLayers::devil_dress);
    }

    @SubscribeEvent
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers e) {
        for (Entry x : ENTRIES) e.registerEntityRenderer((EntityType) x.type.get(), ctx -> new WaveRenderer(ctx, WaveClient.layer(x.id), x.id, x.rig, x.shadow, x.scale, false));
        e.registerEntityRenderer(ReachContent.VEILKEEPER.get(), VeilkeeperRenderer::new);
        e.registerEntityRenderer(ReachContent.HOUR_BLADE.get(), HourBladeRenderer::new);
        e.registerEntityRenderer(ReachContent.FOLK.get(), ReachFolkRenderer::new);
    }

    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent e) {
        ReachHooks.jumpKey = p -> p == Minecraft.getInstance().player && Minecraft.getInstance().options.keyJump.isDown();
    }
}
