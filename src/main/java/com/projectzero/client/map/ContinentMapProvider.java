package com.projectzero.client.map;

import net.minecraft.resources.ResourceLocation;

/** Plug-in point for the continent worldgen map when continent metadata exists. */
public interface ContinentMapProvider {
    /** Returns no continent until the world has continent metadata. */
    default Object continentFor(ResourceLocation dimension) { return null; }
}
