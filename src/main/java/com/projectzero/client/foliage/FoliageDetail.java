package com.projectzero.client.foliage;

/** How thick the ground cover stands: pictures per block. */
public enum FoliageDetail {
    OFF(0), LOW(3), MEDIUM(5), HIGH(8), ULTRA(12);

    public final int layers;

    FoliageDetail(int layers) { this.layers = layers; }
}
