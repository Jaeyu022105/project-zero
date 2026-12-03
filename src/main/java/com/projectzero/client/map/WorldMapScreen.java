package com.projectzero.client.map;

import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import com.projectzero.client.ClientSealedZoneCache;
import com.projectzero.client.ClientWaypointCache;
import com.projectzero.gates.GateRank;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Set;

/** Full-screen System map. Its terrain view is backed only by already-discovered, loaded chunks. */
public final class WorldMapScreen extends Screen {
    private static final int PANEL = 0xE00A1220;
    private static final int FRAME = 0xFF3FD0FF;
    private static final int LABEL = 0xFF7FE8FF;
    private static final int MUTED = 0xFF8090A0;
    private static final int DEEP = 0xFF071321;
    private final boolean[] visible = {true, true, true, true, true}; // gates, zones, waypoints, players, objective
    private final double[] zoomLevels = {4D, 2D, 1D, 0.5D, 0.25D, 0.125D, 0.0625D};
    private int zoomIndex = 2;
    private double centerX, centerZ;
    private boolean dragging;
    private double dragX, dragY;
    private long lastClickAt;
    private double lastClickX, lastClickY;
    private int mapX, mapY, mapW, mapH, sideX;
    private int caveLayerY;
    private boolean caveLayer;
    private List<Component> hoverTooltip;

    public WorldMapScreen() {
        super(Component.translatable("screen.projectzero.world_map"));
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.level != null) {
            centerX = mc.player.getX();
            centerZ = mc.player.getZ();
            caveLayerY = mc.player.blockPosition().getY();
            caveLayer = isCaveLayer(mc.level, mc.player.blockPosition());
        }
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        layout();
        if (!isContinentView()) {
            double scale = zoom();
            int minX = (int) Math.floor(centerX - mapW / (2D * scale));
            int maxX = (int) Math.ceil(centerX + mapW / (2D * scale));
            int minZ = (int) Math.floor(centerZ - mapH / (2D * scale));
            int maxZ = (int) Math.ceil(centerZ + mapH / (2D * scale));
            MapTileCache.prepare(mc.level, minX, maxX, minZ, maxZ, caveLayer, caveLayerY);
            MapTileCache.tick(mc.level);
        }
    }

    @Override public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0xFF030914);
        for (int y = 0; y < height; y += 4) g.fill(0, y, width, y + 1, 0x0B3FD0FF);
    }

    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        layout();
        hoverTooltip = null;
        g.fill(12, 10, width - 12, height - 10, PANEL);
        g.renderOutline(12, 10, width - 24, height - 20, FRAME);
        g.renderOutline(14, 12, width - 28, height - 24, 0x553FD0FF);
        Minecraft mc = Minecraft.getInstance();
        String dimension = mc.level == null ? "UNKNOWN" : dimensionName(mc.level);
        String coords = mc.player == null ? "" : String.format("X %d   Y %d   Z %d", mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ());
        g.drawString(font, Component.translatable("screen.projectzero.world_map").getString().toUpperCase(), 24, 19, LABEL, false);
        g.drawCenteredString(font, dimension, width / 2, 19, 0xFFFFFFFF);
        g.drawString(font, coords, width - 24 - font.width(coords), 19, MUTED, false);
        g.fill(22, 34, width - 22, 35, 0x803FD0FF);
        drawMap(g, mouseX, mouseY);
        drawSidePanel(g, mouseX, mouseY);
        if (WorldMapMarkers.objectiveLine() != null) {
            String objective = font.plainSubstrByWidth(WorldMapMarkers.objectiveLine().getString(), Math.max(0, width - 48));
            g.drawString(font, objective, 24, height - 42, 0xFF7FE8FF, false);
        }
        g.drawString(font, Component.translatable("screen.projectzero.world_map.close").getString(), 24, height - 24, MUTED, false);
        if (hoverTooltip != null) g.renderComponentTooltip(font, hoverTooltip, mouseX, mouseY);
    }

    private void drawMap(GuiGraphics g, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getInstance();
        g.fill(mapX - 2, mapY - 2, mapX + mapW + 2, mapY + mapH + 2, DEEP);
        g.renderOutline(mapX - 2, mapY - 2, mapW + 4, mapH + 4, FRAME);
        g.enableScissor(mapX, mapY, mapX + mapW, mapY + mapH);
        g.fill(mapX, mapY, mapX + mapW, mapY + mapH, 0xFF050B13);
        if (isContinentView()) {
            String label = Component.translatable("screen.projectzero.world_map.continent_stub").getString();
            g.drawCenteredString(font, label, mapX + mapW / 2, mapY + mapH / 2, LABEL);
        } else if (mc.level != null) {
            drawTiles(g);
            drawCharted(g, mc.level);
            drawMarkers(g, mc.level, mouseX, mouseY);
            drawPlayerArrow(g, mc.player);
        }
        g.disableScissor();
        drawScale(g);
        String layer = Component.translatable(caveLayer ? "screen.projectzero.world_map.cave_layer" : "screen.projectzero.world_map.surface_layer").getString();
        g.drawString(font, layer, mapX + 7, mapY + mapH - 12, MUTED, false);
    }

    private void drawTiles(GuiGraphics g) {
        double scale = zoom();
        for (MapTileCache.TileView tile : MapTileCache.visibleTiles(scale)) {
            double left = tile.x() * (double) MapTileCache.TILE_BLOCKS;
            double top = tile.z() * (double) MapTileCache.TILE_BLOCKS;
            int x = (int) Math.floor(mapX + mapW / 2D + (left - centerX) * scale);
            int y = (int) Math.floor(mapY + mapH / 2D + (top - centerZ) * scale);
            int size = Math.max(1, (int) Math.ceil(MapTileCache.TILE_BLOCKS * scale));
            if (x + size < mapX || y + size < mapY || x > mapX + mapW || y > mapY + mapH) continue;
            g.blit(tile.texture(), x, y, 0, 0, size, size, tile.textureSize(), tile.textureSize());
        }
    }

    private void drawCharted(GuiGraphics g, Level level) {
        double scale = zoom();
        Set<Long> chunks = ClientExploration.chartedChunks(level.dimension().location());
        int chunkSize = Math.max(1, (int) Math.ceil(16D * scale));
        for (long packed : chunks) {
            int cx = ChunkPos.getX(packed), cz = ChunkPos.getZ(packed);
            int x = (int) Math.round(mapX + mapW / 2D + (cx * 16D - centerX) * scale);
            int y = (int) Math.round(mapY + mapH / 2D + (cz * 16D - centerZ) * scale);
            if (x + chunkSize < mapX || y + chunkSize < mapY || x > mapX + mapW || y > mapY + mapH) continue;
            BlockPos probe = new BlockPos(cx * 16 + 8, level.getMinBuildHeight(), cz * 16 + 8);
            int color = level.hasChunkAt(probe)
                    ? 0xA0000000 | (BiomeColors.getAverageGrassColor(level, probe) & 0x00FFFFFF)
                    : 0xB0184052;
            g.fill(x, y, x + chunkSize, y + chunkSize, color);
            if (!level.hasChunkAt(probe)) {
                for (int d = -chunkSize; d < chunkSize; d += 4) {
                    int hx = x + d;
                    int hy = y + chunkSize - 1;
                    int sx = Math.max(x, hx), sy = Math.max(y, hy - Math.min(3, d + chunkSize));
                    if (sx < x + chunkSize && sy < y + chunkSize) g.fill(sx, sy, Math.min(x + chunkSize, sx + 1), sy + 3, 0x6059DDF5);
                }
            }
        }
    }

    private void drawMarkers(GuiGraphics g, Level level, int mouseX, int mouseY) {
        if (visible[0]) {
            for (WorldMapMarkers.Gate gate : WorldMapMarkers.gates(level.dimension().location())) {
                int[] p = screen(gate.pos().getX(), gate.pos().getZ());
                g.fill(p[0] - 3, p[1] - 3, p[0] + 4, p[1] + 4, gate.rank().argb());
                g.renderOutline(p[0] - 4, p[1] - 4, 9, 9, gate.broken() ? 0xFFFF6573 : 0xFF071321);
                if (near(mouseX, mouseY, p[0], p[1], 7)) hoverTooltip = List.of(Component.literal(gate.rank().name() + "-RANK GATE"));
            }
        }
        if (visible[1]) {
            for (var zone : ClientSealedZoneCache.zones()) {
                int[] p = screen(zone.center().getX(), zone.center().getZ());
                int r = Math.max(3, (int) Math.round(zone.radius() * zoom()));
                circle(g, p[0], p[1], r, zone.rank().argb(), 0xA8000000 | (zone.rank().argb() & 0x00FFFFFF));
            }
        }
        if (visible[2]) {
            for (var waypoint : ClientWaypointCache.entries()) {
                if (!waypoint.valid() || !waypoint.dimension().equals(level.dimension().location())) continue;
                BlockPos pos = BlockPos.of(waypoint.pos());
                int[] p = screen(pos.getX(), pos.getZ());
                g.fill(p[0] - 2, p[1] - 2, p[0] + 3, p[1] + 3, 0xFF55E8FF);
                if (near(mouseX, mouseY, p[0], p[1], 6)) hoverTooltip = List.of(Component.literal(waypoint.name()));
            }
        }
        if (visible[3] && Minecraft.getInstance().player != null) {
            for (var player : level.players()) {
                if (player == Minecraft.getInstance().player) continue;
                int[] p = screen(player.getBlockX(), player.getBlockZ());
                g.fill(p[0] - 2, p[1] - 2, p[0] + 3, p[1] + 3, 0xFFFFFFFF);
                if (near(mouseX, mouseY, p[0], p[1], 6)) hoverTooltip = List.of(Component.literal(player.getGameProfile().getName()));
            }
        }
        if (visible[4] && WorldMapMarkers.objective() != null) {
            BlockPos objective = WorldMapMarkers.objective();
            int[] p = screen(objective.getX(), objective.getZ());
            g.fill(p[0] - 3, p[1] - 3, p[0] + 4, p[1] + 4, 0xFFFFD34D);
            if (WorldMapMarkers.objectiveLine() != null && near(mouseX, mouseY, p[0], p[1], 8)) {
                hoverTooltip = List.of(WorldMapMarkers.objectiveLine());
            }
        }
    }

    private void drawPlayerArrow(GuiGraphics g, net.minecraft.client.player.LocalPlayer player) {
        if (player == null) return;
        int x = mapX + mapW / 2, y = mapY + mapH / 2;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(180F - player.getYRot()));
        g.fill(-1, -6, 2, 3, 0xFFFFFFFF);
        g.fill(-4, 1, -1, 5, LABEL);
        g.fill(2, 1, 5, 5, LABEL);
        g.pose().popPose();
    }

    private void drawSidePanel(GuiGraphics g, int mouseX, int mouseY) {
        g.fill(sideX, mapY - 2, width - 22, mapY + mapH + 2, 0xB8081420);
        g.renderOutline(sideX, mapY - 2, width - 22 - sideX, mapH + 4, 0x803FD0FF);
        int y = mapY + 8;
        g.drawString(font, Component.translatable("screen.projectzero.world_map.markers").getString(), sideX + 8, y, LABEL, false);
        String[] names = {
                "screen.projectzero.world_map.gates", "screen.projectzero.world_map.zones",
                "screen.projectzero.world_map.waypoints", "screen.projectzero.world_map.players",
                "screen.projectzero.world_map.objective"};
        for (int i = 0; i < names.length; i++) {
            int rowY = y + 20 + i * 19;
            int c = visible[i] ? LABEL : MUTED;
            g.fill(sideX + 8, rowY + 2, sideX + 15, rowY + 9, visible[i] ? 0xFF3FD0FF : 0xFF243443);
            g.drawString(font, Component.translatable(names[i]).getString(), sideX + 20, rowY, c, false);
            if (mouseX >= sideX + 6 && mouseX <= width - 28 && mouseY >= rowY - 3 && mouseY <= rowY + 12) {
                g.fill(sideX + 5, rowY - 3, width - 27, rowY + 12, 0x203FD0FF);
            }
        }
        int homeY = y + 132;
        g.fill(sideX + 7, homeY, width - 29, homeY + 20, 0xFF0D2733);
        g.renderOutline(sideX + 7, homeY, width - sideX - 36, 20, FRAME);
        g.drawCenteredString(font, Component.translatable("screen.projectzero.world_map.center").getString(), (sideX + width - 29) / 2, homeY + 6, LABEL);
        String zoomText = Component.translatable("screen.projectzero.world_map.zoom", zoom() < 1D ? "1/" + Math.round(1D / zoom()) : String.valueOf((int) zoom())).getString();
        g.drawString(font, zoomText, sideX + 8, homeY + 30, MUTED, false);
    }

    private void drawScale(GuiGraphics g) {
        int blocks = Math.max(1, (int) Math.round(96D / zoom()));
        int px = Math.max(4, (int) Math.round(blocks * zoom()));
        int x = mapX + mapW - px - 12, y = mapY + 12;
        g.fill(x, y, x + px, y + 2, 0xFFFFFFFF);
        g.fill(x, y - 2, x + 2, y + 4, 0xFFFFFFFF);
        g.fill(x + px - 2, y - 2, x + px, y + 4, 0xFFFFFFFF);
        g.drawString(font, Component.translatable("screen.projectzero.world_map.scale", blocks).getString(), x, y + 6, 0xFFFFFFFF, false);
    }

    private static void circle(GuiGraphics g, int cx, int cy, int radius, int color, int fill) {
        int steps = Math.max(20, Math.min(180, radius * 5));
        for (int i = 0; i < steps; i++) {
            double a = i * Math.PI * 2D / steps;
            int x = cx + (int) Math.round(Math.cos(a) * radius);
            int y = cy + (int) Math.round(Math.sin(a) * radius);
            g.fill(x - 1, y - 1, x + 2, y + 2, color);
        }
        if (radius > 5) g.fill(cx - 1, cy - 1, cx + 2, cy + 2, fill);
    }

    private int[] screen(int blockX, int blockZ) {
        return new int[]{(int) Math.round(mapX + mapW / 2D + (blockX - centerX) * zoom()),
                (int) Math.round(mapY + mapH / 2D + (blockZ - centerZ) * zoom())};
    }

    private void layout() {
        mapX = 22; mapY = 48; mapW = Math.max(120, width - 188); mapH = Math.max(80, height - 92);
        sideX = mapX + mapW + 14;
    }

    private boolean isContinentView() { return zoomIndex == zoomLevels.length - 1; }
    private double zoom() { return zoomLevels[zoomIndex]; }
    private static boolean near(double mx, double my, double x, double y, double r) {
        return Math.abs(mx - x) <= r && Math.abs(my - y) <= r;
    }

    private static String dimensionName(Level level) {
        var id = level.dimension().location();
        if (id.equals(Level.OVERWORLD.location())) return "OVERWORLD";
        if (id.equals(Level.NETHER.location())) return "THE NETHER";
        if (id.equals(Level.END.location())) return "THE END";
        String key = "dimension." + id.getNamespace() + "." + id.getPath();
        Component translated = Component.translatable(key);
        String name = translated.getString();
        return name.equals(key) ? id.toString().toUpperCase() : name.toUpperCase();
    }

    private static boolean isCaveLayer(Level level, BlockPos pos) {
        return level.dimensionType().hasCeiling() || level.dimension().location().equals(ProjectZero.id("dungeon"))
                || level.hasChunkAt(pos) && !level.canSeeSky(pos);
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseX >= sideX && mouseX < width - 22) {
            int row = (int) ((mouseY - (mapY + 8 + 20)) / 19);
            if (row >= 0 && row < visible.length) {
                visible[row] = !visible[row];
                return true;
            }
            int homeY = mapY + 8 + 132;
            if (mouseY >= homeY && mouseY <= homeY + 20) { centerOnPlayer(); return true; }
        }
        if (button == 0 && mouseX >= mapX && mouseX <= mapX + mapW && mouseY >= mapY && mouseY <= mapY + mapH) {
            long now = System.currentTimeMillis();
            if (now - lastClickAt < 320 && Math.abs(mouseX - lastClickX) < 4 && Math.abs(mouseY - lastClickY) < 4) {
                centerOnPlayer();
                lastClickAt = 0;
                return true;
            }
            lastClickAt = now; lastClickX = mouseX; lastClickY = mouseY;
            dragging = true; dragX = mouseX; dragY = mouseY;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging && button == 0) {
            centerX -= dragX / zoom();
            centerZ -= dragY / zoom();
            this.dragX = mouseX; this.dragY = mouseY;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX < mapX || mouseX > mapX + mapW || mouseY < mapY || mouseY > mapY + mapH) {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        double beforeX = centerX + (mouseX - (mapX + mapW / 2D)) / zoom();
        double beforeZ = centerZ + (mouseY - (mapY + mapH / 2D)) / zoom();
        zoomIndex = Math.max(0, Math.min(zoomLevels.length - 1, zoomIndex + (scrollY > 0 ? -1 : 1)));
        centerX = beforeX - (mouseX - (mapX + mapW / 2D)) / zoom();
        centerZ = beforeZ - (mouseY - (mapY + mapH / 2D)) / zoom();
        return true;
    }

    @Override public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_M || keyCode == GLFW.GLFW_KEY_ESCAPE) { onClose(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override public void onClose() { Minecraft.getInstance().setScreen(null); }

    private void centerOnPlayer() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) { centerX = mc.player.getX(); centerZ = mc.player.getZ(); }
    }
}
