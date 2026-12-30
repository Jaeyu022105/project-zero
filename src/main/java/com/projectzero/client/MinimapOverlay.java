package com.projectzero.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.projectzero.ProjectZero;
import com.projectzero.client.hud.HudShapes;
import com.projectzero.client.map.ClientExploration;
import com.projectzero.client.map.MapTerrainSampler;
import com.projectzero.config.ClientConfig;
import com.projectzero.gates.GateBlock;
import com.projectzero.gates.GateBlockEntity;
import com.projectzero.gates.GateRank;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Client-only round terrain map, top right (DESIGN-DOCUMENT §11, minimap rework 2026-12-03).
 *
 * <p>By default the map turns with the player's view, so "up" is always where they look; north-up is a client
 * option ({@code ui.minimapNorthUp}, toggled in game with the "Minimap: Rotate / North Up" key). A bold outlined
 * arrow sits fixed in the center, a compass bezel with ticks and N/E/S/W letters turns with the map, and a slanted
 * area tab under the map slides in when the player enters a new area.
 *
 * <p>Terrain lives in a world-aligned texture a little larger than the visible disc. It is shifted (not redrawn)
 * when the player walks, refreshed a few rows a tick, and drawn as a textured disc through a rotating UV map, so
 * the rotation and the player's sub-block movement are smooth and the edge stays a clean circle.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class MinimapOverlay {
    private MinimapOverlay() {}

    // ---- palette (system-ui-style) ----
    private static final int FOG = 0xFF0B1626;
    private static final int BEZEL = 0xD00A1220;
    private static final int GLOW = 0x303FD0FF;
    private static final int CYAN = 0xFF3FD0FF;
    private static final int CYAN_DIM = 0x803FD0FF;
    private static final int LIGHT_CYAN = 0xFF7FE8FF;
    private static final int RIM = 0xFFB8F2FF;
    private static final int NORTH = 0xFFFFD34D;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int NAVY = 0xFF071321;
    private static final int SHADOW = 0x90000000;
    private static final int WAYPOINT = 0xFF55E8FF;
    private static final int OBJECTIVE = 0xFFFFD34D;
    private static final int OTHER_PLAYER = 0xFFE8F4FF;

    /** Width of the compass band around the map, in GUI pixels. */
    private static final int BEZEL_W = 8;
    /** Spare texture pixels on each side of the disc, so walking shifts the image instead of redrawing it. */
    private static final int MARGIN = 10;
    /** Map alpha: slightly see-through. */
    private static final int MAP_ALPHA = 0xE6;

    private static boolean installed;
    private static DynamicTexture texture;
    private static ResourceLocation textureId;
    private static NativeImage image;
    /** Texture side in pixels; one pixel covers {@code zoom} blocks. */
    private static int textureSize;
    private static int textureZoom;
    /** World block of texture pixel (0, 0). */
    private static int originX, originZ;
    private static boolean hasOrigin;
    private static ResourceLocation textureDimension;
    private static boolean textureCave;
    private static int textureLayerY;
    private static int nextRow;
    private static boolean filled;

    private static Level markerLevel;
    private static long lastMarkerScan = Long.MIN_VALUE;
    private static List<GateMarker> gateMarkers = List.of();
    private static Component objectiveLine;
    private static BlockPos objectiveTarget;

    // Area tab
    private static String areaShown;
    private static String areaCandidate;
    private static long areaCandidateSince;
    private static long areaShownAt;

    private record GateMarker(BlockPos pos, GateRank rank, boolean broken) {}

    /** Sets the optional quest/objective line and map target for a future quest system. */
    public static void setObjective(@Nullable Component line, @Nullable BlockPos target) {
        objectiveLine = line;
        objectiveTarget = target == null ? null : target.immutable();
        com.projectzero.client.map.WorldMapMarkers.setObjective(line, target);
    }

    /** Flips between rotating and north-up, saves the choice, and tells the player. */
    /** Folds the objective lines under the minimap into one small icon, or opens them again (owner 2026-12-19). */
    public static void toggleQuestTracker() {
        boolean collapsed = !ClientConfig.QUEST_TRACKER_COLLAPSED.get();
        ClientConfig.QUEST_TRACKER_COLLAPSED.set(collapsed);
        ClientConfig.QUEST_TRACKER_COLLAPSED.save();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.translatable(collapsed
                    ? "message.projectzero.quest_tracker.collapsed" : "message.projectzero.quest_tracker.shown")
                    .withStyle(net.minecraft.ChatFormatting.AQUA), true);
        }
    }

    public static void toggleNorthUp() {
        boolean northUp = !ClientConfig.MINIMAP_NORTH_UP.get();
        ClientConfig.MINIMAP_NORTH_UP.set(northUp);
        ClientConfig.MINIMAP_NORTH_UP.save();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.translatable(northUp
                    ? "message.projectzero.minimap.north_up" : "message.projectzero.minimap.rotating")
                    .withStyle(net.minecraft.ChatFormatting.AQUA), true);
        }
    }

    // ------------------------------------------------------------------------------------------------
    // Tick: keep the terrain texture current
    // ------------------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!installed && mc.gui != null) {
            installed = true;
            try {
                for (Field f : Gui.class.getDeclaredFields()) {
                    if (f.getType() == LayeredDraw.class) {
                        f.setAccessible(true);
                        ((LayeredDraw) f.get(mc.gui)).add(MinimapOverlay::render);
                        break;
                    }
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                ProjectZero.LOGGER.warn("Minimap: could not attach to Gui LayeredDraw", e);
            }
        }

        if (mc.player == null || mc.level == null || mc.isPaused() || !ClientConfig.MINIMAP.get()) return;
        if (markerLevel != mc.level) {
            markerLevel = mc.level;
            gateMarkers = List.of();
            lastMarkerScan = Long.MIN_VALUE;
        }
        if (mc.level.getGameTime() - lastMarkerScan >= 20) {
            scanGateMarkers(mc.level, mc.player.blockPosition());
            lastMarkerScan = mc.level.getGameTime();
        }
        updateArea(mc);

        int size = ClientConfig.MINIMAP_SIZE.get();
        int zoom = ClientConfig.MINIMAP_ZOOM.get();
        ensureTexture(mc, size + MARGIN * 2);

        BlockPos playerPos = mc.player.blockPosition();
        boolean caveLayer = mc.level.dimensionType().hasCeiling()
                || mc.level.dimension().location().equals(ProjectZero.id("dungeon"))
                || mc.level.hasChunkAt(playerPos) && !mc.level.canSeeSky(playerPos);
        int layerY = playerPos.getY();
        ResourceLocation dim = mc.level.dimension().location();

        int half = textureSize / 2;
        if (!hasOrigin || zoom != textureZoom || !dim.equals(textureDimension) || caveLayer != textureCave) {
            // Different view entirely: start over.
            textureZoom = zoom;
            textureDimension = dim;
            textureCave = caveLayer;
            textureLayerY = layerY;
            originX = playerPos.getX() - half * zoom;
            originZ = playerPos.getZ() - half * zoom;
            hasOrigin = true;
            clear();
            nextRow = 0;
            filled = false;
        } else {
            if (caveLayer && layerY != textureLayerY) {
                // New cave floor: redraw in place, rows refresh over the next few ticks.
                textureLayerY = layerY;
                nextRow = 0;
                filled = false;
            }
            int shiftX = Math.floorDiv(playerPos.getX() - (originX + half * zoom), zoom);
            int shiftZ = Math.floorDiv(playerPos.getZ() - (originZ + half * zoom), zoom);
            if (Math.abs(shiftX) > MARGIN - 3 || Math.abs(shiftZ) > MARGIN - 3) {
                shift(mc.level, shiftX, shiftZ);
            }
        }

        // fill a new picture quickly, then only keep it fresh: every pixel looks a column of blocks up
        int rows = Math.min(filled ? 3 : 12, textureSize);
        for (int i = 0; i < rows; i++) {
            if (nextRow >= textureSize) {
                nextRow = 0;
                filled = true;
            }
            renderRow(mc.level, nextRow++);
        }
        texture.upload();
    }

    private static void scanGateMarkers(Level level, BlockPos playerPos) {
        Map<BlockPos, GateMarker> found = new HashMap<>();
        int minChunkX = (playerPos.getX() - 160) >> 4;
        int maxChunkX = (playerPos.getX() + 160) >> 4;
        int minChunkZ = (playerPos.getZ() - 160) >> 4;
        int maxChunkZ = (playerPos.getZ() + 160) >> 4;
        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunk(cx, cz, false);
                if (chunk == null) continue;
                for (var entry : chunk.getBlockEntities().entrySet()) {
                    if (!(entry.getValue() instanceof GateBlockEntity gate)) continue;
                    BlockPos pos = gate.anchorPos();
                    if (pos.distSqr(playerPos) > 160 * 160) continue;
                    BlockState state = level.getBlockState(entry.getKey());
                    if (!(state.getBlock() instanceof GateBlock) || state.getValue(GateBlock.EXIT)) continue;
                    found.put(pos.immutable(), new GateMarker(pos.immutable(), state.getValue(GateBlock.RANK),
                            state.getValue(GateBlock.BROKEN)));
                }
            }
        }
        gateMarkers = List.copyOf(found.values());
        com.projectzero.client.map.WorldMapMarkers.reconcileGates(level, playerPos, 160,
                found.values().stream().map(g -> new com.projectzero.client.map.WorldMapMarkers.Gate(
                        g.pos(), g.rank(), g.broken())).toList());
    }

    private static void ensureTexture(Minecraft mc, int size) {
        if (texture != null && textureSize == size) return;
        if (texture != null) texture.close();
        textureSize = size;
        image = new NativeImage(NativeImage.Format.RGBA, size, size, false);
        texture = new DynamicTexture(image);
        textureId = ProjectZero.id("minimap");
        mc.getTextureManager().register(textureId, texture);
        hasOrigin = false;
        clear();
        texture.upload();
    }

    private static void clear() {
        int fog = packAbgr(FOG);
        for (int y = 0; y < textureSize; y++) {
            for (int x = 0; x < textureSize; x++) image.setPixelRGBA(x, y, fog);
        }
    }

    /** Moves the image by whole pixels as the player walks, then draws only the strips that came into view. */
    private static void shift(Level level, int dx, int dz) {
        int n = textureSize;
        int[] old = new int[n * n];
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) old[y * n + x] = image.getPixelRGBA(x, y);
        }
        int fog = packAbgr(FOG);
        for (int y = 0; y < n; y++) {
            int sy = y + dz;
            for (int x = 0; x < n; x++) {
                int sx = x + dx;
                image.setPixelRGBA(x, y, sx >= 0 && sx < n && sy >= 0 && sy < n ? old[sy * n + sx] : fog);
            }
        }
        originX += dx * textureZoom;
        originZ += dz * textureZoom;
        if (Math.abs(dx) > n / 3 || Math.abs(dz) > n / 3) {
            // Teleport or long jump: let the rolling refresh fill it in instead of a big one-tick spike.
            nextRow = 0;
            filled = false;
            return;
        }
        // Fill the freshly exposed rows and columns right away so no fog strip shows at the edge.
        int rowFrom = dz > 0 ? n - dz : 0, rowTo = dz > 0 ? n : -dz;
        for (int y = rowFrom; y < rowTo; y++) renderRow(level, y);
        int colFrom = dx > 0 ? n - dx : 0, colTo = dx > 0 ? n : -dx;
        for (int y = 0; y < n; y++) {
            if (y >= rowFrom && y < rowTo) continue;
            for (int x = colFrom; x < colTo; x++) renderPixel(level, x, y);
        }
    }

    private static void renderRow(Level level, int row) {
        for (int x = 0; x < textureSize; x++) renderPixel(level, x, row);
    }

    private static void renderPixel(Level level, int x, int y) {
        int wx = originX + x * textureZoom;
        int wz = originZ + y * textureZoom;
        int color;
        if (!ClientExploration.discovered(level.dimension().location(), wx, wz)) {
            color = FOG;
        } else {
            int raw = MapTerrainSampler.sample(level, wx, wz, textureCave, textureLayerY);
            color = raw == MapTerrainSampler.UNAVAILABLE ? FOG : flatten(raw);
        }
        image.setPixelRGBA(x, y, packAbgr(color));
    }

    /** Slightly calmer map colors, so markers stand out over busy terrain. */
    private static int flatten(int argb) {
        int r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
        int lum = (r * 30 + g * 59 + b * 11) / 100;
        r = r + (lum - r) * 8 / 100;
        g = g + (lum - g) * 8 / 100;
        b = b + (lum - b) * 8 / 100;
        // Pull slightly toward the System navy.
        r = r + (10 - r) * 4 / 100;
        g = g + (18 - g) * 4 / 100;
        b = b + (32 - b) * 4 / 100;
        return 0xFF000000 | (Mth.clamp(r, 0, 255) << 16) | (Mth.clamp(g, 0, 255) << 8) | Mth.clamp(b, 0, 255);
    }

    private static int packAbgr(int argb) {
        int a = (argb >>> 24) & 255;
        int r = (argb >>> 16) & 255;
        int g = (argb >>> 8) & 255;
        int b = argb & 255;
        return (a << 24) | (b << 16) | (g << 8) | r;
    }

    // ------------------------------------------------------------------------------------------------
    // Area name
    // ------------------------------------------------------------------------------------------------

    private static void updateArea(Minecraft mc) {
        String name = currentAreaName(mc);
        long now = mc.level.getGameTime();
        if (areaShown == null) {
            areaShown = name;
            areaCandidate = name;
            areaShownAt = Util.getMillis();
            return;
        }
        if (!name.equals(areaCandidate)) {
            areaCandidate = name;
            areaCandidateSince = now;
        }
        // Wait a moment before announcing, so walking along a biome border does not flicker the tab.
        if (!areaCandidate.equals(areaShown) && now - areaCandidateSince >= 15) {
            areaShown = areaCandidate;
            areaShownAt = Util.getMillis();
        }
    }

    private static String currentAreaName(Minecraft mc) {
        LocalPlayer player = mc.player;
        for (var zone : ClientSealedZoneCache.zones()) {
            double dx = player.getX() - (zone.center().getX() + 0.5);
            double dz = player.getZ() - (zone.center().getZ() + 0.5);
            if (dx * dx + dz * dz <= (double) zone.radius() * zone.radius()) {
                return Component.translatable("minimap.projectzero.area.sealed_zone",
                        zone.rank().name()).getString();
            }
        }
        for (var town : com.projectzero.client.map.WorldMapMarkers.civilizations(mc.level.dimension().location())) {
            double dx = player.getX() - (town.pos().getX() + 0.5);
            double dz = player.getZ() - (town.pos().getZ() + 0.5);
            double townR = switch (town.tier()) {
                case 2 -> 170.0;
                case 3 -> 290.0;
                case 4 -> 420.0;
                default -> 112.0;
            };
            if (dx * dx + dz * dz <= townR * townR) {
                return town.name();
            }
        }
        return mc.level.getBiome(player.blockPosition()).unwrapKey()
                .map(key -> Component.translatable(Util.makeDescriptionId("biome", key.location())).getString())
                .orElse("");
    }

    // ------------------------------------------------------------------------------------------------
    // Render
    // ------------------------------------------------------------------------------------------------

    /** Screen-space view: world offsets in blocks to GUI pixels around the map center. */
    private static final class View {
        final float fx, fz, rx, rz, zoom;
        final double px, pz;

        View(double px, double pz, float yawDegrees, float zoom) {
            this.px = px;
            this.pz = pz;
            this.zoom = zoom;
            double yaw = Math.toRadians(yawDegrees);
            // Facing direction in world x/z, and the direction to the player's right.
            fx = (float) -Math.sin(yaw);
            fz = (float) Math.cos(yaw);
            rx = -fz;
            rz = fx;
        }

        float sx(double wx, double wz) {
            double dx = wx - px, dz = wz - pz;
            return (float) ((dx * rx + dz * rz) / zoom);
        }

        float sy(double wx, double wz) {
            double dx = wx - px, dz = wz - pz;
            return (float) (-(dx * fx + dz * fz) / zoom);
        }

        /** Screen angle (radians, 0 = up, clockwise) of a world direction. */
        float screenAngle(double dirX, double dirZ) {
            float sx = (float) (dirX * rx + dirZ * rz);
            float sy = (float) -(dirX * fx + dirZ * fz);
            return (float) Math.atan2(sx, -sy);
        }
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.options.hideGui || !ClientConfig.MINIMAP.get()
                || mc.screen != null || mc.getDebugOverlay().showDebugScreen() || textureId == null || !hasOrigin) {
            return;
        }

        float pt = delta.getGameTimeDeltaPartialTick(true);
        boolean northUp = ClientConfig.MINIMAP_NORTH_UP.get();
        int size = ClientConfig.MINIMAP_SIZE.get();
        float r = size / 2F;
        float outer = r + BEZEL_W;
        float cx = g.guiWidth() - 8 - outer;
        float cy = 6 + effectRowsHeight(player) + outer;
        double px = Mth.lerp(pt, player.xo, player.getX());
        double pz = Mth.lerp(pt, player.zo, player.getZ());
        View view = new View(px, pz, northUp ? 180F : player.getViewYRot(pt), textureZoom);
        long time = mc.level.getGameTime();

        // Frame: soft glow, bezel band, then the map.
        HudShapes.ring(g, cx, cy, outer, outer + 2.5F, GLOW);
        HudShapes.ring(g, cx, cy, r, outer, BEZEL);
        float texPerPx = 1F / textureSize;
        HudShapes.texturedDisc(g, textureId, cx, cy, r, (sx, sy, out) -> {
            // Screen offset -> world offset -> texture pixel.
            double wx = px + (sx * view.rx - sy * view.fx) * view.zoom;
            double wz = pz + (sx * view.rz - sy * view.fz) * view.zoom;
            out[0] = (float) ((wx - originX) / textureZoom) * texPerPx;
            out[1] = (float) ((wz - originZ) / textureZoom) * texPerPx;
        }, MAP_ALPHA);

        float inner = r - 2F;

        // Sealed zone domes: rank-colored rings, clipped to the map.
        for (var zone : ClientSealedZoneCache.zones()) {
            double zx = zone.center().getX() + 0.5, zz = zone.center().getZ() + 0.5;
            float rr = zone.radius() / view.zoom;
            int color = zone.rank().argb();
            boolean warning = zone.stateOrdinal() == 0;
            int alpha = warning && (time / 6L) % 2L == 0L ? 0x70 : 0xD0;
            HudShapes.ringClipped(g, cx + view.sx(zx, zz), cy + view.sy(zx, zz), Math.max(2F, rr - 0.75F),
                    Math.max(3F, rr + 0.75F), (alpha << 24) | (color & 0xFFFFFF), cx, cy, inner);
        }

        for (GateMarker marker : gateMarkers) {
            double gx = marker.pos().getX() + 0.5, gz = marker.pos().getZ() + 0.5;
            float sx = view.sx(gx, gz), sy = view.sy(gx, gz);
            var claim = com.projectzero.client.ClientGuildCache.claimNear(mc.level.dimension().location(), marker.pos());
            if (sx * sx + sy * sy <= inner * inner) {
                float pulse = marker.broken() && (time / 5) % 2 == 0 ? 3.2F : 2.3F;
                HudShapes.disc(g, cx + sx, cy + sy, pulse + 1F, claim != null ? 0xFFFFD34D : NAVY);
                HudShapes.disc(g, cx + sx, cy + sy, pulse, marker.rank().argb());
            } else {
                edge(g, cx, cy, inner, sx, sy, marker.rank().argb());
            }
        }
        // Show own guild's claimed gates on minimap even beyond local block-entity scan range (2 in-game days, §23d).
        for (var claim : com.projectzero.client.ClientGuildCache.ownGuildClaims(mc.level.dimension().location())) {
            double gx = claim.gatePos().getX() + 0.5, gz = claim.gatePos().getZ() + 0.5;
            float sx = view.sx(gx, gz), sy = view.sy(gx, gz);
            if (sx * sx + sy * sy <= inner * inner) {
                HudShapes.ring(g, cx + sx, cy + sy, 3.0F, 4.2F, 0xFFFFD34D);
            } else {
                edge(g, cx, cy, inner, sx, sy, 0xFFFFD34D);
            }
        }
        for (var town : com.projectzero.client.map.WorldMapMarkers.civilizations(mc.level.dimension().location())) {
            double tx = town.pos().getX() + 0.5, tz = town.pos().getZ() + 0.5;
            float sx = view.sx(tx, tz), sy = view.sy(tx, tz);
            if (sx * sx + sy * sy <= inner * inner) {
                townIcon(g, Math.round(cx + sx), Math.round(cy + sy), town.tier());
            } else if (Math.hypot(tx - px, tz - pz) <= TOWN_POINTER_RANGE) {
                edge(g, cx, cy, inner, sx, sy, 0xFF7FE8FF);
            }
        }
        for (var waypoint : ClientWaypointCache.entries()) {
            if (!waypoint.valid() || !waypoint.dimension().equals(mc.level.dimension().location())) continue;
            BlockPos pos = BlockPos.of(waypoint.pos());
            double wx = pos.getX() + 0.5, wz = pos.getZ() + 0.5;
            float sx = view.sx(wx, wz), sy = view.sy(wx, wz);
            if (sx * sx + sy * sy <= inner * inner) {
                HudShapes.diamond(g, cx + sx, cy + sy, 2.2F, WAYPOINT, NAVY);
            } else {
                edge(g, cx, cy, inner, sx, sy, WAYPOINT);
            }
        }
        // Train station & halt markers (§16f)
        for (var route : com.projectzero.client.map.WorldMapMarkers.routes(mc.level.dimension().location())) {
            if (!("train_halt".equals(route.kind()) || "train_station".equals(route.kind()))) continue;
            if (route.points().isEmpty()) continue;
            BlockPos pos = route.points().get(0);
            double wx = pos.getX() + 0.5, wz = pos.getZ() + 0.5;
            float sx = view.sx(wx, wz), sy = view.sy(wx, wz);
            if (sx * sx + sy * sy <= inner * inner) {
                railIcon(g, Math.round(cx + sx), Math.round(cy + sy));
            } else if (Math.hypot(wx - px, wz - pz) <= STATION_POINTER_RANGE) {
                edge(g, cx, cy, inner, sx, sy, 0xFFFFB84D);
            }
        }
        // Creatures felt by Sense (§40): red hostile, green calm, blue your own; the ones after you pulse and hold the rim.
        for (var felt : ClientSense.mobs()) {
            double[] at = ClientSense.place(felt);
            float sx = view.sx(at[0], at[2]), sy = view.sy(at[0], at[2]);
            boolean hunting = felt.mood() == com.projectzero.network.SensedMobsPacket.HUNTING;
            int color = moodColor(felt.mood());
            if (sx * sx + sy * sy <= inner * inner) {
                // Well above or below you: a smaller, fainter dot.
                boolean level = Math.abs(at[1] - player.getY()) < 12.0;
                float dot = hunting && (time / 4) % 2 == 0 ? 2.0F : level ? 1.4F : 1.0F;
                HudShapes.disc(g, cx + sx, cy + sy, dot + 0.7F, level ? NAVY : 0x80071321);
                HudShapes.disc(g, cx + sx, cy + sy, dot, level ? color : (0xA0 << 24) | (color & 0xFFFFFF));
            } else if (hunting) {
                edge(g, cx, cy, inner, sx, sy, color);
            }
        }
        for (Player other : mc.level.players()) {
            if (other == player || other.isSpectator()) continue;
            double ox = Mth.lerp(pt, other.xo, other.getX()), oz = Mth.lerp(pt, other.zo, other.getZ());
            float sx = view.sx(ox, oz), sy = view.sy(ox, oz);
            if (sx * sx + sy * sy > inner * inner) continue;
            double yaw = Math.toRadians(other.getViewYRot(pt));
            float angle = view.screenAngle(-Math.sin(yaw), Math.cos(yaw));
            HudShapes.arrow(g, cx + sx, cy + sy, angle, 2.6F, OTHER_PLAYER, NAVY, 0);
        }
        if (objectiveTarget != null) {
            double ox = objectiveTarget.getX() + 0.5, oz = objectiveTarget.getZ() + 0.5;
            float sx = view.sx(ox, oz), sy = view.sy(ox, oz);
            if (sx * sx + sy * sy <= inner * inner) {
                HudShapes.diamond(g, cx + sx, cy + sy, 2.8F, OBJECTIVE, NAVY);
            } else {
                edge(g, cx, cy, inner, sx, sy, OBJECTIVE);
            }
        }
        // Main story marker (§24f) — TODO(claude-art): dedicated story marker icon.
        BlockPos storyTarget = com.projectzero.client.story.ClientStoryCache.marker();
        if (storyTarget != null) {
            double ox = storyTarget.getX() + 0.5, oz = storyTarget.getZ() + 0.5;
            float sx = view.sx(ox, oz), sy = view.sy(ox, oz);
            int col = com.projectzero.story.StoryRules.STORY_MARKER_ARGB;
            if (sx * sx + sy * sy <= inner * inner) {
                HudShapes.diamond(g, cx + sx, cy + sy, 3.0F, col, NAVY);
            } else {
                edge(g, cx, cy, inner, sx, sy, col);
            }
        }

        // The player: fixed and pointing up while the map turns; in north-up mode it turns instead.
        float playerAngle = northUp ? (float) Math.toRadians(player.getViewYRot(pt) - 180F) : 0F;
        HudShapes.arrow(g, cx, cy, playerAngle, 5F, CYAN, WHITE, SHADOW);

        drawBezel(g, mc, cx, cy, r, outer, view);
        float bottom = cy + outer + 4;
        drawAreaTab(g, mc, cx + outer + 2, bottom, player);
    }

    /** Beyond these a town or station is off the rim too, or a well-travelled player's rim fills with pointers. */
    private static final double TOWN_POINTER_RANGE = 2500, STATION_POINTER_RANGE = 600;

    /** Pixel rows of the marker icons: '#' outline, 'w' wall, 'r' roof, 'd' door or window. */
    private static final String[] HOUSE = {"   #   ", "  #r#  ", " #rrr# ", "#rrrrr#", " #www# ", " #wdw# ", " ##### "};
    private static final String[] TOWN = {"   #     ", "  #r###  ", " #rrr#r# ", "#rrrrrrr#", " #ww#www#", " #wd#wdw#", " ####### "};
    private static final String[] CITY = {"#  # #  #", "#########", "#wwrrrww#", "#wrrrrrw#", "#dwwwwwd#", "#wwwdwww#", "#########"};
    private static final String[] RAIL = {" ##### ", "#rrrrr#", "#rdrdr#", "#rrrrr#", "#rwrwr#", " ##### ", "##   ##"};

    private static void townIcon(GuiGraphics g, int x, int y, int tier) {
        icon(g, x, y, tier >= 4 ? CITY : tier >= 2 ? TOWN : HOUSE, 0xFFE8DCC0, tier >= 3 ? 0xFFFFD34D : 0xFFD9774A, 0xFF274B63);
    }

    private static void railIcon(GuiGraphics g, int x, int y) {
        icon(g, x, y, RAIL, 0xFFFFF1B8, 0xFFFFA63D, 0xFF274B63);
    }

    private static void icon(GuiGraphics g, int cx, int cy, String[] rows, int wall, int roof, int dark) {
        int x0 = cx - rows[0].length() / 2, y0 = cy - rows.length / 2;
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < rows[r].length(); c++) {
                int color = switch (rows[r].charAt(c)) {
                    case '#' -> NAVY;
                    case 'w' -> wall;
                    case 'r' -> roof;
                    case 'd' -> dark;
                    default -> 0;
                };
                if (color != 0) g.fill(x0 + c, y0 + r, x0 + c + 1, y0 + r + 1, color);
            }
        }
    }

    /** Marker colour of a creature felt by Sense, by its mood towards the player. */
    public static int moodColor(byte mood) {
        return switch (mood) {
            case com.projectzero.network.SensedMobsPacket.HOSTILE -> 0xFFFF5A5A;
            case com.projectzero.network.SensedMobsPacket.HUNTING -> 0xFFFF2A2A;
            case com.projectzero.network.SensedMobsPacket.OWN -> 0xFF6FB8FF;
            default -> 0xFF7DE07D;
        };
    }

    private static void edge(GuiGraphics g, float cx, float cy, float inner, float sx, float sy, int color) {
        float angle = (float) Math.atan2(sy, sx);
        float ex = cx + (float) Math.cos(angle) * (inner - 2.5F);
        float ey = cy + (float) Math.sin(angle) * (inner - 2.5F);
        HudShapes.edgePointer(g, ex, ey, angle, 2.6F, color, NAVY);
    }

    /** Compass ring: rim lines, ticks every 15°, and N/E/S/W letters that turn with the map. */
    private static void drawBezel(GuiGraphics g, Minecraft mc, float cx, float cy, float r, float outer, View view) {
        HudShapes.ring(g, cx, cy, r - 0.5F, r + 0.5F, CYAN_DIM);
        HudShapes.ring(g, cx, cy, outer - 1F, outer, RIM);

        for (int bearing = 0; bearing < 360; bearing += 15) {
            if (bearing % 90 == 0) continue;
            double b = Math.toRadians(bearing);
            float a = view.screenAngle(Math.sin(b), -Math.cos(b));
            float dx = (float) Math.sin(a), dy = (float) -Math.cos(a);
            float len = bearing % 45 == 0 ? 3.2F : 1.8F;
            float from = outer - 1.5F - len;
            HudShapes.line(g, cx + dx * from, cy + dy * from, cx + dx * (outer - 1.5F), cy + dy * (outer - 1.5F),
                    bearing % 45 == 0 ? 1F : 0.75F, bearing % 45 == 0 ? LIGHT_CYAN : CYAN_DIM);
        }

        String[] letters = {"N", "E", "S", "W"};
        float mid = r + BEZEL_W / 2F;
        for (int i = 0; i < 4; i++) {
            double b = Math.toRadians(i * 90);
            float a = view.screenAngle(Math.sin(b), -Math.cos(b));
            float lx = cx + (float) Math.sin(a) * mid;
            float ly = cy - (float) Math.cos(a) * mid;
            if (i == 0) HudShapes.disc(g, lx, ly, 4.2F, 0xF00A1220);
            g.pose().pushPose();
            g.pose().translate(lx, ly, 0);
            float scale = i == 0 ? 0.85F : 0.7F;
            g.pose().scale(scale, scale, 1F);
            g.drawString(mc.font, letters[i], -mc.font.width(letters[i]) / 2, -4,
                    i == 0 ? NORTH : LIGHT_CYAN, false);
            g.pose().popPose();
        }
    }

    /**
     * Slanted area tab right-aligned under the map. It slides in from the screen edge when the area changes,
     * glows for a moment, then settles. Coordinates and the objective line sit under it.
     */
    private static void drawAreaTab(GuiGraphics g, Minecraft mc, float right, float top, LocalPlayer player) {
        float y = top;
        if (areaShown != null && !areaShown.isEmpty()) {
            float t = Mth.clamp((Util.getMillis() - areaShownAt) / 380F, 0F, 1F);
            float ease = 1F - (1F - t) * (1F - t) * (1F - t);
            float glow = Mth.clamp(1F - (Util.getMillis() - areaShownAt - 380L) / 1800F, 0F, 1F);
            int textW = mc.font.width(areaShown);
            float h = 12F, slant = 4F;
            float w = textW + 14F;
            float x = right - w - slant + (1F - ease) * (w + 24F);
            int alpha = Math.round(255 * Mth.clamp(ease * 1.4F, 0F, 1F));
            HudShapes.slant(g, x - 1F, y - 1F, w + 2F, h + 2F, slant, withAlpha(0x553FD0FF, alpha));
            HudShapes.slant(g, x, y, w, h, slant, withAlpha(0xE00A1220, alpha));
            if (glow > 0F) HudShapes.slant(g, x, y, w, h, slant, withAlpha(0x3FD0FF, Math.round(70 * glow * ease)));
            // Accent stripe on the leading edge, and a thin underline.
            HudShapes.slant(g, x, y, 2.5F, h, slant, withAlpha(CYAN, alpha));
            HudShapes.slant(g, x + 4F, y + h - 1F, w - 4F, 1F, 0.33F, withAlpha(CYAN_DIM, alpha));
            if (alpha > 8) {
                g.drawString(mc.font, areaShown, Math.round(x + 9F + slant / 2F), Math.round(y + 2F),
                        withAlpha(WHITE, alpha), false);
            }
            y += h + 3F;
        }
        if (ClientConfig.MINIMAP_COORDS.get()) {
            BlockPos p = player.blockPosition();
            String coords = p.getX() + ", " + p.getY() + ", " + p.getZ();
            g.pose().pushPose();
            g.pose().translate(right - 6F, y, 0);
            g.pose().scale(0.75F, 0.75F, 1F);
            g.drawString(mc.font, coords, -mc.font.width(coords), 0, LIGHT_CYAN, true);
            g.pose().popPose();
            y += 8F;
        }
        Component storyNow = com.projectzero.client.story.ClientStoryCache.objectiveLine();
        // Folded as well while a floating System window is being read, since the lines would run across it.
        if (ClientConfig.QUEST_TRACKER_COLLAPSED.get() || com.projectzero.client.menu.FloatingPanel.isLookedAt()) {
            // Folded: one icon per tracked objective, no text.
            String icons = (objectiveLine != null ? "!" : "") + (storyNow != null ? "◆" : "");
            if (!icons.isEmpty()) {
                Component c = Component.literal(icons).withStyle(net.minecraft.ChatFormatting.GOLD);
                g.drawString(mc.font, c, Math.round(right - 6F - mc.font.width(c)), Math.round(y + 1F), WHITE, true);
            }
            return;
        }
        if (objectiveLine != null) {
            int w = mc.font.width(objectiveLine);
            g.drawString(mc.font, objectiveLine, Math.round(right - 6F - w), Math.round(y + 1F), WHITE, true);
            y += 10F;
        }
        // Second objective line: main story track underneath Association bounty (§24f).
        // TODO(claude-art): replace text diamond marker with custom main-story HUD crest.
        Component storyLine = com.projectzero.client.story.ClientStoryCache.objectiveLine();
        if (storyLine != null) {
            Component prefixed = Component.literal("◆ ")
                    .withStyle(net.minecraft.ChatFormatting.GOLD)
                    .append(storyLine.copy().withStyle(net.minecraft.ChatFormatting.WHITE));
            int w = mc.font.width(prefixed);
            g.drawString(mc.font, prefixed, Math.round(right - 6F - w), Math.round(y + 1F), WHITE, true);
        }
    }

    /** Height of the vanilla status-effect icon rows at the top right, so the map sits under them. */
    private static int effectRowsHeight(Player player) {
        boolean good = false, bad = false;
        for (MobEffectInstance effect : player.getActiveEffects()) {
            if (!effect.showIcon()) continue;
            if (effect.getEffect().value().isBeneficial()) good = true;
            else bad = true;
        }
        return (good ? 26 : 0) + (bad ? 26 : 0);
    }

    private static int withAlpha(int argb, int alpha) {
        int base = (argb >>> 24) == 0 ? 255 : (argb >>> 24);
        int a = Mth.clamp(base * alpha / 255, 0, 255);
        return (a << 24) | (argb & 0xFFFFFF);
    }
}
