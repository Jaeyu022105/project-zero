package com.projectzero.towers;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.projectzero.ProjectZero;
import com.projectzero.instance.InstanceProtectionService;
import com.projectzero.registry.ModBlocks;
import com.projectzero.towers.theme.TowerFloorTheme;
import com.projectzero.towers.theme.TowerFloorThemeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Physical block-by-block builder for floor towers (DESIGN-DOCUMENT.md §21c).
 *
 * <p>Builds a sealed dark-slate keep with an unbreakable {@code bound_deepslate} wall core, two round
 * stair towers (alternating North/South stairwells, no teleports between floors), rift-seal Floor Seals
 * guarding each climb, Raid Doors and per-theme floor interiors via {@link TowerFloorThemeRegistry}.
 * The exterior design is in {@link ThornkeepShell} (preview: {@code tools/towers/preview.py}).
 */
public final class TowerBuilder {
    private TowerBuilder() {}

    /** Entry direction of floor {@code f} (1-based): odd floors enter from South (+1), even from North (-1). */
    public static int entryZSign(int floor) {
        return (floor % 2 == 1) ? 1 : -1;
    }

    /** Exit / stairwell direction of floor {@code f} (1-based): opposite the entry side. */
    public static int exitZSign(int floor) {
        return -entryZSign(floor);
    }

    /** Base Y of floor {@code floorNumber} (1-based). */
    public static int floorY(BlockPos towerOrigin, TowerDefinition def, int floorNumber) {
        return towerOrigin.getY() + (floorNumber - 1) * def.floorHeight();
    }

    /** Safe spawn/foot position inside the entry vestibule of floor {@code floorNumber}. */
    public static BlockPos floorEntryPos(BlockPos towerOrigin, TowerDefinition def, int floorNumber) {
        int fy = floorY(towerOrigin, def, floorNumber);
        int zSign = entryZSign(floorNumber);
        int zOff = zSign * (def.outerRadius() - 1);
        return new BlockPos(towerOrigin.getX(), fy + 1, towerOrigin.getZ() + zOff);
    }

    /** Center arena boss spawn position for floor {@code floorNumber}. */
    public static BlockPos floorArenaCenter(BlockPos towerOrigin, TowerDefinition def, int floorNumber) {
        int fy = floorY(towerOrigin, def, floorNumber);
        // Floor 2 has a raised central slab at fy + 1, so spawn at fy + 2 safely above floor/water.
        int yOff = "flooded_hall".equals(def.floor(floorNumber) != null ? def.floor(floorNumber).theme() : "") ? 2 : 1;
        return new BlockPos(towerOrigin.getX(), fy + yOff, towerOrigin.getZ());
    }

    /** Doorway positions for the Raid Door (on the entry side) of floor {@code floorNumber}. */
    public static List<BlockPos> raidDoorPositions(BlockPos towerOrigin, TowerDefinition def, int floorNumber) {
        int fy = floorY(towerOrigin, def, floorNumber);
        int zSign = entryZSign(floorNumber);
        int doorZ = towerOrigin.getZ() + zSign * (TowerRules.INTERIOR_RADIUS + 1);
        List<BlockPos> out = new ArrayList<>();
        for (int dx = -TowerRules.DOOR_HALF_WIDTH; dx <= TowerRules.DOOR_HALF_WIDTH; dx++) {
            for (int dy = 1; dy <= TowerRules.DOOR_HEIGHT; dy++) {
                out.add(new BlockPos(towerOrigin.getX() + dx, fy + dy, doorZ));
            }
        }
        return out;
    }

    /** Doorway positions for the Floor Seal (on the exit side) guarding the climb from floor {@code floorNumber} to {@code floorNumber + 1}. */
    public static List<BlockPos> floorSealPositions(BlockPos towerOrigin, TowerDefinition def, int floorNumber) {
        int fy = floorY(towerOrigin, def, floorNumber);
        int zSign = exitZSign(floorNumber);
        int sealZ = towerOrigin.getZ() + zSign * (TowerRules.INTERIOR_RADIUS + 1);
        List<BlockPos> out = new ArrayList<>();
        for (int dx = -TowerRules.DOOR_HALF_WIDTH; dx <= TowerRules.DOOR_HALF_WIDTH; dx++) {
            for (int dy = 1; dy <= TowerRules.DOOR_HEIGHT; dy++) {
                out.add(new BlockPos(towerOrigin.getX() + dx, fy + dy, sealZ));
            }
        }
        return out;
    }

    /** Opens (removes) the Floor Seal blocks on floor {@code floorNumber} in a loaded world. */
    public static void setFloorSealState(ServerLevel level, BlockPos towerOrigin, TowerDefinition def,
                                         int floorNumber, boolean sealed) {
        if (floorNumber < 1 || floorNumber >= def.floorCount()) return;
        BlockState state = sealed ? ModBlocks.RIFT_SEAL.get().defaultBlockState() : Blocks.AIR.defaultBlockState();
        for (BlockPos pos : floorSealPositions(towerOrigin, def, floorNumber)) {
            if (level.isLoaded(pos)) {
                level.setBlock(pos, state, 3);
            }
        }
    }

    /**
     * Places every block of the floor tower, optionally clipped to {@code clip} during worldgen.
     * The look lives in {@link ThornkeepShell}; each floor's interior comes from its theme, in the same
     * order as before (shell, theme, ground entrance, stairwell, entry doorway), so every gameplay cell stays put.
     */
    public static void placeTowerBlocks(LevelAccessor level, BlockPos origin, @Nullable BoundingBox clip,
                                        TowerDefinition def, long seed, int highestClearedFloor) {
        int floors = def.floorCount();
        boolean[] openSky = new boolean[floors + 1];
        TowerFloorTheme[] themes = new TowerFloorTheme[floors + 1];
        for (TowerFloorDefinition floor : def.floors()) {
            themes[floor.floor()] = TowerFloorThemeRegistry.getOrDefault(floor.theme());
            openSky[floor.floor()] = themes[floor.floor()].openSky();
        }
        ThornkeepShell shell = new ThornkeepShell(def.outerRadius(), TowerRules.INTERIOR_RADIUS, def.floorHeight(),
                floors, TowerRules.DOOR_HALF_WIDTH, TowerRules.DOOR_HEIGHT, TowerRules.STAIRWELL_DEPTH,
                TowerRules.FLOOR_CLEAR_HEIGHT, seed);
        shell.build(sink(level, origin, clip), openSky, highestClearedFloor, (f, fy) -> {
            TowerFloorDefinition floor = def.floor(f);
            if (floor == null || themes[f] == null) return;
            themes[f].decorateFloor(level, origin.above(fy), clip, floor, TowerRules.INTERIOR_RADIUS,
                    TowerRules.FLOOR_CLEAR_HEIGHT, seed ^ (f * 9973L));
        });
    }

    /** Writes {@link ThornkeepShell} blocks relative to {@code origin}, clipped, never over unbreakable skin when soft. */
    public static ThornkeepShell.Sink sink(LevelAccessor level, BlockPos origin, @Nullable BoundingBox clip) {
        return (x, y, z, state, soft) -> {
            BlockPos pos = origin.offset(x, y, z);
            if (clip != null && !clip.isInside(pos)) return;
            if (soft && InstanceProtectionService.isUnbreakableSkin(level.getBlockState(pos))) return;
            level.setBlock(pos, state(state), 2);
        };
    }

    private static final Map<String, BlockState> STATES = new ConcurrentHashMap<>();

    private static BlockState state(String text) {
        return STATES.computeIfAbsent(text, TowerBuilder::parseState);
    }

    private static BlockState parseState(String text) {
        try {
            return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), text, false).blockState();
        } catch (CommandSyntaxException e) {
            ProjectZero.LOGGER.warn("Thornkeep: unknown block state '{}', using deepslate bricks", text);
            return Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        }
    }
}
