package com.projectzero.client.sea.swell;

import com.projectzero.ProjectZero;
import com.projectzero.config.ClientConfig;
import com.projectzero.sea.swell.ClientSeaState;
import com.projectzero.sea.swell.SeaService;
import com.projectzero.sea.swell.SeaSwellEvents;
import com.projectzero.sea.swell.SeaSwimming;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

/** The sea on the player's own screen: its clock, its foam, and what it is like to be under a wave (§36l). */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientSwell {
    private ClientSwell() {}

    private static ClientLevel lastLevel;
    /** The game's time, but without the small jumps when the server corrects it: the sea would twitch. */
    private static double clock, clockBefore;

    /** The sea round the player, or null where there is none or it is switched off. */
    public static @Nullable SeaService.Sea sea() {
        ClientLevel level = Minecraft.getInstance().level;
        return level == null || !ClientConfig.MOVING_SEA.get() ? null : SeaService.of(level);
    }

    /** Runs before the entities tick, so hulls feel the sea of this tick. */
    @SubscribeEvent
    public static void onTickStart(TickEvent.ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        SeaService.Sea sea = sea();
        if (sea == null || mc.level == null || mc.isPaused()) return;
        double now = mc.level.getGameTime() + 1;
        if (mc.level != lastLevel) {
            lastLevel = mc.level;
            clock = now;
            sea.rough = ClientSeaState.rough;
            ClientSeaState.forgetWhirl();
            FoamMap.clear();
        }
        clockBefore = clock;
        clock += 1;
        clock += Math.abs(now - clock) > 40 ? now - clock : (now - clock) * 0.05;
        sea.roughBefore = sea.rough;
        sea.rough += (ClientSeaState.rough - sea.rough) * 0.08F;
        sea.swell.set(sea.rough, sea.share, clock);
        ClientSeaState.steer(sea.swell.whirl);
    }

    @SubscribeEvent
    public static void onTickEnd(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        SeaService.Sea sea = sea();
        if (sea == null || mc.level == null || mc.isPaused()) return;
        SeaSwellEvents.carryBoats(mc.level, sea);
        if (mc.player != null && mc.player.input != null) SeaSwimming.carryPlayer(mc.player, mc.player.input.jumping);
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        if (SeaSheet.wanted(sea, cam)) {
            SeaSheet.readCover(sea, cam);
            FoamMap.tick(cam.x, cam.z);
        }
    }

    static double clock(float partial) { return Mth.lerp(partial, clockBefore, clock); }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        SeaService.Sea sea = sea();
        if (sea != null) SeaSheet.render(sea, event);
    }

    @SubscribeEvent
    public static void onChunk(ChunkEvent.Load event) {
        if (!event.getLevel().isClientSide()) return;
        SeaService.Sea sea = sea();
        if (sea == null) return;
        sea.cover.forget(event.getChunk().getPos().x, event.getChunk().getPos().z);
        SeaSheet.stale();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        lastLevel = null;
        FoamMap.clear();
    }

    // ------------------------------------------------------------------ inside a wave, over the blocks' own water

    /** How far under the drawn sea the eye is where the blocks say it is in the air. */
    private static double under(ViewportEvent event) {
        SeaService.Sea sea = sea();
        if (sea == null || event.getCamera().getFluidInCamera() != FogType.NONE) return 0;
        Vec3 eye = event.getCamera().getPosition();
        double still = sea.cover.still(), floor = sea.floor(eye.x, eye.z);
        if (eye.y < floor - (floor < still ? 2.2 : 0.2) || eye.y > still + 16) return 0;
        double top = sea.surface(eye.x, eye.z);
        return top - still < 0.05 && floor >= still ? 0 : Math.max(0, top - eye.y);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onFog(ViewportEvent.RenderFog event) {
        if (under(event) <= 0) return;
        event.setNearPlaneDistance(-6F);
        event.setFarPlaneDistance(34F);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onFogColour(ViewportEvent.ComputeFogColor event) {
        if (under(event) <= 0 || Minecraft.getInstance().level == null) return;
        float[] c = SeaSheet.DEEP;
        float l = SeaSheet.daylight(Minecraft.getInstance().level, (float) event.getPartialTick());
        event.setRed(c[0] * 1.5F * l);
        event.setGreen(c[1] * 1.5F * l);
        event.setBlue(c[2] * 1.5F * l);
    }
}
