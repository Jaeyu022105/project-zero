package com.projectzero.worldgen.civ;

import java.util.List;

/**
 * Marks the promenade of a Tier 3-4 city (DESIGN-DOCUMENT §34): one unbroken walk along every real shore inside the
 * city, instead of short pieces beside each quay. The plan only knows water on a coarse grid, so this paints a
 * generous band; {@link SettlementTerrainBuilder} then paves the five blocks that really lie beside water.
 */
final class WaterfrontPlanner {
    private WaterfrontPlanner() {}

    /** How far from a coarse shore line the band reaches, on top of one grid step. */
    private static final int REACH = 6;
    /** Water cells needed around a shore cell: a pond or a ditch gets no harbour wall. */
    private static final int MIN_WATER_CELLS = 10;
    /** Shores higher than this over the sea are cliffs and stay wild. */
    private static final int MAX_BANK_Y = 72;

    /** Shore further than this from any building is countryside, inside the city's radius or not, and stays wild. */
    private static final int MAX_FROM_BUILDING = 22;

    static void paint(byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize,
                      int gridOriginX, int gridOriginZ, int gridSize, int step, int[] heights, boolean[] water,
                      List<int[]> lotRects, int centreX, int centreZ, int radius) {
        int reach = step + REACH;
        for (int gz = 1; gz < gridSize - 1; gz++) {
            for (int gx = 1; gx < gridSize - 1; gx++) {
                int i = gz * gridSize + gx;
                if (water[i] || heights[i] > MAX_BANK_Y) continue;
                if (!water[i - 1] && !water[i + 1] && !water[i - gridSize] && !water[i + gridSize]) continue;
                int wx = gridOriginX + gx * step, wz = gridOriginZ + gz * step;
                if (Math.hypot(wx - centreX, wz - centreZ) > radius || waterCells(water, gridSize, gx, gz) < MIN_WATER_CELLS) continue;
                if (!nearLot(lotRects, wx, wz)) continue;
                for (int z = wz - reach; z <= wz + reach; z++) {
                    for (int x = wx - reach; x <= wx + reach; x++) {
                        int lx = x - mapOriginX, lz = z - mapOriginZ;
                        if (lx < 0 || lz < 0 || lx >= mapSize || lz >= mapSize) continue;
                        if (tiles[lz * mapSize + lx] == SettlementPlan.TILE_NONE && !inLot(lotRects, x, z)) {
                            tiles[lz * mapSize + lx] = SettlementPlan.TILE_QUAY_PROMENADE;
                        }
                    }
                }
            }
        }
    }

    private static int waterCells(boolean[] water, int gridSize, int gx, int gz) {
        int n = 0;
        for (int z = Math.max(0, gz - 3); z <= Math.min(gridSize - 1, gz + 3); z++) {
            for (int x = Math.max(0, gx - 3); x <= Math.min(gridSize - 1, gx + 3); x++) if (water[z * gridSize + x]) n++;
        }
        return n;
    }

    private static boolean nearLot(List<int[]> rects, int x, int z) {
        int m = MAX_FROM_BUILDING;
        for (int[] r : rects) if (x >= r[0] - m && x <= r[2] + m && z >= r[1] - m && z <= r[3] + m) return true;
        return false;
    }

    /** Inside a lot or its one-block apron. */
    private static boolean inLot(List<int[]> rects, int x, int z) {
        for (int[] r : rects) if (x >= r[0] - 1 && x <= r[2] + 1 && z >= r[1] - 1 && z <= r[3] + 1) return true;
        return false;
    }
}
