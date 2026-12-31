package com.projectzero.client.map;

import com.projectzero.ProjectZero;
import com.projectzero.client.ClientSealedZoneCache;
import com.projectzero.client.ClientWaypointCache;
import com.projectzero.client.hud.HudShapes;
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
    private final boolean[] visible = {true, true, true, true, true, true}; // gates, zones, waypoints, players, objective, creatures
    private final MapRelief relief = new MapRelief();
    private boolean turning;
    private final double[] zoomLevels = {4D, 2D, 1D, 0.5D, 0.25D, 0.125D, 0.0625D};
    private int zoomIndex = 2;
    private double centerX, centerZ;
    private boolean dragging;
    private double dragX, dragY;
    /** Height of a legend row, of a button, and the space between the blocks of the side panel. */
    private static final int ROW = 15, BUTTON = 15, GAP = 4;
    private long lastClickAt;
    private double lastClickX, lastClickY;
    private int mapX, mapY, mapW, mapH;
    /** Side panel: its box, its first legend row, and its two rows of buttons. */
    private int sideX, sideRight, sideBottom, rowsY, viewY, homeY;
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
            if (relief()) {
                // Seen at a slant and from any side, the window reaches farther than straight from above.
                int more = (int) Math.ceil(Math.max(mapW, mapH) * 0.35D / scale);
                minX -= more; maxX += more; minZ -= more; maxZ += more;
            }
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
        // Opaque backdrop first, so the HUD and hotbar don't show through the window.
        renderBackground(g, mouseX, mouseY, partialTick);
        g.fill(12, 10, width - 12, height - 10, PANEL);
        g.renderOutline(12, 10, width - 24, height - 20, FRAME);
        g.renderOutline(14, 12, width - 28, height - 24, 0x553FD0FF);
        Minecraft mc = Minecraft.getInstance();
        String dimension = mc.level == null ? "UNKNOWN" : dimensionName(mc.level);
        String coords = mc.player == null ? "" : String.format("X %d   Y %d   Z %d", mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ());
        String title = Component.translatable("screen.projectzero.world_map").getString().toUpperCase();
        g.drawString(font, title, 24, 19, LABEL, false);
        // Halfway between its neighbours, so long coordinates never run into it.
        centered(g, dimension, (24 + font.width(title) + width - 24 - font.width(coords)) / 2, 19, 0xFFFFFFFF);
        g.drawString(font, coords, width - 24 - font.width(coords), 19, MUTED, false);
        g.fill(22, 34, width - 22, 35, 0x803FD0FF);
        drawMap(g, mouseX, mouseY);
        drawSidePanel(g, mouseX, mouseY);
        int objY = height - 37;
        Component storyLine = com.projectzero.client.story.ClientStoryCache.objectiveLine();
        if (WorldMapMarkers.objectiveLine() != null) {
            g.drawString(font, fit(WorldMapMarkers.objectiveLine().getString(), mapW), 24, storyLine != null ? objY - 11 : objY, 0xFF7FE8FF, false);
        }
        // Main story track beneath Association bounty line (§24f) — TODO(claude-art): story icon.
        if (storyLine != null) {
            g.drawString(font, fit("◆ " + storyLine.getString(), mapW), 24, objY, com.projectzero.story.StoryRules.STORY_MARKER_ARGB, false);
        }
        String keys = Component.translatable("screen.projectzero.world_map.close").getString();
        if (relief()) keys += "     " + Component.translatable("screen.projectzero.world_map.turn").getString();
        g.drawString(font, fit(keys, mapW), 24, height - 24, MUTED, false);
        if (hoverTooltip != null) g.renderComponentTooltip(font, hoverTooltip, mouseX, mouseY);
    }

    private void drawMap(GuiGraphics g, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getInstance();
        g.fill(mapX - 2, mapY - 2, mapX + mapW + 2, mapY + mapH + 2, DEEP);
        g.renderOutline(mapX - 2, mapY - 2, mapW + 4, mapH + 4, FRAME);
        g.enableScissor(mapX, mapY, mapX + mapW, mapY + mapH);
        g.fill(mapX, mapY, mapX + mapW, mapY + mapH, relief() ? 0xFFAEBBCD : 0xFF050B13);
        if (isContinentView()) {
            hoverTooltip = WorldChart.draw(g, font, mapX, mapY, mapW, mapH, inside(mouseX, mouseY, mapX, mapY, mapX + mapW, mapY + mapH) ? mouseX : -999, mouseY);
        } else if (mc.level != null) {
            if (relief()) {
                relief.look(mapX, mapY, mapW, mapH, centerX, centerZ, zoom());
                relief.draw(g, mc.level.dimension().location());
            } else {
                drawTiles(g);
                drawCharted(g, mc.level);
            }
            if (visible[5]) drawCreatures(g, mc, mouseX, mouseY);
            drawMarkers(g, mc.level, mouseX, mouseY);
            drawPlayerArrow(g, mc.player);
        }
        g.disableScissor();
        if (isContinentView()) return;
        if (!relief()) drawScale(g);
        drawPlaceUnderMouse(g, mc, mouseX, mouseY);
        String layer = Component.translatable(caveLayer ? "screen.projectzero.world_map.cave_layer" : "screen.projectzero.world_map.surface_layer").getString();
        // On its own dark plate, like the place name: snow and sea are both too close to any one text color.
        g.fill(mapX + 3, mapY + 3, mapX + font.width(layer) + 12, mapY + 16, 0xB0071321);
        g.drawString(font, layer, mapX + 8, mapY + 6, 0xFFD8F4FF, false);
    }

    private void drawTiles(GuiGraphics g) {
        double scale = zoom();
        for (MapTileCache.TileView tile : MapTileCache.visibleTiles(scale)) {
            double left = tile.x() * (double) MapTileCache.TILE_BLOCKS;
            double top = tile.z() * (double) MapTileCache.TILE_BLOCKS;
            // Exact edges from both corners, so neighboring tiles meet without gaps or overlap at any zoom.
            int x = (int) Math.floor(mapX + mapW / 2D + (left - centerX) * scale);
            int y = (int) Math.floor(mapY + mapH / 2D + (top - centerZ) * scale);
            int x2 = (int) Math.floor(mapX + mapW / 2D + (left + MapTileCache.TILE_BLOCKS - centerX) * scale);
            int y2 = (int) Math.floor(mapY + mapH / 2D + (top + MapTileCache.TILE_BLOCKS - centerZ) * scale);
            if (x2 < mapX || y2 < mapY || x > mapX + mapW || y > mapY + mapH) continue;
            int ts = tile.textureSize();
            // Stretch the whole texture over the tile's screen size (the old call cropped or repeated it).
            g.blit(tile.texture(), x, y, Math.max(1, x2 - x), Math.max(1, y2 - y), 0F, 0F, ts, ts, ts, ts);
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

    /** The slanted scale model, for the open land; caves and the continent view stay flat. */
    private boolean relief() {
        return com.projectzero.config.ClientConfig.MAP_RELIEF.get() && !caveLayer && !isContinentView();
    }

    /** Heads of everything the player's Sense reaches (DESIGN §40), framed green or red, standing on the model. */
    private void drawCreatures(GuiGraphics g, Minecraft mc, int mouseX, int mouseY) {
        var felt = new java.util.ArrayList<>(com.projectzero.client.ClientSense.mobs());
        // Nearest the viewer last, so heads in front cover the ones behind.
        felt.sort(java.util.Comparator.comparingDouble(s -> s.z()));
        float size = zoom() >= 2D ? 11F : zoom() >= 1D ? 9F : zoom() >= 0.5D ? 7F : 5.5F;
        for (var s : felt) {
            double[] at = com.projectzero.client.ClientSense.place(s);
            float x, y;
            if (relief()) {
                float[] foot = relief.project(at[0], at[2], at[1]);
                x = foot[0];
                y = foot[1] - size - 3F;
                if (x < mapX - size || x > mapX + mapW + size || y < mapY - size || y > mapY + mapH + size) continue;
                HudShapes.line(g, x, y, foot[0], foot[1], 0.8F, 0xC0FFFFFF);
            } else {
                int[] p = screen((int) at[0], (int) at[2]);
                x = p[0];
                y = p[1];
                if (x < mapX - size || x > mapX + mapW + size || y < mapY - size || y > mapY + mapH + size) continue;
            }
            MapMobHeads.draw(g, s.type(), x, y, size, com.projectzero.client.MinimapOverlay.moodColor(s.mood()));
            if (mc.player != null && near(mouseX, mouseY, x, y, size * 0.7)) {
                hoverTooltip = creatureTip(mc, s, at);
            }
        }
        g.flush();
        com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
    }

    private static List<Component> creatureTip(Minecraft mc, com.projectzero.network.SensedMobsPacket.Sensed s, double[] at) {
        double dx = at[0] - mc.player.getX(), dz = at[2] - mc.player.getZ();
        int away = (int) Math.round(Math.hypot(dx, dz)), up = (int) Math.round(at[1] - mc.player.getY());
        Component name = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.byId(s.type()).getDescription().copy()
                .withStyle(st -> st.withColor(com.projectzero.client.MinimapOverlay.moodColor(s.mood()) & 0xFFFFFF));
        Component where = Math.abs(up) < 3
                ? Component.translatable("screen.projectzero.world_map.away", away)
                : Component.translatable(up > 0 ? "screen.projectzero.world_map.away_above" : "screen.projectzero.world_map.away_below", away, Math.abs(up));
        return List.of(name, where.copy().withStyle(net.minecraft.ChatFormatting.GRAY));
    }

    /** Coordinates, biome and distance of the place the mouse points at. */
    private void drawPlaceUnderMouse(GuiGraphics g, Minecraft mc, int mouseX, int mouseY) {
        if (isContinentView() || mc.level == null || mc.player == null
                || mouseX < mapX || mouseX >= mapX + mapW || mouseY < mapY || mouseY >= mapY + mapH) return;
        double[] at = worldAt(mouseX, mouseY);
        int x = (int) Math.floor(at[0]), z = (int) Math.floor(at[1]);
        if (!ClientExploration.discovered(mc.level.dimension().location(), x, z)) return;
        String text = "X " + x + "  Z " + z;
        short top = MapTileCache.heightAt(x, z);
        String height = top == MapTileCache.NO_HEIGHT ? "" : "  Y " + (top - 1);
        text += height;
        BlockPos pos = new BlockPos(x, top == MapTileCache.NO_HEIGHT ? 64 : top, z);
        if (mc.level.hasChunkAt(pos)) {
            text += "   " + mc.level.getBiome(pos).unwrapKey().map(key -> Component.translatable(
                    net.minecraft.Util.makeDescriptionId("biome", key.location())).getString()).orElse("");
        }
        text += "   " + Component.translatable("screen.projectzero.world_map.away",
                Math.round(Math.hypot(at[0] - mc.player.getX(), at[1] - mc.player.getZ()))).getString();
        // On a small window the height goes first; the place and how far it is matter more.
        if (font.width(text) > mapW - 18) text = text.replace(height, "");
        text = fit(text, mapW - 18);
        int w = font.width(text);
        g.fill(mapX + mapW - w - 12, mapY + mapH - 16, mapX + mapW - 3, mapY + mapH - 3, 0xB0071321);
        g.drawString(font, text, mapX + mapW - w - 7, mapY + mapH - 13, 0xFFD8F4FF, false);
    }

    /** World x and z under a screen point. */
    private double[] worldAt(double sx, double sy) {
        if (relief()) return relief.pick(sx, sy);
        return new double[]{centerX + (sx - (mapX + mapW / 2D)) / zoom(), centerZ + (sy - (mapY + mapH / 2D)) / zoom()};
    }

    private static final int[] MARKER_COLORS = {0xFFFF9A3C, 0xFFC060FF, 0xFF55E8FF, 0xFFE8F4FF, 0xFFFFD34D, 0xFF7DE07D};
    private static final int NAVY = 0xFF071321;

    private void drawMarkers(GuiGraphics g, Level level, int mouseX, int mouseY) {
        if (visible[1]) {
            for (var zone : ClientSealedZoneCache.zones()) {
                int[] p = screen(zone.center().getX(), zone.center().getZ());
                float r = Math.max(3F, (float) (zone.radius() * zoom()));
                int c = zone.rank().argb();
                HudShapes.disc(g, p[0], p[1], r, 0x30000000 | (c & 0xFFFFFF));
                HudShapes.ring(g, p[0], p[1], r - 1F, r + 0.5F, 0xD0000000 | (c & 0xFFFFFF));
                if (near(mouseX, mouseY, p[0], p[1], Math.max(6, r))) {
                    hoverTooltip = List.of(Component.literal(zone.rank().name() + "-RANK SEALED ZONE"));
                }
            }
        }
        if (visible[0]) {
            for (WorldMapMarkers.Gate gate : WorldMapMarkers.gates(level.dimension().location())) {
                int[] p = screen(gate.pos().getX(), gate.pos().getZ());
                var claim = com.projectzero.client.ClientGuildCache.claimNear(level.dimension().location(), gate.pos());
                HudShapes.disc(g, p[0], p[1], claim != null ? 5.2F : 4.6F,
                        claim != null ? 0xFFFFD34D : (gate.broken() ? 0xFFFF6573 : NAVY));
                HudShapes.disc(g, p[0], p[1], 3.4F, gate.rank().argb());
                if (near(mouseX, mouseY, p[0], p[1], 7)) {
                    if (claim != null) {
                        hoverTooltip = List.of(
                                Component.literal(gate.rank().name() + "-RANK GATE"),
                                Component.literal("Claimed by [" + claim.guildTag() + "]").withStyle(net.minecraft.ChatFormatting.GOLD));
                    } else {
                        hoverTooltip = List.of(Component.literal(gate.rank().name() + "-RANK GATE"));
                    }
                }
            }
            for (var claim : com.projectzero.client.ClientGuildCache.ownGuildClaims(level.dimension().location())) {
                int[] p = screen(claim.gatePos().getX(), claim.gatePos().getZ());
                HudShapes.ring(g, p[0], p[1], 5.0F, 6.4F, 0xFFFFD34D);
                if (near(mouseX, mouseY, p[0], p[1], 8)) {
                    hoverTooltip = List.of(
                            Component.literal(claim.rank().name() + "-RANK GATE"),
                            Component.literal("Claimed by [" + claim.guildTag() + "]").withStyle(net.minecraft.ChatFormatting.GOLD));
                }
            }
        }
        if (visible[2]) {
            for (var town : WorldMapMarkers.civilizations(level.dimension().location())) {
                int[] p = screen(town.pos().getX(), town.pos().getZ());
                // TODO(claude-art): dedicated Frontier Town crest icon on the world map.
                g.fill(p[0] - 5, p[1] - 5, p[0] + 5, p[1] + 5, NAVY);
                g.fill(p[0] - 4, p[1] - 4, p[0] + 4, p[1] + 4, 0xFF7FE8FF);
                g.fill(p[0] - 2, p[1] - 2, p[0] + 2, p[1] + 2, 0xFFFFD34D);
                g.drawCenteredString(font, town.name(), p[0], p[1] + 7, 0xFFEAF7FF);
                if (near(mouseX, mouseY, p[0], p[1], 8)) {
                    hoverTooltip = List.of(Component.literal(town.name()),
                            Component.translatable("screen.projectzero.world_map.town_tier." + net.minecraft.util.Mth.clamp(town.tier(), 1, 4)).withStyle(net.minecraft.ChatFormatting.GRAY));
                }
            }
            for (var waypoint : ClientWaypointCache.entries()) {
                if (!waypoint.valid() || !waypoint.dimension().equals(level.dimension().location())) continue;
                BlockPos pos = BlockPos.of(waypoint.pos());
                int[] p = screen(pos.getX(), pos.getZ());
                HudShapes.diamond(g, p[0], p[1], 3F, MARKER_COLORS[2], NAVY);
                if (near(mouseX, mouseY, p[0], p[1], 6)) hoverTooltip = List.of(Component.literal(waypoint.name()));
            }
            // Where a journey starts (§16f): stations, airports, docks and piers, each in its own color.
            for (var route : WorldMapMarkers.routes(level.dimension().location())) {
                if (route.points().isEmpty()) continue;
                BlockPos pos = route.points().get(0);
                int[] p = screen(pos.getX(), pos.getZ());
                boolean plane = "airport".equals(route.kind());
                HudShapes.diamond(g, p[0], p[1], plane ? 4F : 3.2F, hubColor(route.kind()), NAVY);
                if (plane) HudShapes.arrow(g, p[0], p[1], 0F, 2.4F, 0xFFFFFFFF, 0xFFFFFFFF, 0);
                if (near(mouseX, mouseY, p[0], p[1], 6)) {
                    hoverTooltip = List.of(Component.literal(route.name()),
                            Component.translatable("screen.projectzero.world_map.hub." + route.kind()).withStyle(net.minecraft.ChatFormatting.GOLD));
                }
            }
        }
        if (visible[3] && Minecraft.getInstance().player != null) {
            for (var player : level.players()) {
                if (player == Minecraft.getInstance().player) continue;
                int[] p = screen(player.getBlockX(), player.getBlockZ());
                HudShapes.arrow(g, p[0], p[1], (float) Math.toRadians(player.getYRot() - 180F), 3.5F,
                        MARKER_COLORS[3], NAVY, 0);
                if (near(mouseX, mouseY, p[0], p[1], 6)) hoverTooltip = List.of(Component.literal(player.getGameProfile().getName()));
            }
        }
        if (visible[4] && WorldMapMarkers.objective() != null) {
            BlockPos objective = WorldMapMarkers.objective();
            int[] p = screen(objective.getX(), objective.getZ());
            HudShapes.diamond(g, p[0], p[1], 4F, MARKER_COLORS[4], NAVY);
            if (WorldMapMarkers.objectiveLine() != null && near(mouseX, mouseY, p[0], p[1], 8)) {
                hoverTooltip = List.of(WorldMapMarkers.objectiveLine());
            }
        }
        BlockPos storyMarker = com.projectzero.client.story.ClientStoryCache.marker();
        if (visible[4] && storyMarker != null) {
            int[] p = screen(storyMarker.getX(), storyMarker.getZ());
            HudShapes.diamond(g, p[0], p[1], 4.2F, com.projectzero.story.StoryRules.STORY_MARKER_ARGB, NAVY);
            Component storyTip = com.projectzero.client.story.ClientStoryCache.objectiveLine();
            if (storyTip != null && near(mouseX, mouseY, p[0], p[1], 8)) {
                hoverTooltip = List.of(Component.literal("◆ ").withStyle(net.minecraft.ChatFormatting.GOLD).append(storyTip));
            }
        }
    }

    private static int hubColor(String kind) {
        return switch (kind) {
            case "airport" -> 0xFF4C9BE8;
            case "airship" -> 0xFFD88AE0;
            case "ferry" -> 0xFF4FD0B8;
            case "cable_car" -> 0xFFE06A5A;
            case "subway" -> 0xFF9AA6FF;
            default -> 0xFFFFB84D;
        };
    }

    /** Same outlined chevron as the minimap; the world map is north-up, so it turns with the player. */
    private void drawPlayerArrow(GuiGraphics g, net.minecraft.client.player.LocalPlayer player) {
        if (player == null) return;
        float pt = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
        double px = net.minecraft.util.Mth.lerp(pt, player.xo, player.getX());
        double pz = net.minecraft.util.Mth.lerp(pt, player.zo, player.getZ());
        float x = (float) (mapX + mapW / 2D + (px - centerX) * zoom());
        float y = (float) (mapY + mapH / 2D + (pz - centerZ) * zoom());
        float turn = 0F;
        if (relief()) {
            float[] foot = relief.project(px, pz, player.getY());
            HudShapes.line(g, foot[0], foot[1], foot[0], foot[1] - 9F, 1F, 0xFFFFFFFF);
            x = foot[0];
            y = foot[1] - 12F;
            turn = relief.yaw;
        }
        HudShapes.arrow(g, x, y, (float) Math.toRadians(player.getViewYRot(pt) - 180F + turn), 6F,
                0xFF3FD0FF, 0xFFFFFFFF, 0x90000000);
    }

    /** Legend icon in the marker's own color and shape; gray when that marker type is hidden. */
    private void legendIcon(GuiGraphics g, int index, float cx, float cy, boolean on) {
        int c = on ? MARKER_COLORS[index] : 0xFF3A4A5A;
        switch (index) {
            case 0 -> { HudShapes.disc(g, cx, cy, 4.4F, NAVY); HudShapes.disc(g, cx, cy, 3.2F, c); }
            case 1 -> HudShapes.ring(g, cx, cy, 2.6F, 4.2F, c);
            case 5 -> { HudShapes.disc(g, cx, cy, 4.2F, c); HudShapes.disc(g, cx, cy, 3F, NAVY); HudShapes.disc(g, cx, cy, 1.4F, c); }
            case 2, 4 -> HudShapes.diamond(g, cx, cy, 3F, c, NAVY);
            default -> HudShapes.arrow(g, cx, cy, 0F, 3.6F, c, NAVY, 0);
        }
    }

    private void drawSidePanel(GuiGraphics g, int mouseX, int mouseY) {
        g.fill(sideX, mapY - 2, sideRight, sideBottom, 0xB8081420);
        g.renderOutline(sideX, mapY - 2, sideRight - sideX, sideBottom - mapY + 2, 0x803FD0FF);
        g.drawString(font, Component.translatable("screen.projectzero.world_map.markers").getString(), sideX + 8, mapY + 5, LABEL, false);
        String[] names = {
                "screen.projectzero.world_map.gates", "screen.projectzero.world_map.zones",
                "screen.projectzero.world_map.waypoints", "screen.projectzero.world_map.players",
                "screen.projectzero.world_map.objective", "screen.projectzero.world_map.creatures"};
        int hovered = rowAt(mouseX, mouseY);
        for (int i = 0; i < names.length; i++) {
            int rowY = rowsY + i * ROW;
            if (i == hovered) g.fill(sideX + 5, rowY, sideRight - 5, rowY + ROW, 0x203FD0FF);
            legendIcon(g, i, sideX + 11.5F, rowY + 6.5F, visible[i]);
            g.drawString(font, Component.translatable(names[i]).getString(), sideX + 20, rowY + 3, visible[i] ? LABEL : MUTED, false);
        }
        g.fill(sideX + 7, viewY - GAP - 1, sideRight - 7, viewY - GAP, 0x403FD0FF);
        boolean model = com.projectzero.config.ClientConfig.MAP_RELIEF.get();
        int left = sideX + 7, right = sideRight - 7;
        int third = (right - left) / 3;
        boolean chart = isContinentView();
        button(g, left, viewY, left + third, "screen.projectzero.world_map.view_model", model && !chart, mouseX, mouseY);
        button(g, left + third, viewY, left + 2 * third, "screen.projectzero.world_map.view_flat", !model && !chart, mouseX, mouseY);
        button(g, left + 2 * third, viewY, right, "screen.projectzero.world_map.view_world", chart, mouseX, mouseY);
        button(g, left, homeY, right, "screen.projectzero.world_map.center", true, mouseX, mouseY);
        String zoomText = isContinentView() ? "" : Component.translatable("screen.projectzero.world_map.zoom", zoom() < 1D ? "1/" + Math.round(1D / zoom()) : String.valueOf((int) zoom())).getString();
        g.drawString(font, fit(zoomText, right - left), left + 1, homeY + BUTTON + GAP + 1, MUTED, false);
    }

    private void button(GuiGraphics g, int x0, int y, int x1, String key, boolean lit, int mouseX, int mouseY) {
        boolean over = inside(mouseX, mouseY, x0, y, x1, y + BUTTON);
        g.fill(x0, y, x1, y + BUTTON, lit ? over ? 0xFF15465A : 0xFF0D3140 : over ? 0xFF0D2733 : 0xFF081724);
        g.renderOutline(x0, y, x1 - x0, BUTTON, lit ? FRAME : 0x603FD0FF);
        centered(g, Component.translatable(key).getString(), (x0 + x1) / 2, y + 4, lit ? LABEL : MUTED);
    }

    private void centered(GuiGraphics g, String text, int x, int y, int color) {
        g.drawString(font, text, x - font.width(text) / 2, y, color, false);
    }

    /** The text, or as much of it as fits followed by dots. */
    private String fit(String text, int most) {
        return font.width(text) <= most ? text : font.plainSubstrByWidth(text, Math.max(0, most - font.width("..."))) + "...";
    }

    private static boolean inside(double x, double y, int x0, int y0, int x1, int y1) {
        return x >= x0 && x < x1 && y >= y0 && y < y1;
    }

    /** The legend row under the mouse, or -1. */
    private int rowAt(double mouseX, double mouseY) {
        if (!inside(mouseX, mouseY, sideX + 5, rowsY, sideRight - 5, rowsY + visible.length * ROW)) return -1;
        return (int) ((mouseY - rowsY) / ROW);
    }

    private void drawScale(GuiGraphics g) {
        int blocks = Math.max(1, (int) Math.round(96D / zoom()));
        int px = Math.max(4, (int) Math.round(blocks * zoom()));
        int x = mapX + mapW - px - 12, y = mapY + 12;
        g.fill(x - 5, y - 6, x + px + 5, y + 17, 0xB0071321);
        g.fill(x, y, x + px, y + 2, 0xFFFFFFFF);
        g.fill(x, y - 2, x + 2, y + 4, 0xFFFFFFFF);
        g.fill(x + px - 2, y - 2, x + px, y + 4, 0xFFFFFFFF);
        g.drawString(font, Component.translatable("screen.projectzero.world_map.scale", blocks).getString(), x, y + 6, 0xFFFFFFFF, false);
    }

    private int[] screen(int blockX, int blockZ) {
        if (relief()) {
            short top = MapTileCache.heightAt(blockX, blockZ);
            float[] p = relief.project(blockX, blockZ, top == MapTileCache.NO_HEIGHT ? 64 : top);
            return new int[]{Math.round(p[0]), Math.round(p[1])};
        }
        return new int[]{(int) Math.round(mapX + mapW / 2D + (blockX - centerX) * zoom()),
                (int) Math.round(mapY + mapH / 2D + (blockZ - centerZ) * zoom())};
    }

    private void layout() {
        mapX = 22; mapY = 48; mapW = Math.max(120, width - 188); mapH = Math.max(80, height - 94);
        // Two quest lines under the map need one line more room than one.
        if (WorldMapMarkers.objectiveLine() != null && com.projectzero.client.story.ClientStoryCache.objectiveLine() != null) mapH -= 11;
        sideX = mapX + mapW + 14;
        sideRight = width - 22;
        // Everything in the panel hangs from its top, and the panel runs down beside the quest and key lines:
        // 240 is the lowest a window ever gets, and it all has to fit there.
        rowsY = mapY + 16;
        viewY = rowsY + visible.length * ROW + 2 * GAP + 1;
        homeY = viewY + BUTTON + GAP;
        sideBottom = Math.max(mapY + mapH + 2, homeY + BUTTON + 2 * GAP + 9);
    }

    private boolean isContinentView() { return zoomIndex == zoomLevels.length - 1; }
    private double zoom() { return zoomLevels[zoomIndex]; }
    private static boolean near(double mx, double my, double x, double y, double r) {
        return Math.abs(mx - x) <= r && Math.abs(my - y) <= r;
    }

    private static String dimensionName(Level level) {
        var id = level.dimension().location();
        var continent = com.projectzero.worldgen.continent.Continent.of(level);
        if (continent != null) return com.projectzero.continent.ContinentRules.of(continent).theme().getString().toUpperCase();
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
        if (button == 0) {
            int row = rowAt(mouseX, mouseY);
            if (row >= 0) {
                visible[row] = !visible[row];
                return true;
            }
            int left = sideX + 7, right = sideRight - 7;
            if (inside(mouseX, mouseY, left, viewY, right, viewY + BUTTON)) {
                int pick = (int) ((mouseX - left) / ((right - left) / 3));
                if (pick >= 2) {
                    zoomIndex = zoomLevels.length - 1;
                    return true;
                }
                if (isContinentView()) zoomIndex = 2;
                com.projectzero.config.ClientConfig.MAP_RELIEF.set(pick == 0);
                com.projectzero.config.ClientConfig.MAP_RELIEF.save();
                return true;
            }
            if (inside(mouseX, mouseY, left, homeY, right, homeY + BUTTON)) { centerOnPlayer(); return true; }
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
        if (button == 1 && relief() && mouseX >= mapX && mouseX <= mapX + mapW && mouseY >= mapY && mouseY <= mapY + mapH) {
            turning = true;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) dragging = false;
        if (button == 1) turning = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (turning && button == 1) {
            relief.yaw = net.minecraft.util.Mth.wrapDegrees(relief.yaw - (float) dragX * 0.6F);
            relief.tilt = net.minecraft.util.Mth.clamp(relief.tilt + (float) dragY * 0.4F, MapRelief.LEAST_TILT, MapRelief.MOST_TILT);
            return true;
        }
        if (dragging && button == 0) {
            double[] by = relief() ? relief.drag(dragX, dragY) : new double[]{dragX / zoom(), dragY / zoom()};
            centerX -= by[0];
            centerZ -= by[1];
            this.dragX = mouseX; this.dragY = mouseY;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX < mapX || mouseX > mapX + mapW || mouseY < mapY || mouseY > mapY + mapH) {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        double pullX = mouseX - (mapX + mapW / 2D), pullY = mouseY - (mapY + mapH / 2D);
        double was = zoom();
        zoomIndex = Math.max(0, Math.min(zoomLevels.length - 1, zoomIndex + (scrollY > 0 ? -1 : 1)));
        // The place under the mouse stays under it.
        if (isContinentView() || was == zoomLevels[zoomLevels.length - 1]) return true; // the chart has no place under the mouse
        double[] pull = relief() ? relief.drag(pullX, pullY) : new double[]{pullX / was, pullY / was};
        double keep = 1D - was / zoom();
        centerX += pull[0] * keep;
        centerZ += pull[1] * keep;
        return true;
    }

    @Override public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_M || keyCode == GLFW.GLFW_KEY_ESCAPE) { onClose(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override public void removed() {
        relief.clear();
        MapMobHeads.clear();
    }

    @Override public void onClose() { Minecraft.getInstance().setScreen(null); }

    private void centerOnPlayer() {
        if (isContinentView()) zoomIndex = 2;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) { centerX = mc.player.getX(); centerZ = mc.player.getZ(); }
    }
}
