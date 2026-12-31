package com.projectzero.gates.red.mob;

import net.minecraft.world.phys.Vec3;

import java.util.List;

/** A creature that hangs from something: its renderer draws the cables, in world positions, from what this gives. */
public interface Hung {
    record Strand(Vec3 from, Vec3 to, float width) {}

    List<Strand> strands(float partial);
}
