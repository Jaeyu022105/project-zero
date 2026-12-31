package com.projectzero.client.motion;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import com.projectzero.config.ClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxPlayable;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** A disc sinks into the slot of its jukebox, and its rim shows as long as it is in there (DESIGN-DOCUMENT.md §48). */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class DiscInJukebox {
    private DiscInJukebox() {}

    private record Disc(ItemStack item, double since) {}
    private static final Map<BlockPos, Disc> DISCS = new HashMap<>();
    private static final double DROP = 0.45;

    private static double now() { return System.nanoTime() / 1.0E9; }

    /** The server never says which disc lies in a jukebox, but the music does. */
    @SubscribeEvent
    public static void onSound(PlaySoundEvent event) {
        if (event.getOriginalSound() == null || event.getOriginalSound().getSource() != SoundSource.RECORDS || !ClientConfig.BLOCK_MOTION.get()) return;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        BlockPos pos = BlockPos.containing(event.getOriginalSound().getX(), event.getOriginalSound().getY(), event.getOriginalSound().getZ());
        if (!(level.getBlockState(pos).getBlock() instanceof JukeboxBlock)) return;
        ResourceLocation sound = event.getOriginalSound().getLocation();
        for (Item i : BuiltInRegistries.ITEM) {
            JukeboxPlayable p = i.components().get(DataComponents.JUKEBOX_PLAYABLE);
            if (p == null || p.song().unwrap(level.registryAccess()).filter(s -> s.value().soundEvent().value().getLocation().equals(sound)).isEmpty()) continue;
            DISCS.put(pos, new Disc(new ItemStack(i), now()));
            return;
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) { DISCS.clear(); }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || DISCS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;
        Vec3 cam = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        PoseStack pose = new PoseStack();
        for (Iterator<Map.Entry<BlockPos, Disc>> it = DISCS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<BlockPos, Disc> e = it.next();
            BlockPos p = e.getKey();
            double age = now() - e.getValue().since;
            if (!level.isLoaded(p)) continue;
            BlockState s = level.getBlockState(p);
            if (!(s.getBlock() instanceof JukeboxBlock) || !s.getValue(JukeboxBlock.HAS_RECORD) && age > 1) {
                it.remove();
                continue;
            }
            if (cam.distanceToSqr(p.getCenter()) > 40 * 40) continue;
            float t = (float) Mth.clamp(age / DROP, 0, 1);
            pose.pushPose();
            pose.translate(p.getX() + 0.5 - cam.x, p.getY() + Mth.lerp(t * t, 1.62F, 0.90F) - cam.y, p.getZ() + 0.5 - cam.z);
            // the slot runs from west to east; the drawn disc lies in the lower part of its picture
            pose.mulPose(Axis.ZP.rotationDegrees((1 - t) * 40F));
            pose.scale(0.62F, 0.62F, 0.62F);
            mc.getItemRenderer().renderStatic(e.getValue().item, ItemDisplayContext.FIXED, LevelRenderer.getLightColor(level, p.above()), OverlayTexture.NO_OVERLAY, pose, buffers, level, 0);
            pose.popPose();
        }
        buffers.endBatch();
    }
}
