package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.jobs.PlayerJob;
import com.projectzero.leveling.PlayerStats;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client-side Forge bus events. Keeps local caches clean when disconnecting from a world or server. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {}

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientStatsCache.set(new PlayerStats());
        ClientJobCache.set(PlayerJob.NONE, null);
        ClientSkillsCache.reset();
        ClientTitlesCache.reset();
        ClientBonusCache.reset();
        ClientCompanionsCache.reset();
        VisionOverlayState.reset();
        ClientWornGear.clear();
        com.projectzero.client.manners.PlayerManners.clear();
        com.projectzero.client.manners.FaceMap.clear();
        ClientSkillVisuals.clear();
        SystemNoticeOverlay.clear();
        ClientStandingCache.clear();
        ClientGuildCache.clear();
        ClientGrandmasterCache.clear();
        ClientWeaponMasteryCache.clear();
        com.projectzero.npc.moments.NpcMomentRegistry.clearClientMoments();
        com.projectzero.client.story.ClientStoryCache.clear();
        com.projectzero.client.guide.ClientGuideCache.clear();
        ClientAfterimageCache.clear();
        ClientSealedZoneCache.clear();
        ClientSense.clear();
        ClientRiteCache.clear();
        ClientRedGateCache.clear();
        TrainFadeOverlay.reset();
        com.projectzero.client.map.ClientExploration.clear();
        com.projectzero.client.map.WorldMapMarkers.clear();
        com.projectzero.client.map.WorldChart.clear();
        com.projectzero.client.map.MapTileCache.clear(net.minecraft.client.Minecraft.getInstance());
        com.projectzero.client.anim.MeleeAttackClient.resetDrawState();
        ClientStaminaCache.reset();
        ClientDodgeHandler.reset();
        com.projectzero.combat.moves.MoveSetLoader.resetClientSets();
        GauntletLayer.clearCache();
        BackpackMotion.clear();
    }

    /** Gauntlets on the first-person arm (empty hand). Vanilla draws the arm right after. */
    @SubscribeEvent
    public static void onRenderArm(RenderArmEvent event) {
        if (!GauntletLayer.shouldRenderFromArmEvent()) return;
        GauntletLayer.renderFirstPerson(event.getPoseStack(), event.getMultiBufferSource(),
                event.getPackedLight(), event.getPlayer(), event.getArm());
    }

    /** Restores client sprint state during a run-slash keep window so vanilla attack stop-sprint does not flicker. */
    @SubscribeEvent
    public static void onClientTick(net.minecraftforge.event.TickEvent.ClientTickEvent.Post event) {
        ClientRedGateCache.clientTick();
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.player == null) return;
        for (ClientSkillVisuals.Visual v : ClientSkillVisuals.active()) {
            if (v.kind == ClientSkillVisuals.Kind.SPRINT_KEEP && v.entityId == mc.player.getId()) {
                if (mc.player.getFoodData().getFoodLevel() > 6 || mc.player.getAbilities().mayfly) {
                    mc.player.setSprinting(true);
                }
                break;
            }
        }
    }
}
