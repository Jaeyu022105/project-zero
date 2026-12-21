package com.projectzero.towers.theme;

import com.projectzero.towers.ThornkeepShell;
import com.projectzero.towers.TowerBuilder;
import com.projectzero.towers.TowerFloorDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

/**
 * Floor 5 theme: The Crown of Thorns — open to the sky, the colossal vine's heart coiled around a central dais.
 * The crown's battlements and the vine crest are part of the keep's shell ({@link ThornkeepShell}).
 */
public final class ThornCrownFloorTheme implements TowerFloorTheme {
    public static final String ID = "thorn_crown";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public boolean openSky() {
        return true;
    }

    @Override
    public void decorateFloor(LevelAccessor level, BlockPos floorOrigin, @Nullable BoundingBox clip,
                              TowerFloorDefinition floor, int r, int clearHeight, long seed) {
        // Slate worn into moss, five meandering roots from a rooted seed dais, shroomlight buds at the tips.
        ThornkeepShell.crownFloor(TowerBuilder.sink(level, floorOrigin, clip), r, seed);
    }
}
