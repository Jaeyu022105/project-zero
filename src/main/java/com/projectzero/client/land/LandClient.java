package com.projectzero.client.land;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.client.MinimapOverlay;
import com.projectzero.land.build.Blueprints;
import com.projectzero.network.LandPackets.PlotView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/** The edges of plots: of all of them while a schematic is held, and of one the realtor pointed out for a while. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class LandClient {
    private LandClient() {}

    private static final int SHOW_TICKS = 20 * 90;
    private static List<PlotView> plots = List.of();
    private static int shown = -1, showFor;

    public static void plots(List<PlotView> all) { plots = all; }

    public static void show(int id) {
        shown = id;
        showFor = SHOW_TICKS;
        for (PlotView p : plots) {
            if (p.id() == id) MinimapOverlay.setObjective(Component.translatable("land.projectzero.marker", id), new BlockPos((p.x0() + p.x1()) / 2, p.y1(), (p.z0() + p.z1()) / 2));
        }
    }

    /** The plot a ground spot lies on, or null. */
    static PlotView at(int x, int y, int z) {
        for (PlotView p : plots) {
            if (x >= p.x0() && x <= p.x1() && z >= p.z0() && z <= p.z1() && (p.kind() == 0 || y >= p.y0() && y <= p.y1())) return p;
        }
        return null;
    }

    static boolean touchesOthers(int x0, int z0, int x1, int z1) {
        for (PlotView p : plots) if (p.kind() == 0 && x1 >= p.x0() && x0 <= p.x1() && z1 >= p.z0() && z0 <= p.z1()) return true;
        return false;
    }

    private static boolean hintHung;

    /** The game has no event for drawing over the screen here, so the hint goes into its own list of overlays. */
    private static void hangHint(Minecraft mc) {
        hintHung = true;
        try {
            for (java.lang.reflect.Field f : net.minecraft.client.gui.Gui.class.getDeclaredFields()) {
                if (f.getType() != net.minecraft.client.gui.LayeredDraw.class) continue;
                f.setAccessible(true);
                ((net.minecraft.client.gui.LayeredDraw) f.get(mc.gui)).add(BlueprintClient::renderHint);
                return;
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            ProjectZero.LOGGER.warn("LandClient: no place for the schematic's hint", e);
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!hintHung && mc.gui != null) hangHint(mc);
        if (showFor <= 0 || mc.player == null || mc.isPaused()) return;
        showFor--;
        for (PlotView p : plots) {
            // there: the marker has done its work
            if (p.id() == shown && mc.player.getX() > p.x0() - 4 && mc.player.getX() < p.x1() + 5 && mc.player.getZ() > p.z0() - 4 && mc.player.getZ() < p.z1() + 5 && showFor > 200) {
                showFor = 200;
                MinimapOverlay.setObjective(null, null);
            }
        }
        if (showFor == 0) MinimapOverlay.setObjective(null, null);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        plots = List.of();
        showFor = 0;
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || mc.level == null || mc.player == null || plots.isEmpty()) return;
        boolean plan = Blueprints.key(mc.player.getMainHandItem()) != null || Blueprints.key(mc.player.getOffhandItem()) != null;
        if (!plan && showFor <= 0) return;
        Vec3 cam = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        PoseStack pose = new PoseStack();
        pose.translate(-cam.x, -cam.y, -cam.z);
        for (PlotView p : plots) {
            if (!(plan || p.id() == shown) || Math.abs(p.x0() - cam.x) > 220 || Math.abs(p.z0() - cam.z) > 220) continue;
            float r = p.mine() == 1 ? .35F : p.mine() == 2 ? 1F : 1F, g = p.mine() == 1 ? .9F : p.mine() == 2 ? .35F : .83F, b = p.mine() == 1 ? 1F : p.mine() == 2 ? .3F : .3F;
            if (p.kind() == 1) {
                LevelRenderer.renderLineBox(pose, lines, p.x0(), p.y0(), p.z0(), p.x1() + 1, p.y1() + 1, p.z1() + 1, r, g, b, 1F);
                continue;
            }
            // a ribbon along the ground, block by block, with posts at the corners
            int step = 2;
            for (int x = p.x0(); x <= p.x1(); x += step) {
                rail(mc, pose, lines, x, p.z0(), Math.min(x + step, p.x1() + 1), p.z0(), 0, 0, r, g, b);
                rail(mc, pose, lines, x, p.z1(), Math.min(x + step, p.x1() + 1), p.z1(), 0, 1, r, g, b);
            }
            for (int z = p.z0(); z <= p.z1(); z += step) {
                rail(mc, pose, lines, p.x0(), z, p.x0(), Math.min(z + step, p.z1() + 1), 0, 0, r, g, b);
                rail(mc, pose, lines, p.x1(), z, p.x1(), Math.min(z + step, p.z1() + 1), 1, 0, r, g, b);
            }
        }
        buffers.endBatch(RenderType.lines());
    }

    private static void rail(Minecraft mc, PoseStack pose, VertexConsumer lines, int x0, int z0, int x1, int z1, int ox, int oz, float r, float g, float b) {
        double a = top(mc, x0, z0), c = top(mc, x1 > x0 ? x1 - 1 : x1, z1 > z0 ? z1 - 1 : z1);
        for (double h : new double[]{0.15, 1.1, 2.05}) {
            line(pose, lines, x0 + ox, a + h, z0 + oz, x1 + ox, c + h, z1 + oz, r, g, b);
        }
        line(pose, lines, x0 + ox, a, z0 + oz, x0 + ox, a + 2.05, z0 + oz, r, g, b);
    }

    private static double top(Minecraft mc, int x, int z) { return mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z); }

    private static void line(PoseStack pose, VertexConsumer c, double x0, double y0, double z0, double x1, double y1, double z1, float r, float g, float b) {
        Vec3 n = new Vec3(x1 - x0, y1 - y0, z1 - z0).normalize();
        var m = pose.last();
        c.addVertex(m, (float) x0, (float) y0, (float) z0).setColor(r, g, b, .9F).setNormal(m, (float) n.x, (float) n.y, (float) n.z);
        c.addVertex(m, (float) x1, (float) y1, (float) z1).setColor(r, g, b, .9F).setNormal(m, (float) n.x, (float) n.y, (float) n.z);
    }
}
